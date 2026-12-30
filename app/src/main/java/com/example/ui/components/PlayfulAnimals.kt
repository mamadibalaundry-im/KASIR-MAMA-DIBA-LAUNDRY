package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * 12 ultra-light, pure-Canvas walking/hopping animal silhouettes designed for Redmi 9C.
 * Zero bitmaps, zero Lottie, minimal overdraw — softly animated across all screens.
 */
enum class AnimalKind(val durationMs: Int, val preferLowerLane: Boolean) {
    HOPPING_RABBIT(7_200, true),
    FLUTTER_BUTTERFLY(6_800, false),
    WALKING_ORANGE_CAT(8_800, true),
    WALKING_BLACK_CAT(8_600, true),
    WALKING_WHITE_CAT(8_500, true),
    WADDLING_DUCK(8_200, true),
    FLYING_BIRDS(7_400, false),
    HOPPING_FROG(7_000, true),
    GLIDING_FISH(8_400, false),
    TROTTING_DEER(7_600, true),
    WALKING_TURTLE(10_500, true),
    HOPPING_CHICK(7_500, true),
    POLAR_BEAR(9_800, true),
    ELEPHANT(11_200, true),
    GIRAFFE(10_200, true),
    WHALE(10_800, false),
    LION(9_600, true),
}

data class AnimalEvent(
    val kind: AnimalKind,
    val fromRight: Boolean,
    val laneFraction: Float,
    val tintVariant: Int,
)

