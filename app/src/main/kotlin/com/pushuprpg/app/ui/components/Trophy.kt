package com.pushuprpg.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import com.pushuprpg.core.ranking.TrophyTier
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** A metal: shadow, body, light, and the glint. */
private class Metal(val dark: Color, val mid: Color, val light: Color, val hi: Color)

private val GOLD = Metal(Color(0xFF7A4A00), Color(0xFFD89A1A), Color(0xFFFFD34D), Color(0xFFFFF6C2))
private val SILVER = Metal(Color(0xFF4A5260), Color(0xFF9AA4B2), Color(0xFFDDE3EA), Color(0xFFFFFFFF))
private val BRONZE = Metal(Color(0xFF4E2A12), Color(0xFFA8622E), Color(0xFFE09A62), Color(0xFFFFD7B0))
private val CRYSTAL = Metal(Color(0xFF0B4F66), Color(0xFF1FA3C9), Color(0xFF7FE3FF), Color(0xFFE6FBFF))

/** Everyone outside the top ten gets a metal of their own colour, from their id. */
private fun ownMetal(seed: Int): Metal {
    val hue = (abs(seed) % 360).toFloat()
    return Metal(
        Color.hsv(hue, 0.70f, 0.30f),
        Color.hsv(hue, 0.60f, 0.65f),
        Color.hsv(hue, 0.45f, 0.92f),
        Color.hsv(hue, 0.12f, 1f),
    )
}

/**
 * A trophy turning round and round, for a player's page. The first place gets gold with rays,
 * sparkles and a floating gem; second and third silver and bronze; the rest of the top ten a
 * crystal; everyone else a cup in a colour of their own.
 *
 * The cup is drawn as a body of revolution: its outline does not change as it turns, so the turn
 * shows in what is on it — the flutes and the star sweep across and round the back, and the handles
 * swing in front of the cup and behind it.
 */
@Composable
fun Trophy(tier: TrophyTier, seed: Int, modifier: Modifier = Modifier) {
    val spinMs = if (tier == TrophyTier.GOLD) 3_200 else 5_000
    val transition = rememberInfiniteTransition(label = "trophy")
    val angle by transition.animateFloat(
        0f, (2 * PI).toFloat(),
        infiniteRepeatable(tween(spinMs, easing = LinearEasing)),
        label = "spin",
    )
    val time by transition.animateFloat(
        0f, 60f,
        infiniteRepeatable(tween(60_000, easing = LinearEasing), RepeatMode.Restart),
        label = "time",
    )
    val metal = when (tier) {
        TrophyTier.GOLD -> GOLD
        TrophyTier.SILVER -> SILVER
        TrophyTier.BRONZE -> BRONZE
        TrophyTier.TOP10 -> CRYSTAL
        TrophyTier.PLAIN -> ownMetal(seed)
    }
    Canvas(modifier) {
        val u = size.minDimension / 100f
        val ox = (size.width - 100f * u) / 2f
        val oy = (size.height - 100f * u) / 2f
        fun p(x: Float, y: Float) = Offset(ox + x * u, oy + y * u)

        // Behind it all: the glory, by tier.
        val glowAlpha = when (tier) {
            TrophyTier.GOLD -> 0.55f
            TrophyTier.SILVER, TrophyTier.BRONZE -> 0.35f
            TrophyTier.TOP10 -> 0.25f
            TrophyTier.PLAIN -> 0.12f
        } * (0.85f + 0.15f * sin(time * 2.4f))
        drawCircle(
            brush = Brush.radialGradient(
                listOf(metal.light.copy(alpha = glowAlpha), Color.Transparent),
                center = p(50f, 42f),
                radius = 52f * u,
            ),
            radius = 52f * u,
            center = p(50f, 42f),
        )
        if (tier == TrophyTier.GOLD) drawRays(p(50f, 40f), 70f * u, time * 18f, metal.hi)

        drawBase(::p, u, metal, tier)
        drawStem(::p, u, metal)

        // The handles sit a quarter turn either side of the star.
        val handles = listOf(angle + (PI / 2).toFloat(), angle + (3 * PI / 2).toFloat())
        handles.filter { cos(it) < 0f }.forEach { drawHandle(::p, u, it, metal) }
        drawCup(::p, u, angle, metal, tier)
        handles.filter { cos(it) >= 0f }.forEach { drawHandle(::p, u, it, metal) }

        if (tier == TrophyTier.GOLD) {
            // A gem floating over the cup, turning with it.
            val bob = sin(time * 2f) * 2f
            drawGem(p(50f, 7f + bob), 6f * u, angle, Color(0xFFFF4D6D), Color(0xFFFFC2CF))
        }
        val sparkles = when (tier) {
            TrophyTier.GOLD -> 14
            TrophyTier.SILVER -> 7
            TrophyTier.BRONZE -> 5
            TrophyTier.TOP10 -> 3
            TrophyTier.PLAIN -> 0
        }
        val rnd = Random(seed)
        repeat(sparkles) {
            val at = p(8f + rnd.nextFloat() * 84f, 4f + rnd.nextFloat() * 70f)
            val twinkle = sin(time * (2f + rnd.nextFloat() * 3f) + rnd.nextFloat() * 6.3f)
            if (twinkle > 0f) drawSparkle(at, (2.5f + rnd.nextFloat() * 3f) * u * twinkle, metal.hi)
        }
    }
}

