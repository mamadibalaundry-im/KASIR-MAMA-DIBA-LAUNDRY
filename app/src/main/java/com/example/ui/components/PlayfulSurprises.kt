package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.ui.theme.PureWhite
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * 20 cute, lightweight, Redmi 9C-friendly Canvas surprise animations
 * drawn periodically in the background with soft pastel opacity and zero touch interference.
 */
enum class SurpriseKind(val durationMs: Int) {
    PEEKING_MASCOT(4_200),
    STAR_SHOWER(3_400),
    BUBBLE_BURST(3_800),
    HEART_FLOAT(4_000),
    SPARKLE_RIBBON(3_600),
    HAPPY_CLOUD(4_500),
    MINI_RAINBOW(4_000),
    FOLDED_SHIRT(4_200),
    PAPER_PLANE(3_900),
    CONFETTI_POP(3_400),
    CHEEK_MOON(4_400),
    SUNNY_WINK(4_200),
    WATER_DROP_WAVE(3_500),
    FLOWER_PETALS(4_400),
    MUSICAL_NOTES(3_900),
    FIREFLY_ORBS(4_300),
    SMILEY_SOCK(4_200),
    HANGER_SWING(4_300),
    CROWN_TWINKLE(3_900),
    RAIN_SHIMMER(3_600),
}

data class SurpriseEvent(
    val kind: SurpriseKind,
    val seed: Int,
    val fromRight: Boolean,
    val verticalFraction: Float,
)

fun DrawScope.drawRandomSurprise(
    surprise: SurpriseEvent,
    p: Float,
    tintColor: Color,
) {
    val w = size.width
    val h = size.height
    when (surprise.kind) {
        SurpriseKind.PEEKING_MASCOT -> drawPeekingBubbleMascot(w, h, p, tintColor, surprise.fromRight, surprise.verticalFraction)
        SurpriseKind.STAR_SHOWER -> drawTwinklingStars(w, h, p, tintColor, surprise.seed)
        SurpriseKind.BUBBLE_BURST -> drawFloatingBubbleBurst(w, h, p, tintColor, surprise.fromRight, surprise.seed)
        SurpriseKind.HEART_FLOAT -> drawFloatingHearts(w, h, p, tintColor, surprise.fromRight, surprise.seed)
        SurpriseKind.SPARKLE_RIBBON -> drawSparkleWave(w, h, p, tintColor, surprise.verticalFraction)
        SurpriseKind.HAPPY_CLOUD -> drawHappyCloud(w, h, p, tintColor, surprise.fromRight, surprise.verticalFraction)
        SurpriseKind.MINI_RAINBOW -> drawMiniRainbow(w, h, p, surprise.fromRight, surprise.verticalFraction)
        SurpriseKind.FOLDED_SHIRT -> drawFoldedShirt(w, h, p, tintColor, surprise.fromRight)
        SurpriseKind.PAPER_PLANE -> drawPaperPlane(w, h, p, tintColor, surprise.fromRight, surprise.verticalFraction)
        SurpriseKind.CONFETTI_POP -> drawConfettiPop(w, h, p, tintColor, surprise.fromRight, surprise.seed)
        SurpriseKind.CHEEK_MOON -> drawCheekMoon(w, h, p, surprise.fromRight, surprise.verticalFraction)
        SurpriseKind.SUNNY_WINK -> drawSunnyWink(w, h, p, surprise.fromRight, surprise.verticalFraction)
        SurpriseKind.WATER_DROP_WAVE -> drawWaterDropWave(w, h, p, tintColor, surprise.fromRight, surprise.verticalFraction)
        SurpriseKind.FLOWER_PETALS -> drawFlowerPetals(w, h, p, tintColor, surprise.seed)
        SurpriseKind.MUSICAL_NOTES -> drawMusicalNotes(w, h, p, tintColor, surprise.fromRight, surprise.seed)
        SurpriseKind.FIREFLY_ORBS -> drawFireflyOrbs(w, h, p, tintColor, surprise.seed)
        SurpriseKind.SMILEY_SOCK -> drawSmileySock(w, h, p, tintColor, surprise.fromRight, surprise.verticalFraction)
        SurpriseKind.HANGER_SWING -> drawHangerSwing(w, h, p, tintColor, surprise.fromRight)
        SurpriseKind.CROWN_TWINKLE -> drawCrownTwinkle(w, h, p, surprise.fromRight, surprise.verticalFraction)
        SurpriseKind.RAIN_SHIMMER -> drawRainShimmer(w, h, p, tintColor, surprise.seed)
    }
}

