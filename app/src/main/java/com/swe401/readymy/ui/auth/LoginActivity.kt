package com.swe401.readymy.ui.auth

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.inputmethod.EditorInfo
import androidx.core.view.isVisible
import com.swe401.readymy.R
import com.swe401.readymy.data.local.AppDatabase
import com.swe401.readymy.data.repository.UserRepository
import com.swe401.readymy.databinding.ActivityLoginBinding
import com.swe401.readymy.domain.Stage
import com.swe401.readymy.ui.common.buddyDrawable
import com.swe401.readymy.domain.validateEmail
import com.swe401.readymy.domain.validatePasswordEntered
import com.swe401.readymy.ui.common.BaseActivity
import com.swe401.readymy.ui.common.J6
import com.swe401.readymy.ui.common.pixelSprite
import com.swe401.readymy.ui.common.pixelText
import com.swe401.readymy.ui.common.primary
import com.swe401.readymy.ui.common.setBusy
import com.swe401.readymy.ui.common.setUp
import com.swe401.readymy.ui.common.showError
import com.swe401.readymy.ui.common.skyScene
import com.swe401.readymy.ui.common.value
import java.util.concurrent.Executors

/**
 * The Log in screen.
 * Assignment brief, Login page: admins and students log in with their email and password, checked against the
 * users table; enterAs then opens the admin page or Home by role.
 * The password check hashes with PBKDF2 (about a second), so it runs on a background thread while the button says
 * LOGGING IN... and cannot be tapped again. A wrong email and a wrong password show the same message, so the
 * screen never says which one was wrong.
 */
class LoginActivity : BaseActivity() {

    override val celebratesLevelUp = false
    override val needsUser = false

    private lateinit var b: ActivityLoginBinding
    private val worker = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.sky.skyScene()
        b.buddy.pixelSprite(buddyDrawable(Stage.BABY))
        b.title.pixelText(J6)
        b.email.setUp("EMAIL", placeholder = "name@example.com", inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
        b.password.setUp("PASSWORD", placeholder = "Password", password = true)
        b.password.input.imeOptions = EditorInfo.IME_ACTION_DONE
        b.password.input.setOnEditorActionListener { _, _, _ -> logIn(); true }
        b.logIn.primary("LOG IN")
        b.logIn.setOnClickListener { logIn() }
        b.toSignup.altLink("New here?", "Create account")
        b.toSignup.setOnClickListener { startActivity(Intent(this, SignupActivity::class.java)) }
    }

    private fun logIn() {
        if (!b.logIn.isEnabled) return // already checking: a second tap does nothing
        val emailError = validateEmail(b.email.value)
        val passwordError = validatePasswordEntered(b.password.value)
        b.email.showError(emailError)
        b.password.showError(passwordError)
        if (emailError != null) { b.email.input.requestFocus(); return }
        if (passwordError != null) { b.password.input.requestFocus(); return }

        setWaiting(true)
        val email = b.email.value
        val password = b.password.value
        val users = UserRepository(AppDatabase.get(this))
        worker.execute {
            val user = users.login(email, password)
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                setWaiting(false)
                if (user != null) {
                    enterAs(user)
                } else {
                    b.password.input.text.clear()
                    b.password.showError("Email or password is wrong.")
                    b.password.input.requestFocus()
                }
            }
        }
    }

    /** While the password is checked: fields and button blocked, the label says what is happening. */
    private fun setWaiting(waiting: Boolean) {
        b.logIn.isEnabled = !waiting
        b.email.setBusy(waiting)
        b.password.setBusy(waiting)
        b.logIn.primary(if (waiting) "LOGGING IN..." else "LOG IN", if (waiting) R.color.primary_waiting else R.color.primary)
        b.progress.isVisible = waiting
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }
}
