package com.equilux.core.data.health

import android.content.Context
import android.util.Log
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.changes.DeletionChange
import androidx.health.connect.client.changes.UpsertionChange
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ChangesTokenRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.equilux.core.domain.data.HealthAvailability
import com.equilux.core.domain.data.HealthConnectGateway
import com.equilux.core.domain.data.HealthSleepRecord
import com.equilux.core.domain.data.StepChanges
import com.equilux.core.domain.data.StepDayAggregate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.reflect.KClass

class HealthConnectGatewayImpl(
    private val context: Context,
) : HealthConnectGateway {
    private val client: HealthConnectClient? by lazy {
        runCatching { HealthConnectClient.getOrCreate(context) }.getOrNull()
    }

    override fun availability(): HealthAvailability =
        when (HealthConnectClient.getSdkStatus(context)) {
            HealthConnectClient.SDK_AVAILABLE -> {
                HealthAvailability(available = true, updateRequired = false)
            }

            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> {
                HealthAvailability(available = false, updateRequired = true)
            }

            else -> {
                HealthAvailability(available = false, updateRequired = false)
            }
        }

    override suspend fun hasStepsPermission(): Boolean =
        runCatching {
            val permission = HealthPermission.getReadPermission(StepsRecord::class)
            client?.permissionController?.getGrantedPermissions()?.contains(permission) == true
        }.getOrDefault(false)

    override suspend fun readDaily(
        startDate: LocalDate,
        endDateInclusive: LocalDate,
    ): List<StepDayAggregate> =
        withContext(Dispatchers.IO) {
            if (client == null) return@withContext emptyList()
            val zone = ZoneId.systemDefault()
            val dayCount = ChronoUnit.DAYS.between(startDate, endDateInclusive).toInt()
            if (dayCount < 0 || dayCount > MAX_BACKFILL_DAYS) return@withContext emptyList()
            (0..dayCount).mapNotNull { offset ->
                val date = startDate.plusDays(offset.toLong())
                val totals = aggregateRange(
                    start = date.atStartOfDay(zone).toInstant(),
                    end = date.plusDays(1).atStartOfDay(zone).toInstant(),
                ) ?: return@mapNotNull null
                StepDayAggregate(
                    localDate = date,
                    steps = totals.steps,
                    distanceMeters = totals.distanceMeters,
                    activeKcal = totals.activeKcal,
                )
            }
        }

    override suspend fun readHourly(date: LocalDate): List<Int> =
        withContext(Dispatchers.IO) {
            val active = client ?: return@withContext emptyList()
            val zone = ZoneId.systemDefault()
            val start = date.atStartOfDay(zone).toInstant()
            val end = date.plusDays(1).atStartOfDay(zone).toInstant()
            val records = runCatching {
                readAllRecords(
                    active,
                    StepsRecord::class,
                    start,
                    end,
                )
            }.getOrDefault(emptyList())
            val buckets = LongArray(24)
            for (record in records) {
                if (record.count <= 0) continue
                val recordStart = maxOf(record.startTime, start)
                val recordEnd = minOf(record.endTime, end)
                val totalMs = (recordEnd.toEpochMilli() - recordStart.toEpochMilli()).coerceAtLeast(1L)
                var cursor = recordStart
                while (cursor < recordEnd) {
                    val zoned = cursor.atZone(zone)
                    val nextHour = zoned.truncatedTo(java.time.temporal.ChronoUnit.HOURS).plusHours(1).toInstant()
                    val sliceEnd = minOf(recordEnd, nextHour)
                    val sliceMs = (sliceEnd.toEpochMilli() - cursor.toEpochMilli()).coerceAtLeast(1L)
                    val share = (record.count * sliceMs) / totalMs
                    buckets[zoned.hour] = buckets[zoned.hour] + share
                    cursor = sliceEnd
                }
            }
            buckets.map { it.coerceAtMost(Int.MAX_VALUE.toLong()).toInt() }
        }

    override suspend fun hasSleepPermission(): Boolean =
        runCatching {
            val permission = HealthPermission.getReadPermission(SleepSessionRecord::class)
            client?.permissionController?.getGrantedPermissions()?.contains(permission) == true
        }.getOrDefault(false)

    override suspend fun readSleep(
        startDate: LocalDate,
        endDateInclusive: LocalDate,
    ): List<HealthSleepRecord> =
        withContext(Dispatchers.IO) {
            val activeClient = client ?: return@withContext emptyList()
            val zone = ZoneId.systemDefault()
            val start = startDate.atStartOfDay(zone).toInstant()
            val end = endDateInclusive.plusDays(1).atStartOfDay(zone).toInstant()
            val records = readAllRecords(activeClient, SleepSessionRecord::class, start, end)
            if (records.isEmpty()) return@withContext emptyList()
            records
                .filter { it.endTime > it.startTime }
                .mapNotNull { record ->
                    val endLocal = record.endTime.atZone(zone)
                    val localDate = endLocal.toLocalDate()
                    if (localDate < startDate || localDate > endDateInclusive) return@mapNotNull null
                    val startLocal = record.startTime.atZone(zone)
                    RawSleepSession(
                        localDate = localDate,
                        startMinutes = startLocal.hour * 60 + startLocal.minute,
                        wakeMinutes = endLocal.hour * 60 + endLocal.minute,
                        startInstant = record.startTime,
                        endInstant = record.endTime,
                        deepMinutes = stageMinutes(record.stages, SleepSessionRecord.STAGE_TYPE_DEEP),
                        remMinutes = stageMinutes(record.stages, SleepSessionRecord.STAGE_TYPE_REM),
                    )
                }.groupBy { it.localDate }
                .map { (date, sessions) ->
                    val earliest = sessions.minByOrNull { it.startInstant } ?: return@map null
                    val latest = sessions.maxByOrNull { it.endInstant } ?: return@map null
                    val spanMinutes = Duration.between(earliest.startInstant, latest.endInstant).toMinutes()
                    HealthSleepRecord(
                        localDate = date,
                        bedtimeMinutes = earliest.startMinutes,
                        wakeMinutes = latest.wakeMinutes,
                        deepMinutes = sessions.sumOf { it.deepMinutes }.coerceAtMost(
                            spanMinutes.toInt().coerceAtLeast(0),
                        ),
                        remMinutes = sessions.sumOf { it.remMinutes }.coerceAtMost(
                            spanMinutes.toInt().coerceAtLeast(0),
                        ),
                    )
                }.filterNotNull()
                .sortedBy { it.localDate }
        }

    private data class RawSleepSession(
        val localDate: LocalDate,
        val startMinutes: Int,
        val wakeMinutes: Int,
        val startInstant: Instant,
        val endInstant: Instant,
        val deepMinutes: Int,
        val remMinutes: Int,
    )

    private suspend fun <T : Record> readAllRecords(
        activeClient: HealthConnectClient,
        recordType: KClass<T>,
        start: Instant,
        end: Instant,
    ): List<T> {
        val records = mutableListOf<T>()
        var pageToken: String? = null
        do {
            val request = ReadRecordsRequest(
                recordType = recordType,
                timeRangeFilter = TimeRangeFilter.between(start, end),
                pageSize = 1000,
                pageToken = pageToken,
            )
            val response = runCatching { activeClient.readRecords(request) }
                .onFailure { Log.w("EquiluxHealth", "readRecords ${recordType.simpleName} failed: ${it.message}") }
                .getOrNull() ?: break
            records += response.records
            pageToken = response.pageToken
        } while (!pageToken.isNullOrBlank())
        return records
    }

    private fun stageMinutes(
        stages: List<SleepSessionRecord.Stage>,
        stageType: Int,
    ): Int =
        stages
            .filter { it.stage == stageType }
            .sumOf { Duration.between(it.startTime, it.endTime).toMinutes() }
            .toInt()
            .coerceAtLeast(0)

    override suspend fun readChanges(token: String?): StepChanges =
        withContext(Dispatchers.IO) {
            val activeClient = client ?: return@withContext StepChanges(emptySet(), null, expired = true)
            val request = ChangesTokenRequest(recordTypes = setOf(StepsRecord::class))
            val startToken = token ?: runCatching { activeClient.getChangesToken(request) }.getOrNull()
                ?: return@withContext StepChanges(emptySet(), null, expired = true)
            val response = runCatching { activeClient.getChanges(startToken) }.getOrNull()
                ?: return@withContext StepChanges(emptySet(), null, expired = true)
            if (response.changesTokenExpired) {
                return@withContext StepChanges(emptySet(), null, expired = true)
            }
            val zone = ZoneId.systemDefault()
            val dates = mutableSetOf<LocalDate>()
            var needsRefresh = false
            response.changes.forEach { change ->
                when (change) {
                    is UpsertionChange -> {
                        val record = change.record
                        if (record is StepsRecord) dates += record.startTime.atZone(zone).toLocalDate()
                    }

                    is DeletionChange -> {
                        needsRefresh = true
                    }
                }
            }
            StepChanges(
                changedDates = dates,
                nextToken = response.nextChangesToken,
                expired = needsRefresh,
            )
        }

    private suspend fun aggregateRange(
        start: Instant,
        end: Instant,
    ): StepTotals? {
        val activeClient = client ?: return null
        val aggregateSteps = runCatching {
            val response = activeClient.aggregate(
                AggregateRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(start, end),
                ),
            )
            response[StepsRecord.COUNT_TOTAL] ?: 0L
        }.onFailure { error ->
            Log.w("EquiluxHealth", "aggregate failed: ${error.javaClass.simpleName}: ${error.message}")
        }.getOrNull()
        val recordSteps = readAllRecords(activeClient, StepsRecord::class, start, end).sumOf { it.count }
        val steps = maxOf(aggregateSteps ?: 0L, recordSteps)
        return StepTotals(
            steps = steps,
            distanceMeters = steps * 0.762,
            activeKcal = steps * 0.04,
        )
    }

    private data class StepTotals(
        val steps: Long,
        val distanceMeters: Double,
        val activeKcal: Double,
    )

    private companion object {
        const val MAX_BACKFILL_DAYS = 30
    }
}