private fun peekEnvelope(p: Float): Float = when {
    p < 0.22f -> FastOutSlowInEasing.transform(p / 0.22f)
    p > 0.78f -> FastOutSlowInEasing.transform((1f - p) / 0.22f)
    else -> 1f
}

// 1. Peeking smiling bubble mascot with wink
private fun DrawScope.drawPeekingBubbleMascot(w: Float, h: Float, p: Float, tint: Color, fromRight: Boolean, vf: Float) {
    val peek = peekEnvelope(p)
    val bob = sin(p * PI * 6.0).toFloat() * 6.dp.toPx()
    val r = 24.dp.toPx()
    val cx = if (fromRight) w + r - peek * r * 1.15f else -r + peek * r * 1.15f
    val cy = h * vf + bob
    val a = (peek * 0.88f).coerceIn(0f, 0.88f)

    drawCircle(tint.copy(alpha = 0.26f * a), r * 1.2f, Offset(cx, cy))
    drawCircle(PureWhite.copy(alpha = 0.92f * a), r, Offset(cx, cy))
    drawCircle(tint.copy(alpha = 0.65f * a), r, Offset(cx, cy), style = Stroke(2.2.dp.toPx()))
    drawCircle(PureWhite.copy(alpha = 0.95f * a), r * 0.18f, Offset(cx - r * 0.34f, cy - r * 0.36f))

    val fx = cx + (if (fromRight) -r * 0.22f else r * 0.22f)
    val eyeY = cy - r * 0.10f
    val sp = r * 0.26f
    val ink = Color(0xFF1E293B).copy(alpha = 0.85f * a)
    drawCircle(ink, r * 0.09f, Offset(fx - sp, eyeY))
    if (p in 0.42f..0.58f) {
        drawLine(ink, Offset(fx + sp - r * 0.11f, eyeY), Offset(fx + sp + r * 0.11f, eyeY), 2.dp.toPx(), StrokeCap.Round)
    } else {
        drawCircle(ink, r * 0.09f, Offset(fx + sp, eyeY))
    }
    val cheek = Color(0xFFF48FB1).copy(alpha = 0.55f * a)
    drawCircle(cheek, r * 0.14f, Offset(fx - sp * 1.45f, cy + r * 0.14f))
    drawCircle(cheek, r * 0.14f, Offset(fx + sp * 1.45f, cy + r * 0.14f))
    drawArc(ink, 20f, 140f, false, Offset(fx - r * 0.20f, cy - r * 0.02f), Size(r * 0.40f, r * 0.28f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
    if (peek > 0.6f) {
        drawFourPointStar(Offset(if (fromRight) cx - r * 1.35f else cx + r * 1.35f, cy - r * 0.78f), 6.dp.toPx() * peek, Color(0xFFF59E0B).copy(alpha = 0.75f * a))
    }
}

// 2. Twinkling pastel star shower
private fun DrawScope.drawTwinklingStars(w: Float, h: Float, p: Float, tint: Color, seed: Int) {
    val rng = Random(seed)
    val palette = listOf(Color(0xFFF59E0B), tint, Color(0xFFF48FB1), Color(0xFF34D399))
    repeat(7) { i ->
        val sx = (0.10f + rng.nextFloat() * 0.80f) * w
        val sy = (0.12f + rng.nextFloat() * 0.66f) * h
        val local = ((p - i * 0.07f) / 0.52f).coerceIn(0f, 1f)
        val env = sin(local * PI).toFloat()
        if (env > 0.02f) {
            drawFourPointStar(Offset(sx, sy - local * 18.dp.toPx()), (6f + rng.nextFloat() * 6f).dp.toPx() * env, palette[i % palette.size].copy(alpha = 0.45f * env))
        }
    }
}

// 3. Floating bubble burst
private fun DrawScope.drawFloatingBubbleBurst(w: Float, h: Float, p: Float, tint: Color, fromRight: Boolean, seed: Int) {
    val rng = Random(seed)
    val baseX = if (fromRight) w * 0.78f else w * 0.22f
    repeat(9) { i ->
        val spread = (rng.nextFloat() - 0.5f) * 95.dp.toPx()
        val local = ((p - i * 0.055f) / 0.70f).coerceIn(0f, 1f)
        if (local in 0.01f..0.99f) {
            val fade = sin(local * PI).toFloat()
            val x = baseX + spread + sin(local * PI * 3.0 + i).toFloat() * 14.dp.toPx()
            val y = h * 0.85f - local * (h * 0.54f)
            val r = (6f + rng.nextFloat() * 11f).dp.toPx() * (0.7f + local * 0.35f)
            drawCircle(tint.copy(alpha = 0.14f * fade), r, Offset(x, y))
            drawCircle(tint.copy(alpha = 0.38f * fade), r, Offset(x, y), style = Stroke(1.6.dp.toPx()))
            drawCircle(PureWhite.copy(alpha = 0.65f * fade), r * 0.24f, Offset(x - r * 0.3f, y - r * 0.3f))
        }
    }
}

// 4. Floating pastel hearts
private fun DrawScope.drawFloatingHearts(w: Float, h: Float, p: Float, tint: Color, fromRight: Boolean, seed: Int) {
    val rng = Random(seed)
    val colors = listOf(Color(0xFFF48FB1), Color(0xFFEC4899), tint)
    repeat(6) { i ->
        val local = ((p - i * 0.09f) / 0.60f).coerceIn(0f, 1f)
        val env = sin(local * PI).toFloat()
        if (env > 0.02f) {
            val x = (if (fromRight) 0.74f else 0.18f) * w + (rng.nextFloat() - 0.5f) * 70.dp.toPx() + sin(local * PI * 2.5 + i).toFloat() * 14.dp.toPx()
            val y = h * 0.78f - local * (h * 0.44f)
            drawHeart(Offset(x, y), (9f + rng.nextFloat() * 6f).dp.toPx() * (0.75f + env * 0.25f), colors[i % colors.size].copy(alpha = 0.38f * env))
        }
    }
}

// 5. Sparkle ribbon wave
private fun DrawScope.drawSparkleWave(w: Float, h: Float, p: Float, tint: Color, vf: Float) {
    val fade = sin(p * PI).toFloat()
    val leadX = p * w * 1.18f - w * 0.09f
    val baseY = h * vf
    repeat(8) { i ->
        val x = leadX - i * 22.dp.toPx()
        val y = baseY + sin(p * 6.0 + i * 0.65).toFloat() * 20.dp.toPx()
        val a = (fade * (1f - i * 0.10f)).coerceAtLeast(0f)
        if (x in -20f..(w + 20f) && a > 0.02f) {
            if (i % 2 == 0) drawFourPointStar(Offset(x, y), (8f - i * 0.5f).dp.toPx(), (if (i == 0) Color(0xFFF59E0B) else tint).copy(alpha = 0.48f * a))
            else drawCircle(tint.copy(alpha = 0.30f * a), (4.5f - i * 0.3f).dp.toPx().coerceAtLeast(2f), Offset(x, y))
        }
    }
}

// 6. Happy smiling fluffy cloud
private fun DrawScope.drawHappyCloud(w: Float, h: Float, p: Float, tint: Color, fromRight: Boolean, vf: Float) {
    val fade = peekEnvelope(p)
    val x = if (fromRight) w * 1.08f - p * w * 0.52f else -w * 0.08f + p * w * 0.52f
    val y = h * (vf * 0.85f).coerceIn(0.18f, 0.55f) + sin(p * PI * 4.0).toFloat() * 6.dp.toPx()
    val s = 18.dp.toPx()
    val body = PureWhite.copy(alpha = 0.88f * fade)
    val rim = tint.copy(alpha = 0.45f * fade)
    val centers = listOf(Offset(x - s * 0.9f, y + s * 0.15f) to s * 0.62f, Offset(x, y - s * 0.25f) to s * 0.82f, Offset(x + s * 0.9f, y + s * 0.15f) to s * 0.62f)
    centers.forEach { (c, r) -> drawCircle(body, r, c) }
    drawRoundRect(body, Offset(x - s * 1.3f, y), Size(s * 2.6f, s * 0.78f), CornerRadius(s * 0.4f, s * 0.4f))
    centers.forEach { (c, r) -> drawCircle(rim, r, c, style = Stroke(1.5.dp.toPx())) }
    val ink = Color(0xFF334155).copy(alpha = 0.80f * fade)
    drawCircle(ink, 2.2.dp.toPx(), Offset(x - s * 0.35f, y + s * 0.18f))
    drawCircle(ink, 2.2.dp.toPx(), Offset(x + s * 0.35f, y + s * 0.18f))
    drawArc(ink, 20f, 140f, false, Offset(x - s * 0.25f, y + s * 0.16f), Size(s * 0.50f, s * 0.30f), style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round))
    drawCircle(Color(0xFFF48FB1).copy(alpha = 0.48f * fade), 3.dp.toPx(), Offset(x - s * 0.58f, y + s * 0.34f))
    drawCircle(Color(0xFFF48FB1).copy(alpha = 0.48f * fade), 3.dp.toPx(), Offset(x + s * 0.58f, y + s * 0.34f))
}

// 7. Pastel mini rainbow arc
private fun DrawScope.drawMiniRainbow(w: Float, h: Float, p: Float, fromRight: Boolean, vf: Float) {
    val fade = peekEnvelope(p)
    val sweep = (FastOutSlowInEasing.transform((p * 1.6f).coerceIn(0f, 1f))) * 180f
    val cx = if (fromRight) w * 0.76f else w * 0.24f
    val cy = h * (vf * 0.9f).coerceIn(0.28f, 0.64f)
    val colors = listOf(Color(0xFFF9A8D4), Color(0xFFFCD34D), Color(0xFF6EE7B7), Color(0xFF7DD3FC), Color(0xFFC4B5FD))
    colors.forEachIndexed { idx, col ->
        val r = (40f - idx * 6f).dp.toPx()
        drawArc(col.copy(alpha = 0.42f * fade), 180f, sweep, false, Offset(cx - r, cy - r), Size(r * 2, r * 2), style = Stroke(4.5.dp.toPx(), cap = StrokeCap.Round))
    }
}

// 8. Sparkling folded clean shirt drifting gently
private fun DrawScope.drawFoldedShirt(w: Float, h: Float, p: Float, tint: Color, fromRight: Boolean) {
    val fade = sin(p * PI).toFloat()
    val x = (if (fromRight) 0.80f else 0.20f) * w + sin(p * PI * 3.0).toFloat() * 16.dp.toPx()
    val y = h * 0.16f + p * h * 0.42f
    val sz = 24.dp.toPx()
    rotate(degrees = sin(p * PI * 4.0).toFloat() * 14f, pivot = Offset(x, y)) {
        val path = Path().apply {
            moveTo(x - sz * 0.45f, y - sz * 0.55f)
            lineTo(x - sz * 0.95f, y - sz * 0.18f)
            lineTo(x - sz * 0.68f, y + sz * 0.15f)
            lineTo(x - sz * 0.48f, y - sz * 0.05f)
            lineTo(x - sz * 0.48f, y + sz * 0.62f)
            lineTo(x + sz * 0.48f, y + sz * 0.62f)
            lineTo(x + sz * 0.48f, y - sz * 0.05f)
            lineTo(x + sz * 0.68f, y + sz * 0.15f)
            lineTo(x + sz * 0.95f, y - sz * 0.18f)
            lineTo(x + sz * 0.45f, y - sz * 0.55f)
            quadraticTo(x, y - sz * 0.28f, x - sz * 0.45f, y - sz * 0.55f)
            close()
        }
        drawPath(path, tint.copy(alpha = 0.28f * fade))
        drawPath(path, tint.copy(alpha = 0.62f * fade), style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
    }
    drawFourPointStar(Offset(x + sz * 0.8f, y - sz * 0.5f), 5.5.dp.toPx() * fade, Color(0xFFF59E0B).copy(alpha = 0.68f * fade))
}

// 9. Cute paper plane gliding with dotted trail
private fun DrawScope.drawPaperPlane(w: Float, h: Float, p: Float, tint: Color, fromRight: Boolean, vf: Float) {
    val fade = sin(p * PI).toFloat()
    val t = if (fromRight) 1f - p else p
    val x = t * w * 1.12f - w * 0.06f
    val y = h * vf - sin(p * PI).toFloat() * 48.dp.toPx()
    // Trail dots
    repeat(6) { i ->
        val dt = (p - i * 0.045f).coerceAtLeast(0f)
        val tt = if (fromRight) 1f - dt else dt
        val tx = tt * w * 1.12f - w * 0.06f
        val ty = h * vf - sin(dt * PI).toFloat() * 48.dp.toPx()
        drawCircle(tint.copy(alpha = 0.28f * fade * (1f - i * 0.14f)), 2.5.dp.toPx(), Offset(tx, ty))
    }
    val dir = if (fromRight) -1f else 1f
    val sz = 16.dp.toPx()
    val plane = Path().apply {
        moveTo(x + dir * sz, y - sz * 0.1f)
        lineTo(x - dir * sz * 0.9f, y - sz * 0.6f)
        lineTo(x - dir * sz * 0.45f, y + sz * 0.15f)
        lineTo(x - dir * sz * 0.6f, y + sz * 0.7f)
        close()
    }
    drawPath(plane, PureWhite.copy(alpha = 0.85f * fade))
    drawPath(plane, tint.copy(alpha = 0.65f * fade), style = Stroke(1.8.dp.toPx(), join = StrokeJoin.Round))
}

// 10. Pastel confetti pop
private fun DrawScope.drawConfettiPop(w: Float, h: Float, p: Float, tint: Color, fromRight: Boolean, seed: Int) {
    val rng = Random(seed)
    val ox = if (fromRight) w * 0.82f else w * 0.18f
    val oy = h * 0.34f
    val colors = listOf(Color(0xFFF48FB1), Color(0xFFFCD34D), Color(0xFF6EE7B7), tint, Color(0xFFC4B5FD))
    val fade = (1f - p * 0.85f).coerceIn(0f, 1f)
    repeat(14) { i ->
        val angle = rng.nextDouble(0.0, 2.0 * PI)
        val speed = (55f + rng.nextFloat() * 75f).dp.toPx()
        val x = ox + cos(angle).toFloat() * speed * p
        val y = oy + sin(angle).toFloat() * speed * p + p * p * 85.dp.toPx()
        val c = colors[i % colors.size].copy(alpha = 0.55f * fade)
        rotate(p * 360f + i * 28f, Offset(x, y)) {
            drawRoundRect(c, Offset(x - 4.dp.toPx(), y - 2.dp.toPx()), Size(8.dp.toPx(), 4.dp.toPx()), CornerRadius(2.dp.toPx()))
        }
    }
}

// 11. Sleepy smiling crescent moon
private fun DrawScope.drawCheekMoon(w: Float, h: Float, p: Float, fromRight: Boolean, vf: Float) {
    val peek = peekEnvelope(p)
    val x = if (fromRight) w * 0.86f else w * 0.14f
    val y = h * (vf * 0.72f).coerceIn(0.18f, 0.44f) + sin(p * PI * 3.0).toFloat() * 5.dp.toPx()
    val r = 22.dp.toPx()
    drawCircle(Color(0xFFFDE68A).copy(alpha = 0.82f * peek), r, Offset(x, y))
    drawCircle(PureWhite.copy(alpha = 0.90f * peek), r * 0.78f, Offset(x + (if (fromRight) -r * 0.35f else r * 0.35f), y - r * 0.18f))
    drawFourPointStar(Offset(x + (if (fromRight) -r * 1.15f else r * 1.15f), y - r * 0.65f), 5.5.dp.toPx() * peek, Color(0xFFF59E0B).copy(alpha = 0.75f * peek))
    drawFourPointStar(Offset(x + (if (fromRight) -r * 0.9f else r * 0.9f), y + r * 0.45f), 4.dp.toPx() * peek, Color(0xFFFBBF24).copy(alpha = 0.62f * peek))
}

// 12. Cheerful winking mini sun
private fun DrawScope.drawSunnyWink(w: Float, h: Float, p: Float, fromRight: Boolean, vf: Float) {
    val peek = peekEnvelope(p)
    val x = if (fromRight) w * 0.85f else w * 0.15f
    val y = h * (vf * 0.7f).coerceIn(0.18f, 0.42f)
    val r = 17.dp.toPx()
    rotate(p * 120f, Offset(x, y)) {
        repeat(8) { i ->
            val ang = i * (PI / 4.0)
            val s = Offset(x + cos(ang).toFloat() * (r + 4.dp.toPx()), y + sin(ang).toFloat() * (r + 4.dp.toPx()))
            val e = Offset(x + cos(ang).toFloat() * (r + 10.dp.toPx()), y + sin(ang).toFloat() * (r + 10.dp.toPx()))
            drawLine(Color(0xFFFBBF24).copy(alpha = 0.72f * peek), s, e, 2.8.dp.toPx(), StrokeCap.Round)
        }
    }
    drawCircle(Color(0xFFFDE047).copy(alpha = 0.86f * peek), r, Offset(x, y))
    val ink = Color(0xFF92400E).copy(alpha = 0.80f * peek)
    drawCircle(ink, 2.dp.toPx(), Offset(x - 5.dp.toPx(), y - 2.dp.toPx()))
    if (p in 0.40f..0.58f) drawLine(ink, Offset(x + 2.dp.toPx(), y - 2.dp.toPx()), Offset(x + 8.dp.toPx(), y - 2.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
    else drawCircle(ink, 2.dp.toPx(), Offset(x + 5.dp.toPx(), y - 2.dp.toPx()))
    drawArc(ink, 20f, 140f, false, Offset(x - 6.dp.toPx(), y - 1.dp.toPx()), Size(12.dp.toPx(), 8.dp.toPx()), style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round))
}

// 13. Fresh water drop bouncing into ripples
private fun DrawScope.drawWaterDropWave(w: Float, h: Float, p: Float, tint: Color, fromRight: Boolean, vf: Float) {
    val cx = if (fromRight) w * 0.78f else w * 0.22f
    val targetY = h * (vf * 0.9f).coerceIn(0.45f, 0.75f)
    if (p < 0.45f) {
        val t = p / 0.45f
        val y = targetY - (1f - t * t) * 140.dp.toPx()
        val drop = Path().apply {
            moveTo(cx, y - 11.dp.toPx())
            quadraticTo(cx + 9.dp.toPx(), y + 2.dp.toPx(), cx, y + 9.dp.toPx())
            quadraticTo(cx - 9.dp.toPx(), y + 2.dp.toPx(), cx, y - 11.dp.toPx())
            close()
        }
        drawPath(drop, tint.copy(alpha = 0.55f))
    } else {
        val rt = (p - 0.45f) / 0.55f
        val fade = (1f - rt).coerceIn(0f, 1f)
        repeat(2) { i ->
            val r = (10f + rt * 52f + i * 16f).dp.toPx()
            drawOval(tint.copy(alpha = 0.42f * fade), Offset(cx - r, targetY - r * 0.34f), Size(r * 2, r * 0.68f), style = Stroke(2.dp.toPx()))
        }
    }
}

// 14. Fresh fragrant flower petals drifting down
private fun DrawScope.drawFlowerPetals(w: Float, h: Float, p: Float, tint: Color, seed: Int) {
    val rng = Random(seed)
    val palette = listOf(Color(0xFFF9A8D4), Color(0xFFFBCFE8), Color(0xFFFDE68A), tint)
    repeat(8) { i ->
        val startX = (0.12f + rng.nextFloat() * 0.76f) * w
        val local = ((p - i * 0.06f) / 0.78f).coerceIn(0f, 1f)
        val env = sin(local * PI).toFloat()
        if (env > 0.02f) {
            val x = startX + sin(local * PI * 3.0 + i).toFloat() * 24.dp.toPx()
            val y = h * 0.14f + local * h * 0.58f
            rotate(local * 180f + i * 35f, Offset(x, y)) {
                drawOval(palette[i % palette.size].copy(alpha = 0.45f * env), Offset(x - 7.dp.toPx(), y - 4.dp.toPx()), Size(14.dp.toPx(), 8.dp.toPx()))
            }
        }
    }
}

// 15. Cheerful dancing musical notes
private fun DrawScope.drawMusicalNotes(w: Float, h: Float, p: Float, tint: Color, fromRight: Boolean, seed: Int) {
    val rng = Random(seed)
    val baseX = if (fromRight) w * 0.78f else w * 0.22f
    repeat(4) { i ->
        val local = ((p - i * 0.12f) / 0.62f).coerceIn(0f, 1f)
        val env = sin(local * PI).toFloat()
        if (env > 0.02f) {
            val x = baseX + (rng.nextFloat() - 0.5f) * 58.dp.toPx() + sin(local * PI * 3.0 + i).toFloat() * 10.dp.toPx()
            val y = h * 0.74f - local * h * 0.36f
            val c = (if (i % 2 == 0) tint else Color(0xFFA78BFA)).copy(alpha = 0.52f * env)
            drawCircle(c, 5.dp.toPx(), Offset(x, y))
            drawLine(c, Offset(x + 4.dp.toPx(), y), Offset(x + 4.dp.toPx(), y - 16.dp.toPx()), 2.2.dp.toPx(), StrokeCap.Round)
            drawLine(c, Offset(x + 4.dp.toPx(), y - 16.dp.toPx()), Offset(x + 12.dp.toPx(), y - 12.dp.toPx()), 2.4.dp.toPx(), StrokeCap.Round)
        }
    }
}

// 16. Glowing pastel firefly orbs
private fun DrawScope.drawFireflyOrbs(w: Float, h: Float, p: Float, tint: Color, seed: Int) {
    val rng = Random(seed)
    val fade = sin(p * PI).toFloat()
    repeat(6) { i ->
        val cx = (0.18f + rng.nextFloat() * 0.64f) * w + cos(p * PI * 2.5 + i * 1.1).toFloat() * 24.dp.toPx()
        val cy = (0.20f + rng.nextFloat() * 0.52f) * h + sin(p * PI * 3.0 + i * 1.4).toFloat() * 18.dp.toPx()
        val glow = (0.5f + 0.5f * sin(p * PI * 8.0 + i).toFloat()) * fade
        val c = if (i % 2 == 0) Color(0xFFFDE047) else tint
        drawCircle(c.copy(alpha = 0.22f * glow), 13.dp.toPx(), Offset(cx, cy))
        drawCircle(PureWhite.copy(alpha = 0.72f * glow), 4.dp.toPx(), Offset(cx, cy))
    }
}

// 17. Cute waving clean sock
private fun DrawScope.drawSmileySock(w: Float, h: Float, p: Float, tint: Color, fromRight: Boolean, vf: Float) {
    val peek = peekEnvelope(p)
    val x = if (fromRight) w * 0.86f else w * 0.14f
    val y = h * (vf * 0.88f).coerceIn(0.30f, 0.65f)
    rotate(degrees = sin(p * PI * 7.0).toFloat() * 16f, pivot = Offset(x, y - 16.dp.toPx())) {
        val col = Color(0xFFF9A8D4).copy(alpha = 0.55f * peek)
        drawRoundRect(col, Offset(x - 8.dp.toPx(), y - 16.dp.toPx()), Size(16.dp.toPx(), 26.dp.toPx()), CornerRadius(6.dp.toPx()))
        drawRoundRect(col, Offset(x - 8.dp.toPx(), y + 2.dp.toPx()), Size(26.dp.toPx(), 13.dp.toPx()), CornerRadius(7.dp.toPx()))
        drawRoundRect(tint.copy(alpha = 0.55f * peek), Offset(x - 8.dp.toPx(), y - 16.dp.toPx()), Size(16.dp.toPx(), 6.dp.toPx()), CornerRadius(3.dp.toPx()))
        val ink = Color(0xFF334155).copy(alpha = 0.78f * peek)
        drawCircle(ink, 1.8.dp.toPx(), Offset(x - 3.dp.toPx(), y - 4.dp.toPx()))
        drawCircle(ink, 1.8.dp.toPx(), Offset(x + 3.dp.toPx(), y - 4.dp.toPx()))
    }
}

// 18. Swinging tiny clothes hanger
private fun DrawScope.drawHangerSwing(w: Float, h: Float, p: Float, tint: Color, fromRight: Boolean) {
    val peek = peekEnvelope(p)
    val px = if (fromRight) w * 0.82f else w * 0.18f
    val py = h * 0.22f
    rotate(degrees = sin(p * PI * 6.0).toFloat() * 18f, pivot = Offset(px, py)) {
        val c = tint.copy(alpha = 0.62f * peek)
        drawArc(c, 160f, 220f, false, Offset(px - 6.dp.toPx(), py - 10.dp.toPx()), Size(12.dp.toPx(), 12.dp.toPx()), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
        val tri = Path().apply {
            moveTo(px, py + 2.dp.toPx())
            lineTo(px - 22.dp.toPx(), py + 18.dp.toPx())
            lineTo(px + 22.dp.toPx(), py + 18.dp.toPx())
            close()
        }
        drawPath(tri, c, style = Stroke(2.4.dp.toPx(), join = StrokeJoin.Round))
    }
    drawFourPointStar(Offset(px + 18.dp.toPx(), py + 4.dp.toPx()), 5.dp.toPx() * peek, Color(0xFFF59E0B).copy(alpha = 0.65f * peek))
}

// 19. Five-star tiny golden crown twinkle
private fun DrawScope.drawCrownTwinkle(w: Float, h: Float, p: Float, fromRight: Boolean, vf: Float) {
    val peek = peekEnvelope(p)
    val x = if (fromRight) w * 0.82f else w * 0.18f
    val y = h * (vf * 0.72f).coerceIn(0.22f, 0.50f) + sin(p * PI * 4.0).toFloat() * 5.dp.toPx()
    val sz = 16.dp.toPx()
    val crown = Path().apply {
        moveTo(x - sz, y + sz * 0.5f)
        lineTo(x - sz * 1.1f, y - sz * 0.45f)
        lineTo(x - sz * 0.42f, y + sz * 0.02f)
        lineTo(x, y - sz * 0.65f)
        lineTo(x + sz * 0.42f, y + sz * 0.02f)
        lineTo(x + sz * 1.1f, y - sz * 0.45f)
        lineTo(x + sz, y + sz * 0.5f)
        close()
    }
    drawPath(crown, Color(0xFFFDE047).copy(alpha = 0.65f * peek))
    drawPath(crown, Color(0xFFD97706).copy(alpha = 0.65f * peek), style = Stroke(1.8.dp.toPx(), join = StrokeJoin.Round))
    drawFourPointStar(Offset(x, y - sz * 1.05f), 5.5.dp.toPx() * peek, Color(0xFFF59E0B).copy(alpha = 0.8f * peek))
}

// 20. Diagonal fresh shimmer rain
private fun DrawScope.drawRainShimmer(w: Float, h: Float, p: Float, tint: Color, seed: Int) {
    val rng = Random(seed)
    val fade = sin(p * PI).toFloat()
    repeat(12) { i ->
        val bx = (0.08f + rng.nextFloat() * 0.84f) * w
        val by = (0.10f + rng.nextFloat() * 0.70f) * h
        val len = (14f + rng.nextFloat() * 14f).dp.toPx()
        val shift = ((p + i * 0.09f) % 1f) * 65.dp.toPx()
        val sx = bx - shift * 0.45f
        val sy = by + shift
        drawLine(tint.copy(alpha = 0.34f * fade), Offset(sx, sy), Offset(sx - len * 0.45f, sy + len), 2.dp.toPx(), StrokeCap.Round)
    }
}

fun DrawScope.drawFourPointStar(
    center: Offset,
    radius: Float,
    color: Color,
) {
    val inner = radius * 0.32f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path = path, color = color)
}

fun DrawScope.drawHeart(
    center: Offset,
    sizePx: Float,
    color: Color,
) {
    val path = Path().apply {
        val x = center.x
        val y = center.y
        val s = sizePx
        moveTo(x, y + s * 0.55f)
        cubicTo(x - s * 1.1f, y - s * 0.1f, x - s * 0.75f, y - s * 0.95f, x, y - s * 0.35f)
        cubicTo(x + s * 0.75f, y - s * 0.95f, x + s * 1.1f, y - s * 0.1f, x, y + s * 0.55f)
        close()
    }
    drawPath(path = path, color = color)
}
