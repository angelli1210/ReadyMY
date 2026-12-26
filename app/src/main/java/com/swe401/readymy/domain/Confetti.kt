package com.swe401.readymy.domain

/** Confetti moves in steps, not smoothly, so it reads as pixel art. */
const val CONFETTI_FPS = 14

/**
 * Positions of one confetti bit, one per step, starting at (0, 0) at the party popper's mouth; y points down.
 * Units follow [vx], [vy] and [gravity] (ConfettiView passes px). Drag and gravity make it arc up, then fall.
 */
fun sprayPath(vx: Float, vy: Float, steps: Int, gravity: Float = 900f): List<Pair<Float, Float>> {
    val dt = 1f / CONFETTI_FPS
    val drag = 0.86f
    var x = 0f; var y = 0f; var u = vx; var v = vy
    return List(steps) {
        (x to y).also {
            u *= drag; v = v * drag + gravity * dt
            x += u * dt; y += v * dt
        }
    }
}