fun DrawScope.drawAnimalSilhouette(
    event: AnimalEvent,
    p: Float,
    baseTint: Color,
) {
    val w = size.width
    val h = size.height
    val margin = 52.dp.toPx()
    val x = if (event.fromRight) {
        w + margin - p * (w + margin * 2f)
    } else {
        -margin + p * (w + margin * 2f)
    }
    val baseY = h * event.laneFraction
    val edgeFade = when {
        p < 0.08f -> p / 0.08f
        p > 0.92f -> (1f - p) / 0.08f
        else -> 1f
    }.coerceIn(0f, 1f)

    // Soft ambient opacity so buttons, cards, and text always remain crystal clear
    val a = edgeFade * 0.56f
    val facingSign = if (event.fromRight) -1f else 1f

    when (event.kind) {
        AnimalKind.HOPPING_RABBIT -> {
            val hopCycle = p * 7.0 * PI
            val hopHeight = abs(sin(hopCycle)).toFloat() * 20.dp.toPx()
            val tilt = sin(hopCycle * 2.0).toFloat() * 6f
            withTransform({
                translate(left = x, top = baseY - hopHeight)
                scale(scaleX = facingSign, scaleY = 1f, pivot = Offset.Zero)
                rotate(degrees = -tilt, pivot = Offset.Zero)
            }) {
                drawRabbit(a)
            }
        }
        AnimalKind.FLUTTER_BUTTERFLY -> {
            val y = baseY + sin(p * 4.5 * PI).toFloat() * 22.dp.toPx()
            val wingFlap = 0.25f + abs(sin(p * 18.0 * PI)).toFloat() * 0.75f
            val wingColor = when (event.tintVariant % 3) {
                0 -> Color(0xFF38BDF8)
                1 -> Color(0xFFF472B6)
                else -> Color(0xFFFBBF24)
            }
            withTransform({
                translate(left = x, top = y)
                scale(scaleX = facingSign, scaleY = 1f, pivot = Offset.Zero)
            }) {
                drawButterfly(a, wingFlap, wingColor)
            }
        }
        AnimalKind.WALKING_ORANGE_CAT -> {
            val stride = sin(p * 14.0 * PI).toFloat()
            val bob = abs(stride) * 2.5.dp.toPx()
            withTransform({
                translate(left = x, top = baseY - bob)
                scale(scaleX = facingSign, scaleY = 1f, pivot = Offset.Zero)
            }) {
                drawCat(
                    bodyColor = Color(0xFFF59E0B).copy(alpha = a * 0.92f),
                    accentColor = Color(0xFFD97706).copy(alpha = a * 0.9f),
                    eyeColor = Color(0xFF1E293B).copy(alpha = a * 0.9f),
                    stripeColor = Color(0xFFB45309).copy(alpha = a * 0.6f),
                    stride = stride,
                    tailWave = sin(p * 8.0 * PI).toFloat(),
                )
            }
        }
        AnimalKind.WALKING_BLACK_CAT -> {
            val stride = sin(p * 13.0 * PI).toFloat()
            val bob = abs(stride) * 2.2.dp.toPx()
            withTransform({
                translate(left = x, top = baseY - bob)
                scale(scaleX = facingSign, scaleY = 1f, pivot = Offset.Zero)
            }) {
                drawCat(
                    bodyColor = Color(0xFF1E293B).copy(alpha = a * 0.72f),
                    accentColor = Color(0xFF334155).copy(alpha = a * 0.65f),
                    eyeColor = Color(0xFFFDE047).copy(alpha = edgeFade * 0.85f),
                    stripeColor = null,
                    stride = stride,
                    tailWave = sin(p * 7.5 * PI).toFloat(),
                )
            }
        }
        AnimalKind.WALKING_WHITE_CAT -> {
            val stride = sin(p * 13.5 * PI).toFloat()
            val bob = abs(stride) * 2.2.dp.toPx()
            withTransform({
                translate(left = x, top = baseY - bob)
                scale(scaleX = facingSign, scaleY = 1f, pivot = Offset.Zero)
            }) {
                drawCat(
                    bodyColor = Color(0xFFF8FAFC).copy(alpha = a * 1.15f.coerceAtMost(0.75f)),
                    accentColor = Color(0xFF38BDF8).copy(alpha = a * 0.75f),
                    eyeColor = Color(0xFF0F2A4A).copy(alpha = a * 0.85f),
                    stripeColor = null,
                    stride = stride,
                    tailWave = sin(p * 7.5 * PI).toFloat(),
                    collarColor = Color(0xFF0EA5E9).copy(alpha = a * 0.85f),
                )
            }
        }
        AnimalKind.WADDLING_DUCK -> {
            val waddle = sin(p * 14.0 * PI).toFloat()
            val bob = abs(waddle) * 2.5.dp.toPx()
            withTransform({
                translate(left = x, top = baseY - bob)
                scale(scaleX = facingSign, scaleY = 1f, pivot = Offset.Zero)
                rotate(degrees = waddle * 4f, pivot = Offset.Zero)
            }) {
                drawDuck(a, waddle)
            }
        }
        AnimalKind.FLYING_BIRDS -> {
            val y = baseY + sin(p * 3.5 * PI).toFloat() * 14.dp.toPx()
            val flap = sin(p * 16.0 * PI).toFloat()
            withTransform({
                translate(left = x, top = y)
                scale(scaleX = facingSign, scaleY = 1f, pivot = Offset.Zero)
            }) {
                drawBirdSilhouette(Offset.Zero, 14.dp.toPx(), flap, baseTint.copy(alpha = a * 0.9f))
                drawBirdSilhouette(Offset(-24.dp.toPx(), -14.dp.toPx()), 10.dp.toPx(), sin(p * 16.0 * PI + 1.1).toFloat(), baseTint.copy(alpha = a * 0.65f))
            }
        }
        AnimalKind.HOPPING_FROG -> {
            val hopCycle = p * 6.0 * PI
            val hopH = abs(sin(hopCycle)).toFloat() * 18.dp.toPx()
            withTransform({
                translate(left = x, top = baseY - hopH)
                scale(scaleX = facingSign, scaleY = 1f, pivot = Offset.Zero)
            }) {
                drawFrog(a, hopH > 4.dp.toPx())
            }
        }
        AnimalKind.GLIDING_FISH -> {
            val y = baseY + sin(p * 5.0 * PI).toFloat() * 14.dp.toPx()
            val tail = sin(p * 18.0 * PI).toFloat()
            withTransform({
                translate(left = x, top = y)
                scale(scaleX = facingSign, scaleY = 1f, pivot = Offset.Zero)
            }) {
                drawFish(a, tail, baseTint)
            }
        }
        AnimalKind.TROTTING_DEER -> {
            val leap = abs(sin(p * 9.0 * PI)).toFloat() * 14.dp.toPx()
            val stride = sin(p * 9.0 * PI).toFloat()
            withTransform({
                translate(left = x, top = baseY - leap)
                scale(scaleX = facingSign, scaleY = 1f, pivot = Offset.Zero)
            }) {
                drawDeer(a, stride)
            }
        }
        AnimalKind.WALKING_TURTLE -> {
            val step = sin(p * 10.0 * PI).toFloat()
            withTransform({
                translate(left = x, top = baseY)
                scale(scaleX = facingSign, scaleY = 1f, pivot = Offset.Zero)
            }) {
                drawTurtle(a, step)
            }
        }
        AnimalKind.HOPPING_CHICK -> {
            val hopCycle = p * 9.0 * PI
            val hopH = abs(sin(hopCycle)).toFloat() * 10.dp.toPx()
            withTransform({
                translate(left = x, top = baseY - hopH)
                scale(scaleX = facingSign, scaleY = 1f, pivot = Offset.Zero)
            }) {
                drawChick(a, sin(hopCycle).toFloat())
            }
        }
        AnimalKind.POLAR_BEAR -> {
            val stride = sin(p * 8.0 * PI).toFloat()
            val bob = abs(stride) * 2.5.dp.toPx()
            withTransform({
                translate(left = x, top = baseY - bob)
                scale(scaleX = facingSign, scaleY = 1f, pivot = Offset.Zero)
            }) {
                drawPolarBear(a, stride)
            }
        }
        AnimalKind.ELEPHANT -> {
            val stride = sin(p * 7.0 * PI).toFloat()
            val bob = abs(stride) * 2.0.dp.toPx()
            withTransform({
                translate(left = x, top = baseY - bob)
                scale(scaleX = facingSign, scaleY = 1f, pivot = Offset.Zero)
            }) {
                drawElephant(a, stride)
            }
        }
        AnimalKind.GIRAFFE -> {
            val stride = sin(p * 7.5 * PI).toFloat()
            val bob = abs(stride) * 2.0.dp.toPx()
            withTransform({
                translate(left = x, top = baseY - bob)
                scale(scaleX = facingSign, scaleY = 1f, pivot = Offset.Zero)
            }) {
                drawGiraffe(a, stride)
            }
        }
        AnimalKind.WHALE -> {
            val y = baseY + sin(p * 3.0 * PI).toFloat() * 18.dp.toPx()
            val tail = sin(p * 10.0 * PI).toFloat()
            withTransform({
                translate(left = x, top = y)
                scale(scaleX = facingSign, scaleY = 1f, pivot = Offset.Zero)
            }) {
                drawWhale(a, tail)
            }
        }
        AnimalKind.LION -> {
            val stride = sin(p * 9.0 * PI).toFloat()
            val bob = abs(stride) * 2.5.dp.toPx()
            withTransform({
                translate(left = x, top = baseY - bob)
                scale(scaleX = facingSign, scaleY = 1f, pivot = Offset.Zero)
            }) {
                drawLion(a, stride)
            }
        }
    }
}

