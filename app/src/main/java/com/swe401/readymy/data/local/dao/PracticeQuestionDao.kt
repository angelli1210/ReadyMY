package com.swe401.readymy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.swe401.readymy.data.local.entity.PracticeQuestionEntity

/**
 * Room, Lecture 10: the DAO for the practice_questions table. Every read has "user_id = :userId", so a student
 * only ever gets their own rows.
 */
@Dao
interface PracticeQuestionDao {

    @Insert
    fun insert(question: PracticeQuestionEntity): Long

    @Update
    fun update(question: PracticeQuestionEntity): Int


    // Newest first.
    @Query("SELECT * FROM practice_questions WHERE user_id = :userId ORDER BY id DESC")
    fun readForUser(userId: Long): List<PracticeQuestionEntity>

    // One statement: deletes the question only if it belongs to this user.
    @Query("DELETE FROM practice_questions WHERE id = :id AND user_id = :userId")
    fun deleteOwn(id: Long, userId: Long): Int

    @Query("SELECT * FROM practice_questions WHERE id = :id AND user_id = :userId")
    fun readOwn(id: Long, userId: Long): PracticeQuestionEntity?
}
