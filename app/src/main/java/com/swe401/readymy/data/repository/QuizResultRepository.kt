package com.swe401.readymy.data.repository

import android.database.SQLException
import com.swe401.readymy.data.local.AppDatabase
import com.swe401.readymy.data.local.entity.QuizResultEntity
import com.swe401.readymy.data.model.DisasterId
import java.time.LocalDate

/**
 * Reads and writes the quiz_results table through QuizResultDao: one row per finished quiz, with its score and
 * the day it was taken. Store uses it for the best scores and the quiz days (the streak), and the admin screen
 * for its summary line.
 */
class QuizResultRepository(db: AppDatabase) {

    private val dao = db.quizResultDao()

    /** Saves one finished quiz and returns the new row id, or -1 when the insert failed. */
    fun insertResult(userId: Long, disaster: DisasterId, score: Int, day: LocalDate): Long {
        if (score !in 0..5) return -1 // replaces the old CHECK(score BETWEEN 0 AND 5)
        return try {
            dao.insert(QuizResultEntity(userId = userId, disaster = disaster, score = score, takenOn = day))
        } catch (e: SQLException) {
            -1 // a broken table rule, e.g. nobody logged in; Room throws where the old insert() returned -1
        }
    }

    /** The user's best score for each disaster they have taken a quiz on. */
    fun bestScores(userId: Long): Map<DisasterId, Int> = dao.bestScores(userId).associate { it.disaster to it.best }

    /** The days on which the user finished at least one quiz. */
    fun quizDays(userId: Long): Set<LocalDate> = dao.quizDays(userId).toSet()

    /** For an admin's user row: how many quizzes the user finished, and their best score (null when none). */
    fun summary(userId: Long): Pair<Int, Int?> = dao.summary(userId).let { it.quizzes to it.best }

    /** Deletes all of the user's results (Reset progress). Returns the number of rows deleted. */
    fun deleteResults(userId: Long): Int = dao.deleteForUser(userId)
}
