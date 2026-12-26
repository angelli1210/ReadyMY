package com.swe401.readymy.domain

import kotlin.math.min

// XP (experience points) the student earns: for finishing a guide, a flash-card round, each correct quiz or
// practice answer, a new badge and a mastered quiz. The level of Kenyalang, the hornbill mascot, goes up as
// XP grows, up to MAX_LEVEL.
const val XP_GUIDE = 20
const val XP_CARD_ROUND = 10
const val XP_PER_CORRECT = 5
const val XP_PRACTICE_CORRECT = 5
const val XP_BADGE = 50
const val XP_MASTERED = 50
const val MAX_LEVEL = 10

/** Growth stages of Kenyalang the hornbill, the app's Safety Buddy mascot, as his XP level rises. */
enum class Stage(val title: String, val tagline: String) {
    BABY("Baby", "Small but curious"),
    YOUTH("Youth", "Growing and energetic"),
    ADULT("Adult", "Confident and ready"),
    RANGER("Ranger", "Leading a safer tomorrow"),
}

/** Level 1 at 0 XP, then one more level for every 100 XP, up to [MAX_LEVEL]. */
fun buddyLevel(xp: Int): Int = min(MAX_LEVEL, 1 + xp / 100)

fun stage(level: Int): Stage = when {
    level <= 2 -> Stage.BABY
    level <= 5 -> Stage.YOUTH
    level <= 8 -> Stage.ADULT
    else -> Stage.RANGER
}

/** XP earned towards the next level (0 to 99). At the top level it returns 100 so the progress bar shows full. */
fun xpIntoLevel(xp: Int): Int = if (buddyLevel(xp) >= MAX_LEVEL) 100 else xp % 100

/**
 * The new Buddy level to celebrate, or null if [xp]'s level is not above [seen] (the last level shown).
 * [seen] = 0 means nothing is recorded yet, so nothing is celebrated.
 */
fun levelToCelebrate(seen: Int, xp: Int): Int? = buddyLevel(xp).takeIf { seen in 1 until it }

/** Kenyalang's next stage and the level that unlocks it, or null once he is a Ranger. */
fun nextStage(level: Int): Pair<Stage, Int>? =
    (level + 1..MAX_LEVEL).firstOrNull { stage(it) != stage(level) }?.let { stage(it) to it }

fun quizXp(score: Int, newBadge: Boolean, newlyMastered: Boolean): Int =
    score * XP_PER_CORRECT + (if (newBadge) XP_BADGE else 0) + (if (newlyMastered) XP_MASTERED else 0)
