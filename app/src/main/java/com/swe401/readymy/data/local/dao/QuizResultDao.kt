package com.swe401.readymy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.swe401.readymy.data.local.entity.QuizResultEntity
import com.swe401.readymy.data.model.DisasterId
import java.time.LocalDate

/** One row of bestScores: a disaster and the highest score the user got on it. */
data class BestScore(val disaster: DisasterId, val best: Int)

/** The admin's summary of one user: how many quizzes they finished, and their best score (null when none). */
data class QuizSummary(val quizzes: Int, val best: Int?)

/** Room, Lecture 10: the DAO for the quiz_results table. */
@Dao
interface QuizResultDao {

    @Insert
    fun insert(result: QuizResultEntity): Long

    @Query("SELECT disaster, MAX(score) AS best FROM quiz_results WHERE user_id = :userId GROUP BY disaster")
    fun bestScores(userId: Long): List<BestScore>

    @Query("SELECT DISTINCT taken_on FROM quiz_results WHERE user_id = :userId")
    fun quizDays(userId: Long): List<LocalDate>

    @Query("SELECT COUNT(*) AS quizzes, MAX(score) AS best FROM quiz_results WHERE user_id = :userId")
    fun summary(userId: Long): QuizSummary

    @Query("DELETE FROM quiz_results WHERE user_id = :userId")
    fun deleteForUser(userId: Long): Int
}
