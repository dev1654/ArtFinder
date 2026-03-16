package com.example.artfinder.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.artfinder.ui.theme.*
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay

class SplashActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ArtFinderTheme {
                SplashScreen(
                    onFinished = {
                        // If user is already logged in, go straight to MainActivity
                        // Otherwise go to LoginActivity — fixes the auth flow
                        val destination = if (FirebaseAuth.getInstance().currentUser != null) {
                            MainActivity::class.java
                        } else {
                            LoginActivity::class.java
                        }
                        startActivity(Intent(this, destination))
                        finish()
                        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                    }
                )
            }
        }
    }
}

@Composable
fun SplashScreen(onFinished: () -> Unit) {

    val logoProgress = remember { Animatable(0f) }
    val wordmarkAlpha = remember { Animatable(0f) }
    val shimmerOffset = remember { Animatable(-1f) }
    val screenAlpha = remember { Animatable(1f) }
    val logoScale = remember { Animatable(0.85f) }
    val taglineAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        logoProgress.animateTo(
            1f,
            animationSpec = tween(900, easing = EaseOutCubic)
        )
        wordmarkAlpha.animateTo(
            1f,
            animationSpec = tween(400, easing = EaseOutQuart)
        )
        logoScale.animateTo(
            1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)
        )
        taglineAlpha.animateTo(
            1f,
            animationSpec = tween(300)
        )
        shimmerOffset.animateTo(
            2f,
            animationSpec = tween(700, easing = EaseInOutSine)
        )
        delay(400)
        screenAlpha.animateTo(
            0f,
            animationSpec = tween(400, easing = EaseInQuart)
        )
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(screenAlpha.value)
            .background(Black),
        contentAlignment = Alignment.Center
    ) {

        Canvas(
            modifier = Modifier
                .size(280.dp)
                .alpha(logoProgress.value * 0.35f)
        ) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFC9A84C).copy(alpha = 0.25f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension / 2
                )
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {

            Box(
                modifier = Modifier
                    .scale(logoScale.value)
                    .size(120.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArtFinderLogo(
                        progress     = logoProgress.value,
                        shimmerPos   = shimmerOffset.value,
                        goldColor    = Color(0xFFC9A84C),
                        goldLight    = Color(0xFFF5D78E)
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Box {
                Text(
                    text      = "ARTFINDER",
                    fontSize  = 22.sp,
                    fontFamily = SansBody,
                    fontWeight = FontWeight.W300,
                    letterSpacing = 10.sp,
                    color     = TextPrimary.copy(alpha = wordmarkAlpha.value),
                    modifier  = Modifier.alpha(wordmarkAlpha.value)
                )
                if (shimmerOffset.value > -1f) {
                    Canvas(
                        modifier = Modifier
                            .matchParentSize()
                            .alpha(0.6f)
                    ) {
                        val shimmerX = shimmerOffset.value * size.width
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0xFFF5D78E).copy(alpha = 0.5f),
                                    Color.Transparent
                                ),
                                start = Offset(shimmerX - 60f, 0f),
                                end   = Offset(shimmerX + 60f, 0f)
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text          = "Discover · Document · Collect",
                fontSize      = 10.sp,
                fontFamily    = SansBody,
                fontWeight    = FontWeight.W300,
                letterSpacing = 2.sp,
                color         = Color(0xFFC9A84C).copy(alpha = taglineAlpha.value * 0.7f),
                modifier      = Modifier.alpha(taglineAlpha.value)
            )
        }

        Text(
            text      = "v1.0",
            fontSize  = 9.sp,
            color     = TextMuted.copy(alpha = taglineAlpha.value * 0.4f),
            letterSpacing = 2.sp,
            modifier  = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 48.dp)
                .alpha(taglineAlpha.value)
        )
    }
}

