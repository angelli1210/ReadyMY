package com.swe401.readymy.ui.start
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.isVisible
import com.swe401.readymy.R
import com.swe401.readymy.data.local.AppDatabase
import com.swe401.readymy.data.local.Store
import com.swe401.readymy.data.model.Role
import com.swe401.readymy.data.repository.UserRepository
import com.swe401.readymy.ui.admin.AdminActivity
import com.swe401.readymy.ui.auth.LoginActivity
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.databinding.ActivitySplashBinding
import com.swe401.readymy.domain.buddyLevel
import com.swe401.readymy.domain.continueTarget
import com.swe401.readymy.domain.hasBadge
import com.swe401.readymy.domain.level
import com.swe401.readymy.domain.stage
import com.swe401.readymy.domain.streak
import com.swe401.readymy.ui.common.BaseActivity
import com.swe401.readymy.ui.common.Motion
import com.swe401.readymy.ui.common.buddyDrawable
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.dp
import com.swe401.readymy.ui.common.dpi
import com.swe401.readymy.ui.common.iconLabel
import com.swe401.readymy.ui.common.ink
import com.swe401.readymy.ui.common.pixelBox
import com.swe401.readymy.ui.common.pixelChip
import com.swe401.readymy.ui.common.pixelSprite
import com.swe401.readymy.ui.common.pixelText
import com.swe401.readymy.ui.common.skyScene
import com.swe401.readymy.ui.common.tint
import com.swe401.readymy.ui.home.MainActivity
import java.time.LocalDate

/**
 * Splash screen and launcher activity. Android first shows the app icon (installSplashScreen). This screen
 * then decides where to go: Get Started on the first launch, Log in when nobody is logged in, the admin page for
 * an admin, a short "Welcome back" screen on a student's first open of each day, or straight to Home.
 * Assignment brief, Task 1a: Splash screen.
 */
class SplashActivity : BaseActivity() {

    override val celebratesLevelUp = false // Home shows it after the greeting
    override val needsUser = false

    private val handler = Handler(Looper.getMainLooper())
    private var next: Runnable? = null
    private lateinit var binding: ActivitySplashBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        val store = Store(this)
        val user = store.currentUser()
        if (user == null && store.currentUserId != Store.NO_USER) store.logOut() // the admin deleted this account
        when {
            // First launch (no accounts yet): no transition, so GetStartedActivity's intro picks up from the system splash icon.
            user == null && UserRepository(AppDatabase.get(this)).readAllUsers().isEmpty() -> open(GetStartedActivity::class.java, animate = false)
            user == null -> open(LoginActivity::class.java, animate = false)
            user.role == Role.ADMIN -> open(AdminActivity::class.java, animate = false)
            store.welcomedOn == LocalDate.now() -> open(MainActivity::class.java, animate = false)
            else -> {
                binding = ActivitySplashBinding.inflate(layoutInflater)
                setContentView(binding.root)
                store.welcomedOn = LocalDate.now()
                showWelcomeBack(store, user.name)
                schedule(WELCOME_BACK_MS) { open(MainActivity::class.java) }
                binding.root.setOnClickListener { open(MainActivity::class.java) }
            }
        }
    }

    private fun showWelcomeBack(store: Store, name: String) {
        binding.welcomeBack.isVisible = true
        val bests = store.bests()
        val level = buddyLevel(store.xp)
        val stage = stage(level)
        val days = streak(store.quizDays(), LocalDate.now())
        val badges = DisasterId.values().count { hasBadge(bests[it]) }

        binding.sky.skyScene()
        binding.buddy.pixelSprite(buddyDrawable(stage))
        binding.buddy.contentDescription = "Kenyalang the hornbill, ${stage.title}, level $level"
        binding.sparkle.tint(R.color.highlight)
        binding.welcomeTitle.text = "WELCOME BACK,\n${name.uppercase()}!"
        binding.welcomeTitle.pixelText(30f)
        binding.welcomeTitle.pixelBox(R.color.surface)

        binding.chipStreak.isVisible = days > 0
        binding.chipStreak.chip("$days-DAY STREAK", R.color.highlight, R.color.ink, R.drawable.ic_local_fire_department_fill)
        binding.chipLevel.chip("LV $level · ${stage.title.uppercase()}", R.color.surface, R.color.ink, R.drawable.ic_star_fill)
        if (badges > 0) binding.chipBadges.chip(if (badges == 1) "1 BADGE" else "$badges BADGES", R.color.success, R.color.white, R.drawable.ic_workspace_premium_fill)
        else binding.chipBadges.chip("NO BADGES YET", R.color.surface, R.color.ink, null)
        binding.nextUp.chip("NEXT UP: ${continueTarget(bests).title.uppercase()}", R.color.ink, R.color.white, R.drawable.ic_play_arrow_fill)

        binding.loading.count = 10
        if (Motion.enabled(this)) {
            Motion.popIn(binding.buddyCircle, durationMs = 450)
            Motion.bob(binding.buddy, dp(5f))
            Motion.riseIn(listOf(binding.welcomeTitle, binding.chips, binding.nextUp), dp(12f), 150, startDelay = 300)
            android.animation.ValueAnimator.ofInt(0, 10).apply {
                duration = WELCOME_BACK_MS
                addUpdateListener { binding.loading.filled = it.animatedValue as Int }
            }.start()
        } else {
            binding.loading.filled = 10
        }
    }

    /** Pixel chip: Jersey label, optional leading icon in the text colour. */
    private fun android.widget.TextView.chip(label: String, @androidx.annotation.ColorRes fill: Int, @androidx.annotation.ColorRes text: Int, @androidx.annotation.DrawableRes icon: Int?) {
        pixelText(18f, text)
        pixelChip(fill)
        setPadding(dpi(9), dpi(6), dpi(9), dpi(4))
        if (icon != null) iconLabel(label, icon, text, 16) else this.text = label
    }

    private fun schedule(delayMs: Long, action: () -> Unit) {
        next = Runnable(action).also { handler.postDelayed(it, delayMs) }
    }

    private fun open(target: Class<*>, animate: Boolean = true) {
        if (isFinishing) return
        next?.let(handler::removeCallbacks)
        startActivity(Intent(this, target))
        if (!animate) noTransition()
        finish()
    }

    @Suppress("DEPRECATION")
    private fun noTransition() {
        if (android.os.Build.VERSION.SDK_INT >= 34) overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
        else overridePendingTransition(0, 0)
    }

    override fun onDestroy() {
        next?.let(handler::removeCallbacks)
        super.onDestroy()
    }

    private companion object {
        const val WELCOME_BACK_MS = 1200L
    }
}
