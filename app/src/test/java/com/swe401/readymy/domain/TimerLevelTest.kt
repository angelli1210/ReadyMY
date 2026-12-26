package com.swe401.readymy.domain

import com.swe401.readymy.domain.TimerLevel.DANGER
import com.swe401.readymy.domain.TimerLevel.OK
import com.swe401.readymy.domain.TimerLevel.WARN
import org.junit.Assert.assertEquals
import org.junit.Test

class TimerLevelTest {
    @Test fun levels_by_fraction() {
        assertEquals(OK, timerLevel(15_000, 20_000)); assertEquals(WARN, timerLevel(9_000, 20_000))
        assertEquals(DANGER, timerLevel(4_000, 20_000)); assertEquals(DANGER, timerLevel(5_000, 30_000))
        assertEquals(WARN, timerLevel(10_000, 30_000))
    }
}
