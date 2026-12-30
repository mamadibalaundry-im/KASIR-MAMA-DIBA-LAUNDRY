package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.EasterEggCatalog
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Cute blinking LED dot with soft radial halo glow.
 * Used for urgent TERLAMBAT orders and live status indicators.
 */
@Composable
fun BlinkingLedDot(
    color: Color,
    size: Dp = 10.dp,
    blinkSpeedMs: Int = 550,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "ledBlink")
    val pulse by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = blinkSpeedMs, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ledPulse",
    )

    Box(
        modifier = modifier.size(size * 1.9f),
        contentAlignment = Alignment.Center,
    ) {
        // Outer soft glowing ring
        Box(
            modifier = Modifier
                .size(size * (1.1f + pulse * 0.7f))
                .alpha((1f - pulse * 0.45f) * 0.45f)
                .clip(CircleShape)
                .background(color),
        )
        // Bright inner LED core
        Box(
            modifier = Modifier
                .size(size)
                .alpha(0.35f + pulse * 0.65f)
                .clip(CircleShape)
                .background(color),
        )
    }
}

/**
 * Gentle, playful floating laundry soap bubbles + 20 cute random surprise animations
 * (peeking mascot, rainbow, folded shirt, paper plane, crown, moon, sun, clouds, confetti, etc.).
 * Lightweight pure Canvas overlay designed to run smoothly on Redmi 9C and all Android devices.
 */
@Composable
fun FloatingLaundryBubbles(
    tintColor: Color = Color(0xFF38BDF8),
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    if (!enabled) return
    val transition = rememberInfiniteTransition(label = "idleBubbles")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "bubblePhase",
    )

    var activeSurprise by remember { mutableStateOf<SurpriseEvent?>(null) }
    val surpriseProgress = remember { Animatable(0f) }
    var lastKindIndex by remember { mutableIntStateOf(-1) }

    var activeAnimal by remember { mutableStateOf<AnimalEvent?>(null) }
    val animalProgress = remember { Animatable(0f) }
    var lastAnimalIndex by remember { mutableIntStateOf(-1) }

    LaunchedEffect(Unit) {
        delay(2_000L)
        val kinds = SurpriseKind.entries
        while (true) {
            var nextIdx = Random.nextInt(kinds.size)
            if (kinds.size > 1 && nextIdx == lastKindIndex) {
                nextIdx = (nextIdx + 1) % kinds.size
            }
            lastKindIndex = nextIdx
            val picked = kinds[nextIdx]
            val event = SurpriseEvent(
                kind = picked,
                seed = Random.nextInt(1, 10_000),
                fromRight = Random.nextBoolean(),
                verticalFraction = 0.22f + Random.nextFloat() * 0.46f,
            )
            activeSurprise = event
            surpriseProgress.snapTo(0f)
            surpriseProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = picked.durationMs, easing = LinearEasing),
            )
            activeSurprise = null
            // Gentle gap between surprises (5.5 - 9 seconds) so the screen feels alive & calm
            delay(Random.nextLong(5_500L, 9_000L))
        }
    }

    LaunchedEffect(Unit) {
        delay(900L)
        val animals = AnimalKind.entries
        while (true) {
            var nextIdx = Random.nextInt(animals.size)
            if (animals.size > 1 && nextIdx == lastAnimalIndex) {
                nextIdx = (nextIdx + 1) % animals.size
            }
            lastAnimalIndex = nextIdx
            val picked = animals[nextIdx]
            val lane = if (picked.preferLowerLane) {
                0.56f + Random.nextFloat() * 0.30f
            } else {
                0.18f + Random.nextFloat() * 0.42f
            }
            activeAnimal = AnimalEvent(
                kind = picked,
                fromRight = Random.nextBoolean(),
                laneFraction = lane,
                tintVariant = Random.nextInt(3),
            )
            animalProgress.snapTo(0f)
            animalProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = picked.durationMs, easing = LinearEasing),
            )
            activeAnimal = null
            delay(Random.nextLong(2_600L, 5_200L))
        }
    }

    val p = surpriseProgress.value
    val ap = animalProgress.value

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // 1. Calm continuous floating soap bubbles
        val bubbles = listOf(
            Triple(0.14f, 0.16f, 22f),
            Triple(0.86f, 0.12f, 28f),
            Triple(0.76f, 0.40f, 14f),
            Triple(0.10f, 0.56f, 16f),
            Triple(0.90f, 0.72f, 20f),
            Triple(0.24f, 0.84f, 13f),
        )
        bubbles.forEachIndexed { idx, (fx, fy, radius) ->
            val offsetPhase = phase + idx * 1.15f
            val dx = cos(offsetPhase.toDouble()).toFloat() * (10f + idx * 2f)
            val dy = sin(offsetPhase.toDouble() * 1.2).toFloat() * (14f + idx * 2f)
            val center = Offset(w * fx + dx, h * fy + dy)
            val pulseScale = 0.92f + 0.10f * sin(offsetPhase.toDouble() * 1.5).toFloat()
            val r = radius * pulseScale

            drawCircle(color = tintColor.copy(alpha = 0.06f), radius = r, center = center)
            drawCircle(color = tintColor.copy(alpha = 0.14f), radius = r, center = center, style = Stroke(width = 1.6f))
            drawCircle(color = PureWhite.copy(alpha = 0.35f), radius = r * 0.24f, center = Offset(center.x - r * 0.30f, center.y - r * 0.30f))
        }

        // 2. Cute walking/hopping animal silhouettes (12 varieties: bunny, butterfly, orange/black/white cats, etc.)
        activeAnimal?.let { animal ->
            drawAnimalSilhouette(event = animal, p = ap, baseTint = tintColor)
        }

        // 3. Random cute surprise animation (20 varieties)
        activeSurprise?.let { surprise ->
            drawRandomSurprise(surprise = surprise, p = p, tintColor = tintColor)
        }
    }
}