private const val CUP_TOP = 20f
private const val CUP_BOTTOM = 56f
private const val CUP_R = 27f

/** The cup's radius at height [y], in the same units: wide at the rim, narrowing to the stem. */
private fun cupR(y: Float): Float {
    val t = ((y - CUP_TOP) / (CUP_BOTTOM - CUP_TOP)).coerceIn(0f, 1f)
    return CUP_R * (1f - 0.78f * t * t)
}

private fun metalBrush(metal: Metal, left: Offset, right: Offset) = Brush.horizontalGradient(
    0f to metal.dark, 0.18f to metal.mid, 0.36f to metal.light, 0.44f to metal.hi,
    0.54f to metal.light, 0.78f to metal.mid, 1f to metal.dark,
    startX = left.x, endX = right.x,
)

private fun DrawScope.drawCup(p: (Float, Float) -> Offset, u: Float, angle: Float, metal: Metal, tier: TrophyTier) {
    val path = Path()
    val steps = 24
    for (i in 0..steps) {
        val y = CUP_TOP + (CUP_BOTTOM - CUP_TOP) * i / steps
        val pt = p(50f - cupR(y), y)
        if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
    }
    for (i in steps downTo 0) {
        val y = CUP_TOP + (CUP_BOTTOM - CUP_TOP) * i / steps
        val pt = p(50f + cupR(y), y)
        path.lineTo(pt.x, pt.y)
    }
    path.close()
    drawPath(path, metalBrush(metal, p(50f - CUP_R, 0f), p(50f + CUP_R, 0f)))

    // Flutes, turning with the cup: each is a line down its face, gone round the back.
    val flutes = 12
    for (k in 0 until flutes) {
        val phi = angle + (2 * PI * k / flutes).toFloat()
        val facing = cos(phi)
        if (facing <= 0.05f) continue
        val line = Path()
        for (i in 0..12) {
            val y = CUP_TOP + 6f + (CUP_BOTTOM - CUP_TOP - 8f) * i / 12
            val pt = p(50f + cupR(y) * sin(phi), y)
            if (i == 0) line.moveTo(pt.x, pt.y) else line.lineTo(pt.x, pt.y)
        }
        drawPath(line, metal.dark.copy(alpha = 0.35f * facing), style = Stroke(width = 1.2f * u))
    }

    // The star on the front, foreshortened as it turns away.
    val facing = cos(angle)
    if (facing > 0.05f) {
        val y = 36f
        val centre = p(50f + cupR(y) * 0.92f * sin(angle), y)
        val star = when (tier) {
            TrophyTier.GOLD -> Color(0xFFFF4D6D)
            TrophyTier.PLAIN -> metal.hi
            else -> Color.White
        }
        scale(scaleX = facing, scaleY = 1f, pivot = centre) {
            drawStar(centre, 8.5f * u, metal.dark)
            drawStar(centre, 7f * u, star)
        }
    }

    // The rim: the inside of the cup, then its lip.
    val rimTop = p(50f - CUP_R, CUP_TOP - CUP_R * 0.2f)
    val rimSize = Size(2 * CUP_R * u, 2 * CUP_R * 0.2f * u)
    drawOval(metal.dark, topLeft = rimTop, size = rimSize)
    drawOval(metalBrush(metal, rimTop, p(50f + CUP_R, 0f)), topLeft = rimTop, size = rimSize, style = Stroke(width = 2.4f * u))
}

private fun DrawScope.drawHandle(p: (Float, Float) -> Offset, u: Float, phi: Float, metal: Metal) {
    val path = Path()
    val steps = 20
    for (i in 0..steps) {
        val t = (PI * i / steps).toFloat()
        val y = 23f + 20f * (1f - cos(t)) / 2f
        val d = cupR(y) + 12f * sin(t)
        val pt = p(50f + d * sin(phi), y)
        if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
    }
    val behind = cos(phi) < 0f
    drawPath(path, if (behind) metal.dark else metal.mid, style = Stroke(width = 4.5f * u, cap = StrokeCap.Round))
    if (!behind) drawPath(path, metal.hi.copy(alpha = 0.6f), style = Stroke(width = 1.2f * u, cap = StrokeCap.Round))
}

