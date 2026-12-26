package com.swe401.readymy.data.repository

import android.database.SQLException
import com.swe401.readymy.data.local.AppDatabase
import com.swe401.readymy.data.local.entity.UserEntity
import com.swe401.readymy.data.model.Role
import com.swe401.readymy.data.model.User
import com.swe401.readymy.domain.PasswordHasher
import java.util.concurrent.Callable

/**
 * Reads and writes the users table through UserDao: sign up, log in, the admin's user list, role changes and
 * deletes. The admin rules are checked here, not only on the screens: an admin cannot change or delete their own
 * row, and the first admin can be created only while the phone has none.
 */
class UserRepository(private val db: AppDatabase) {

    private val dao = db.userDao()

    companion object {
        const val FAILED = -1L
        const val EMAIL_TAKEN = -2L
        const val ADMIN_TAKEN = -3L
    }

    /**
     * Creates an account and returns its id, or [EMAIL_TAKEN], [ADMIN_TAKEN] or [FAILED].
     * Slow (it hashes the password): call it on a background thread.
     */
    fun insertUser(name: String, email: String, password: String, role: Role): Long {
        val salt = PasswordHasher.newSalt()
        val hash = PasswordHasher.hash(password, salt)
        val cleanEmail = email.trim().lowercase()
        // One transaction, so two screens cannot both pass the checks and both insert.
        return db.runInTransaction(Callable {
            when {
                dao.findByEmail(cleanEmail) != null -> EMAIL_TAKEN
                role == Role.ADMIN && countAdmins() > 0 -> ADMIN_TAKEN
                else -> try {
                    dao.insert(UserEntity(name = name.trim(), email = cleanEmail, passwordHash = hash, passwordSalt = salt, role = role))
                } catch (e: SQLException) {
                    FAILED // a broken table rule; Room throws where the old insert() returned -1
                }
            }
        })
    }

    /** The account with this email and password, or null. Slow (it hashes the password): call it on a background thread. */
    fun login(email: String, password: String): User? {
        val row = dao.findByEmail(email.trim().lowercase()) ?: return null
        return if (PasswordHasher.matches(password, row.passwordSalt, row.passwordHash)) row.toUser() else null
    }

    /** The user with this id, or null when the row is gone. */
    fun readUser(id: Long): User? = dao.findById(id)?.toUser()

    /** Every user, admins first ('admin' sorts before 'user'), then by name. */
    fun readAllUsers(): List<User> = dao.readAll().map { it.toUser() }

    /** How many admins the phone has. Signup offers the Admin role only while this is 0. */
    fun countAdmins(): Int = dao.countWithRole(Role.ADMIN)

    /** Changes the user's own name. Returns the number of rows changed. */
    fun updateName(id: Long, name: String): Int = dao.updateName(id, name.trim())

    /** Sets another user's role. Returns 0 when [adminId] is not an admin or is the target itself. */
    fun updateRole(adminId: Long, targetId: Long, role: Role): Int = asOtherAdmin(adminId, targetId) {
        dao.findById(targetId)?.let { dao.update(it.copy(role = role)) } ?: 0
    }

    /**
     * Deletes another user; their practice questions and quiz results go with them (CASCADE) and their lessons
     * stay with no author (SET NULL). Returns 0 when [adminId] is not an admin or is the target itself.
     * When this returns 1 the caller also runs Store.clearUser(targetId).
     */
    fun deleteUser(adminId: Long, targetId: Long): Int = asOtherAdmin(adminId, targetId) {
        dao.findById(targetId)?.let { dao.delete(it) } ?: 0
    }

    // Runs [change] in one transaction, only if adminId is still an admin and is not changing their own row.
    // Re-reading the role inside the transaction keeps "the phone always has an admin" true.
    private fun asOtherAdmin(adminId: Long, targetId: Long, change: () -> Int): Int = db.runInTransaction(Callable {
        if (adminId != targetId && readUser(adminId)?.role == Role.ADMIN) change() else 0
    })

    private fun UserEntity.toUser() = User(id = id, name = name, email = email, role = role)
}
