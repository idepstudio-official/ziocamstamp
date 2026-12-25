package com.idepstudio.ziocamstamp.feature.splash

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.idepstudio.ziocamstamp.R
import com.idepstudio.ziocamstamp.core.designsystem.theme.ZioColors
import com.idepstudio.ziocamstamp.core.designsystem.theme.ZioTextStyles
import kotlinx.coroutines.delay

/**
 * 2-Stage Branded Splash Screen:
 * Stage 0 (2.1s): ZioCamStamp geometric logo + "Zio" (Yellow) + "CamStamp" (White)
 * Stage 1 (1.8s): Smooth crossfade to IDEP STUDIO mark & credit
 */
@Composable
fun ZioSplashScreen(
    onFinished: () -> Unit
) {
    var stage by remember { mutableIntStateOf(0) }
    var stageVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        // Stage 0: Fade in ZioCamStamp -> hold -> fade out (redup)
        stageVisible = true
        delay(1_900L)
        stageVisible = false
        delay(480L)

        // Stage 1: Fade in IDEP Studio -> hold -> fade out (redup)
        stage = 1
        stageVisible = true
        delay(1_700L)
        stageVisible = false
        delay(420L)

        onFinished()
    }

    val stageAlpha by animateFloatAsState(
        targetValue = if (stageVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "splash_fade_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ZioColors.Background)
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        if (stage == 0) {
            Column(
                modifier = Modifier.alpha(stageAlpha),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                ZioBrandMark(size = 96.dp)
                Spacer(modifier = Modifier.height(22.dp))
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = ZioColors.PrimaryYellow,
                                fontWeight = FontWeight.ExtraBold
                            )
                        ) {
                            append("Zio")
                        }
                        withStyle(
                            SpanStyle(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        ) {
                            append("CamStamp")
                        }
                    },
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 32.sp,
                        letterSpacing = (-0.6).sp
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Capture Every Moment. Stamp Every Story.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZioColors.TextSecondary
                )
            }
        } else {
            Column(
                modifier = Modifier.alpha(stageAlpha),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "DEVELOPED BY",
                    style = ZioTextStyles.MonoBadge.copy(letterSpacing = 2.4.sp),
                    color = ZioColors.TextTertiary
                )
                Spacer(modifier = Modifier.height(14.dp))
                Image(
                    painter = painterResource(id = R.drawable.idep_studio_logo),
                    contentDescription = "IDEP Studio Logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(width = 220.dp, height = 110.dp)
                )
            }
        }
    }
}

/**
 * Option B ZioCamStamp brand mark: Minimalist geometric Camera housing + Yellow Location Pin lens + Z.
 * Matches ic_launcher_foreground.xml 1:1 on the exact 108x108 coordinate grid.
 */
