package com.swe401.readymy.data.local.dao

import android.database.Cursor
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Update
import androidx.sqlite.db.SupportSQLiteQuery
import com.swe401.readymy.data.local.entity.LessonEntity

/**
 * Room, Lecture 10: the DAO for the lessons table. Only LessonProvider uses it; the screens reach lessons through
 * LessonRepository and the ContentResolver.
 */
@Dao
interface LessonDao {

    @Insert
    fun insert(lesson: LessonEntity): Long

    @Update
    fun update(lesson: LessonEntity): Int

    @Delete
    fun delete(lesson: LessonEntity): Int

    @Query("SELECT * FROM lessons WHERE id = :id")
    fun findById(id: Long): LessonEntity?

    // The provider builds the query from the caller's columns, selection and sort order, and gets a Cursor back.
    @RawQuery
    fun query(query: SupportSQLiteQuery): Cursor
}
