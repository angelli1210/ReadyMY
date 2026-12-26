package com.swe401.readymy.ui.admin

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.PopupMenu
import androidx.activity.OnBackPressedCallback
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.swe401.readymy.data.local.Store
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.data.repository.LessonRepository
import com.swe401.readymy.data.repository.UserRepository
import com.swe401.readymy.databinding.ActivityEditLessonBinding
import com.swe401.readymy.domain.validateBullets
import com.swe401.readymy.domain.validateHeading
import com.swe401.readymy.ui.common.BaseActivity
import com.swe401.readymy.ui.common.DisasterField
import com.swe401.readymy.ui.common.J4
import com.swe401.readymy.ui.common.confirm
import com.swe401.readymy.ui.common.disasterName
import com.swe401.readymy.ui.common.pixelText
import com.swe401.readymy.ui.common.redText
import com.swe401.readymy.ui.common.setUp
import com.swe401.readymy.ui.common.showError
import com.swe401.readymy.ui.common.snack
import com.swe401.readymy.ui.common.styleEditorBar
import com.swe401.readymy.ui.common.value

/**
 * New / Edit lesson. A lesson is one Guide card: a disaster, a heading and its points, one per line.
 * Assignment brief, Admin page: SAVE adds a new lesson or updates an existing one, and Delete in the top-bar menu
 * deletes it after asking first. SAVE checks the heading and the points before anything is written.
 * LessonRepository checks the admin role again before every write.
 */
class EditLessonActivity : BaseActivity() {

    override val celebratesLevelUp = false

    private lateinit var b: ActivityEditLessonBinding
    private lateinit var repo: LessonRepository
    private lateinit var disaster: DisasterField
    private var lessonId = -1L
    private var adminId = Store.NO_USER
    private var savedSnapshot = ""
    private var saving = false // a second tap on SAVE while the first is saving does nothing

    private val back = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() = close()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityEditLessonBinding.inflate(layoutInflater)
        setContentView(b.root)
        repo = LessonRepository(this)
        adminId = Store(this).currentUserId
        lessonId = intent.getLongExtra(EXTRA_ID, -1L)
        onBackPressedDispatcher.addCallback(this, back)

        val editing = lessonId != -1L
        styleEditorBar(b.bar.close, b.bar.title, b.bar.save, if (editing) b.bar.more else null)
        b.bar.title.text = if (editing) "Edit lesson" else "New lesson"
        b.bar.more.isVisible = editing
        b.bar.close.setOnClickListener { close() }
        b.bar.save.setOnClickListener { save() }
        b.bar.more.setOnClickListener { showMenu(it) }
        b.disaster.label.pixelText(J4)
        b.heading.setUp("HEADING", placeholder = "Before, During or After")
        b.points.setUp("POINTS", hintText = "One point per line", placeholder = "One point per line", lines = 8)
        b.points.input.doAfterTextChanged { countPoints() }

        val lesson = if (editing) repo.readLesson(lessonId) else null
        if (editing && lesson == null) { finish(); return }
        disaster = DisasterField(b.disaster.field, b.disaster.icon, b.disaster.name, b.disaster.arrow, lesson?.disaster ?: DisasterId.FLOOD)
        if (savedInstanceState != null) {
            disaster.set(DisasterId.valueOf(savedInstanceState.getString(KEY_DISASTER)!!))
        } else if (lesson != null) {
            b.heading.input.setText(lesson.heading)
            b.points.input.setText(lesson.bullets.joinToString("\n"))
        }
        countPoints()
        savedSnapshot = savedInstanceState?.getString(KEY_SNAPSHOT) ?: snapshot()
    }

    private fun bullets() = b.points.value.split("\n").map { it.trim() }.filter { it.isNotEmpty() }

    /** "One point per line · 5 points", so the admin sees how the Guide card will split. */
    private fun countPoints() {
        val n = bullets().size
        b.points.hint.text = if (n == 0) "One point per line" else "One point per line · $n ${if (n == 1) "point" else "points"}"
    }

    private fun snapshot() = listOf(disaster.value, b.heading.value, b.points.value).joinToString("|")

    private fun save() {
        if (saving) return
        val headingError = validateHeading(b.heading.value)
        val pointsError = validateBullets(bullets())
        b.heading.showError(headingError)
        b.points.showError(pointsError)
        if (headingError != null) { b.heading.input.requestFocus(); return }
        if (pointsError != null) { b.points.input.requestFocus(); return }

        saving = true
        val ok = if (lessonId == -1L) repo.insertLesson(adminId, disaster.value, b.heading.value, bullets()) != UserRepository.FAILED
        else repo.updateLesson(adminId, lessonId, disaster.value, b.heading.value, bullets()) == 1
        if (!ok) { saving = false; snack("Couldn't save. Try again."); return }
        savedSnapshot = snapshot()
        setResult(Activity.RESULT_OK, Intent().putExtra(EXTRA_MESSAGE, "Lesson saved"))
        finish()
    }

    private fun showMenu(anchor: View) {
        val menu = PopupMenu(this, anchor, Gravity.END) // right edge lines up with the ⋮ button
        menu.menu.add(redText(this, "Delete lesson"))
        menu.setOnMenuItemClickListener {
            val name = "\"${b.heading.value.ifBlank { "this lesson" }}\" (${disasterName(disaster.value)})"
            confirm("Delete $name?", "Students will no longer see this lesson in the Guide. This cannot be undone.", "DELETE") {
                if (repo.deleteLesson(adminId, lessonId) == 1) {
                    setResult(Activity.RESULT_OK, Intent().putExtra(EXTRA_MESSAGE, "Lesson deleted"))
                    finish()
                } else {
                    snack("Couldn't delete. Try again.")
                }
            }
            true
        }
        menu.show()
    }

    private fun close() {
        if (snapshot() == savedSnapshot) { finish(); return }
        confirm(if (lessonId == -1L) "Discard this lesson?" else "Discard your changes?", "What you typed will not be saved.", "DISCARD", cancel = "KEEP EDITING") { finish() }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_DISASTER, disaster.value.name)
        outState.putString(KEY_SNAPSHOT, savedSnapshot)
    }

    companion object {
        const val EXTRA_ID = "lesson_id"
        const val EXTRA_MESSAGE = "message"
        private const val KEY_DISASTER = "disaster"
        private const val KEY_SNAPSHOT = "snapshot"
    }
}
