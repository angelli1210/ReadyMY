package com.swe401.readymy.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.swe401.readymy.data.local.ReadyMyContract.QuizResults
import com.swe401.readymy.data.local.ReadyMyContract.Users
import com.swe401.readymy.data.model.DisasterId
import java.time.LocalDate

/**
 * Room, Lecture 10: one row of the quiz_results table, one finished quiz with its score and day.
 * ON DELETE CASCADE: when the student is deleted, their results are deleted with them.
 */
@Entity(
    tableName = QuizResults.TABLE_NAME,
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = [Users.COLUMN_ID],
            childColumns = [QuizResults.COLUMN_USER_ID],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    // Index on the foreign key: deleting a user finds this table's rows without scanning every row.
    indices = [Index(value = [QuizResults.COLUMN_USER_ID])],
)
data class QuizResultEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = QuizResults.COLUMN_ID) val id: Long = 0,
    @ColumnInfo(name = QuizResults.COLUMN_USER_ID) val userId: Long,
    @ColumnInfo(name = QuizResults.COLUMN_DISASTER) val disaster: DisasterId,
    // 0 to 5; QuizResultRepository checks it (Room cannot declare CHECK).
    @ColumnInfo(name = QuizResults.COLUMN_SCORE) val score: Int,
    @ColumnInfo(name = QuizResults.COLUMN_TAKEN_ON) val takenOn: LocalDate,
)
