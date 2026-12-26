package com.swe401.readymy.data.local

import android.content.ContentResolver
import android.net.Uri

/**
 * Contract class (SQLite lecture, step 1 "Define a schema and contract"): every database, table and column name
 * in one place, plus the content URIs of LessonProvider. The Room entities, the provider and the repositories
 * all take their names from here. The SQL inside each DAO's @Query is written out in full, as in the Lecture 10
 * slides; Room checks those names against the entities when the app is built, so a wrong name fails the build.
 * No BaseColumns: its id column is "_id", but ours is "id", as the ERD in the report shows.
 */
object ReadyMyContract {
    const val DATABASE_NAME = "ReadyMY.db"
    const val DATABASE_VERSION = 2

    /** Who LessonProvider answers to: content://com.swe401.readymy.provider/... */
    const val AUTHORITY = "com.swe401.readymy.provider"
    val BASE_CONTENT_URI: Uri = Uri.parse("content://$AUTHORITY")

    // Lesson bullets and question options are kept in one TEXT column, one item per line.
    const val LINE = "\n"

    object Users {
        const val TABLE_NAME = "users"
        const val COLUMN_ID = "id"
        const val COLUMN_NAME = "name"
        const val COLUMN_EMAIL = "email"
        const val COLUMN_PASSWORD_HASH = "password_hash"
        const val COLUMN_PASSWORD_SALT = "password_salt"
        const val COLUMN_ROLE = "role"
    }

    object Lessons {
        const val TABLE_NAME = "lessons"
        const val COLUMN_ID = "id"
        const val COLUMN_DISASTER = "disaster"
        const val COLUMN_HEADING = "heading"
        const val COLUMN_BULLETS = "bullets"
        const val COLUMN_PHOTO = "photo"
        const val COLUMN_CREATED_BY = "created_by"

        /** content://com.swe401.readymy.provider/lessons is every lesson; .../lessons/7 is lesson 7. */
        const val PATH = TABLE_NAME
        val CONTENT_URI: Uri = Uri.withAppendedPath(BASE_CONTENT_URI, PATH)

        /** MIME types LessonProvider.getType returns: a list of lessons, or one lesson. */
        const val CONTENT_TYPE = "${ContentResolver.CURSOR_DIR_BASE_TYPE}/vnd.$AUTHORITY.$PATH"
        const val CONTENT_ITEM_TYPE = "${ContentResolver.CURSOR_ITEM_BASE_TYPE}/vnd.$AUTHORITY.$PATH"
    }

    object PracticeQuestions {
        const val TABLE_NAME = "practice_questions"
        const val COLUMN_ID = "id"
        const val COLUMN_USER_ID = "user_id"
        const val COLUMN_DISASTER = "disaster"
        const val COLUMN_TYPE = "type"
        const val COLUMN_TEXT = "text"
        const val COLUMN_OPTIONS = "options"
        const val COLUMN_ANSWER_INDEX = "answer_index"
        const val COLUMN_EXPLANATION = "explanation"
    }

    object QuizResults {
        const val TABLE_NAME = "quiz_results"
        const val COLUMN_ID = "id"
        const val COLUMN_USER_ID = "user_id"
        const val COLUMN_DISASTER = "disaster"
        const val COLUMN_SCORE = "score"
        const val COLUMN_TAKEN_ON = "taken_on"
    }
}
