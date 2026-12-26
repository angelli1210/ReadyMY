package com.swe401.readymy.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.swe401.readymy.data.local.ReadyMyContract.Lessons
import com.swe401.readymy.data.local.dao.LessonDao
import com.swe401.readymy.data.local.dao.PracticeQuestionDao
import com.swe401.readymy.data.local.dao.QuizResultDao
import com.swe401.readymy.data.local.dao.UserDao
import com.swe401.readymy.data.local.entity.LessonEntity
import com.swe401.readymy.data.local.entity.PracticeQuestionEntity
import com.swe401.readymy.data.local.entity.QuizResultEntity
import com.swe401.readymy.data.local.entity.UserEntity
import com.swe401.readymy.data.model.DisasterId

/**
 * Room, Lecture 10: the app's one database. Room builds the 4 tables from the entity classes and the SQL of each
 * DAO function at build time. On first run it also fills the lessons table with the 15 guide sections from
 * Content.guides.
 * Assignment brief, SQLite database: the 4 tables (users, lessons, practice_questions, quiz_results) and their
 * foreign keys are defined by the entities listed here.
 */
@Database(
    entities = [UserEntity::class, LessonEntity::class, PracticeQuestionEntity::class, QuizResultEntity::class],
    version = ReadyMyContract.DATABASE_VERSION,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun lessonDao(): LessonDao
    abstract fun practiceQuestionDao(): PracticeQuestionDao
    abstract fun quizResultDao(): QuizResultDao

    companion object {
        private var instance: AppDatabase? = null

        /** The one shared database for the whole app. */
        @Synchronized
        fun get(context: Context): AppDatabase = instance ?: Room.databaseBuilder(
            context.applicationContext, AppDatabase::class.java, ReadyMyContract.DATABASE_NAME,
        )
            // Keeps today's behaviour: the old helper also ran these small queries on the main thread.
            // The slow part, password hashing, already runs on a background thread.
            .allowMainThreadQueries()
            // Version 1 of ReadyMY.db was made by the old SQLiteOpenHelper code. Migration1To2 rebuilds its tables
            // in Room's form and keeps every row, so an existing phone keeps its accounts, questions and lessons.
            .addMigrations(Migration1To2)
            // Room would use write-ahead logging, which keeps new rows in a second file (ReadyMY.db-wal) for a while.
            // TRUNCATE keeps everything in ReadyMY.db itself, as the old SQLiteOpenHelper did, so the database can be
            // copied, backed up or opened in a viewer as one file.
            .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
            .addCallback(Setup(context.applicationContext))
            .build()
            .also { instance = it }
    }

    private class Setup(private val context: Context) : RoomDatabase.Callback() {

        // Runs once, when the database file is first created, inside the same transaction as the CREATE TABLEs:
        // the 15 guide sections in DisasterId order, with no author. insert() returns -1 for a row it could not add;
        // check() turns that into an error, so the whole creation rolls back instead of leaving a half-filled table.
        // The photo is stored by its drawable name, because R.drawable numbers can change between builds.
        override fun onCreate(db: SupportSQLiteDatabase) {
            DisasterId.values().forEach { d ->
                Content.guides[d].orEmpty().forEach { section ->
                    val values = ContentValues().apply {
                        put(Lessons.COLUMN_DISASTER, d.name)
                        put(Lessons.COLUMN_HEADING, section.heading)
                        put(Lessons.COLUMN_BULLETS, section.bullets.joinToString(ReadyMyContract.LINE))
                        put(Lessons.COLUMN_PHOTO, section.photo?.let { context.resources.getResourceEntryName(it) })
                    }
                    check(db.insert(Lessons.TABLE_NAME, SQLiteDatabase.CONFLICT_ABORT, values) != -1L) {
                        "Could not add the guide lesson '${section.heading}'"
                    }
                }
            }
        }

        // Runs every time the database opens: SQLite ignores FOREIGN KEY rules (CASCADE, SET NULL) unless this is on.
        // Room's generated code already does this for entities with foreign keys; the line is kept so the rule is
        // visible here.
        override fun onOpen(db: SupportSQLiteDatabase) {
            db.execSQL("PRAGMA foreign_keys=ON")
        }
    }
}
