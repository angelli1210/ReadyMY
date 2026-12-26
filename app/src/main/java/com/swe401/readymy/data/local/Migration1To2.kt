package com.swe401.readymy.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Room, Lecture 10 ("streamlined database migration paths"): moves a version 1 ReadyMY.db, made by the old
 * SQLiteOpenHelper code, to version 2, made by Room, without losing anything. Accounts, practice questions, quiz
 * results and lessons an admin edited all stay, with the same ids (the app keeps each user's XP and go-bag under
 * their id, so a new account must never get an old id).
 *
 * The old tables already have the same columns. Room still checks each table exactly (for example the NOT NULL on
 * id and the email index), so each table is rebuilt in Room's form: create the new table, copy every row, drop the
 * old table, rename the new one. The CREATE statements are the ones Room writes for the entity classes.
 * Foreign keys are still off while this runs (Room switches them on when the database opens, after the
 * migration), so dropping the old users table does not cascade into the copied rows.
 */
object Migration1To2 : Migration(1, 2) {

    private class Table(val name: String, val columns: String, val create: String)

    // Parent table first, then the three tables that point to it.
    private val tables = listOf(
        Table(
            "users", "id, name, email, password_hash, password_salt, role",
            "CREATE TABLE `users_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, " +
                "`email` TEXT NOT NULL COLLATE NOCASE, `password_hash` TEXT NOT NULL, `password_salt` TEXT NOT NULL, " +
                "`role` TEXT NOT NULL DEFAULT 'user')",
        ),
        Table(
            "lessons", "id, disaster, heading, bullets, photo, created_by",
            "CREATE TABLE `lessons_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `disaster` TEXT NOT NULL, " +
                "`heading` TEXT NOT NULL, `bullets` TEXT NOT NULL, `photo` TEXT, `created_by` INTEGER, " +
                "FOREIGN KEY(`created_by`) REFERENCES `users`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )",
        ),
        Table(
            "practice_questions", "id, user_id, disaster, type, text, options, answer_index, explanation",
            "CREATE TABLE `practice_questions_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`user_id` INTEGER NOT NULL, `disaster` TEXT NOT NULL, `type` TEXT NOT NULL, `text` TEXT NOT NULL, " +
                "`options` TEXT NOT NULL, `answer_index` INTEGER NOT NULL, `explanation` TEXT NOT NULL DEFAULT '', " +
                "FOREIGN KEY(`user_id`) REFERENCES `users`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        ),
        Table(
            "quiz_results", "id, user_id, disaster, score, taken_on",
            "CREATE TABLE `quiz_results_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`user_id` INTEGER NOT NULL, `disaster` TEXT NOT NULL, `score` INTEGER NOT NULL, " +
                "`taken_on` TEXT NOT NULL, " +
                "FOREIGN KEY(`user_id`) REFERENCES `users`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        ),
    )

    private val indexes = listOf(
        "CREATE UNIQUE INDEX IF NOT EXISTS `index_users_email` ON `users` (`email`)",
        "CREATE INDEX IF NOT EXISTS `index_lessons_created_by` ON `lessons` (`created_by`)",
        "CREATE INDEX IF NOT EXISTS `index_practice_questions_user_id` ON `practice_questions` (`user_id`)",
        "CREATE INDEX IF NOT EXISTS `index_quiz_results_user_id` ON `quiz_results` (`user_id`)",
    )

    override fun migrate(db: SupportSQLiteDatabase) {
        // AUTOINCREMENT never reuses an id, even a deleted one. SQLite remembers the highest id given out in
        // sqlite_sequence, so it is read now and put back after the tables are rebuilt.
        val lastIds = mutableMapOf<String, Long>()
        db.query("SELECT name, seq FROM sqlite_sequence").use { c ->
            while (c.moveToNext()) lastIds[c.getString(0)] = c.getLong(1)
        }

        tables.forEach { t ->
            db.execSQL(t.create)
            db.execSQL("INSERT INTO ${t.name}_new (${t.columns}) SELECT ${t.columns} FROM ${t.name}")
        }
        tables.reversed().forEach { t -> db.execSQL("DROP TABLE ${t.name}") }
        tables.forEach { t -> db.execSQL("ALTER TABLE ${t.name}_new RENAME TO ${t.name}") }
        indexes.forEach { db.execSQL(it) }

        tables.forEach { t ->
            val maxId = db.query("SELECT IFNULL(MAX(id), 0) FROM ${t.name}").use { c -> c.moveToFirst(); c.getLong(0) }
            val last = maxOf(maxId, lastIds[t.name] ?: 0L)
            db.execSQL("DELETE FROM sqlite_sequence WHERE name IN (?, ?)", arrayOf(t.name, "${t.name}_new"))
            db.execSQL("INSERT INTO sqlite_sequence (name, seq) VALUES (?, ?)", arrayOf(t.name, last))
        }
    }
}
