package com.swe401.readymy.domain

enum class TimerLevel { OK, WARN, DANGER }

/**
 * Timer state: OK while more than half the time is left, DANGER in the last quarter or the last 5 seconds,
 * WARN in between.
 */
fun timerLevel(remainingMs: Long, totalMs: Long): TimerLevel = when {
    remainingMs <= 5_000 || remainingMs * 4 <= totalMs -> TimerLevel.DANGER
    remainingMs * 2 > totalMs -> TimerLevel.OK
    else -> TimerLevel.WARN
}
