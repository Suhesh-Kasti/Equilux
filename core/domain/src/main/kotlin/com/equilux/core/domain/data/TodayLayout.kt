package com.equilux.core.domain.data

import kotlinx.coroutines.flow.Flow

object TodayMetrics {
    const val STEPS = "STEPS"
    const val CALORIES = "CALORIES"
    const val CALORIES_LEFT = "CALORIES_LEFT"
    const val SURPLUS = "SURPLUS"
    const val PROTEIN = "PROTEIN"
    const val CARBS = "CARBS"
    const val FAT = "FAT"
    const val WATER = "WATER"
    const val SLEEP = "SLEEP"
    const val WORKOUT = "WORKOUT"

    val all: List<String> = listOf(
        STEPS,
        CALORIES,
        CALORIES_LEFT,
        SURPLUS,
        PROTEIN,
        CARBS,
        FAT,
        WATER,
        SLEEP,
        WORKOUT,
    )

    fun sanitize(
        value: String,
        fallback: String,
    ): String = if (value in all) value else fallback
}

object TodayCards {
    const val STEPS = "steps"
    const val STATS = "stats"
    const val WEEK = "week"
    const val PLAN = "plan"
    const val INSIGHT = "insight"

    val defaultOrder: List<String> = listOf(STEPS, STATS, WEEK, PLAN, INSIGHT)
    val all: Set<String> = defaultOrder.toSet()
}

data class TodayLayout(
    val order: List<String> = TodayCards.defaultOrder,
    val hidden: Set<String> = emptySet(),
    val outerRing: String = TodayMetrics.STEPS,
    val innerRing: String = TodayMetrics.CALORIES,
    val stat1: String = TodayMetrics.SURPLUS,
    val stat2: String = TodayMetrics.WATER,
    val stat3: String = TodayMetrics.SLEEP,
) {
    fun visibleOrder(): List<String> = order.filter { it in TodayCards.all && it !in hidden }

    fun move(
        cardId: String,
        delta: Int,
    ): TodayLayout {
        val current = order.toMutableList()
        val index = current.indexOf(cardId)
        val target = index + delta
        if (index < 0 || target !in current.indices) return this
        val item = current.removeAt(index)
        current.add(target, item)
        return copy(order = current)
    }

    fun toggleHidden(cardId: String): TodayLayout {
        val nextHidden = when {
            cardId !in TodayCards.all -> hidden
            cardId in hidden -> hidden - cardId
            visibleOrder().size <= 1 -> hidden
            else -> hidden + cardId
        }
        return if (nextHidden == hidden) this else copy(hidden = nextHidden)
    }

    companion object {
        fun sanitize(
            order: List<String>,
            hidden: Set<String>,
            outerRing: String = TodayMetrics.STEPS,
            innerRing: String = TodayMetrics.CALORIES,
            stat1: String = TodayMetrics.SURPLUS,
            stat2: String = TodayMetrics.WATER,
            stat3: String = TodayMetrics.SLEEP,
        ): TodayLayout {
            val cleanOrder = order.filter { it in TodayCards.all }.distinct()
            val missing = TodayCards.defaultOrder.filterNot { it in cleanOrder }
            val fullOrder = cleanOrder + missing
            val cleanHidden = hidden.filter { it in TodayCards.all }.toSet()
            return TodayLayout(
                order = fullOrder,
                hidden = cleanHidden,
                outerRing = TodayMetrics.sanitize(outerRing, TodayMetrics.STEPS),
                innerRing = TodayMetrics.sanitize(innerRing, TodayMetrics.CALORIES),
                stat1 = TodayMetrics.sanitize(stat1, TodayMetrics.SURPLUS),
                stat2 = TodayMetrics.sanitize(stat2, TodayMetrics.WATER),
                stat3 = TodayMetrics.sanitize(stat3, TodayMetrics.SLEEP),
            )
        }
    }
}

interface TodayLayoutRepository {
    val layout: Flow<TodayLayout>

    suspend fun update(layout: TodayLayout)
}
