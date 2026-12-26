package com.swe401.readymy.ui.admin

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import com.swe401.readymy.R
import com.swe401.readymy.data.local.AppDatabase
import com.swe401.readymy.data.local.Store
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.data.model.Lesson
import com.swe401.readymy.data.model.Role
import com.swe401.readymy.data.model.User
import com.swe401.readymy.data.repository.LessonRepository
import com.swe401.readymy.data.repository.QuizResultRepository
import com.swe401.readymy.data.repository.UserRepository
import com.swe401.readymy.databinding.ActivityAdminBinding
import com.swe401.readymy.ui.auth.enterAs
import com.swe401.readymy.ui.auth.logOut
import com.swe401.readymy.ui.common.BaseActivity
import com.swe401.readymy.ui.common.J3
import com.swe401.readymy.ui.common.J4
import com.swe401.readymy.ui.common.J6
import com.swe401.readymy.ui.common.PixelBoxDrawable
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.confirm
import com.swe401.readymy.ui.common.disasterColour
import com.swe401.readymy.ui.common.disasterTile
import com.swe401.readymy.ui.common.dp
import com.swe401.readymy.ui.common.dpi
import com.swe401.readymy.ui.common.pixelBox
import com.swe401.readymy.ui.common.pixelText
import com.swe401.readymy.ui.common.primary
import com.swe401.readymy.ui.common.roleIcon
import com.swe401.readymy.ui.common.secondary
import com.swe401.readymy.ui.common.segments
import com.swe401.readymy.ui.common.snack
import com.swe401.readymy.ui.common.tint
import com.swe401.readymy.ui.practice.tagChip

/**
 * The admin page, opened straight after an admin logs in.
 * Assignment brief, Admin page: USERS lists every user; tapping a row shows MAKE ADMIN / MAKE STUDENT (update the
 * user's role) and DELETE (delete the user), both asking first. LESSONS lists every lesson by disaster; a row opens
 * the lesson editor and NEW LESSON adds one (see EditLessonActivity).
 * Your own row has no buttons, so the phone always keeps an admin (UserRepository refuses it too).
 * Each change shows on the list (row gone, count down, badge changed) and in a one-line snackbar.
 */
class AdminActivity : BaseActivity() {

    override val celebratesLevelUp = false

    private lateinit var b: ActivityAdminBinding
    private lateinit var users: UserRepository
    private lateinit var lessons: LessonRepository
    private lateinit var results: QuizResultRepository
    private var meId = Store.NO_USER
    private var lessonsTab = false
    private var selectedId = -1L
    private var ringId = -1L

    private val editLesson = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@registerForActivityResult
        show()
        result.data?.getStringExtra(EditLessonActivity.EXTRA_MESSAGE)?.let { snack(it, b.newLesson) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityAdminBinding.inflate(layoutInflater)
        setContentView(b.root)
        val db = AppDatabase.get(this)
        users = UserRepository(db)
        lessons = LessonRepository(this)
        results = QuizResultRepository(db)
        val me = Store(this).currentUser()
        if (me == null) return // BaseActivity is already opening Log in
        if (me.role != Role.ADMIN) { enterAs(me); finish(); return } // made a student since: open their Home
        meId = me.id
        lessonsTab = savedInstanceState?.getBoolean(KEY_LESSONS) ?: false

        b.title.pixelText(J6)
        b.logOut.secondary("LOG OUT")
        b.logOut.setOnClickListener { logOut() }
        b.newLesson.primary("+ NEW LESSON")
        b.newLesson.setPadding(dpi(16), dpi(4), dpi(18), dpi(10))
        b.newLesson.setOnClickListener { editLesson.launch(Intent(this, EditLessonActivity::class.java)) }
    }

    override fun onResume() {
        super.onResume()
        if (meId != Store.NO_USER) show()
    }

    private fun show() {
        val all = users.readAllUsers()
        val allLessons = lessons.readLessons()
        b.tabs.segments(listOf("USERS ${all.size}", "LESSONS ${allLessons.size}"), if (lessonsTab) 1 else 0) { i ->
            lessonsTab = i == 1; selectedId = -1L; ringId = -1L; show()
        }
        b.newLesson.isVisible = lessonsTab
        b.list.removeAllViews()
        if (lessonsTab) showLessons(allLessons) else showUsers(all)
    }

