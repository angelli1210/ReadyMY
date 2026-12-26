package com.swe401.readymy.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StreakTest {
    private val today = LocalDate.of(2026, 10, 19)
    @Test fun empty_is_zero() { assertEquals(0, streak(emptySet(), today)) }
    @Test fun today_only_is_one() { assertEquals(1, streak(setOf(today), today)) }
    @Test fun yesterday_chain_still_counts() { assertEquals(2, streak(setOf(today.minusDays(1), today.minusDays(2)), today)) }
    @Test fun gap_breaks_chain() { assertEquals(1, streak(setOf(today, today.minusDays(2)), today)) }
    @Test fun two_days_ago_only_is_zero() { assertEquals(0, streak(setOf(today.minusDays(2)), today)) }
}
