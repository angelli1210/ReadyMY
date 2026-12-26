package com.swe401.readymy.data.model

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import com.swe401.readymy.R

/**
 * The five disaster categories the student can choose from, each with its title, colour, icon and header photo.
 * Assignment brief, feature: Disaster Category Selection.
 */
enum class DisasterId(
    val title: String,
    @ColorRes val color: Int,
    @DrawableRes val icon: Int,
    @DrawableRes val heroPhoto: Int,
) {
    HAZE("Haze", R.color.disaster_haze, R.drawable.ic_foggy, R.drawable.photo_hero_haze),
    FLOOD("Flood", R.color.disaster_flood, R.drawable.ic_flood, R.drawable.photo_hero_flood),
    LANDSLIDE("Landslide", R.color.disaster_landslide, R.drawable.ic_landslide, R.drawable.photo_hero_landslide),
    FIRE("Fire", R.color.disaster_fire, R.drawable.ic_local_fire_department, R.drawable.photo_hero_fire),
    EARTHQUAKE("Earthquake", R.color.disaster_earthquake, R.drawable.ic_earthquake, R.drawable.photo_hero_earthquake),
}

enum class Difficulty { EASY, MEDIUM, HARD }

/** The three kinds of quiz question. [seconds] is the time limit for answering one question of that kind. */
enum class QuestionType(val seconds: Int) { TRUE_FALSE(15), MULTIPLE_CHOICE(20), SCENARIO(30) }

data class Question(
    val id: String,
    val disaster: DisasterId,
    val difficulty: Difficulty,
    val type: QuestionType,
    val text: String,
    val options: List<String>,
    val answerIndex: Int,
    val explanation: String,
)

data class GuideSection(val heading: String, val bullets: List<String>, @DrawableRes val photo: Int?)

/** The two account roles. [dbValue] is the text stored in the users.role column. */
enum class Role(val dbValue: String) { USER("user"), ADMIN("admin") }

/** One row of the users table, without the password hash and salt: the screens never need them. */
data class User(val id: Long, val name: String, val email: String, val role: Role)

/** One row of the lessons table: a guide section. [photo] is null for lessons an admin added. */
data class Lesson(
    val id: Long,
    val disaster: DisasterId,
    val heading: String,
    val bullets: List<String>,
    @DrawableRes val photo: Int?,
)

/** One row of the practice_questions table: a question a student wrote for themselves. */
data class PracticeQuestion(
    val id: Long,
    val userId: Long,
    val disaster: DisasterId,
    val type: QuestionType,
    val text: String,
    val options: List<String>,
    val answerIndex: Int,
    val explanation: String,
)

data class Video(val title: String, val source: String, val duration: String, val url: String)

enum class NearbyPlace(val label: String, val query: String) {
    EVACUATION("Evacuation centre", "evacuation centre"),
    SUPERMARKET("Supermarket", "supermarket"),
    CONVENIENCE("Convenience store", "convenience store"),
    HARDWARE("Hardware store", "hardware store"),
    HOSPITAL("Hospital", "hospital"),
    PHARMACY("Pharmacy", "pharmacy"),
}

data class ChecklistItem(val id: String, val label: String, val buyAt: NearbyPlace?)

data class OfficialLink(val title: String, val url: String)

data class Tip(val text: String, val videoUrl: String?)

data class PhotoCredit(@DrawableRes val photo: Int, val author: String, val licence: String, val sourceUrl: String)
