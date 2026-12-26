package com.swe401.readymy.domain

import com.swe401.readymy.data.model.Difficulty
import com.swe401.readymy.data.model.Question
import com.swe401.readymy.data.model.QuestionType
import kotlin.random.Random

/**
 * Picks the five questions for one quiz from a disaster's questions: 2 easy, 2 medium and 1 hard,
 * chosen at random and asked in that order.
 */
fun pickQuestions(pool: List<Question>, random: Random): List<Question> {
    fun take(difficulty: Difficulty, n: Int) = pool.filter { it.difficulty == difficulty }.shuffled(random).take(n)
    return (take(Difficulty.EASY, 2) + take(Difficulty.MEDIUM, 2) + take(Difficulty.HARD, 1))
        .map { shuffleOptions(it, random) }
}

/**
 * Puts the options in a random order and updates the index of the correct one.
 * True/False questions keep the order True, False.
 */
internal fun shuffleOptions(q: Question, random: Random): Question {
    if (q.type == QuestionType.TRUE_FALSE) return q
    val order = q.options.indices.shuffled(random)
    return q.copy(options = order.map { q.options[it] }, answerIndex = order.indexOf(q.answerIndex))
}
