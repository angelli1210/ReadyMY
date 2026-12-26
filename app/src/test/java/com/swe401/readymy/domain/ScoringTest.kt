package com.swe401.readymy.domain

import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.domain.Level.BADGE
import com.swe401.readymy.domain.Level.MASTERED
import com.swe401.readymy.domain.Level.NOT_STARTED
import com.swe401.readymy.domain.Level.PRACTISING
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScoringTest {
    @Test fun badge_at_4_not_3() { assertTrue(hasBadge(4)); assertFalse(hasBadge(3)); assertFalse(hasBadge(null)) }

    @Test fun level_map() {
        assertEquals(listOf(NOT_STARTED, PRACTISING, PRACTISING, BADGE, MASTERED), listOf(null, 0, 3, 4, 5).map { level(it) })
    }

    @Test fun champion_needs_all_five() {
        assertFalse(isChampion(DisasterId.values().take(4).associateWith { 5 }))
        assertTrue(isChampion(DisasterId.values().associateWith { 4 }))
    }

    @Test fun best_never_drops() { assertEquals(4, mergeBest(4, 2)); assertEquals(5, mergeBest(4, 5)); assertEquals(1, mergeBest(null, 1)) }

    @Test fun newly_earned_only_first_time() {
        assertTrue(newlyEarned(null, 4)); assertTrue(newlyEarned(3, 4))
        assertFalse(newlyEarned(4, 5)); assertFalse(newlyEarned(null, 3))
    }

    @Test fun continue_skips_mastered_and_falls_back_to_haze() {
        assertEquals(DisasterId.HAZE, continueTarget(emptyMap()))
        assertEquals(DisasterId.FLOOD, continueTarget(mapOf(DisasterId.HAZE to 5, DisasterId.FLOOD to 4)))
        assertEquals(DisasterId.HAZE, continueTarget(DisasterId.values().associateWith { 5 }))
    }

    @Test fun readiness_formula() {
        assertEquals(0, readiness(emptyMap(), 0, 12))
        assertEquals(100, readiness(DisasterId.values().associateWith { 5 }, 12, 12))
        assertEquals(26, readiness(mapOf(DisasterId.HAZE to 5), 6, 12))
    }
}
