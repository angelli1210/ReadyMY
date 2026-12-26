package com.swe401.readymy.domain

import java.time.LocalDate

/**
 * Number of days in a row with a finished quiz, counting back from today.
 * If there is no quiz yet today, the run that ended yesterday still counts, so the streak is not lost
 * before the day is over.
 */
fun streak(days: Set<LocalDate>, today: LocalDate): Int {
    var day = when {
        today in days -> today
        today.minusDays(1) in days -> today.minusDays(1)
        else -> return 0
    }
    var count = 0
    while (day in days) {
        count++
        day = day.minusDays(1)
    }
    return count
}
