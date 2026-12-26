package com.swe401.readymy.domain

import com.swe401.readymy.data.local.Content
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.data.model.QuestionType
import com.swe401.readymy.data.model.QuestionType.MULTIPLE_CHOICE
import com.swe401.readymy.data.model.QuestionType.SCENARIO
import com.swe401.readymy.data.model.QuestionType.TRUE_FALSE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import kotlin.random.Random

class QuizSessionTest {
    @Test fun answer_twice_counts_once() {
        val s = QuizSession(five(MULTIPLE_CHOICE))
        assertEquals(true, s.answer(0)); assertNull(s.answer(0)); assertNull(s.answer(1))
        assertEquals(1, s.score)
    }

    @Test fun time_up_is_wrong_and_locks() {
        val s = QuizSession(five(MULTIPLE_CHOICE))
        assertTrue(s.timeUp()); assertEquals(TIMED_OUT, s.choice); assertEquals(0, s.score)
    }

    @Test fun answer_after_time_up_ignored() {
        val s = QuizSession(five(MULTIPLE_CHOICE)); s.timeUp()
        assertNull(s.answer(0)); assertEquals(0, s.score); assertFalse(s.timeUp())
    }

    @Test fun time_limit_follows_type() {
        assertEquals(15_000, QuizSession(five(TRUE_FALSE)).remainingMs)
        assertEquals(30_000, QuizSession(five(SCENARIO)).remainingMs)
    }

    @Test fun mistakes_lists_wrong_and_timed_out() {
        val s = QuizSession(five(MULTIPLE_CHOICE))
        s.answer(0); s.next(); s.answer(2); s.next(); s.timeUp()
        assertEquals(listOf(2, TIMED_OUT), s.mistakes().map { it.second })
    }

    @Test fun state_round_trip() {
        val qs = five(MULTIPLE_CHOICE)
        val s = QuizSession(qs); s.answer(0); s.next(); s.remainingMs = 7_400
        val r = QuizSession.restore(s.state(), qs)
        assertEquals(1, r.index); assertEquals(1, r.score); assertFalse(r.isAnswered)
        assertEquals(7_400, r.remainingMs)
    }

    @Test fun restore_answered_question() {
        val qs = five(MULTIPLE_CHOICE); val s = QuizSession(qs); s.answer(2)
        val r = QuizSession.restore(s.state(), qs)
        assertTrue(r.isAnswered); assertEquals(2, r.choice); assertEquals(0, r.score)
    }

    @Test fun restore_after_shuffle_keeps_correct_answer() {
        val pool = Content.questions.filter { it.disaster == DisasterId.FIRE }
        repeat(10) { seed ->
            val s = QuizSession(pickQuestions(pool, Random(seed)))
            val r = QuizSession.restore(s.state(), Content.questions)
            val orig = pool.first { it.id == r.current.id }
            assertEquals(orig.options[orig.answerIndex], r.current.options[r.current.answerIndex])
            assertEquals(true, r.answer(r.current.answerIndex))
        }
    }

    @Test fun state_survives_java_serialization() {
        val s = QuizSession(five(MULTIPLE_CHOICE)); s.answer(0)
        val bytes = ByteArrayOutputStream().also { ObjectOutputStream(it).writeObject(s.state()) }.toByteArray()
        assertEquals(s.state(), ObjectInputStream(bytes.inputStream()).readObject())
    }

    @Test fun next_ignored_until_answered_and_at_last() {
        val s = QuizSession(five(MULTIPLE_CHOICE))
        assertFalse(s.next()); assertEquals(0, s.index)
        repeat(4) { s.answer(0); assertTrue(s.next()) }
        s.answer(0); assertFalse(s.next()); assertEquals(4, s.index)
    }

    @Test fun next_resets_time_to_new_type() {
        val qs = five(TRUE_FALSE).take(1) + five(MULTIPLE_CHOICE).take(4)
        val s = QuizSession(qs); s.remainingMs = 3_000; s.answer(0); s.next()
        assertEquals(20_000, s.remainingMs)
    }

    @Test fun not_sure_counts_wrong_and_locks() {
        val s = QuizSession(five(MULTIPLE_CHOICE))
        assertTrue(s.notSure()); assertEquals(NOT_SURE, s.choice); assertEquals(0, s.score)
        assertNull(s.answer(0)); assertFalse(s.timeUp()); assertFalse(s.notSure())
    }

    @Test fun not_sure_after_answer_ignored() {
        val s = QuizSession(five(MULTIPLE_CHOICE)); s.answer(0)
        assertFalse(s.notSure()); assertEquals(1, s.score)
    }

    @Test fun last_question_flag() {
        val s = QuizSession(five(MULTIPLE_CHOICE))
        repeat(4) { assertFalse(s.isLast); s.answer(0); s.next() }
        assertTrue(s.isLast)
    }

    @Test fun in_a_row_counts_back_from_the_last_answer_and_resets_on_a_miss() {
        val s = QuizSession(five(MULTIPLE_CHOICE))
        assertEquals(0, s.inARow)
        s.answer(0); assertEquals(1, s.inARow)
        s.next(); assertEquals(1, s.inARow) // unanswered current question keeps the run
        s.answer(0); assertEquals(2, s.inARow)
        s.next(); s.notSure(); assertEquals(0, s.inARow)
        s.next(); s.answer(0); assertEquals(1, s.inARow)
        s.next(); s.timeUp(); assertEquals(0, s.inARow)
    }

    @Test fun mistakes_include_not_sure() {
        val s = QuizSession(five(MULTIPLE_CHOICE)); s.notSure(); s.next(); s.answer(0)
        assertEquals(listOf(NOT_SURE), s.mistakes().map { it.second })
    }
}
