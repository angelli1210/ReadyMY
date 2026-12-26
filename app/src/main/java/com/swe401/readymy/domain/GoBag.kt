package com.swe401.readymy.domain

import com.swe401.readymy.data.model.ChecklistItem

/** First unpacked item in checklist order, or null once the go-bag (emergency kit) is fully packed. */
fun nextToPack(items: List<ChecklistItem>, packed: Set<String>): ChecklistItem? = items.firstOrNull { it.id !in packed }

/** Packed items that are still on the checklist; saved ids no longer on it are not counted. */
fun packedCount(items: List<ChecklistItem>, packed: Set<String>): Int = items.count { it.id in packed }

enum class TimeOfDay { MORNING, NOON, EVENING }

/** Which skyline background to show: morning 05:00-10:59, noon 11:00-16:59, evening 17:00-04:59. */
fun timeOfDay(hour: Int): TimeOfDay = when (hour) {
    in 5..10 -> TimeOfDay.MORNING
    in 11..16 -> TimeOfDay.NOON
    else -> TimeOfDay.EVENING
}
