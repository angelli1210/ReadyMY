package com.swe401.readymy.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.swe401.readymy.data.local.entity.UserEntity
import com.swe401.readymy.data.model.Role

/** Room, Lecture 10: the DAO for the users table. Room writes the SQL code for each function at build time. */
@Dao
interface UserDao {

    @Insert
    fun insert(user: UserEntity): Long

    @Update
    fun update(user: UserEntity): Int

    @Delete
    fun delete(user: UserEntity): Int

    // Only the name: a whole-row @Update could put back a role an admin changed in the meantime.
    @Query("UPDATE users SET name = :name WHERE id = :id")
    fun updateName(id: Long, name: String): Int

    @Query("SELECT * FROM users WHERE id = :id")
    fun findById(id: Long): UserEntity?

    // email has NOCASE, so this match ignores upper and lower case.
    @Query("SELECT * FROM users WHERE email = :email")
    fun findByEmail(email: String): UserEntity?

    // Admins first ('admin' sorts before 'user'), then by name.
    @Query("SELECT * FROM users ORDER BY role, name")
    fun readAll(): List<UserEntity>

    @Query("SELECT COUNT(*) FROM users WHERE role = :role")
    fun countWithRole(role: Role): Int
}
