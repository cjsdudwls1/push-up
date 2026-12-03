package com.pushuprpg.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.pushuprpg.app.ui.theme.AppColors
import com.pushuprpg.app.ui.theme.GameFont
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: Color,
    val size: Float,
    var spin: Float,
    val spinSpeed: Float,
    val lifeMs: Float,
    val gravity: Float,
    val text: String? = null,
) {
    var ageMs = 0f
}

/**
 * Bursts over the run: square shards that fly and fall, and floating "+1"s. Fed by [burst],
 * [confetti] and [float]; draws nothing while empty. Everything in pixels of the canvas, which
 * fills the screen.
 */
class FxField {
    private val particles = ArrayList<Particle>()
    private val rnd = Random(7)
    internal var frame by mutableLongStateOf(0L)

    private val palette = listOf(AppColors.Hype, AppColors.Hot, AppColors.Accent, Color.White)

    /** Shards out of [at] in every direction; more and faster with [power]. */
    fun burst(at: Offset, power: Float = 1f) {
        val n = (14 * power).toInt()
        repeat(n) {
            val a = rnd.nextFloat() * 2 * PI.toFloat()
            val v = (500f + rnd.nextFloat() * 900f) * power
            particles += Particle(
                at.x, at.y, cos(a) * v, sin(a) * v - 300f, palette[it % palette.size],
                size = 10f + rnd.nextFloat() * 14f, spin = rnd.nextFloat() * 90f, spinSpeed = rnd.nextFloat() * 720f - 360f,
                lifeMs = 700f + rnd.nextFloat() * 500f, gravity = 2600f,
            )
        }
    }

    /** Confetti falling from the top across [width]. */
    fun confetti(width: Float) {
        repeat(70) {
            particles += Particle(
                rnd.nextFloat() * width, -40f - rnd.nextFloat() * 300f, rnd.nextFloat() * 200f - 100f, 200f + rnd.nextFloat() * 400f,
                palette[it % palette.size], size = 12f + rnd.nextFloat() * 10f, spin = rnd.nextFloat() * 90f,
                spinSpeed = rnd.nextFloat() * 540f - 270f, lifeMs = 2600f, gravity = 300f,
            )
        }
    }

    /** A word rising from [at] and fading. */
    fun float(at: Offset, text: String, color: Color = AppColors.Hype) {
        particles += Particle(
            at.x + rnd.nextFloat() * 80f - 40f, at.y, 0f, -520f, color, 0f, 0f, 0f, lifeMs = 800f, gravity = 500f, text = text,
        )
    }

    internal fun step(dtMs: Float) {
        if (particles.isEmpty()) return
        val dt = dtMs / 1000f
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.ageMs += dtMs
            if (p.ageMs >= p.lifeMs) { it.remove(); continue }
            p.vy += p.gravity * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.spin += p.spinSpeed * dt
        }
        frame++
    }

    internal fun forEach(block: (x: Float, y: Float, color: Color, size: Float, spin: Float, alpha: Float, text: String?) -> Unit) {
        for (p in particles) {
            val alpha = (1f - p.ageMs / p.lifeMs).coerceIn(0f, 1f)
            block(p.x, p.y, p.color, p.size, p.spin, alpha, p.text)
        }
    }
}

@Composable
fun rememberFxField(): FxField = remember { FxField() }

/** Draws [field] and keeps it moving. */
@Composable
fun FxLayer(field: FxField, modifier: Modifier = Modifier) {
    LaunchedEffect(field) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) field.step(((now - last) / 1_000_000f).coerceAtMost(50f))
                last = now
            }
        }
    }
    val measurer = rememberTextMeasurer()
    val floatStyle = TextStyle(fontFamily = GameFont, fontSize = 40.sp)
    Canvas(modifier) {
        @Suppress("UNUSED_EXPRESSION") field.frame
        field.forEach { x, y, color, size, spin, alpha, text ->
            if (text != null) {
                drawText(measurer, text, Offset(x - 30f, y - 30f), style = floatStyle.copy(color = color.copy(alpha = alpha)))
            } else {
                rotate(spin, pivot = Offset(x, y)) {
                    drawRect(color.copy(alpha = alpha), topLeft = Offset(x - size / 2, y - size / 2), size = Size(size, size))
                }
            }
        }
    }
}
