package com.swe401.readymy.data.repository

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.SQLException
import android.net.Uri
import com.swe401.readymy.data.local.AppDatabase
import com.swe401.readymy.data.local.Content
import com.swe401.readymy.data.local.Converters
import com.swe401.readymy.data.local.ReadyMyContract
import com.swe401.readymy.data.local.ReadyMyContract.Lessons
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.data.model.Lesson
import com.swe401.readymy.data.model.Role
import java.util.concurrent.Callable

/**
 * Reads and writes the lessons table (one lesson = one guide section) through the ContentResolver and
 * LessonProvider (Lecture 9), with Cursor and ContentValues. Every student reads the lessons; only an admin can
 * add, edit or delete them, and each write checks that first.
 */
class LessonRepository(context: Context) {

    private val resolver = context.applicationContext.contentResolver
    private val db = AppDatabase.get(context)
    private val converters = Converters()

    // Drawable name (as stored in the photo column) -> R.drawable id, built once from the built-in guide photos.
    // A name not in this map has no photo, so the screen hides it.
    private val photoIds: Map<String, Int> = Content.guides.values.flatten().mapNotNull { it.photo }
        .associateBy { context.resources.getResourceEntryName(it) }

    /** Adds a lesson written by [adminId] and returns its id, or [UserRepository.FAILED] when [adminId] is not an admin. */
    fun insertLesson(adminId: Long, disaster: DisasterId, heading: String, bullets: List<String>): Long {
        val values = lessonValues(disaster, heading, bullets).apply { put(Lessons.COLUMN_CREATED_BY, adminId) }
        // A failed insert returns FAILED, as SQLiteDatabase.insert's -1 did, instead of crashing the screen.
        return try {
            asAdmin(adminId, UserRepository.FAILED) {
                resolver.insert(Lessons.CONTENT_URI, values)?.let { ContentUris.parseId(it) } ?: UserRepository.FAILED
            }
        } catch (e: SQLException) {
            UserRepository.FAILED
        }
    }

    /** Every lesson, oldest first; the admin screen groups them by disaster. */
    fun readLessons(): List<Lesson> = read(Lessons.CONTENT_URI, null, null)

    /** The lessons of one disaster, oldest first, for its Guide tab. */
    fun readLessons(disaster: DisasterId): List<Lesson> =
        read(Lessons.CONTENT_URI, "${Lessons.COLUMN_DISASTER} = ?", arrayOf(disaster.name))

    // Ids start at 1. A negative id (for example -1, "no lesson") matches no row, and the lessons/# URI pattern
    // would refuse it, so these return "nothing found" straight away, as the old SQL lookup did.

    /** The lesson with this id, or null. */
    fun readLesson(id: Long): Lesson? = if (id < 0) null else read(lessonUri(id), null, null).firstOrNull()

    /** Changes a lesson. Returns the number of rows changed, 0 when [adminId] is not an admin. */
    fun updateLesson(adminId: Long, id: Long, disaster: DisasterId, heading: String, bullets: List<String>): Int =
        if (id < 0) 0
        else asAdmin(adminId, 0) { resolver.update(lessonUri(id), lessonValues(disaster, heading, bullets), null, null) }

    /** Deletes a lesson. Returns the number of rows deleted, 0 when [adminId] is not an admin. */
    fun deleteLesson(adminId: Long, id: Long): Int =
        if (id < 0) 0 else asAdmin(adminId, 0) { resolver.delete(lessonUri(id), null, null) }

    // Runs [change] in one transaction, only if adminId is still an admin; otherwise returns [refused].
    // The role is read inside the transaction, so an admin demoted a moment ago cannot still write. The provider
    // runs in this app, on this thread, so its write joins the same transaction.
    private fun <T> asAdmin(adminId: Long, refused: T, change: () -> T): T = db.runInTransaction(Callable {
        if (db.userDao().findById(adminId)?.role == Role.ADMIN) change() else refused
    })

    // content://com.swe401.readymy.provider/lessons/<id>
    private fun lessonUri(id: Long): Uri = ContentUris.withAppendedId(Lessons.CONTENT_URI, id)

    // Blank bullets are dropped and the rest kept one per line.
    private fun lessonValues(disaster: DisasterId, heading: String, bullets: List<String>) = ContentValues().apply {
        put(Lessons.COLUMN_DISASTER, disaster.name)
        put(Lessons.COLUMN_HEADING, heading.trim())
        put(Lessons.COLUMN_BULLETS, bullets.map { it.trim() }.filter { it.isNotEmpty() }.joinToString(ReadyMyContract.LINE))
    }

    private fun read(uri: Uri, selection: String?, args: Array<String>?): List<Lesson> {
        val lessons = mutableListOf<Lesson>()
        resolver.query(uri, null, selection, args, Lessons.COLUMN_ID)
            ?.use { c -> while (c.moveToNext()) lessons.add(c.toLesson()) }
        return lessons
    }

    private fun Cursor.toLesson(): Lesson {
        val photoColumn = getColumnIndexOrThrow(Lessons.COLUMN_PHOTO)
        return Lesson(
            id = getLong(getColumnIndexOrThrow(Lessons.COLUMN_ID)),
            disaster = DisasterId.valueOf(getString(getColumnIndexOrThrow(Lessons.COLUMN_DISASTER))),
            heading = getString(getColumnIndexOrThrow(Lessons.COLUMN_HEADING)),
            bullets = converters.textToList(getString(getColumnIndexOrThrow(Lessons.COLUMN_BULLETS))),
            photo = if (isNull(photoColumn)) null else photoIds[getString(photoColumn)],
        )
    }
}
