package com.swe401.readymy.domain

import com.swe401.readymy.data.model.Difficulty
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.data.model.Question
import com.swe401.readymy.data.model.QuestionType

// Sample questions for the tests. The correct option is always the first one (index 0).
fun five(type: QuestionType): List<Question> = (1..5).map { i ->
    val options = if (type == QuestionType.TRUE_FALSE) listOf("True", "False") else listOf("A", "B", "C", "D")
    Question("t_${type.name}_$i", DisasterId.FLOOD, Difficulty.EASY, type, "Question $i", options, 0, "Because $i")
}

fun mc(id: String): Question =
    Question(id, DisasterId.FIRE, Difficulty.MEDIUM, QuestionType.MULTIPLE_CHOICE, "Question $id", listOf("A", "B", "C", "D"), 0, "Explanation $id")
