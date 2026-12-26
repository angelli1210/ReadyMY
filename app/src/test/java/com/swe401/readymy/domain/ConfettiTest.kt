package com.swe401.readymy.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class ConfettiTest {
    @Test fun spray_arcs_up_then_falls_out_of_the_scene() {
        val a = Math.toRadians(-60.0) // the left popper fires up and to the right
        val path = sprayPath((cos(a) * 450).toFloat(), (sin(a) * 450).toFloat(), steps = 40)
        assertEquals(40, path.size)
        assertEquals(0f to 0f, path.first()) // starts at the popper's mouth
        assertTrue(path.minOf { it.second } < -20f) // rises first
        assertTrue(path.last().second > 400f) // then falls below a 400 dp scene within 40 steps (under 3 s)
        assertTrue(path.zipWithNext().all { (p, q) -> q.first >= p.first }) // never drifts back toward the popper
    }
}
