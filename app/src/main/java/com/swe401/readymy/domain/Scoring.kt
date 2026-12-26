package com.swe401.readymy.domain

import com.swe401.readymy.data.model.DisasterId
import kotlin.math.roundToInt

// A quiz has 5 questions. A best score of 4 or more earns that disaster's badge; 5 out of 5 means mastered.
const val QUIZ_LENGTH = 5
const val BADGE_THRESHOLD = 4

/**
 * Progress on one disaster's quiz, taken from the student's best score.
 * This is not the XP level of Kenyalang, the hornbill mascot, which is in Buddy.kt.
 */
enum class Level { NOT_STARTED, PRACTISING, BADGE, MASTERED }

fun level(best: Int?): Level = when {
    best == null -> Level.NOT_STARTED
    best >= QUIZ_LENGTH -> Level.MASTERED
    best >= BADGE_THRESHOLD -> Level.BADGE
    else -> Level.PRACTISING
}

fun hasBadge(best: Int?): Boolean = best != null && best >= BADGE_THRESHOLD

/**
 * Safety Champion award: the student has earned the badge for all five disasters.
 * Assignment brief, feature: Safety Champion Award System.
 */
fun isChampion(bests: Map<DisasterId, Int>): Boolean = DisasterId.values().all { hasBadge(bests[it]) }

fun mergeBest(old: Int?, new: Int): Int = maxOf(old ?: new, new)

fun newlyEarned(old: Int?, new: Int): Boolean = !hasBadge(old) && hasBadge(new)

/** The disaster to suggest next: the first one not yet mastered, or Haze when all five are mastered. */
fun continueTarget(bests: Map<DisasterId, Int>): DisasterId =
    DisasterId.values().firstOrNull { level(bests[it]) != Level.MASTERED } ?: DisasterId.HAZE

/**
 * Preparedness score from 0 to 100. 80% comes from the average best quiz score over the five disasters
 * (a quiz not taken yet counts as 0) and 20% from the share of go-bag items packed.
 * Assignment brief, feature: Preparedness Score Analysis.
 */
fun readiness(bests: Map<DisasterId, Int>, checked: Int, totalItems: Int): Int {
    val quizAvgPercent = DisasterId.values().map { (bests[it] ?: 0) * 100.0 / QUIZ_LENGTH }.average()
    val checklistPercent = if (totalItems == 0) 0.0 else checked * 100.0 / totalItems
    return (0.8 * quizAvgPercent + 0.2 * checklistPercent).roundToInt()
}
