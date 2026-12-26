package com.swe401.readymy.domain

import com.swe401.readymy.data.local.Content
import com.swe401.readymy.data.model.Difficulty
import com.swe401.readymy.data.model.Difficulty.EASY
import com.swe401.readymy.data.model.Difficulty.HARD
import com.swe401.readymy.data.model.Difficulty.MEDIUM
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.data.model.QuestionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QuizPickerTest {
    @Test fun picks_2_easy_2_medium_1_hard_in_order() {
        val picked = pickQuestions(Content.questions.filter { it.disaster == DisasterId.FLOOD }, Random(1))
        assertEquals(listOf(EASY, EASY, MEDIUM, MEDIUM, HARD), picked.map { it.difficulty })
    }

    @Test fun shuffled_options_keep_correct_answer() {
        val pool = Content.questions.filter { it.disaster == DisasterId.FIRE }
        repeat(20) { seed ->
            pickQuestions(pool, Random(seed)).forEach { p ->
                val orig = pool.first { it.id == p.id }
                assertEquals(orig.options[orig.answerIndex], p.options[p.answerIndex])
            }
        }
    }

    @Test fun true_false_order_is_fixed() {
        pickQuestions(Content.questions.filter { it.disaster == DisasterId.HAZE }, Random(3))
            .filter { it.type == QuestionType.TRUE_FALSE }
            .forEach { assertEquals(listOf("True", "False"), it.options) }
    }

    @Test fun different_seeds_can_give_different_sets() {
        val pool = Content.questions.filter { it.disaster == DisasterId.EARTHQUAKE }
        val sets = (0 until 10).map { pickQuestions(pool, Random(it)).map { q -> q.id }.toSet() }.toSet()
        assertTrue(sets.size > 1)
    }
}