private fun DrawScope.drawStem(p: (Float, Float) -> Offset, u: Float, metal: Metal) {
    val path = Path().apply {
        val a = p(46f, CUP_BOTTOM - 1f); moveTo(a.x, a.y)
        val b = p(47f, 64f); lineTo(b.x, b.y)
        val c = p(41f, 71f); lineTo(c.x, c.y)
        val d = p(59f, 71f); lineTo(d.x, d.y)
        val e = p(53f, 64f); lineTo(e.x, e.y)
        val f = p(54f, CUP_BOTTOM - 1f); lineTo(f.x, f.y)
        close()
    }
    drawPath(path, metalBrush(metal, p(41f, 0f), p(59f, 0f)))
    // A knop halfway down.
    drawOval(metalBrush(metal, p(44f, 0f), p(56f, 0f)), topLeft = p(44f, 60f), size = Size(12f * u, 4f * u))
}

private fun DrawScope.drawBase(p: (Float, Float) -> Offset, u: Float, metal: Metal, tier: TrophyTier) {
    val stone = Metal(Color(0xFF15151B), Color(0xFF2A2A34), Color(0xFF3C3C4A), Color(0xFF55556A))
    drawRect(metalBrush(stone, p(34f, 0f), p(66f, 0f)), topLeft = p(34f, 71f), size = Size(32f * u, 7f * u))
    drawRect(metalBrush(stone, p(26f, 0f), p(74f, 0f)), topLeft = p(26f, 78f), size = Size(48f * u, 14f * u))
    // The plate.
    val plate = if (tier == TrophyTier.PLAIN) metal else GOLD
    drawRect(metalBrush(plate, p(38f, 0f), p(62f, 0f)), topLeft = p(38f, 82f), size = Size(24f * u, 6f * u))
}

private fun DrawScope.drawStar(centre: Offset, r: Float, color: Color) {
    val path = Path()
    for (i in 0 until 10) {
        val radius = if (i % 2 == 0) r else r * 0.45f
        val a = (-PI / 2 + PI * i / 5).toFloat()
        val x = centre.x + radius * cos(a)
        val y = centre.y + radius * sin(a)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}

private fun DrawScope.drawRays(centre: Offset, length: Float, degrees: Float, color: Color) {
    rotate(degrees, pivot = centre) {
        val rays = 12
        for (i in 0 until rays) {
            val a0 = (2 * PI * i / rays).toFloat()
            val a1 = a0 + (PI / rays * 0.55f).toFloat()
            val path = Path().apply {
                moveTo(centre.x, centre.y)
                lineTo(centre.x + length * cos(a0), centre.y + length * sin(a0))
                lineTo(centre.x + length * cos(a1), centre.y + length * sin(a1))
                close()
            }
            drawPath(
                path,
                Brush.radialGradient(listOf(color.copy(alpha = 0.35f), Color.Transparent), center = centre, radius = length),
            )
        }
    }
}

private fun DrawScope.drawSparkle(at: Offset, r: Float, color: Color) {
    val path = Path().apply {
        moveTo(at.x, at.y - r)
        quadraticTo(at.x, at.y, at.x + r, at.y)
        quadraticTo(at.x, at.y, at.x, at.y + r)
        quadraticTo(at.x, at.y, at.x - r, at.y)
        quadraticTo(at.x, at.y, at.x, at.y - r)
        close()
    }
    drawPath(path, color)
    drawCircle(color.copy(alpha = 0.3f), radius = r * 0.6f, center = at)
}

/** A cut gem seen from the side, its facets turning with [angle]. */
private fun DrawScope.drawGem(centre: Offset, r: Float, angle: Float, body: Color, light: Color) {
    val outline = Path().apply {
        moveTo(centre.x - r, centre.y - r * 0.2f)
        lineTo(centre.x - r * 0.55f, centre.y - r * 0.75f)
        lineTo(centre.x + r * 0.55f, centre.y - r * 0.75f)
        lineTo(centre.x + r, centre.y - r * 0.2f)
        lineTo(centre.x, centre.y + r)
        close()
    }
    drawPath(outline, body)
    for (k in 0 until 6) {
        val phi = angle + (2 * PI * k / 6).toFloat()
        val facing = cos(phi)
        if (facing <= 0f) continue
        val x = centre.x + r * 0.8f * sin(phi)
        drawLine(light.copy(alpha = 0.7f * facing), Offset(x, centre.y - r * 0.2f), Offset(centre.x, centre.y + r), strokeWidth = r * 0.12f)
    }
    drawCircle(light, radius = r * 0.18f, center = Offset(centre.x - r * 0.3f, centre.y - r * 0.4f))
}
