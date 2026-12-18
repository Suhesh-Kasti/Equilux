package com.equilux.core.domain.sync

object StepDaySync {
    private const val SUFFIX = "equilux"

    fun idFor(localDate: String): String = localDate.replace("-", "") + SUFFIX

    fun localDateFromId(id: String): String? {
        val digits = id.take(8)
        val valid = id.length == 15 && id.endsWith(SUFFIX) && digits.all { it.isDigit() }
        return if (valid) "${digits.substring(0, 4)}-${digits.substring(4, 6)}-${digits.substring(6, 8)}" else null
    }
}