/**
 * Reusable breathing Easter Egg quote banner (6,480 unique messages!).
 * Automatically rotates to a new random message every few seconds with smooth animation,
 * and can also be tapped anytime to open the full quote dialog.
 */
val LocalEasterEggEnabled = compositionLocalOf { true }

@Composable
fun EasterEggQuoteBanner(
    accentColor: Color,
    containerColor: Color = PureWhite,
    borderColor: Color = accentColor.copy(alpha = 0.22f),
    textColor: Color = Color(0xFF334155),
    sparkleColor: Color = Color(0xFFF59E0B),
    autoRotateMillis: Long = 13_000L,
    modifier: Modifier = Modifier,
) {
    if (!LocalEasterEggEnabled.current) return
    var currentMsg by remember { mutableStateOf(EasterEggCatalog.randomMessage()) }
    var showDialog by remember { mutableStateOf(false) }

    // Auto-rotate randomly every few seconds while dialog is closed
    LaunchedEffect(showDialog) {
        if (!showDialog) {
            while (true) {
                delay(autoRotateMillis)
                currentMsg = EasterEggCatalog.randomMessage(currentMsg.index)
            }
        }
    }

    val transition = rememberInfiniteTransition(label = "sparkleIdle")
    val breathe by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "sparkleScale",
    )

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = sparkleColor,
                    )
                    Text(
                        text = currentMsg.category.label,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF0F2A4A),
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = currentMsg.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFF1E293B),
                    )
                    Text(
                        text = "Pesan #${currentMsg.index} dari ${currentMsg.total} • Semangat Mama Diba!",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMuted,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { currentMsg = EasterEggCatalog.randomMessage(currentMsg.index) },
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("easter_egg_next_button"),
                ) {
                    Text("Pesan Lain")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Tutup")
                }
            },
        )
    }

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = tween(durationMillis = 260))
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable {
                currentMsg = EasterEggCatalog.randomMessage(currentMsg.index)
                showDialog = true
            }
            .testTag("easter_egg_strip"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = "Pesan semangat Mama Diba",
                tint = sparkleColor,
                modifier = Modifier
                    .size(16.dp)
                    .scale(breathe),
            )
            AnimatedContent(
                targetState = currentMsg,
                transitionSpec = {
                    (slideInVertically(tween(380)) { it / 2 } + fadeIn(tween(380)))
                        .togetherWith(slideOutVertically(tween(300)) { -it / 2 } + fadeOut(tween(300)))
                },
                modifier = Modifier.weight(1f),
                label = "easterEggTextSwap",
            ) { msg ->
                val isIslamic = msg.category == EasterEggCatalog.Category.AYAT_QURAN ||
                    msg.category == EasterEggCatalog.Category.MUTIARA_ISLAM
                val badgeTint = if (isIslamic) Color(0xFF059669) else accentColor
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = msg.text,
                        style = MaterialTheme.typography.labelMedium.copy(lineHeight = 18.sp),
                        color = textColor,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        color = badgeTint.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(50.dp),
                    ) {
                        Text(
                            text = when (msg.category) {
                                EasterEggCatalog.Category.AYAT_QURAN -> "QS"
                                EasterEggCatalog.Category.MUTIARA_ISLAM -> "ISLAM"
                                else -> "#${msg.index}"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = badgeTint,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}
