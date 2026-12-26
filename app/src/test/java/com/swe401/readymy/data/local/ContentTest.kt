package com.swe401.readymy.data.local

import com.swe401.readymy.data.model.Difficulty
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.data.model.QuestionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentTest {
    @Test fun every_disaster_has_8_questions_3_3_2() {
        DisasterId.values().forEach { d ->
            val qs = Content.questions.filter { it.disaster == d }
            assertEquals(8, qs.size)
            assertEquals(3, qs.count { it.difficulty == Difficulty.EASY })
            assertEquals(3, qs.count { it.difficulty == Difficulty.MEDIUM })
            assertEquals(2, qs.count { it.difficulty == Difficulty.HARD })
        }
    }

    // The lessons table is seeded from these 15 sections, and bullets are stored one per line.
    @Test fun guide_seed_is_15_sections_with_one_line_bullets() {
        assertEquals(15, Content.guides.values.flatten().size)
        assertTrue(Content.guides.values.flatten().flatMap { it.bullets }.none { "\n" in it })
    }

    @Test fun questions_are_well_formed() {
        Content.questions.forEach { q ->
            val n = if (q.type == QuestionType.TRUE_FALSE) 2 else 4
            assertEquals(q.id, n, q.options.size)
            assertTrue(q.id, q.answerIndex in q.options.indices)
            assertTrue(q.id, q.explanation.isNotBlank())
        }
        assertEquals(Content.questions.size, Content.questions.map { it.id }.toSet().size)
    }

    private val allText = Content.questions.flatMap { listOf(it.text, it.explanation) + it.options } +
        Content.guides.values.flatten().flatMap { it.bullets + it.heading } +
        Content.tips.map { it.text } + Content.videos.values.flatten().map { it.title } + Content.EMERGENCY_NOTE

    @Test fun videos_come_from_malaysian_official_channels() {
        val foreign = setOf("World Health Organization (WHO)", "National Weather Service (NWS)", "USGS", "American Red Cross", "FEMA")
        assertTrue(Content.videos.values.flatten().none { it.source in foreign })
        val urls = Content.videos.values.flatten().map { it.url }.toSet()
        assertTrue(Content.tips.mapNotNull { it.videoUrl }.all { it in urls })
    }

    @Test fun no_us_emergency_number() { assertTrue(allText.none { "911" in it }) }

    @Test fun metric_units_only() {
        assertTrue(allText.none { Regex("""\b(inch|inches|feet|foot|ft)\b""", RegexOption.IGNORE_CASE).containsMatchIn(it) })
    }

    @Test fun every_disaster_has_guide_and_video() {
        DisasterId.values().forEach { d ->
            assertTrue(Content.guides[d].orEmpty().isNotEmpty())
            assertTrue(Content.videos[d].orEmpty().isNotEmpty())
        }
    }

    @Test fun every_used_photo_has_a_credit() {
        val used = DisasterId.values().map { it.heroPhoto } +
            Content.guides.values.flatten().mapNotNull { it.photo }
        val credited = Content.photoCredits.map { it.photo }.toSet()
        assertTrue(used.all { it in credited })
    }

    @Test fun checklist_has_12_unique_items() {
        assertEquals(12, Content.checklist.size)
        assertEquals(12, Content.checklist.map { it.id }.toSet().size)
    }
}
