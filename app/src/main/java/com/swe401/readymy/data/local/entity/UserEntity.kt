package com.swe401.readymy.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.swe401.readymy.data.local.ReadyMyContract.Users
import com.swe401.readymy.data.model.Role

/**
 * Room, Lecture 10: one row of the users table.
 * The email is unique and compared without case (NOCASE), so Ana@x.com and ana@x.com are the same account.
 */
@Entity(
    tableName = Users.TABLE_NAME,
    indices = [Index(value = [Users.COLUMN_EMAIL], unique = true)],
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = Users.COLUMN_ID) val id: Long = 0,
    @ColumnInfo(name = Users.COLUMN_NAME) val name: String,
    @ColumnInfo(name = Users.COLUMN_EMAIL, collate = ColumnInfo.NOCASE) val email: String,
    @ColumnInfo(name = Users.COLUMN_PASSWORD_HASH) val passwordHash: String,
    @ColumnInfo(name = Users.COLUMN_PASSWORD_SALT) val passwordSalt: String,
    // A Role enum, not free text: replaces the old CHECK(role IN ('user','admin')).
    @ColumnInfo(name = Users.COLUMN_ROLE, defaultValue = "'user'") val role: Role = Role.USER,
)