private fun DrawScope.drawArtFinderLogo(
    progress: Float,
    shimmerPos: Float,
    goldColor: Color,
    goldLight: Color
) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r  = size.minDimension / 2f

    val strokeMain   = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
    val strokeThin   = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)

    val diamondR = r * 0.82f
    val diamondPath = Path().apply {
        moveTo(cx, cy - diamondR)
        lineTo(cx + diamondR, cy)
        lineTo(cx, cy + diamondR)
        lineTo(cx - diamondR, cy)
        close()
    }
    val outerProgress = (progress * 1.4f).coerceIn(0f, 1f)
    drawArcPath(diamondPath, outerProgress, goldColor, strokeMain)

    val circleProgress = ((progress - 0.2f) * 2f).coerceIn(0f, 1f)
    if (circleProgress > 0f) {
        drawArc(
            color      = goldColor.copy(alpha = circleProgress * 0.9f),
            startAngle = -90f,
            sweepAngle = 360f * circleProgress,
            useCenter  = false,
            topLeft    = Offset(cx - r * 0.44f, cy - r * 0.44f),
            size       = Size(r * 0.88f, r * 0.88f),
            style      = strokeMain
        )
    }

    val dotProgress = ((progress - 0.55f) * 3f).coerceIn(0f, 1f)
    if (dotProgress > 0f) {
        drawCircle(
            brush  = Brush.radialGradient(
                listOf(goldLight, goldColor),
                center = Offset(cx, cy),
                radius = 8.dp.toPx()
            ),
            radius = 5.dp.toPx() * dotProgress,
            center = Offset(cx, cy),
            alpha  = dotProgress
        )
    }

    val lineProgress = ((progress - 0.45f) * 2.5f).coerceIn(0f, 1f)
    if (lineProgress > 0f) {
        val lineLen = r * 0.28f * lineProgress
        val gapR    = r * 0.26f
        drawLine(goldColor.copy(alpha = lineProgress * 0.5f), Offset(cx - gapR - lineLen, cy), Offset(cx - gapR, cy), strokeThin.width)
        drawLine(goldColor.copy(alpha = lineProgress * 0.5f), Offset(cx + gapR, cy), Offset(cx + gapR + lineLen, cy), strokeThin.width)
        drawLine(goldColor.copy(alpha = lineProgress * 0.5f), Offset(cx, cy - gapR - lineLen), Offset(cx, cy - gapR), strokeThin.width)
        drawLine(goldColor.copy(alpha = lineProgress * 0.5f), Offset(cx, cy + gapR), Offset(cx, cy + gapR + lineLen), strokeThin.width)
    }

    val cornerProgress = ((progress - 0.6f) * 3f).coerceIn(0f, 1f)
    if (cornerProgress > 0f) {
        val bOff  = r * 0.72f
        val bSize = r * 0.14f * cornerProgress
        val bAlpha = cornerProgress * 0.6f
        listOf(
            Offset(cx - bOff, cy - bOff),
            Offset(cx + bOff, cy - bOff),
            Offset(cx + bOff, cy + bOff),
            Offset(cx - bOff, cy + bOff)
        ).forEachIndexed { i, pt ->
            val angle = 45f + i * 90f
            rotate(degrees = angle, pivot = pt) {
                drawLine(goldColor.copy(alpha = bAlpha), Offset(pt.x - bSize, pt.y), Offset(pt.x + bSize, pt.y), strokeThin.width)
                drawLine(goldColor.copy(alpha = bAlpha), Offset(pt.x, pt.y - bSize), Offset(pt.x, pt.y), strokeThin.width)
            }
        }
    }

    if (shimmerPos in 0f..1.5f) {
        val shimX = shimmerPos * size.width
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, goldLight.copy(alpha = 0.15f), Color.Transparent),
                start = Offset(shimX - 40f, 0f),
                end   = Offset(shimX + 40f, size.height)
            ),
            size = this.size
        )
    }
}

private fun DrawScope.drawArcPath(path: Path, progress: Float, color: Color, stroke: Stroke) {
    if (progress <= 0f) return
    if (progress >= 1f) { drawPath(path, color, style = stroke); return }
    val pathEffect = PathEffect.dashPathEffect(floatArrayOf(100_000f * progress, 100_000f * (1f - progress)), 0f)
    drawPath(path = path, color = color, style = Stroke(width = stroke.width, cap = stroke.cap, pathEffect = pathEffect))
}