package com.swe401.readymy.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class FixRoundTest {
    @Test fun correct_answers_finish_round() {
        val f = FixRound(listOf(mc("q1"), mc("q2")), Random(1))
        repeat(2) { f.answer(f.current!!.answerIndex); f.next() }
        assertTrue(f.isDone); assertEquals(2, f.fixed); assertNull(f.current)
    }

    @Test fun wrong_answer_requeues_at_end() {
        val f = FixRound(listOf(mc("q1"), mc("q2")), Random(1))
        val wrong = (f.current!!.answerIndex + 1) % 4
        assertEquals(false, f.answer(wrong)); f.next()
        assertEquals("q2", f.current!!.id); f.answer(f.current!!.answerIndex); f.next()
        assertEquals("q1", f.current!!.id); assertEquals(1, f.fixed); assertFalse(f.isDone)
    }

    @Test fun not_sure_requeues_and_counts_nothing() {
        val f = FixRound(listOf(mc("q1")), Random(1)); f.notSure(); f.next()
        assertEquals("q1", f.current!!.id); assertEquals(0, f.fixed)
    }

    @Test fun options_keep_correct_answer_after_reshuffle() {
        val f = FixRound(listOf(mc("q1")), Random(3))
        repeat(5) { assertEquals("A", f.current!!.options[f.current!!.answerIndex]); f.notSure(); f.next() }
    }

    @Test fun fix_state_round_trip() {
        val qs = listOf(mc("q1"), mc("q2")); val f = FixRound(qs, Random(1)); f.notSure(); f.next()
        val r = FixRound.restore(f.state(), qs, Random(1))
        assertEquals(f.current!!.id, r.current!!.id); assertEquals(f.current!!.options, r.current!!.options); assertEquals(0, r.fixed)
    }
}
