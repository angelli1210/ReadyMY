package com.swe401.readymy.ui.common
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PointF
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.core.animation.doOnEnd
import com.swe401.readymy.R
import com.swe401.readymy.domain.CONFETTI_FPS
import com.swe401.readymy.domain.sprayPath
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pixel confetti that moves in steps ([CONFETTI_FPS] a second) so it reads as pixel art.
 * [burst] rains bits when the go-bag is fully packed; [fanfare] fires bits and streamers from the level-up
 * poppers, plus dust and sparkles behind the new sprite of Kenyalang, the hornbill mascot, when his stage changes.
 */
class ConfettiView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    /** A popper's mouth in this view's coordinates, and the way it fires (degrees: 0 is right, -90 is up). */
    class Mouth(val x: Float, val y: Float, val degrees: Float)

    private class Rain(val x: Float, val y0: Float, val size: Float, val tall: Boolean, val colour: Int, val drift: Float, val spin: Float, val speed: Float)
    private class Shot(val mouth: Mouth, val path: List<Pair<Float, Float>>, val size: Float, val tall: Boolean, val colour: Int, val spin: Float, val streamer: Boolean)

    private val rain = mutableListOf<Rain>()
    private val shots = mutableListOf<Shot>()
    private var mouths = emptyList<Mouth>()
    private var popPoint: PointF? = null
    private var rainStep = 0
    private var fireStep = 0
    private var popStep = 0
    private var step = -1
    private var anim: ValueAnimator? = null
    private val paint = Paint()
    private val ink = context.color(R.color.ink)
    private val yellow = context.color(R.color.highlight)
    private val stroke = dp(2f)
    private val glow = PixelCircleDrawable(yellow)
    private val puffRing = PixelCircleDrawable(ink)
    private val puff = PixelCircleDrawable(Color.WHITE)
    private val colours = intArrayOf(0xFFFFD21F.toInt(), 0xFFE05A00.toInt(), 0xFF5CCB7C.toInt(), 0xFF1E7BF2.toInt(), 0xFFFFFFFF.toInt(), 0xFFD7262E.toInt())

    fun burst(onDone: () -> Unit) = play(48, 0, emptyList(), 0, null, 0, onDone)

    /**
     * [mouths] fire at [fireAtMs] and the rain starts at [rainAtMs]. [popAt] bursts at [popAtMs]; it is null
     * unless Kenyalang's stage changed.
     */
    fun fanfare(mouths: List<Mouth>, fireAtMs: Long, rainAtMs: Long, popAt: PointF?, popAtMs: Long, onDone: () -> Unit) =
        play(30, rainAtMs, mouths, fireAtMs, popAt, popAtMs, onDone)

    private fun play(rainCount: Int, rainAtMs: Long, mouths: List<Mouth>, fireAtMs: Long, popAt: PointF?, popAtMs: Long, onDone: () -> Unit) {
        anim?.cancel()
        val rnd = Random(System.nanoTime())
        // The view is GONE until now, so measure against the parent (its own width is still 0).
        val w = (parent as? View)?.width?.takeIf { it > 0 } ?: resources.displayMetrics.widthPixels
        rain.clear()
        repeat(rainCount) { i ->
            rain += Rain(
                x = rnd.nextFloat() * w,
                y0 = -dp(20f) - rnd.nextFloat() * dp(60f),
                size = dp(6f + (i % 3) * 3f),
                tall = i % 4 == 0,
                colour = colours[i % colours.size],
                drift = (if (i % 2 == 0) 1 else -1) * dp(40f) * rnd.nextFloat(),
                spin = (if (i % 2 == 0) 1 else -1) * (360f + rnd.nextFloat() * 360f),
                speed = 1f + rnd.nextFloat() * 0.5f, // every bit gets all the way down before the end
            )
        }
        shots.clear()
        val density = resources.displayMetrics.density
        for (m in mouths) repeat(SHOTS_PER_POPPER) { i ->
            val streamer = i >= SHOTS_PER_POPPER - 3
            val a = Math.toRadians((m.degrees - 30f + rnd.nextFloat() * 60f).toDouble())
            val speed = (300f + rnd.nextFloat() * 300f) * (if (streamer) 0.8f else 1f) * density
            shots += Shot(
                mouth = m,
                path = sprayPath((cos(a) * speed).toFloat(), (sin(a) * speed).toFloat(), SHOT_STEPS, gravity = 900f * density),
                size = dp(6f + (i % 3) * 3f),
                tall = i % 4 == 0,
                colour = colours[i % (if (streamer) 4 else colours.size)], // streamers: yellow, orange, green or blue
                spin = (if (i % 2 == 0) 1 else -1) * (300f + rnd.nextFloat() * 400f),
                streamer = streamer,
            )
        }
        this.mouths = mouths
        popPoint = popAt
        rainStep = steps(rainAtMs); fireStep = steps(fireAtMs); popStep = steps(popAtMs)
        val last = maxOf(rainStep + RAIN_STEPS, if (mouths.isEmpty()) 0 else fireStep + SHOT_STEPS, if (popAt == null) 0 else popStep + POP_STEPS)
        step = -1
        visibility = VISIBLE
        anim = ValueAnimator.ofInt(0, last).apply {
            duration = last * 1000L / CONFETTI_FPS
            interpolator = LinearInterpolator()
            addUpdateListener {
                val s = it.animatedValue as Int
                if (s != step) { step = s; invalidate() }
            }
            doOnEnd { visibility = GONE; onDone() }
            start()
        }
    }

    private fun steps(ms: Long) = (ms * CONFETTI_FPS / 1000).toInt()

    override fun onDetachedFromWindow() {
        anim?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        popPoint?.let { drawPop(canvas, it, step - popStep) }
        drawShots(canvas, step - fireStep)
        drawRain(canvas, step - rainStep)
        drawPuffs(canvas, step - fireStep)
    }

    private fun drawRain(canvas: Canvas, k: Int) {
        if (k < 0) return
        for (b in rain) {
            val p = k / RAIN_STEPS.toFloat() * b.speed
            if (p >= 1f) continue // fallen out of the bottom
            drawBit(canvas, b.x + p * b.drift, b.y0 + p * (height + dp(80f)), b.size, b.tall, b.colour, p * b.spin)
        }
    }

    private fun drawShots(canvas: Canvas, k: Int) {
        if (k < 0) return
        for (s in shots) {
            if (k >= s.path.size) continue
            val x = s.mouth.x + s.path[k].first
            val y = s.mouth.y + s.path[k].second
            if (y > height + dp(40f)) continue
            // Streamers never turn, so they stay on the pixel grid; they flutter by flipping every other step.
            if (s.streamer) drawCells(canvas, RIBBON, RIBBON_LINE, x, y, dp(3f), mirror = (k / 2) % 2 == 1) { s.colour }
            else drawBit(canvas, x, y, s.size, s.tall, s.colour, k * s.spin / CONFETTI_FPS)
        }
    }

    // The firing puff: a white pixel ball with an ink ring just ahead of each mouth, for two steps.
    private fun drawPuffs(canvas: Canvas, k: Int) {
        if (k !in 0..1) return
        val r = dp(12f) * (if (k == 0) .7f else 1f)
        for (m in mouths) {
            val a = Math.toRadians(m.degrees.toDouble())
            val cx = m.x + cos(a).toFloat() * dp(12f)
            val cy = m.y + sin(a).toFloat() * dp(12f)
            puffRing.setBounds((cx - r - stroke).toInt(), (cy - r - stroke).toInt(), (cx + r + stroke).toInt(), (cy + r + stroke).toInt())
            puffRing.draw(canvas)
            puff.setBounds((cx - r).toInt(), (cy - r).toInt(), (cx + r).toInt(), (cy + r).toInt())
            puff.draw(canvas)
        }
    }

    // Stage change only: a short yellow glow, 12 dust bits flying out and 7 sparkles, all behind the new sprite.
    private fun drawPop(canvas: Canvas, at: PointF, k: Int) {
        if (k !in 0 until POP_STEPS) return
        // Hand-tuned step tables; step 0 is left empty for LevelUpDialog's white poof.
        val glowAlpha = when (k) { in 1..4 -> 115; 5, 6 -> 90; in 7..9 -> 50; else -> 0 }
        if (glowAlpha > 0) {
            val r = dp(80f) * (if (k <= 4) .9f else 1f)
            glow.alpha = glowAlpha
            glow.setBounds((at.x - r).toInt(), (at.y - r).toInt(), (at.x + r).toInt(), (at.y + r).toInt())
            glow.draw(canvas)
        }
        val dust = when (k) { 1, 2 -> .25f to 1f; in 3..5 -> .55f to 1f; in 6..8 -> .8f to .75f; 9, 10 -> 1f to .5f; else -> null }
        dust?.let { (out, scale) ->
            repeat(12) { i ->
                val a = Math.toRadians(i * 30.0 + 15)
                val x = at.x + cos(a).toFloat() * dp(100f) * out
                val y = at.y + sin(a).toFloat() * dp(80f) * out
                val h = dp(if (i % 2 == 0) 4f else 6f) * scale
                paint.color = ink
                canvas.drawRect(x - h - stroke, y - h - stroke, x + h + stroke, y + h + stroke, paint)
                paint.color = DUST
                canvas.drawRect(x - h, y - h, x + h, y + h, paint)
            }
        }
        SPARKS.forEachIndexed { i, (ox, oy) ->
            val scale = when (k - SPARK_DELAY[i]) { in 2..4 -> .67f; in 5..7 -> 1.33f; in 8..11 -> 1f; 12, 13 -> .67f; else -> 0f }
            if (scale > 0f) drawCells(canvas, STAR, STAR_LINE, at.x + dp(ox), at.y + dp(oy), dp(3f) * scale, mirror = false) { if (it == 0) Color.WHITE else yellow }
        }
    }

    private fun drawBit(canvas: Canvas, x: Float, y: Float, size: Float, tall: Boolean, colour: Int, degrees: Float) {
        val h = if (tall) size * 2 else size
        canvas.save()
        canvas.rotate(degrees, x, y)
        paint.color = ink
        canvas.drawRect(x - size / 2 - stroke, y - h / 2 - stroke, x + size / 2 + stroke, y + h / 2 + stroke, paint)
        paint.color = colour
        canvas.drawRect(x - size / 2, y - h / 2, x + size / 2, y + h / 2, paint)
        canvas.restore()
    }

    /** A little pixel sprite: its [cells] (coloured by index) inside a one-cell ink [line], centred on [x], [y]. */
    private fun drawCells(canvas: Canvas, cells: List<Pair<Int, Int>>, line: List<Pair<Int, Int>>, x: Float, y: Float, cell: Float, mirror: Boolean, colour: (Int) -> Int) {
        val minX = line.minOf { it.first }; val maxX = line.maxOf { it.first }
        val minY = line.minOf { it.second }; val maxY = line.maxOf { it.second }
        val left = x - (maxX - minX + 1) * cell / 2
        val top = y - (maxY - minY + 1) * cell / 2
        fun rect(cx: Int, cy: Int) {
            val col = if (mirror) maxX - cx else cx - minX
            canvas.drawRect(left + col * cell, top + (cy - minY) * cell, left + (col + 1) * cell, top + (cy - minY + 1) * cell, paint)
        }
        paint.color = ink
        line.forEach { (cx, cy) -> rect(cx, cy) }
        cells.forEachIndexed { i, (cx, cy) -> paint.color = colour(i); rect(cx, cy) }
    }

    private companion object {
        const val RAIN_STEPS = 34
        const val SHOT_STEPS = 40
        const val POP_STEPS = 17
        const val SHOTS_PER_POPPER = 17 // 14 bits and 3 streamers
        const val DUST = 0xFFF4F8FF.toInt()
        val RIBBON = listOf(0 to 0, 1 to 1, 1 to 2, 0 to 3, 0 to 4, 1 to 5) // a wavy streamer
        val STAR = listOf(1 to 1, 1 to 0, 0 to 1, 2 to 1, 1 to 2) // white centre, then four yellow arms
        val RIBBON_LINE = ring(RIBBON)
        val STAR_LINE = ring(STAR)
        val SPARKS = listOf(-88f to -70f, 84f to -90f, -104f to 10f, 70f to 30f, -40f to -128f, 40f to -130f, -20f to 74f)
        val SPARK_DELAY = intArrayOf(0, 1, 2, 1, 2, 3, 1) // steps, so they do not all blink together

        fun ring(cells: List<Pair<Int, Int>>) =
            cells.flatMap { (x, y) -> listOf(x + 1 to y, x - 1 to y, x to y + 1, x to y - 1) }.distinct() - cells.toSet()
    }
}
