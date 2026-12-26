package com.swe401.readymy.data.provider

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.net.Uri
import androidx.sqlite.db.SupportSQLiteQueryBuilder
import com.swe401.readymy.data.local.AppDatabase
import com.swe401.readymy.data.local.Converters
import com.swe401.readymy.data.local.ReadyMyContract
import com.swe401.readymy.data.local.ReadyMyContract.Lessons
import com.swe401.readymy.data.local.entity.LessonEntity
import com.swe401.readymy.data.model.DisasterId
import java.util.concurrent.Callable

/**
 * Content Provider, Lecture 9: the lessons table behind content URIs. LessonRepository reads and writes lessons
 * through the ContentResolver, which calls the functions below; they pass the work to LessonDao (Room).
 * content://com.swe401.readymy.provider/lessons is every lesson, .../lessons/7 is the lesson with id 7.
 * Insert goes to the lessons URI; update and delete take one lesson's URI.
 */
class LessonProvider : ContentProvider() {

    // The database opens on first use, not in onCreate, so starting the app stays fast.
    private val db by lazy { AppDatabase.get(context!!) }
    private val dao by lazy { db.lessonDao() }
    private val converters = Converters()

    private val matcher = UriMatcher(UriMatcher.NO_MATCH).apply {
        addURI(ReadyMyContract.AUTHORITY, Lessons.PATH, LESSONS)
        addURI(ReadyMyContract.AUTHORITY, "${Lessons.PATH}/#", LESSON_ID)
    }

    override fun onCreate(): Boolean = true

    override fun getType(uri: Uri): String = when (matcher.match(uri)) {
        LESSONS -> Lessons.CONTENT_TYPE
        LESSON_ID -> Lessons.CONTENT_ITEM_TYPE
        else -> throw IllegalArgumentException("Unknown URI: $uri")
    }

    override fun query(
        uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?, sortOrder: String?,
    ): Cursor {
        val builder = SupportSQLiteQueryBuilder.builder(Lessons.TABLE_NAME).columns(projection).orderBy(sortOrder)
        when (matcher.match(uri)) {
            LESSONS -> builder.selection(selection, selectionArgs)
            // One lesson: its id, plus the caller's own condition if there is one.
            LESSON_ID -> {
                val id = ContentUris.parseId(uri)
                if (selection == null) builder.selection("${Lessons.COLUMN_ID} = ?", arrayOf<Any?>(id))
                else builder.selection("${Lessons.COLUMN_ID} = ? AND ($selection)", arrayOf<Any?>(id, *selectionArgs.orEmpty()))
            }
            else -> throw IllegalArgumentException("Unknown URI: $uri")
        }
        val cursor = dao.query(builder.create())
        // The cursor is told when this URI changes, so a screen holding it can reload.
        cursor.setNotificationUri(context!!.contentResolver, uri)
        return cursor
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri {
        require(matcher.match(uri) == LESSONS) { "Insert into ${Lessons.CONTENT_URI}, not $uri" }
        val v = requireNotNull(values) { "No values to insert" }
        // A lesson needs all three; a missing one is refused with a clear message instead of a crash deeper down.
        // DisasterId.valueOf only accepts the five disasters (it replaces the old CHECK on this column).
        val disaster = requireNotNull(v.getAsString(Lessons.COLUMN_DISASTER)) { "disaster is required" }
        val heading = requireNotNull(v.getAsString(Lessons.COLUMN_HEADING)) { "heading is required" }
        val bullets = requireNotNull(v.getAsString(Lessons.COLUMN_BULLETS)) { "bullets are required" }
        val id = dao.insert(
            LessonEntity(
                disaster = DisasterId.valueOf(disaster),
                heading = heading,
                bullets = converters.textToList(bullets),
                photo = v.getAsString(Lessons.COLUMN_PHOTO),
                createdBy = v.getAsLong(Lessons.COLUMN_CREATED_BY),
            )
        )
        context!!.contentResolver.notifyChange(uri, null)
        return ContentUris.withAppendedId(Lessons.CONTENT_URI, id)
    }

    // Room's @Update writes the whole row, so the lesson is read first and only the columns in [values] change.
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?): Int {
        val id = lessonId(uri, selection)
        val v = values ?: return 0
        // disaster, heading and bullets are NOT NULL columns: an explicit null is refused, not silently ignored.
        for (column in listOf(Lessons.COLUMN_DISASTER, Lessons.COLUMN_HEADING, Lessons.COLUMN_BULLETS)) {
            require(!v.containsKey(column) || v.getAsString(column) != null) { "$column cannot be empty" }
        }
        // Read and write in one transaction, so nothing can change the lesson in between.
        val rows = db.runInTransaction(Callable {
            val old = dao.findById(id) ?: return@Callable 0
            dao.update(
                old.copy(
                    disaster = v.getAsString(Lessons.COLUMN_DISASTER)?.let(DisasterId::valueOf) ?: old.disaster,
                    heading = v.getAsString(Lessons.COLUMN_HEADING) ?: old.heading,
                    bullets = v.getAsString(Lessons.COLUMN_BULLETS)?.let(converters::textToList) ?: old.bullets,
                    photo = if (v.containsKey(Lessons.COLUMN_PHOTO)) v.getAsString(Lessons.COLUMN_PHOTO) else old.photo,
                    createdBy = if (v.containsKey(Lessons.COLUMN_CREATED_BY)) v.getAsLong(Lessons.COLUMN_CREATED_BY) else old.createdBy,
                )
            )
        })
        if (rows > 0) context!!.contentResolver.notifyChange(uri, null)
        return rows
    }

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int {
        val id = lessonId(uri, selection)
        val rows = db.runInTransaction(Callable { dao.findById(id)?.let { dao.delete(it) } ?: 0 })
        if (rows > 0) context!!.contentResolver.notifyChange(uri, null)
        return rows
    }

    // The id at the end of .../lessons/7. Update and delete change one lesson at a time, chosen by that id only,
    // so an extra selection is refused rather than silently ignored.
    private fun lessonId(uri: Uri, selection: String?): Long {
        require(matcher.match(uri) == LESSON_ID) { "Use one lesson's URI (${Lessons.CONTENT_URI}/<id>), not $uri" }
        require(selection == null) { "Update and delete take one lesson's URI, without a selection" }
        return ContentUris.parseId(uri)
    }

    private companion object {
        const val LESSONS = 1
        const val LESSON_ID = 2
    }
}
