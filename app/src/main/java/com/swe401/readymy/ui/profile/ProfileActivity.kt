package com.swe401.readymy.ui.profile
import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.core.view.isVisible
import androidx.core.widget.TextViewCompat
import com.swe401.readymy.R
import com.swe401.readymy.data.local.AppDatabase
import com.swe401.readymy.data.local.Store
import com.swe401.readymy.data.repository.UserRepository
import com.swe401.readymy.ui.auth.logOut
import com.swe401.readymy.ui.common.snack
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.databinding.ActivityProfileBinding
import com.swe401.readymy.domain.Level
import com.swe401.readymy.domain.MAX_LEVEL
import com.swe401.readymy.domain.XP_BADGE
import com.swe401.readymy.domain.XP_CARD_ROUND
import com.swe401.readymy.domain.XP_GUIDE
import com.swe401.readymy.domain.XP_MASTERED
import com.swe401.readymy.domain.XP_PER_CORRECT
import com.swe401.readymy.domain.XP_PRACTICE_CORRECT
import com.swe401.readymy.domain.buddyLevel
import com.swe401.readymy.domain.hasBadge
import com.swe401.readymy.domain.level
import com.swe401.readymy.domain.stage
import com.swe401.readymy.domain.streak
import com.swe401.readymy.domain.xpIntoLevel
import com.swe401.readymy.ui.common.BaseActivity
import com.swe401.readymy.ui.common.Motion
import com.swe401.readymy.ui.common.Tab
import com.swe401.readymy.ui.common.bind
import com.swe401.readymy.ui.common.buddyDrawable
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.dp
import com.swe401.readymy.ui.common.dpi
import com.swe401.readymy.ui.common.ink
import com.swe401.readymy.ui.common.pixelBox
import com.swe401.readymy.ui.common.pixelButton
import com.swe401.readymy.ui.common.pixelChip
import com.swe401.readymy.ui.common.pixelSprite
import com.swe401.readymy.ui.common.pixelText
import com.swe401.readymy.ui.common.setUp
import com.swe401.readymy.ui.common.showPixel
import com.swe401.readymy.ui.common.stickerDialog
import com.swe401.readymy.ui.common.tint
import com.swe401.readymy.ui.home.showAbout

/**
 * Profile tab: Kenyalang, the hornbill mascot, and his level, the safety gear unlocked by badges, how XP is
 * earned, the account name (view and edit) and email, the Relaxed mode switch, About, Reset progress and Log out.
 * Assignment brief, feature: User Profile.
 */
class ProfileActivity : BaseActivity() {

    private lateinit var b: ActivityProfileBinding
    private lateinit var store: Store
    private lateinit var form: ProfileForm
    private var bob: ObjectAnimator? = null

    /** One piece of Kenyalang's safety gear, unlocked by earning the badge for [disaster]. */
    private data class Gear(val disaster: DisasterId, val name: String, @DrawableRes val image: Int)