    // ---------- USERS ----------

    private fun showUsers(all: List<User>) {
        val card = card()
        all.forEachIndexed { i, u -> card.addView(userRow(u, first = i == 0)) }
        b.list.addView(card)
    }

    private fun userRow(u: User, first: Boolean): View {
        val admin = u.role == Role.ADMIN
        val me = u.id == meId
        val selected = u.id == selectedId
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpi(14), dpi(12), dpi(14), dpi(12))
            background = when {
                u.id == ringId -> PixelBoxDrawable(color(R.color.surface), color(R.color.highlight), dp(4f), dp(4f))
                selected -> android.graphics.drawable.ColorDrawable(color(R.color.next_soft))
                else -> android.graphics.drawable.ColorDrawable(color(R.color.surface))
            }
            setOnClickListener { selectedId = if (selected) -1L else u.id; ringId = -1L; show() }
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        top.addView(ImageView(this).apply {
            setImageResource(roleIcon(admin))
            tint(if (admin) R.color.white else R.color.ink)
            background = PixelBoxDrawable(color(if (admin) R.color.ink else R.color.disaster_flood), color(R.color.ink), dp(2f), dp(2f))
            setPadding(dpi(9), dpi(9), dpi(9), dpi(9))
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }, LinearLayout.LayoutParams(dpi(44), dpi(44)))
        val text = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        text.addView(body(u.name, 16f, bold = true))
        text.addView(body(u.email, 14f, muted = true))
        if (!admin) {
            val (count, best) = results.summary(u.id)
            text.addView(body(if (count == 0) "No quizzes yet" else "$count ${if (count == 1) "quiz" else "quizzes"} · best $best/5", 14f, muted = true))
        }
        top.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dpi(12) })
        if (me) top.addView(TextView(this).apply { tagChip("YOU", R.color.highlight) })
        top.addView(TextView(this).apply { if (admin) tagChip("ADMIN", R.color.ink, R.color.white) else tagChip("STUDENT") },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dpi(6) })
        row.addView(top)
        row.contentDescription = "${u.name}, ${u.email}, ${if (admin) "admin" else "student"}" + (if (me) ", you" else "") + if (selected) ", selected" else ""

        if (selected && me) {
            // Your own row: no buttons, one line why. The repository refuses these changes as well.
            row.addView(body("This is you. You can't change your own role or delete your own account.", 14f, muted = true).apply {
                val lock = getDrawable(R.drawable.ic_lock_fill)!!.mutate()
                lock.setTint(color(R.color.muted)); lock.setBounds(0, 0, dpi(18), dpi(18))
                setCompoundDrawablesRelative(lock, null, null, null)
                compoundDrawablePadding = dpi(6)
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dpi(8); marginStart = dpi(56)
            })
        } else if (selected) {
            val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            actions.addView(TextView(this).apply {
                secondary(if (admin) "MAKE STUDENT" else "MAKE ADMIN")
                setOnClickListener { changeRole(u) }
            })
            actions.addView(TextView(this).apply {
                secondary("DELETE", J3, R.color.surface, R.color.error_text)
                background = PixelBoxDrawable(color(R.color.surface), color(R.color.error_text), dp(2f), dp(2f))
                setOnClickListener { deleteUser(u) }
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dpi(10) })
            row.addView(actions, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dpi(8); marginStart = dpi(56)
            })
        }
        return if (first) row else LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(View(context).apply { setBackgroundColor(color(R.color.tile_empty)) }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpi(2)))
            addView(row)
        }
    }

    /** MAKE ADMIN / MAKE STUDENT: asks first, because it changes who can manage the app. */
    private fun changeRole(u: User) {
        val toAdmin = u.role != Role.ADMIN
        val title = if (toAdmin) "Make ${u.name} an admin?" else "Make ${u.name} a student?"
        val body = if (toAdmin) "${u.name} will be able to add, edit and delete lessons, and change or delete other users."
        else "${u.name} will no longer manage users and lessons."
        confirm(title, body, if (toAdmin) "MAKE ADMIN" else "MAKE STUDENT", red = false) {
            if (users.updateRole(meId, u.id, if (toAdmin) Role.ADMIN else Role.USER) == 1) {
                selectedId = -1L; ringId = u.id; show()
                snack(if (toAdmin) "${u.name} is now an admin." else "${u.name} is now a student.")
            } else {
                snack("Couldn't change the role. Try again.")
            }
        }
    }

    /** DELETE: the database also deletes their practice questions and quiz results (ON DELETE CASCADE), and Store.clearUser removes their saved progress. */
    private fun deleteUser(u: User) {
        confirm("Delete ${u.name}?", "Their account, quiz results and practice questions will be removed. This cannot be undone.", "DELETE") {
            if (users.deleteUser(meId, u.id) == 1) {
                Store(this).clearUser(u.id)
                selectedId = -1L; show()
                snack("${u.name} was removed.")
            } else {
                snack("Couldn't delete. Try again.")
            }
        }
    }

    // ---------- LESSONS ----------

    private fun showLessons(all: List<Lesson>) {
        if (all.isEmpty()) {
            b.list.addView(body("No lessons yet. Tap NEW LESSON to add the first one.", 16f, muted = true).apply { gravity = Gravity.CENTER },
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpi(160)))
            return
        }
        DisasterId.values().forEach { d ->
            val group = all.filter { it.disaster == d }
            if (group.isEmpty()) return@forEach
            val card = card()
            card.addView(LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dpi(14), dpi(10), dpi(14), dpi(10))
                setBackgroundColor(color(disasterColour(d)))
                addView(ImageView(context).apply {
                    disasterTile(d, 32)
                    background = PixelBoxDrawable(color(R.color.surface), color(R.color.ink), dp(2f), dp(2f))
                }, LinearLayout.LayoutParams(dpi(32), dpi(32)))
                addView(TextView(context).apply { text = "${d.name} · ${group.size}"; pixelText(J3) },
                    LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dpi(10) })
                ViewCompat.setAccessibilityHeading(this, true) // the View property needs API 28; minSdk is 26
            })
            group.forEach { lesson -> card.addView(lessonRow(lesson)) }
            b.list.addView(card, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dpi(14)
            })
        }
    }

    private fun lessonRow(lesson: Lesson) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        addView(View(context).apply { setBackgroundColor(color(R.color.tile_empty)) }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpi(2)))
        addView(LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dpi(48)
            setPadding(dpi(14), dpi(8), dpi(8), dpi(8))
            setBackgroundColor(color(R.color.surface))
            addView(body(lesson.heading, 16f, bold = true), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addView(body("${lesson.bullets.size} points", 14f, muted = true))
            addView(ImageView(context).apply { setImageResource(R.drawable.ic_chevron_right); tint(R.color.muted) },
                LinearLayout.LayoutParams(dpi(24), dpi(24)).apply { marginStart = dpi(6) })
        })
        contentDescription = "${lesson.heading}, ${lesson.bullets.size} points. Tap to edit."
        setOnClickListener {
            editLesson.launch(Intent(this@AdminActivity, EditLessonActivity::class.java).putExtra(EditLessonActivity.EXTRA_ID, lesson.id))
        }
    }

    // ---------- shared ----------

    /** A white list card with a navy outline and drop; rows inside are split by thin lines. */
    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        pixelBox(R.color.surface, 2f, 6f)
        setPadding(dpi(2), dpi(2), dpi(2), dpi(6))
    }

    private fun body(text: String, size: Float, bold: Boolean = false, muted: Boolean = false) = TextView(this).apply {
        this.text = text
        textSize = size
        setTextColor(color(if (muted) R.color.muted else R.color.ink))
        typeface = ResourcesCompat.getFont(context, if (bold) R.font.dmsans_bold else R.font.dmsans_medium)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_LESSONS, lessonsTab)
    }

    private companion object {
        const val KEY_LESSONS = "lessons_tab"
    }
}
