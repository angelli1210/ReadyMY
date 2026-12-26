package com.swe401.readymy.data.local

import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.data.model.QuestionType
import com.swe401.readymy.data.model.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDate

/** The Room type converters: each value goes into its TEXT column and comes back unchanged. */
class ConvertersTest {

    private val c = Converters()

    @Test fun every_enum_value_round_trips() {
        DisasterId.values().forEach { assertEquals(it, c.textToDisaster(c.disasterToText(it))) }
        QuestionType.values().forEach { assertEquals(it, c.textToType(c.typeToText(it))) }
        Role.values().forEach { assertEquals(it, c.textToRole(c.roleToText(it))) }
    }

    @Test fun role_is_stored_as_the_old_column_text() {
        assertEquals("user", c.roleToText(Role.USER))
        assertEquals("admin", c.roleToText(Role.ADMIN))
    }

    // These replace the old CHECK rules: a value outside the enum cannot be read back as one.
    @Test fun unknown_text_is_refused() {
        assertThrows(IllegalArgumentException::class.java) { c.textToDisaster("TSUNAMI") }
        assertThrows(IllegalArgumentException::class.java) { c.textToType("ESSAY") }
        assertThrows(NoSuchElementException::class.java) { c.textToRole("teacher") }
    }

    @Test fun list_is_one_item_per_line_and_blank_lines_are_dropped() {
        val items = listOf("Close all windows", "Keep a mask ready")
        assertEquals("Close all windows\nKeep a mask ready", c.listToText(items))
        assertEquals(items, c.textToList(c.listToText(items)))
        assertEquals(listOf("a", "b"), c.textToList("a\n\nb\n"))
        assertEquals(emptyList<String>(), c.textToList(""))
    }

    @Test fun date_is_stored_as_iso_text() {
        val day = LocalDate.of(2026, 12, 3)
        assertEquals("2026-12-03", c.dateToText(day))
        assertEquals(day, c.textToDate("2026-12-03"))
    }
}
