package com.swe401.readymy.domain

import com.swe401.readymy.domain.Stage.ADULT
import com.swe401.readymy.domain.Stage.BABY
import com.swe401.readymy.domain.Stage.RANGER
import com.swe401.readymy.domain.Stage.YOUTH
import org.junit.Assert.assertEquals
import org.junit.Test

class BuddyTest {
    @Test fun levels_and_cap() { assertEquals(listOf(1, 1, 2, 10, 10), listOf(0, 99, 100, 900, 5_000).map { buddyLevel(it) }) }
    @Test fun stages() { assertEquals(listOf(BABY, BABY, YOUTH, YOUTH, ADULT, RANGER), listOf(1, 2, 3, 5, 6, 9).map { stage(it) }) }
    @Test fun quiz_xp() {
        assertEquals(20, quizXp(4, newBadge = false, newlyMastered = false))
        assertEquals(70, quizXp(4, newBadge = true, newlyMastered = false))
        assertEquals(75, quizXp(5, newBadge = false, newlyMastered = true))
    }
    @Test fun first_session_reaches_level_2() { assertEquals(2, buddyLevel(XP_GUIDE + XP_CARD_ROUND + quizXp(4, true, false))) }
    @Test fun level_to_celebrate() {
        assertEquals(2, levelToCelebrate(seen = 1, xp = 100)) // every student's first level up
        assertEquals(null, levelToCelebrate(seen = 1, xp = 99))
        assertEquals(4, levelToCelebrate(seen = 2, xp = 310)) // jumped two levels: one screen, for the higher level
        assertEquals(null, levelToCelebrate(seen = 4, xp = 310)) // already shown
        assertEquals(null, levelToCelebrate(seen = 0, xp = 310)) // 0 = nothing recorded yet (first run): no screen
        assertEquals(null, levelToCelebrate(seen = 6, xp = 310)) // seen is ahead of the XP
        assertEquals(10, levelToCelebrate(seen = 9, xp = 5_000))
    }
    @Test fun next_stage() {
        assertEquals(listOf(YOUTH to 3, YOUTH to 3, ADULT to 6, RANGER to 9, null, null), listOf(1, 2, 4, 8, 9, 10).map { nextStage(it) })
    }
}
