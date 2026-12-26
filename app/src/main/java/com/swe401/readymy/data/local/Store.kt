package com.swe401.readymy.data.local

import android.content.Context
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.data.model.User
import com.swe401.readymy.data.repository.QuizResultRepository
import com.swe401.readymy.data.repository.UserRepository
import com.swe401.readymy.domain.newlyEarned
import java.time.LocalDate

/**
 * What the app remembers. Best quiz scores and quiz days are rows in the quiz_results table (through
 * QuizResultRepository). XP, guides read, packed go-bag items and the level last shown are saved with
 * SharedPreferences under keys for the logged-in user (u3_xp for user 3). The settings and the Welcome back
 * day are saved for the whole phone; names and emails live in the users table.
 */
class Store(context: Context) {
    data class Profile(val name: String)

    private val prefs = context.applicationContext.getSharedPreferences("readymy", Context.MODE_PRIVATE)
    private val results = QuizResultRepository(AppDatabase.get(context))
    private val users = UserRepository(AppDatabase.get(context))

    // The day recordQuizDay was given, stored with the next saveScore row.
    private var quizDay: LocalDate? = null

    /** The logged-in user's id from the users table; -1 when nobody is logged in. */
    var currentUserId: Long
        get() = prefs.getLong(K_USER_ID, NO_USER)
        set(value) { prefs.edit().putLong(K_USER_ID, value).apply() }

    /** The logged-in user's row, or null when nobody is logged in or the admin deleted the account. */
    fun currentUser(): User? = if (currentUserId == NO_USER) null else users.readUser(currentUserId)

    /** Log out: forget who is logged in. Their progress stays under their own u<id>_ keys and rows. */
    fun logOut() { currentUserId = NO_USER }

    /** Day the Welcome back screen last showed, so it appears at most once a day. */
    var welcomedOn: LocalDate?
        get() = prefs.getString(K_WELCOMED, null)?.let(LocalDate::parse)
        set(value) { prefs.edit().putString(K_WELCOMED, value?.toString()).apply() }

    /** The logged-in user's best score for this disaster, or null before their first quiz on it. */
    fun best(d: DisasterId): Int? = bests()[d]

    /** The logged-in user's best score for each disaster they have taken a quiz on. */
    fun bests(): Map<DisasterId, Int> = results.bestScores(currentUserId)

    /**
     * Saves this quiz as a new quiz_results row; the best score is worked out from all the rows.
     * Returns true when this score earns the badge for the first time; false when nothing was saved
     * (nobody logged in, or the insert failed), so no badge bonus is given for a score that is not kept.
     */
    fun saveScore(d: DisasterId, score: Int): Boolean {
        val day = quizDay ?: LocalDate.now()
        quizDay = null
        val old = best(d)
        if (results.insertResult(currentUserId, d, score, day) == -1L) return false
        return newlyEarned(old, score)
    }

    // Sets are copied into a new HashSet because Android does not allow the set returned by
    // getStringSet to be changed.
    var checkedItems: Set<String>
        get() = HashSet(prefs.getStringSet(key(K_CHECKED), emptySet()).orEmpty())
        set(value) { prefs.edit().putStringSet(key(K_CHECKED), HashSet(value)).apply() }

    /** Remembers the day of the quiz being finished; the next saveScore stores its row with this day. */
    fun recordQuizDay(day: LocalDate) { quizDay = day }

    /** The days on which the logged-in user finished a quiz (for the streak). */
    fun quizDays(): Set<LocalDate> = results.quizDays(currentUserId)

    var relaxedMode: Boolean
        get() = prefs.getBoolean(K_RELAXED, false)
        set(value) { prefs.edit().putBoolean(K_RELAXED, value).apply() }

    /** Sound effects and quiz music (Profile switch); on until the student turns them off. */
    var soundOn: Boolean
        get() = prefs.getBoolean(K_SOUND, true)
        set(value) { prefs.edit().putBoolean(K_SOUND, value).apply() }

    var seenHowItWorks: Boolean
        get() = prefs.getBoolean(K_SEEN_HOW, false)
        set(value) { prefs.edit().putBoolean(K_SEEN_HOW, value).apply() }

    val xp: Int get() = prefs.getInt(key(K_XP), 0)

    fun addXp(n: Int) { prefs.edit().putInt(key(K_XP), xp + n).apply() }

    /** Highest mascot level already celebrated (0 = not recorded yet), so each level-up shows once. */
    var levelSeen: Int
        get() = prefs.getInt(key(K_LEVEL_SEEN), 0)
        set(value) { prefs.edit().putInt(key(K_LEVEL_SEEN), value).apply() }

    fun markGuideRead(d: DisasterId): Boolean {
        val read = HashSet(prefs.getStringSet(key(K_GUIDES), emptySet()).orEmpty())
        if (!read.add(d.name)) return false
        prefs.edit().putStringSet(key(K_GUIDES), read).apply()
        return true
    }

    /** Clears the logged-in user's scores, quiz days, go-bag, XP, guides read and level seen. */
    fun resetProgress() {
        results.deleteResults(currentUserId)
        clearUser(currentUserId)
    }

    /** Removes the saved progress keys of user [id]; the admin's delete calls it after the users row is gone. */
    fun clearUser(id: Long) {
        prefs.edit().apply { PER_USER_KEYS.forEach { remove(key(it, id)) } }.apply()
    }

    // "u3_xp" for user 3, so each account on the phone keeps its own progress.
    private fun key(name: String, id: Long = currentUserId) = "u${id}_$name"

    companion object {
        /** currentUserId when nobody is logged in. */
        const val NO_USER = -1L
        private const val K_USER_ID = "current_user_id"
        private const val K_WELCOMED = "welcomed_on"
        private const val K_CHECKED = "checked_items"
        private const val K_RELAXED = "relaxed_mode"
        private const val K_SOUND = "sound_on"
        private const val K_SEEN_HOW = "seen_how_it_works"
        private const val K_XP = "xp"
        private const val K_GUIDES = "guides_read"
        private const val K_LEVEL_SEEN = "level_seen"
        private val PER_USER_KEYS = listOf(K_CHECKED, K_XP, K_GUIDES, K_LEVEL_SEEN)
    }
}