private fun DrawScope.drawRabbit(a: Float) {
    val body = Color(0xFFE2E8F0).copy(alpha = (a * 1.15f).coerceAtMost(0.75f))
    val outline = Color(0xFF64748B).copy(alpha = a * 0.65f)
    val earInner = Color(0xFFFDA4AF).copy(alpha = a * 0.65f)
    val u = 1.dp.toPx()

    // Cotton tail
    drawCircle(body, 5.5f * u, Offset(-15f * u, -2f * u))
    drawCircle(outline, 5.5f * u, Offset(-15f * u, -2f * u), style = Stroke(1f * u))
    // Body
    drawOval(body, Offset(-13f * u, -10f * u), Size(22f * u, 16f * u))
    drawOval(outline, Offset(-13f * u, -10f * u), Size(22f * u, 16f * u), style = Stroke(1.1f * u))
    // Paws
    drawOval(body, Offset(-8f * u, 3f * u), Size(9f * u, 5f * u))
    drawOval(body, Offset(3f * u, 3f * u), Size(8f * u, 4.5f * u))
    // Head
    drawCircle(body, 8.5f * u, Offset(11f * u, -11f * u))
    drawCircle(outline, 8.5f * u, Offset(11f * u, -11f * u), style = Stroke(1.1f * u))
    // Long ears
    drawOval(body, Offset(4f * u, -30f * u), Size(5.5f * u, 14f * u))
    drawOval(earInner, Offset(5.3f * u, -27f * u), Size(2.8f * u, 9f * u))
    drawOval(body, Offset(10f * u, -28f * u), Size(5f * u, 12f * u))
    drawOval(outline, Offset(4f * u, -30f * u), Size(5.5f * u, 14f * u), style = Stroke(1f * u))
    // Eye & pink nose
    drawCircle(Color(0xFF0F2A4A).copy(alpha = a * 0.9f), 1.5f * u, Offset(14.5f * u, -12f * u))
    drawCircle(Color(0xFFF43F5E).copy(alpha = a * 0.7f), 1.3f * u, Offset(18.5f * u, -9.5f * u))
}

