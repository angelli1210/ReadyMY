package com.swe401.readymy.data.local

import androidx.room.TypeConverter
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.data.model.QuestionType
import com.swe401.readymy.data.model.Role
import java.time.LocalDate

/**
 * Room, Lecture 10: type converters. SQLite stores only numbers and text, so Room uses these to turn the app's
 * own types into a TEXT column and back.
 * The enums replace the old CHECK rules on disaster, type and role: disaster and type store the enum's name,
 * role stores Role.dbValue ('user' or 'admin'), so no other value can be stored.
 */
class Converters {

    @TypeConverter fun disasterToText(disaster: DisasterId): String = disaster.name
    @TypeConverter fun textToDisaster(text: String): DisasterId = DisasterId.valueOf(text)

    @TypeConverter fun typeToText(type: QuestionType): String = type.name
    @TypeConverter fun textToType(text: String): QuestionType = QuestionType.valueOf(text)

    // Stored as 'user' or 'admin', the same text the old table used.
    @TypeConverter fun roleToText(role: Role): String = role.dbValue
    @TypeConverter fun textToRole(text: String): Role = Role.values().first { it.dbValue == text }

    // Lesson bullets and question options: one item per line in one TEXT column, blank lines dropped.
    @TypeConverter fun listToText(items: List<String>): String = items.joinToString(ReadyMyContract.LINE)
    @TypeConverter fun textToList(text: String): List<String> = text.split(ReadyMyContract.LINE).filter { it.isNotEmpty() }

    // A quiz day as ISO text, e.g. 2026-12-03.
    @TypeConverter fun dateToText(day: LocalDate): String = day.toString()
    @TypeConverter fun textToDate(text: String): LocalDate = LocalDate.parse(text)
}
