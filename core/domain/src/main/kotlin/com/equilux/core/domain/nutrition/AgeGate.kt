package com.equilux.core.domain.nutrition

import java.time.LocalDate
import java.time.Period

fun ageYears(
    birthDate: LocalDate,
    onDate: LocalDate,
): Int = Period.between(birthDate, onDate).years

fun isAdult(
    birthDate: LocalDate,
    onDate: LocalDate,
): Boolean = ageYears(birthDate, onDate) >= ScienceConstants.MIN_AGE_YEARS