private fun DrawScope.drawButterfly(a: Float, flap: Float, wingColor: Color) {
    val u = 1.dp.toPx()
    val wCol = wingColor.copy(alpha = a * 0.85f)
    val edge = wingColor.copy(alpha = a * 0.45f)
    // Upper wing (flaps vertically)
    drawOval(wCol, Offset(-12f * u, -16f * u * flap), Size(16f * u, 14f * u * flap + 2f * u))
    // Lower wing
    drawOval(edge, Offset(-10f * u, 1f * u), Size(12f * u, 9f * u * flap + 1.5f * u))
    // Second pair slightly behind
    drawOval(wCol.copy(alpha = a * 0.55f), Offset(-4f * u, -18f * u * flap), Size(13f * u, 12f * u * flap + 2f * u))
    // Body + antennae
    val bodyCol = Color(0xFF334155).copy(alpha = a * 0.75f)
    drawLine(bodyCol, Offset(-6f * u, 2f * u), Offset(6f * u, -1f * u), 2.4f * u, StrokeCap.Round)
    drawLine(bodyCol, Offset(5f * u, -1f * u), Offset(10f * u, -6f * u), 1f * u, StrokeCap.Round)
    drawLine(bodyCol, Offset(5f * u, -1f * u), Offset(11f * u, -2f * u), 1f * u, StrokeCap.Round)
}

private fun DrawScope.drawCat(
    bodyColor: Color,
    accentColor: Color,
    eyeColor: Color,
    stripeColor: Color?,
    stride: Float,
    tailWave: Float,
    collarColor: Color? = null,
) {
    val u = 1.dp.toPx()
    // Curving wagging tail
    val tailPath = Path().apply {
        moveTo(-14f * u, -4f * u)
        quadraticTo(-24f * u, -12f * u + tailWave * 4f * u, -20f * u, -22f * u + tailWave * 3f * u)
    }
    drawPath(tailPath, accentColor, style = Stroke(3.6f * u, cap = StrokeCap.Round))

    // Four legs with gentle walk stride
    val legLift = stride * 4f * u
    drawLine(bodyColor, Offset(-10f * u, 2f * u), Offset(-10f * u + legLift, 11f * u), 3.4f * u, StrokeCap.Round)
    drawLine(bodyColor, Offset(-4f * u, 2f * u), Offset(-4f * u - legLift, 11f * u), 3.4f * u, StrokeCap.Round)
    drawLine(bodyColor, Offset(5f * u, 2f * u), Offset(5f * u - legLift, 11f * u), 3.4f * u, StrokeCap.Round)
    drawLine(bodyColor, Offset(11f * u, 2f * u), Offset(11f * u + legLift, 11f * u), 3.4f * u, StrokeCap.Round)

    // Body
    drawRoundRect(
        color = bodyColor,
        topLeft = Offset(-15f * u, -8f * u),
        size = Size(30f * u, 13f * u),
        cornerRadius = CornerRadius(7f * u, 7f * u),
    )

    // Optional tabby stripes for orange cat
    if (stripeColor != null) {
        drawLine(stripeColor, Offset(-6f * u, -7f * u), Offset(-6f * u, -2f * u), 1.8f * u, StrokeCap.Round)
        drawLine(stripeColor, Offset(0f * u, -7.5f * u), Offset(0f * u, -1.5f * u), 1.8f * u, StrokeCap.Round)
        drawLine(stripeColor, Offset(6f * u, -7f * u), Offset(6f * u, -2f * u), 1.8f * u, StrokeCap.Round)
    }

    // Optional cute ribbon collar for white cat
    if (collarColor != null) {
        drawLine(collarColor, Offset(11f * u, -7f * u), Offset(17f * u, -5f * u), 2.5f * u, StrokeCap.Round)
    }

    // Head
    drawCircle(bodyColor, 8.5f * u, Offset(16f * u, -11f * u))
    // Pointed ears
    val earL = Path().apply {
        moveTo(10f * u, -16f * u)
        lineTo(12f * u, -24f * u)
        lineTo(16f * u, -18f * u)
        close()
    }
    val earR = Path().apply {
        moveTo(16f * u, -18f * u)
        lineTo(20f * u, -24f * u)
        lineTo(22f * u, -16f * u)
        close()
    }
    drawPath(earL, bodyColor)
    drawPath(earR, bodyColor)
    // Eye
    drawCircle(eyeColor, 1.7f * u, Offset(19.5f * u, -12f * u))
}