    private val gear = listOf(
        Gear(DisasterId.HAZE, "N95 Mask", R.drawable.gear_n95),
        Gear(DisasterId.FLOOD, "Life Jacket", R.drawable.gear_life_jacket),
        Gear(DisasterId.LANDSLIDE, "Flashlight", R.drawable.gear_flashlight),
        Gear(DisasterId.FIRE, "Fire Extinguisher", R.drawable.gear_extinguisher),
        Gear(DisasterId.EARTHQUAKE, "Safety Helmet", R.drawable.gear_helmet),
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(b.root)
        store = Store(this)
        form = ProfileForm(b.fields)
        b.header.setUp(this, "PROFILE", store.xp)
        b.header.hudIcon.setImageResource(R.drawable.ic_star_fill)
        b.header.hudIcon.tint(R.color.highlight)
        listOf(b.gearCard, b.xpCard, b.infoCard, b.relaxedCard, b.soundCard).forEach { it.pixelBox(R.color.surface) }
        listOf(b.gearTitle, b.xpTitle, b.infoTitle).forEach { it.pixelText(22f) }
        b.edit.pixelButton("EDIT", R.color.surface, R.color.ink, 20f, trailing = R.drawable.ic_edit)
        b.save.pixelButton("SAVE", R.color.primary, R.color.white, 20f, trailing = R.drawable.ic_check)
        b.cancel.pixelButton("CANCEL", R.color.surface, R.color.ink, 20f, trailing = null)
        b.about.pixelButton("ABOUT READYMY", R.color.surface, R.color.ink, 20f, trailing = R.drawable.ic_info)
        b.dangerZone.pixelBox(R.color.surface, 3f, 7f, R.color.error_text)
        b.dangerTitle.pixelText(22f, R.color.error_text)
        b.reset.pixelButton("RESET PROGRESS", R.color.surface, R.color.error_text, 20f, trailing = R.drawable.ic_refresh)
        b.startFresh.pixelButton("LOG OUT", R.color.surface, R.color.ink, 20f, trailing = R.drawable.ic_logout_fill)
        listOf(b.edit, b.save, b.cancel, b.about, b.reset, b.startFresh).forEach { it.minHeight = dpi(52) }
        buildXpRules()
        b.bottomNav.bind(this, Tab.PROFILE)

        b.header.bird.isClickable = true
        b.header.bird.isFocusable = true
        b.header.bird.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
        b.header.bird.setOnClickListener { hop() }
        b.relaxed.isChecked = store.relaxedMode
        b.relaxed.setOnCheckedChangeListener { _, checked -> store.relaxedMode = checked }
        b.sound.isChecked = store.soundOn
        b.sound.setOnCheckedChangeListener { _, checked -> store.soundOn = checked }
        b.edit.setOnClickListener { setEditing(true) }
        // Cancel throws the typed name away, so the next EDIT starts from the saved name again.
        b.cancel.setOnClickListener { b.fields.name.text?.clear(); setEditing(false) }
        b.save.setOnClickListener {
            val p = form.validate() ?: return@setOnClickListener
            UserRepository(AppDatabase.get(this)).updateName(store.currentUserId, p.name)
            setEditing(false)
            refresh()
            snack("Name saved")
        }
        b.reset.setOnClickListener {
            stickerDialog()
                .setTitle("Reset progress?")
                .setMessage("Scores, badges, streak, your checklist and Kenyalang's level will be cleared.")
                .setPositiveButton("Reset") { _, _ -> store.resetProgress(); refresh() }
                .setNegativeButton("Cancel", null)
                .showPixel(destructive = true)
        }
        // Log out: the next student logs in with their own account; this student's progress stays with theirs.
        b.startFresh.setOnClickListener { logOut() }
        b.about.setOnClickListener { showAbout() }
        setEditing(savedInstanceState?.getBoolean(KEY_EDITING) == true)
    }

    override fun onResume() {
        super.onResume()
        refresh()
        if (Motion.enabled(this) && bob == null) bob = Motion.bob(b.header.bird, dp(4f))
    }

