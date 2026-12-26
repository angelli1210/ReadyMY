package com.swe401.readymy.domain

import com.swe401.readymy.data.model.ChecklistItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GoBagTest {

    private val items = listOf(ChecklistItem("a", "A", null), ChecklistItem("b", "B", null), ChecklistItem("c", "C", null))

    @Test fun next_item_is_the_first_unpacked_in_list_order() {
        assertEquals("b", nextToPack(items, setOf("a", "c"))?.id)
    }

    @Test fun no_next_item_when_everything_is_packed() {
        assertNull(nextToPack(items, setOf("a", "b", "c")))
    }

    @Test fun ids_no_longer_in_the_list_do_not_count_as_packed() {
        assertEquals(1, packedCount(items, setOf("a", "old_item")))
    }

    @Test fun sky_follows_the_time_of_day() {
        assertEquals(TimeOfDay.EVENING, timeOfDay(4))
        assertEquals(TimeOfDay.MORNING, timeOfDay(5))
        assertEquals(TimeOfDay.MORNING, timeOfDay(10))
        assertEquals(TimeOfDay.NOON, timeOfDay(11))
        assertEquals(TimeOfDay.NOON, timeOfDay(16))
        assertEquals(TimeOfDay.EVENING, timeOfDay(17))
        assertEquals(TimeOfDay.EVENING, timeOfDay(23))
    }
}
