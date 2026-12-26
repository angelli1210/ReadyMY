package com.swe401.readymy.data.repository

import android.database.SQLException
import com.swe401.readymy.data.local.AppDatabase
import com.swe401.readymy.data.local.entity.PracticeQuestionEntity
import com.swe401.readymy.data.model.PracticeQuestion
import java.util.concurrent.Callable

/**
 * Reads and writes one student's own practice questions through PracticeQuestionDao. Every read, update and
 * delete looks the row up by its id and the student's user id, so a student can never see or change another
 * student's row.
 */
class PracticeQuestionRepository(private val db: AppDatabase) {

    private val dao = db.practiceQuestionDao()

    /** Saves a new question for [PracticeQuestion.userId] and returns its id, or -1 when the insert failed. */
    fun insertQuestion(q: PracticeQuestion): Long {
        if (q.answerIndex < 0) return -1 // replaces the old CHECK(answer_index >= 0)
        return try {
            dao.insert(q.toEntity(id = 0)) // id 0: Room picks the next id
        } catch (e: SQLException) {
            -1 // a broken table rule, e.g. no such user; Room throws where the old insert() returned -1
        }
    }

    /** The user's own questions, newest first. */
    fun readQuestions(userId: Long): List<PracticeQuestion> = dao.readForUser(userId).map { it.toQuestion() }

    /** One of the user's own questions, or null when it is not theirs or is gone. */
    fun readQuestion(id: Long, userId: Long): PracticeQuestion? = dao.readOwn(id, userId)?.toQuestion()

    /** Saves changes to one of the user's own questions. Returns 0 when it is not theirs. */
    fun updateQuestion(q: PracticeQuestion): Int {
        if (q.answerIndex < 0) return 0 // replaces the old CHECK(answer_index >= 0)
        // One transaction, so the row cannot change owner between the check and the update.
        return db.runInTransaction(Callable {
            if (dao.readOwn(q.id, q.userId) == null) 0 else dao.update(q.toEntity(id = q.id))
        })
    }

    /** Deletes one of the user's own questions. Returns 0 when it is not theirs. */
    fun deleteQuestion(id: Long, userId: Long): Int = dao.deleteOwn(id, userId)

    private fun PracticeQuestion.toEntity(id: Long) = PracticeQuestionEntity(
        id = id,
        userId = userId,
        disaster = disaster,
        type = type,
        text = text.trim(),
        options = options.map { it.trim() },
        answerIndex = answerIndex,
        explanation = explanation.trim(),
    )

    private fun PracticeQuestionEntity.toQuestion() = PracticeQuestion(
        id = id,
        userId = userId,
        disaster = disaster,
        type = type,
        text = text,
        options = options,
        answerIndex = answerIndex,
        explanation = explanation,
    )
}
