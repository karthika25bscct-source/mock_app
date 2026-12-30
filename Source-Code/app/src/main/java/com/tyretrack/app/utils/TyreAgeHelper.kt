package com.tyretrack.app.utils

import java.time.LocalDate
import java.time.Period

object TyreAgeHelper {
    fun formatAge(installDateText: String?, today: LocalDate = LocalDate.now()): String? {
        val raw = installDateText?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val installDate = runCatching { LocalDate.parse(raw) }.getOrNull() ?: return null
        if (installDate.isAfter(today)) return null

        val period = Period.between(installDate, today)
        val years = period.years
        val months = period.months

        return when {
            years > 0 && months > 0 ->
                "${years} ${if (years == 1) "yr" else "yrs"} ${months} ${if (months == 1) "mo" else "mos"}"
            years > 0 ->
                "${years} ${if (years == 1) "yr" else "yrs"}"
            months > 0 ->
                "${months} ${if (months == 1) "mo" else "mos"}"
            else -> "< 1 mo"
        }
    }
}
