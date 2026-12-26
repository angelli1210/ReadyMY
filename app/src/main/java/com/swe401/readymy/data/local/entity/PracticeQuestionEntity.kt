package com.swe401.readymy.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.swe401.readymy.data.local.ReadyMyContract.PracticeQuestions
import com.swe401.readymy.data.local.ReadyMyContract.Users
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.data.model.QuestionType

/**
 * Room, Lecture 10: one row of the practice_questions table, a question a student wrote for themself.
 * ON DELETE CASCADE: when the student is deleted, their questions are deleted with them.
 */
@Entity(
    tableName = PracticeQuestions.TABLE_NAME,
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = [Users.COLUMN_ID],
            childColumns = [PracticeQuestions.COLUMN_USER_ID],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    // Index on the foreign key: deleting a user finds this table's rows without scanning every row.
    indices = [Index(value = [PracticeQuestions.COLUMN_USER_ID])],
)
data class PracticeQuestionEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = PracticeQuestions.COLUMN_ID) val id: Long = 0,
    @ColumnInfo(name = PracticeQuestions.COLUMN_USER_ID) val userId: Long,
    // Enums, not free text: replace the old CHECK rules on disaster and type.
    @ColumnInfo(name = PracticeQuestions.COLUMN_DISASTER) val disaster: DisasterId,
    @ColumnInfo(name = PracticeQuestions.COLUMN_TYPE) val type: QuestionType,
    @ColumnInfo(name = PracticeQuestions.COLUMN_TEXT) val text: String,
    @ColumnInfo(name = PracticeQuestions.COLUMN_OPTIONS) val options: List<String>,
    // Must be 0 or more; PracticeQuestionRepository checks it (Room cannot declare CHECK).
    @ColumnInfo(name = PracticeQuestions.COLUMN_ANSWER_INDEX) val answerIndex: Int,
    @ColumnInfo(name = PracticeQuestions.COLUMN_EXPLANATION, defaultValue = "''") val explanation: String = "",
)