private fun DrawScope.drawDuck(a: Float, waddle: Float) {
    val u = 1.dp.toPx()
    val body = Color(0xFFFEF08A).copy(alpha = (a * 1.15f).coerceAtMost(0.75f))
    val bill = Color(0xFFF97316).copy(alpha = a * 0.9f)
    val outline = Color(0xFFCA8A04).copy(alpha = a * 0.5f)
    // Legs
    drawLine(bill, Offset(-3f * u, 6f * u), Offset(-3f * u + waddle * 3f * u, 12f * u), 2f * u, StrokeCap.Round)
    drawLine(bill, Offset(4f * u, 6f * u), Offset(4f * u - waddle * 3f * u, 12f * u), 2f * u, StrokeCap.Round)
    // Body
    drawOval(body, Offset(-13f * u, -5f * u), Size(23f * u, 13f * u))
    drawOval(outline, Offset(-13f * u, -5f * u), Size(23f * u, 13f * u), style = Stroke(1f * u))
    // Head + beak
    drawCircle(body, 7f * u, Offset(9f * u, -10f * u))
    drawOval(bill, Offset(14f * u, -11f * u), Size(7f * u, 3.8f * u))
    drawCircle(Color(0xFF1E293B).copy(alpha = a * 0.9f), 1.3f * u, Offset(11.5f * u, -11.5f * u))
}