    override fun onPause() {
        bob?.cancel(); bob = null
        b.header.bird.translationY = 0f
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_EDITING, b.fields.root.isVisible)
    }

    private fun setEditing(editing: Boolean) {
        b.info.isVisible = !editing
        b.edit.isVisible = !editing
        b.fields.root.isVisible = editing
        b.editButtons.isVisible = editing
        if (editing && b.fields.name.text.isNullOrEmpty()) store.currentUser()?.let { form.fill(Store.Profile(it.name)) }
    }

    private fun refresh() {
        val xp = store.xp
        val level = buddyLevel(xp)
        val stage = stage(level)
        val bests = store.bests()
        b.header.bird.pixelSprite(buddyDrawable(stage))
        b.header.bird.contentDescription = "Kenyalang the hornbill, ${stage.title}, level $level. Tap to say hi."
        b.header.hudLabel.text = stage.title.uppercase()
        b.header.hudCount.text = "LV $level"
        b.header.hudBar.filled = if (level >= MAX_LEVEL) 10 else xpIntoLevel(xp) / 10
        b.header.hudNote.text = if (level >= MAX_LEVEL) "Max level" else "${xpIntoLevel(xp)} / 100 XP to Level ${level + 1}"
        b.header.hud.contentDescription = "Kenyalang, ${stage.title}, level $level. ${b.header.hudNote.text}"
        buildGear(bests)

        val user = store.currentUser()
        b.info.removeAllViews()
        // Badges and streak are on the Badges tab; Profile lists the account: the name (editable) and the email.
        b.info.addView(infoRow("Name", user?.name.orEmpty()))
        b.info.addView(infoRow("Email", user?.email.orEmpty()))
    }

    private fun infoRow(label: String, value: String): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        minimumHeight = dpi(36)
        gravity = Gravity.CENTER_VERTICAL
        addView(TextView(context).apply {
            text = label.uppercase()
            pixelText(18f, R.color.muted)
        }, LinearLayout.LayoutParams(dpi(96), LinearLayout.LayoutParams.WRAP_CONTENT))
        addView(TextView(context).apply {
            text = value
            TextViewCompat.setTextAppearance(this, R.style.TextAppearance_ReadyMY_Body)
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
    }

    /** Gear tiles, three to a row; earned ones are white and bright, the rest grey and faded. */
    private fun buildGear(bests: Map<DisasterId, Int>) {
        b.gearSlots.removeAllViews()
        gear.chunked(3).forEach { rowItems ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; isBaselineAligned = false }
            rowItems.forEachIndexed { i, g ->
                row.addView(gearSlot(g, hasBadge(bests[g.disaster])), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (i > 0) marginStart = dpi(8)
                })
            }
            repeat(3 - rowItems.size) { row.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f).apply { marginStart = dpi(8) }) }
            b.gearSlots.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dpi(10) })
        }
    }

    private fun gearSlot(g: Gear, earned: Boolean): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        pixelBox(if (earned) R.color.surface else R.color.tile_empty)
        setPadding(dpi(6), dpi(10), dpi(6), dpi(14))
        minimumHeight = dpi(124) // same height whether or not the "<disaster> badge" line shows
        contentDescription = if (earned) "${g.name}, earned" else "${g.name}, not earned. Earn the ${g.disaster.title} badge."
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
        addView(ImageView(context).apply {
            setImageResource(g.image)
            alpha = if (earned) 1f else 0.3f
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }, LinearLayout.LayoutParams(dpi(44), dpi(44)))
        addView(TextView(context).apply {
            text = g.name.uppercase()
            gravity = Gravity.CENTER
            pixelText(16f, if (earned) R.color.ink else R.color.muted)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dpi(6) })
        if (!earned) addView(TextView(context).apply {
            text = "${g.disaster.title} badge"
            gravity = Gravity.CENTER
            TextViewCompat.setTextAppearance(this, R.style.TextAppearance_ReadyMY_Caption)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        })
    }

    private fun buildXpRules() {
        listOf(
            "Read a disaster guide to the end (once each)" to "+$XP_GUIDE",
            "Finish a round of cards" to "+$XP_CARD_ROUND",
            "Each right answer in a quiz" to "+$XP_PER_CORRECT",
            "Each mistake you fix in Practice mistakes" to "+$XP_PRACTICE_CORRECT",
            "First badge / first Mastered for a disaster" to "+$XP_BADGE / +$XP_MASTERED",
        ).forEach { (rule, xp) ->
            b.xpRules.addView(LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = dpi(32)
                addView(TextView(context).apply {
                    text = rule
                    TextViewCompat.setTextAppearance(this, R.style.TextAppearance_ReadyMY_Body)
                }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                addView(TextView(context).apply {
                    text = "$xp XP"
                    pixelText(17f)
                    pixelChip(R.color.highlight)
                    setPadding(dpi(6), dpi(4), dpi(6), dpi(2))
                }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dpi(8) })
            })
        }
    }

    private fun hop() {
        Toast.makeText(this, listOf("Stay safe!", "Ready for a quiz?", "You're doing great!").random(), Toast.LENGTH_SHORT).show()
        if (!Motion.enabled(this)) return
        bob?.cancel(); bob = null
        b.header.bird.animate().translationY(-dp(10f)).setDuration(125).withEndAction {
            b.header.bird.animate().translationY(0f).setDuration(125).withEndAction {
                if (bob == null && !isFinishing) bob = Motion.bob(b.header.bird, dp(4f))
            }.start()
        }.start()
    }

    private companion object {
        const val KEY_EDITING = "editing"
    }
}
