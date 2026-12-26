package com.swe401.readymy.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardDeckTest {
    @Test fun round_completes_after_marking_all() {
        val d = CardDeck(8); repeat(8) { d.mark(known = it < 5) }
        assertTrue(d.isRoundComplete); assertEquals(5, d.known.size); assertEquals(3, d.stillLearning.size)
    }

    @Test fun review_round_has_only_still_learning() {
        val d = CardDeck(8); repeat(8) { d.mark(known = it != 2 && it != 6) }
        assertTrue(d.restartWithStillLearning()); assertFalse(d.isRoundComplete)
        assertEquals(listOf(2, 6), d.round); assertEquals(2, d.card)
        d.mark(true); assertEquals(6, d.card)
    }

    @Test fun nothing_to_review() {
        val d = CardDeck(8); repeat(8) { d.mark(true) }; assertFalse(d.restartWithStillLearning())
    }

    @Test fun re_marking_moves_card_between_sets() {
        val d = CardDeck(8); d.mark(false); d.previous(); d.mark(true)
        assertTrue(0 in d.known); assertFalse(0 in d.stillLearning)
    }

    @Test fun previous_clamps() { val d = CardDeck(8); d.previous(); assertEquals(0, d.roundPos) }

    @Test fun card_is_null_when_round_complete() {
        val d = CardDeck(8); repeat(8) { d.mark(true) }
        assertNull(d.card); d.previous(); assertTrue(d.isRoundComplete)
    }
}
