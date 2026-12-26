package com.swe401.readymy.ui.common
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.swe401.readymy.R
import com.swe401.readymy.ui.auth.LoginActivity
import com.swe401.readymy.data.local.Store
import com.swe401.readymy.domain.buddyLevel
import com.swe401.readymy.domain.levelToCelebrate
import com.swe401.readymy.ui.progress.LevelUpDialog

/**
 * Base for every screen: portrait only, content padded for the system bars and keyboard (targetSdk 36 forces
 * edge-to-edge), bars in the background colour with dark icons, and any pending level-up shown on resume.
 */
abstract class BaseActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        val bg = ContextCompat.getColor(this, R.color.bg)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(bg, Color.BLACK),
            navigationBarStyle = SystemBarStyle.light(bg, Color.BLACK),
        )
        super.onCreate(savedInstanceState)
        Sounds.load(this)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
        // Every screen except the start, log in and sign up screens needs someone logged in. If the account is gone
        // (logged out, or deleted by an admin), open Log in with every other screen closed.
        if (needsUser && Store(this).currentUser() == null) {
            startActivity(Intent(this, LoginActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            finish()
        }
        val content = findViewById<View>(android.R.id.content)
        ViewCompat.setOnApplyWindowInsetsListener(content) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            WindowInsetsCompat.CONSUMED
        }
    }

    /** False for the screens a logged-out person may see: Splash, Get started, Log in, Sign up. */
    protected open val needsUser = true

    /**
     * Whether this screen shows a pending level-up on resume. Off for the quiz and the mistakes practice
     * ([ResultActivity] shows it) and for the intro screens (Splash, GetStarted).
     */
    protected open val celebratesLevelUp = true

    // True only between onResume and onPause (the lifecycle still reports STARTED inside onResume).
    // A screen the quiz has covered must not open the level-up, because the student could not see it there.
    private var inFront = false

    override fun onResume() {
        super.onResume()
        inFront = true
        if (celebratesLevelUp) showLevelUpIfDue()
    }

    override fun onPause() {
        inFront = false
        super.onPause()
    }

    /**
     * Called just before the level-up dialog covers this screen, so the screen can first redraw Kenyalang,
     * the hornbill mascot, at his new level.
     */
    protected open fun onLevelUp() {}

    /**
     * Shows [LevelUpDialog] for the newest level the student has not seen. The dialog sets [Store.levelSeen]
     * only when closed, so a level-up they never saw (they left the screen, or the quiz opened over it) shows
     * again on the next screen.
     */
    fun showLevelUpIfDue() {
        val fm = supportFragmentManager
        if (!inFront || isFinishing || fm.isStateSaved || fm.findFragmentByTag(LevelUpDialog.TAG) != null) return
        val store = Store(this)
        val seen = store.levelSeen
        // Nothing recorded yet: start from the current level instead of replaying old ones.
        if (seen == 0) { store.levelSeen = buddyLevel(store.xp); return }
        val to = levelToCelebrate(seen, store.xp) ?: return
        onLevelUp()
        LevelUpDialog.newInstance(seen, to).show(fm, LevelUpDialog.TAG)
    }
}