private fun DrawScope.drawBirdSilhouette(center: Offset, span: Float, flap: Float, color: Color) {
    val yWing = flap * span * 0.55f
    val path = Path().apply {
        moveTo(center.x - span, center.y - yWing)
        quadraticTo(center.x - span * 0.4f, center.y - span * 0.45f, center.x, center.y)
        quadraticTo(center.x + span * 0.4f, center.y - span * 0.45f, center.x + span, center.y - yWing)
    }
    drawPath(path, color, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
}

private fun DrawScope.drawFrog(a: Float, airborne: Boolean) {
    val u = 1.dp.toPx()
    val green = Color(0xFF4ADE80).copy(alpha = a * 0.85f)
    val dark = Color(0xFF15803D).copy(alpha = a * 0.55f)
    val legShift = if (airborne) -5f * u else 2f * u
    drawOval(green, Offset(-12f * u + legShift, 2f * u), Size(10f * u, 5f * u))
    drawOval(green, Offset(-10f * u, -8f * u), Size(20f * u, 14f * u))
    drawOval(dark, Offset(-10f * u, -8f * u), Size(20f * u, 14f * u), style = Stroke(1f * u))
    drawCircle(green, 3.6f * u, Offset(5f * u, -10f * u))
    drawCircle(Color(0xFF0F172A).copy(alpha = a * 0.9f), 1.5f * u, Offset(6f * u, -10.5f * u))
}

private fun DrawScope.drawFish(a: Float, tail: Float, tint: Color) {
    val u = 1.dp.toPx()
    val col = tint.copy(alpha = a * 0.82f)
    val tailPath = Path().apply {
        moveTo(-10f * u, 0f)
        lineTo(-19f * u, -7f * u + tail * 3f * u)
        lineTo(-19f * u, 7f * u + tail * 3f * u)
        close()
    }
    drawPath(tailPath, col)
    drawOval(col, Offset(-12f * u, -7f * u), Size(26f * u, 14f * u))
    drawCircle(Color(0xFFFFFFFF).copy(alpha = a * 0.95f), 2.2f * u, Offset(9f * u, -1.5f * u))
    drawCircle(Color(0xFF0F2A4A).copy(alpha = a * 0.9f), 1.1f * u, Offset(9.5f * u, -1.5f * u))
    // Tiny bubble trail
    drawCircle(tint.copy(alpha = a * 0.35f), 2.5f * u, Offset(-22f * u, -6f * u), style = Stroke(1f * u))
}

private fun DrawScope.drawDeer(a: Float, stride: Float) {
    val u = 1.dp.toPx()
    val col = Color(0xFFD97706).copy(alpha = a * 0.65f)
    val leg = stride * 5f * u
    drawLine(col, Offset(-9f * u, 2f * u), Offset(-11f * u - leg, 14f * u), 2.2f * u, StrokeCap.Round)
    drawLine(col, Offset(8f * u, 2f * u), Offset(10f * u + leg, 14f * u), 2.2f * u, StrokeCap.Round)
    drawRoundRect(col, Offset(-12f * u, -7f * u), Size(24f * u, 10f * u), CornerRadius(5f * u, 5f * u))
    drawLine(col, Offset(9f * u, -5f * u), Offset(15f * u, -18f * u), 4.5f * u, StrokeCap.Round)
    drawCircle(col, 4.5f * u, Offset(17f * u, -19f * u))
    // Little antler
    drawLine(col, Offset(15f * u, -22f * u), Offset(12f * u, -29f * u), 1.4f * u, StrokeCap.Round)
    drawLine(col, Offset(13.5f * u, -25.5f * u), Offset(17f * u, -28f * u), 1.2f * u, StrokeCap.Round)
}

private fun DrawScope.drawTurtle(a: Float, step: Float) {
    val u = 1.dp.toPx()
    val shell = Color(0xFF10B981).copy(alpha = a * 0.72f)
    val skin = Color(0xFF6EE7B7).copy(alpha = a * 0.78f)
    drawOval(skin, Offset(-8f * u + step * 2f * u, 2f * u), Size(6f * u, 4f * u))
    drawOval(skin, Offset(4f * u - step * 2f * u, 2f * u), Size(6f * u, 4f * u))
    drawCircle(skin, 4.5f * u, Offset(14f * u, -1f * u))
    drawArc(shell, 180f, 180f, true, Offset(-12f * u, -11f * u), Size(24f * u, 20f * u))
    drawCircle(Color(0xFF0F172A).copy(alpha = a * 0.85f), 1.1f * u, Offset(15.5f * u, -2.5f * u))
}

private fun DrawScope.drawChick(a: Float, bob: Float) {
    val u = 1.dp.toPx()
    val col = Color(0xFFFDE047).copy(alpha = (a * 1.15f).coerceAtMost(0.75f))
    val orange = Color(0xFFF97316).copy(alpha = a * 0.85f)
    drawLine(orange, Offset(-2f * u, 6f * u), Offset(-2f * u + bob * 2f * u, 11f * u), 1.8f * u, StrokeCap.Round)
    drawLine(orange, Offset(3f * u, 6f * u), Offset(3f * u - bob * 2f * u, 11f * u), 1.8f * u, StrokeCap.Round)
    drawCircle(col, 9f * u, Offset(0f, -1f * u))
    drawCircle(Color(0xFFCA8A04).copy(alpha = a * 0.45f), 9f * u, Offset(0f, -1f * u), style = Stroke(1f * u))
    val beak = Path().apply {
        moveTo(8f * u, -2f * u)
        lineTo(13f * u, 0f)
        lineTo(8f * u, 2f * u)
        close()
    }
    drawPath(beak, orange)
    drawCircle(Color(0xFF1E293B).copy(alpha = a * 0.9f), 1.3f * u, Offset(4.5f * u, -3.5f * u))
}

private fun DrawScope.drawPolarBear(a: Float, stride: Float) {
    val u = 1.dp.toPx()
    val fur = Color(0xFFF8FAFC).copy(alpha = (a * 1.18f).coerceAtMost(0.78f))
    val outline = Color(0xFF94A3B8).copy(alpha = a * 0.55f)
    val dark = Color(0xFF0F2A4A).copy(alpha = a * 0.85f)
    val leg = stride * 4f * u
    // Legs
    drawRoundRect(fur, Offset(-22f * u + leg, 2f * u), Size(9f * u, 16f * u), CornerRadius(4f * u, 4f * u))
    drawRoundRect(fur, Offset(-8f * u - leg, 2f * u), Size(9f * u, 16f * u), CornerRadius(4f * u, 4f * u))
    drawRoundRect(fur, Offset(7f * u - leg, 2f * u), Size(9f * u, 16f * u), CornerRadius(4f * u, 4f * u))
    drawRoundRect(fur, Offset(18f * u + leg, 2f * u), Size(9f * u, 16f * u), CornerRadius(4f * u, 4f * u))
    // Round fluffy body
    drawOval(fur, Offset(-28f * u, -18f * u), Size(54f * u, 28f * u))
    drawOval(outline, Offset(-28f * u, -18f * u), Size(54f * u, 28f * u), style = Stroke(1.2f * u))
    // Tail puff
    drawCircle(fur, 4.5f * u, Offset(-29f * u, -6f * u))
    // Head & round ears
    drawCircle(fur, 4.5f * u, Offset(21f * u, -24f * u))
    drawCircle(fur, 4.5f * u, Offset(30f * u, -23f * u))
    drawOval(fur, Offset(16f * u, -22f * u), Size(22f * u, 18f * u))
    drawOval(outline, Offset(16f * u, -22f * u), Size(22f * u, 18f * u), style = Stroke(1.2f * u))
    // Eye & nose
    drawCircle(dark, 1.8f * u, Offset(30f * u, -15f * u))
    drawCircle(dark, 2.3f * u, Offset(37f * u, -12.5f * u))
}

private fun DrawScope.drawElephant(a: Float, stride: Float) {
    val u = 1.dp.toPx()
    val skin = Color(0xFF94A3B8).copy(alpha = a * 0.78f)
    val earCol = Color(0xFFCBD5E1).copy(alpha = a * 0.75f)
    val tuskCol = Color(0xFFFEF9C3).copy(alpha = a * 0.9f)
    val leg = stride * 4f * u
    // Legs
    drawRoundRect(skin, Offset(-22f * u + leg, 2f * u), Size(10f * u, 20f * u), CornerRadius(3.5f * u, 3.5f * u))
    drawRoundRect(skin, Offset(-7f * u - leg, 2f * u), Size(10f * u, 20f * u), CornerRadius(3.5f * u, 3.5f * u))
    drawRoundRect(skin, Offset(8f * u - leg, 2f * u), Size(10f * u, 20f * u), CornerRadius(3.5f * u, 3.5f * u))
    drawRoundRect(skin, Offset(20f * u + leg, 2f * u), Size(10f * u, 20f * u), CornerRadius(3.5f * u, 3.5f * u))
    // Tail
    drawLine(skin, Offset(-28f * u, -4f * u), Offset(-35f * u, 6f * u), 2.2f * u, StrokeCap.Round)
    // Big body
    drawOval(skin, Offset(-30f * u, -22f * u), Size(56f * u, 34f * u))
    // Head
    drawCircle(skin, 14f * u, Offset(27f * u, -14f * u))
    // Floppy big ear
    drawOval(earCol, Offset(12f * u, -25f * u), Size(16f * u, 20f * u))
    // Curled trunk
    val trunk = Path().apply {
        moveTo(38f * u, -12f * u)
        quadraticTo(50f * u, -4f * u, 46f * u, 10f * u)
        quadraticTo(44f * u, 14f * u, 39f * u, 11f * u)
    }
    drawPath(trunk, skin, style = Stroke(6.5f * u, cap = StrokeCap.Round))
    // Tiny cute tusk
    drawLine(tuskCol, Offset(35f * u, -4f * u), Offset(43f * u, 0f), 2.4f * u, StrokeCap.Round)
    // Eye
    drawCircle(Color(0xFF0F172A).copy(alpha = a * 0.9f), 1.9f * u, Offset(31f * u, -16f * u))
}

private fun DrawScope.drawGiraffe(a: Float, stride: Float) {
    val u = 1.dp.toPx()
    val yellow = Color(0xFFFCD34D).copy(alpha = a * 0.85f)
    val spot = Color(0xFFB45309).copy(alpha = a * 0.55f)
    val leg = stride * 4.5f * u
    // Tall slender legs
    drawLine(yellow, Offset(-12f * u, 0f), Offset(-14f * u + leg, 22f * u), 3.6f * u, StrokeCap.Round)
    drawLine(yellow, Offset(-5f * u, 0f), Offset(-4f * u - leg, 22f * u), 3.6f * u, StrokeCap.Round)
    drawLine(yellow, Offset(10f * u, 0f), Offset(9f * u - leg, 22f * u), 3.6f * u, StrokeCap.Round)
    drawLine(yellow, Offset(16f * u, 0f), Offset(18f * u + leg, 22f * u), 3.6f * u, StrokeCap.Round)
    // Body
    drawRoundRect(yellow, Offset(-16f * u, -12f * u), Size(34f * u, 16f * u), CornerRadius(8f * u, 8f * u))
    // Spots on body
    drawCircle(spot, 3f * u, Offset(-6f * u, -6f * u))
    drawCircle(spot, 2.5f * u, Offset(4f * u, -4f * u))
    drawCircle(spot, 2.8f * u, Offset(10f * u, -8f * u))
    // Long graceful neck
    drawLine(yellow, Offset(14f * u, -8f * u), Offset(22f * u, -42f * u), 7.5f * u, StrokeCap.Round)
    drawCircle(spot, 2.2f * u, Offset(17f * u, -20f * u))
    drawCircle(spot, 2.2f * u, Offset(20f * u, -30f * u))
    // Head + ossicones
    drawOval(yellow, Offset(18f * u, -49f * u), Size(14f * u, 10f * u))
    drawLine(spot, Offset(21f * u, -49f * u), Offset(20f * u, -55f * u), 1.8f * u, StrokeCap.Round)
    drawLine(spot, Offset(25f * u, -49f * u), Offset(25f * u, -55f * u), 1.8f * u, StrokeCap.Round)
    drawCircle(Color(0xFF0F172A).copy(alpha = a * 0.9f), 1.4f * u, Offset(26f * u, -45f * u))
}

private fun DrawScope.drawWhale(a: Float, tailWave: Float) {
    val u = 1.dp.toPx()
    val body = Color(0xFF0EA5E9).copy(alpha = a * 0.72f)
    val belly = Color(0xFFE0F2FE).copy(alpha = a * 0.8f)
    // Tail fluke
    val fluke = Path().apply {
        moveTo(-26f * u, 0f)
        lineTo(-42f * u, -12f * u + tailWave * 4f * u)
        lineTo(-36f * u, 0f + tailWave * 2f * u)
        lineTo(-42f * u, 12f * u + tailWave * 4f * u)
        close()
    }
    drawPath(fluke, body)
    // Rounded big body
    drawOval(body, Offset(-29f * u, -16f * u), Size(58f * u, 30f * u))
    // Soft belly arc
    drawArc(belly, 10f, 160f, false, Offset(-21f * u, -4f * u), Size(46f * u, 16f * u), style = Stroke(5.5f * u, cap = StrokeCap.Round))
    // Little fin
    drawOval(body, Offset(0f, 6f * u), Size(13f * u, 7f * u))
    // Happy eye
    drawCircle(Color(0xFF0F2A4A).copy(alpha = a * 0.9f), 1.9f * u, Offset(18f * u, -3f * u))
    // Cute water spout
    val spout = Color(0xFFBAE6FD).copy(alpha = a * 0.75f)
    drawLine(spout, Offset(16f * u, -17f * u), Offset(10f * u, -28f * u), 2f * u, StrokeCap.Round)
    drawLine(spout, Offset(16f * u, -17f * u), Offset(22f * u, -28f * u), 2f * u, StrokeCap.Round)
}

private fun DrawScope.drawLion(a: Float, stride: Float) {
    val u = 1.dp.toPx()
    val fur = Color(0xFFFBBF24).copy(alpha = a * 0.85f)
    val mane = Color(0xFFB45309).copy(alpha = a * 0.72f)
    val leg = stride * 4f * u
    // Tail with tuft
    drawLine(fur, Offset(-18f * u, -3f * u), Offset(-30f * u, -12f * u), 2.8f * u, StrokeCap.Round)
    drawCircle(mane, 4.2f * u, Offset(-31f * u, -13f * u))
    // Legs
    drawRoundRect(fur, Offset(-16f * u + leg, 2f * u), Size(7.5f * u, 14f * u), CornerRadius(3.5f * u, 3.5f * u))
    drawRoundRect(fur, Offset(-5f * u - leg, 2f * u), Size(7.5f * u, 14f * u), CornerRadius(3.5f * u, 3.5f * u))
    drawRoundRect(fur, Offset(7f * u - leg, 2f * u), Size(7.5f * u, 14f * u), CornerRadius(3.5f * u, 3.5f * u))
    drawRoundRect(fur, Offset(16f * u + leg, 2f * u), Size(7.5f * u, 14f * u), CornerRadius(3.5f * u, 3.5f * u))
    // Body
    drawRoundRect(fur, Offset(-19f * u, -11f * u), Size(40f * u, 17f * u), CornerRadius(8.5f * u, 8.5f * u))
    // Big fluffy mane + cute face
    drawCircle(mane, 14.5f * u, Offset(22f * u, -12f * u))
    drawCircle(fur, 9.5f * u, Offset(24f * u, -12f * u))
    drawCircle(fur, 3.2f * u, Offset(18f * u, -21f * u))
    drawCircle(fur, 3.2f * u, Offset(29f * u, -21f * u))
    drawCircle(Color(0xFF0F172A).copy(alpha = a * 0.9f), 1.6f * u, Offset(27f * u, -13f * u))
    drawCircle(Color(0xFF78350F).copy(alpha = a * 0.9f), 1.7f * u, Offset(32f * u, -10.5f * u))
}