@Composable
fun ZioBrandMark(
    size: Dp = 88.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val sx = this.size.width / 108f
        val sy = this.size.height / 108f
        fun x(v: Float) = v * sx
        fun y(v: Float) = v * sy

        // Matte obsidian rounded app badge backing
        drawRoundRect(
            color = Color(0xFF111113),
            topLeft = Offset.Zero,
            size = Size(this.size.width, this.size.height),
            cornerRadius = CornerRadius(x(22f), y(22f))
        )

        // Subtle outer hairline border for clean separation on dark splash background
        drawRoundRect(
            color = Color.White.copy(alpha = 0.10f),
            topLeft = Offset(x(0.8f), y(0.8f)),
            size = Size(this.size.width - x(1.6f), this.size.height - y(1.6f)),
            cornerRadius = CornerRadius(x(22f), y(22f)),
            style = Stroke(width = x(1.2f))
        )

        // Top-left yellow shutter button bar
        drawRoundRect(
            color = ZioColors.PrimaryYellow,
            topLeft = Offset(x(26f), y(21f)),
            size = Size(x(11f), y(3.8f)),
            cornerRadius = CornerRadius(x(1.6f), y(1.6f))
        )

        // Minimalist geometric camera body + top prism
        val cameraPath = Path().apply {
            moveTo(x(28f), y(28f))
            lineTo(x(40f), y(28f))
            lineTo(x(44.5f), y(21.5f))
            lineTo(x(63.5f), y(21.5f))
            lineTo(x(68f), y(28f))
            lineTo(x(80f), y(28f))
            cubicTo(x(85f), y(28f), x(89f), y(32f), x(89f), y(37f))
            lineTo(x(89f), y(73f))
            cubicTo(x(89f), y(78f), x(85f), y(82f), x(80f), y(82f))
            lineTo(x(28f), y(82f))
            cubicTo(x(23f), y(82f), x(19f), y(78f), x(19f), y(73f))
            lineTo(x(19f), y(37f))
            cubicTo(x(19f), y(32f), x(23f), y(28f), x(28f), y(28f))
            close()
        }
        drawPath(path = cameraPath, color = Color(0xFF18181B))
        drawPath(
            path = cameraPath,
            color = Color.White,
            style = Stroke(width = x(4.2f), join = StrokeJoin.Round)
        )

        // Top-right white viewfinder flash dot
        drawCircle(
            color = Color.White,
            radius = x(2.7f),
            center = Offset(x(77.5f), y(38f))
        )

        // Center lens = solid Zio Yellow location pin
        val pinPath = Path().apply {
            moveTo(x(54f), y(35.5f))
            cubicTo(x(45.2f), y(35.5f), x(38.2f), y(42.5f), x(38.2f), y(51.2f))
            cubicTo(x(38.2f), y(60.8f), x(49.4f), y(69.8f), x(53f), y(73.5f))
            cubicTo(x(53.6f), y(74.1f), x(54.4f), y(74.1f), x(55f), y(73.5f))
            cubicTo(x(58.6f), y(69.8f), x(69.8f), y(60.8f), x(69.8f), y(51.2f))
            cubicTo(x(69.8f), y(42.5f), x(62.8f), y(35.5f), x(54f), y(35.5f))
            close()
        }
        drawPath(path = pinPath, color = ZioColors.PrimaryYellow)

        // Crisp geometric Z inside the yellow pin
        val zPath = Path().apply {
            moveTo(x(47.2f), y(45.8f))
            lineTo(x(60.8f), y(45.8f))
            lineTo(x(47.2f), y(56.6f))
            lineTo(x(60.8f), y(56.6f))
        }
        drawPath(
            path = zPath,
            color = Color(0xFF111113),
            style = Stroke(
                width = x(3.9f),
                cap = StrokeCap.Square,
                join = StrokeJoin.Miter
            )
        )
    }
}

/**
 * Minimalist geometric monogram for IDEP STUDIO.
 */
@Composable
fun IdepStudioMark(
    size: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeW = w * 0.075f

        // Outer architectural square
        drawRoundRect(
            color = Color(0xFF171717),
            topLeft = Offset(strokeW, strokeW),
            size = Size(w - strokeW * 2f, h - strokeW * 2f),
            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
        )
        drawRoundRect(
            color = ZioColors.Border,
            topLeft = Offset(strokeW, strokeW),
            size = Size(w - strokeW * 2f, h - strokeW * 2f),
            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
            style = Stroke(width = strokeW * 0.55f)
        )

        // Geometric "I" pillar in Yellow
        drawLine(
            color = ZioColors.PrimaryYellow,
            start = Offset(w * 0.33f, h * 0.28f),
            end = Offset(w * 0.33f, h * 0.72f),
            strokeWidth = strokeW * 1.15f,
            cap = StrokeCap.Square
        )

        // Geometric "D" / bracket arc in crisp White
        val dPath = Path().apply {
            moveTo(w * 0.49f, h * 0.28f)
            lineTo(w * 0.60f, h * 0.28f)
            cubicTo(
                w * 0.76f, h * 0.28f,
                w * 0.76f, h * 0.72f,
                w * 0.60f, h * 0.72f
            )
            lineTo(w * 0.49f, h * 0.72f)
            close()
        }
        drawPath(
            path = dPath,
            color = Color.White,
            style = Stroke(width = strokeW * 0.95f, join = StrokeJoin.Miter)
        )
    }
}
