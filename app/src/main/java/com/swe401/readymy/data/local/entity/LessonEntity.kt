package com.swe401.readymy.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.swe401.readymy.data.local.ReadyMyContract.Lessons
import com.swe401.readymy.data.local.ReadyMyContract.Users
import com.swe401.readymy.data.model.DisasterId

/**
 * Room, Lecture 10: one row of the lessons table (one Guide card).
 * created_by is the admin who wrote it, or null for the 15 built-in lessons. ON DELETE SET NULL: when that admin
 * is deleted, the lesson stays and simply has no author.
 */
@Entity(
    tableName = Lessons.TABLE_NAME,
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = [Users.COLUMN_ID],
            childColumns = [Lessons.COLUMN_CREATED_BY],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    // Index on the foreign key: deleting a user finds this table's rows without scanning every row.
    indices = [Index(value = [Lessons.COLUMN_CREATED_BY])],
)
data class LessonEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = Lessons.COLUMN_ID) val id: Long = 0,
    // A DisasterId enum, not free text: replaces the old CHECK(disaster IN (...)).
    @ColumnInfo(name = Lessons.COLUMN_DISASTER) val disaster: DisasterId,
    @ColumnInfo(name = Lessons.COLUMN_HEADING) val heading: String,
    @ColumnInfo(name = Lessons.COLUMN_BULLETS) val bullets: List<String>,
    // The drawable's name, not its R.drawable number, because those numbers can change between builds.
    @ColumnInfo(name = Lessons.COLUMN_PHOTO) val photo: String? = null,
    @ColumnInfo(name = Lessons.COLUMN_CREATED_BY) val createdBy: Long? = null,
)
