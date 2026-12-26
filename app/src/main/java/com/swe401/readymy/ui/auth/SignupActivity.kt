package com.swe401.readymy.ui.auth

import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import com.swe401.readymy.R
import com.swe401.readymy.data.local.AppDatabase
import com.swe401.readymy.data.model.Role
import com.swe401.readymy.data.repository.UserRepository
import com.swe401.readymy.databinding.ActivitySignupBinding
import com.swe401.readymy.domain.MIN_PASSWORD_LENGTH
import com.swe401.readymy.domain.validateEmail
import com.swe401.readymy.domain.validateName
import com.swe401.readymy.domain.validateNewPassword
import com.swe401.readymy.ui.common.BaseActivity
import com.swe401.readymy.ui.common.J4
import com.swe401.readymy.ui.common.J6
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.dpi
import com.swe401.readymy.ui.common.outline
import com.swe401.readymy.ui.common.pixelText
import com.swe401.readymy.ui.common.primary
import com.swe401.readymy.ui.common.roleIcon
import com.swe401.readymy.ui.common.secondary
import com.swe401.readymy.ui.common.setBusy
import com.swe401.readymy.ui.common.setUp
import com.swe401.readymy.ui.common.showError
import com.swe401.readymy.ui.common.tint
import com.swe401.readymy.ui.common.value
import java.util.concurrent.Executors

/**
 * The Sign up screen.
 * Assignment brief, Signup page: registers a new account with a name, email, password and role (Student or Admin).
 * The Admin tile works only while the phone has no admin (the first account to choose Admin becomes the admin);
 * after that it is locked with the reason. UserRepository checks the email and the admin rule again inside one
 * transaction, so the result is right even if another account was created after this screen opened.
 */
class SignupActivity : BaseActivity() {

    override val celebratesLevelUp = false
    override val needsUser = false

    private lateinit var b: ActivitySignupBinding
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var users: UserRepository
    private var role = Role.USER
    private var adminOpen = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivitySignupBinding.inflate(layoutInflater)
        setContentView(b.root)
        users = UserRepository(AppDatabase.get(this))
        adminOpen = users.countAdmins() == 0
        role = if (savedInstanceState?.getBoolean(KEY_ADMIN) == true && adminOpen) Role.ADMIN else Role.USER

        b.back.secondary("<", J4)
        b.back.contentDescription = "Back"
        b.back.setOnClickListener { finish() }
        b.title.pixelText(J6)
        b.name.setUp("NAME", placeholder = "Your name", inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS)
        b.name.input.filters = arrayOf(android.text.InputFilter.LengthFilter(20)) // same limit as Profile, so the Home greeting fits
        b.email.setUp("EMAIL", placeholder = "name@example.com", inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
        b.password.setUp("PASSWORD", hintText = "$MIN_PASSWORD_LENGTH+ characters, letters and numbers", placeholder = "Password", password = true)
        b.roleLabel.pixelText(J4)
        drawRoles()
        b.create.primary("CREATE ACCOUNT")
        b.create.setOnClickListener { create() }
        b.toLogin.altLink("Have an account?", "Log in")
        b.toLogin.setOnClickListener { finish() }
    }

    /** Student and Admin tiles; the chosen one is yellow. Admin is greyed with a lock once the phone has an admin. */
    private fun drawRoles() {
        b.roles.removeAllViews()
        b.roles.addView(roleTile("STUDENT", "Practises and takes quizzes.", Role.USER, enabled = true),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
        b.roles.addView(roleTile("ADMIN", if (adminOpen) "Manages users and lessons. Only the first account." else "This phone already has an admin.",
            Role.ADMIN, enabled = adminOpen), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply { marginStart = dpi(12) })
    }

    private fun roleTile(label: String, line: String, tileRole: Role, enabled: Boolean) = LinearLayout(this).apply {
        val on = role == tileRole
        val ink = if (enabled) R.color.ink else R.color.badge_ring_off
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(dpi(10), dpi(12), dpi(10), dpi(12))
        outline(if (on) R.color.highlight else if (enabled) R.color.surface else R.color.tile_empty)
        addView(ImageView(context).apply {
            setImageResource(if (enabled) roleIcon(tileRole == Role.ADMIN) else R.drawable.ic_lock_fill)
            tint(ink)
            importantForAccessibility = ImageView.IMPORTANT_FOR_ACCESSIBILITY_NO
        }, LinearLayout.LayoutParams(dpi(30), dpi(30)))
        addView(TextView(context).apply { text = label; pixelText(J4, ink); gravity = Gravity.CENTER },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dpi(6) })
        addView(TextView(context).apply {
            text = line
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(context.color(ink))
            typeface = ResourcesCompat.getFont(context, R.font.dmsans_medium)
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dpi(6) })
        isEnabled = enabled
        isSelected = on
        contentDescription = "$label. $line" + if (on) " Selected." else if (!enabled) " Not available." else ""
        setOnClickListener { if (enabled) { role = tileRole; drawRoles() } }
    }

    private fun create() {
        if (!b.create.isEnabled) return // already creating: a second tap does nothing
        val nameError = validateName(b.name.value)
        val emailError = validateEmail(b.email.value)
        val passwordError = validateNewPassword(b.password.value)
        b.name.showError(nameError)
        b.email.showError(emailError)
        b.password.showError(passwordError)
        val firstBad = listOf(nameError to b.name, emailError to b.email, passwordError to b.password).firstOrNull { it.first != null }
        if (firstBad != null) { firstBad.second.input.requestFocus(); return }

        setWaiting(true)
        val name = b.name.value
        val email = b.email.value
        val password = b.password.value
        val chosen = role
        worker.execute {
            val id = users.insertUser(name, email, password, chosen)
            val user = if (id > 0) users.readUser(id) else null
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                setWaiting(false)
                when {
                    user != null -> enterAs(user)
                    id == UserRepository.EMAIL_TAKEN -> { b.email.showError("This email is already registered."); b.email.input.requestFocus() }
                    // Someone became admin since this screen opened: lock the tile and keep the form for Student.
                    id == UserRepository.ADMIN_TAKEN -> { adminOpen = false; role = Role.USER; drawRoles() }
                    else -> b.password.showError("Couldn't create the account. Try again.")
                }
            }
        }
    }

    /** While the password is hashed: fields and button blocked, the label says what is happening. */
    private fun setWaiting(waiting: Boolean) {
        b.create.isEnabled = !waiting
        listOf(b.name, b.email, b.password).forEach { it.setBusy(waiting) }
        b.create.primary(if (waiting) "CREATING ACCOUNT..." else "CREATE ACCOUNT", if (waiting) R.color.primary_waiting else R.color.primary)
        b.progress.isVisible = waiting
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_ADMIN, role == Role.ADMIN)
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }

    private companion object {
        const val KEY_ADMIN = "admin"
    }
}
