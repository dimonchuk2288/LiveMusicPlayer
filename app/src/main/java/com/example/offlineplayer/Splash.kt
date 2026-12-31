package com.example.offlineplayer

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The start animation. It covers the app while the first screen is being built: the letter of the logo
 * settles in, sound rings run out from it, then everything opens into the app.
 */
@Composable
fun Splash(ink: Color, accent: Color, onDone: () -> Unit) {
    val logo = remember { Animatable(0f) }
    val waves = remember { Animatable(0f) }
    val name = remember { Animatable(0f) }
    val leave = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { logo.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = 260f)) }
        launch { waves.animateTo(1f, tween(1300, easing = LinearEasing)) }
        delay(280)
        name.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        delay(420)
        leave.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        onDone()
    }
    Box(
        Modifier.fillMaxSize().graphicsLayer { alpha = 1f - leave.value }.background(Color(0xFF0B0C12))
            // Nothing under the start screen can be tapped by accident.
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val glow = 190.dp.toPx() * (0.6f + 0.4f * logo.value)
            drawCircle(
                Brush.radialGradient(
                    listOf(accent.copy(alpha = 0.32f * logo.value.coerceIn(0f, 1f)), Color.Transparent),
                    center = center, radius = glow
                ),
                radius = glow
            )
            for (ring in 0..2) {
                val t = waves.value * 1.6f - ring * 0.3f
                if (t <= 0f || t >= 1f) continue
                drawCircle(
                    Color.White.copy(alpha = 0.22f * (1f - t)),
                    radius = 60.dp.toPx() + 190.dp.toPx() * t,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        }
        Box(
            Modifier.graphicsLayer {
                val s = 0.7f + 0.3f * logo.value + 0.5f * leave.value
                scaleX = s
                scaleY = s
                alpha = logo.value.coerceIn(0f, 1f)
            },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.mipmap.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.size(250.dp)
            )
        }
        Text(
            "Live music player", color = ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.offset(y = 120.dp).graphicsLayer {
                alpha = name.value
                translationY = (1f - name.value) * 14.dp.toPx()
            }
        )
    }
}
