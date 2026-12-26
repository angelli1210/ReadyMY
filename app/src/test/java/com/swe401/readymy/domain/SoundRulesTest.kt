package com.swe401.readymy.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SoundRulesTest {
    @Test fun effects_need_the_switch_on_and_the_phone_not_silent() {
        assertEquals(true, effectsAllowed(switchOn = true, phoneSilent = false))
        assertEquals(false, effectsAllowed(switchOn = false, phoneSilent = false))
        assertEquals(false, effectsAllowed(switchOn = true, phoneSilent = true))
    }

    @Test fun quiz_music_also_waits_for_talkback_and_other_music() {
        assertEquals(true, musicAllowed(switchOn = true, phoneSilent = false, talkBack = false, otherMusic = false))
        assertEquals(false, musicAllowed(switchOn = true, phoneSilent = false, talkBack = true, otherMusic = false)) // would talk over TalkBack
        assertEquals(false, musicAllowed(switchOn = true, phoneSilent = false, talkBack = false, otherMusic = true)) // the student's own music wins
        assertEquals(false, musicAllowed(switchOn = true, phoneSilent = true, talkBack = false, otherMusic = false))
        assertEquals(false, musicAllowed(switchOn = false, phoneSilent = false, talkBack = false, otherMusic = false))
    }
}
