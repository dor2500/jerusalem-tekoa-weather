package com.dor2500.jerusalemweather.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dor2500.jerusalemweather.data.model.ClothingIconType

/**
 * Custom animated Canvas-drawn clothing icons with subtle breathing/swaying motion.
 */
@Composable
fun AnimatedClothingIcon(
    type: ClothingIconType,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    tint: Color = Color(0xFF38BDF8)
) {
    val infinite = rememberInfiniteTransition(label = "clothAnim")
    val sway by infinite.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sway"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.065f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        rotate(degrees = sway, pivot = Offset(w / 2f, h * 0.25f)) {
            when (type) {
                ClothingIconType.T_SHIRT -> {
                    val path = Path().apply {
                        moveTo(w * 0.28f, h * 0.18f)
                        lineTo(w * 0.40f, h * 0.14f)
                        quadraticTo(w * 0.50f, h * 0.24f, w * 0.60f, h * 0.14f)
                        lineTo(w * 0.72f, h * 0.18f)
                        lineTo(w * 0.88f, h * 0.36f)
                        lineTo(w * 0.76f, h * 0.48f)
                        lineTo(w * 0.68f, h * 0.39f)
                        lineTo(w * 0.68f, h * 0.84f)
                        lineTo(w * 0.32f, h * 0.84f)
                        lineTo(w * 0.32f, h * 0.39f)
                        lineTo(w * 0.24f, h * 0.48f)
                        lineTo(w * 0.12f, h * 0.36f)
                        close()
                    }
                    drawPath(path, color = tint.copy(alpha = 0.22f))
                    drawPath(path, color = tint, style = stroke)
                }

                ClothingIconType.LONG_SLEEVE -> {
                    val path = Path().apply {
                        moveTo(w * 0.30f, h * 0.18f)
                        lineTo(w * 0.42f, h * 0.14f)
                        quadraticTo(w * 0.50f, h * 0.23f, w * 0.58f, h * 0.14f)
                        lineTo(w * 0.70f, h * 0.18f)
                        lineTo(w * 0.90f, h * 0.62f)
                        lineTo(w * 0.78f, h * 0.67f)
                        lineTo(w * 0.67f, h * 0.40f)
                        lineTo(w * 0.67f, h * 0.85f)
                        lineTo(w * 0.33f, h * 0.85f)
                        lineTo(w * 0.33f, h * 0.40f)
                        lineTo(w * 0.22f, h * 0.67f)
                        lineTo(w * 0.10f, h * 0.62f)
                        close()
                    }
                    drawPath(path, color = tint.copy(alpha = 0.22f))
                    drawPath(path, color = tint, style = stroke)
                }

                ClothingIconType.HOODIE -> {
                    // Hood
                    drawArc(
                        color = tint,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(w * 0.34f, h * 0.08f),
                        size = Size(w * 0.32f, h * 0.22f),
                        style = stroke
                    )
                    val body = Path().apply {
                        moveTo(w * 0.30f, h * 0.22f)
                        lineTo(w * 0.70f, h * 0.22f)
                        lineTo(w * 0.88f, h * 0.64f)
                        lineTo(w * 0.75f, h * 0.68f)
                        lineTo(w * 0.68f, h * 0.44f)
                        lineTo(w * 0.68f, h * 0.86f)
                        lineTo(w * 0.32f, h * 0.86f)
                        lineTo(w * 0.32f, h * 0.44f)
                        lineTo(w * 0.25f, h * 0.68f)
                        lineTo(w * 0.12f, h * 0.64f)
                        close()
                    }
                    drawPath(body, color = tint.copy(alpha = 0.25f))
                    drawPath(body, color = tint, style = stroke)
                }

                ClothingIconType.COAT, ClothingIconType.HEAVY_COAT -> {
                    val isHeavy = type == ClothingIconType.HEAVY_COAT
                    val coatPath = Path().apply {
                        moveTo(w * 0.28f, h * 0.16f)
                        lineTo(w * 0.42f, h * 0.14f)
                        lineTo(w * 0.50f, h * 0.26f)
                        lineTo(w * 0.58f, h * 0.14f)
                        lineTo(w * 0.72f, h * 0.16f)
                        lineTo(w * 0.88f, h * 0.66f)
                        lineTo(w * 0.75f, h * 0.70f)
                        lineTo(w * 0.68f, h * 0.44f)
                        lineTo(w * 0.70f, h * 0.88f)
                        lineTo(w * 0.30f, h * 0.88f)
                        lineTo(w * 0.32f, h * 0.44f)
                        lineTo(w * 0.25f, h * 0.70f)
                        lineTo(w * 0.12f, h * 0.66f)
                        close()
                    }
                    drawPath(coatPath, color = tint.copy(alpha = if (isHeavy) 0.34f else 0.22f))
                    drawPath(coatPath, color = tint, style = stroke)
                    // Zipper / buttons
                    drawLine(
                        color = tint,
                        start = Offset(w * 0.50f, h * 0.28f),
                        end = Offset(w * 0.50f, h * 0.86f),
                        strokeWidth = w * 0.045f
                    )
                    if (isHeavy) {
                        drawLine(tint, Offset(w * 0.34f, h * 0.52f), Offset(w * 0.66f, h * 0.52f), w * 0.035f)
                        drawLine(tint, Offset(w * 0.33f, h * 0.68f), Offset(w * 0.67f, h * 0.68f), w * 0.035f)
                    }
                }

                ClothingIconType.RAIN_COAT -> {
                    val hood = Path().apply {
                        moveTo(w * 0.32f, h * 0.26f)
                        quadraticTo(w * 0.50f, h * 0.04f, w * 0.68f, h * 0.26f)
                        lineTo(w * 0.86f, h * 0.68f)
                        lineTo(w * 0.72f, h * 0.72f)
                        lineTo(w * 0.66f, h * 0.46f)
                        lineTo(w * 0.68f, h * 0.88f)
                        lineTo(w * 0.32f, h * 0.88f)
                        lineTo(w * 0.34f, h * 0.46f)
                        lineTo(w * 0.28f, h * 0.72f)
                        lineTo(w * 0.14f, h * 0.68f)
                        close()
                    }
                    drawPath(hood, color = Color(0xFF38BDF8).copy(alpha = 0.26f))
                    drawPath(hood, color = tint, style = stroke)
                    // Animated droplet
                    translate(top = (pulse - 1f) * 28f) {
                        drawCircle(Color(0xFF7DD3FC), radius = w * 0.045f, center = Offset(w * 0.82f, h * 0.22f))
                    }
                }

                ClothingIconType.UMBRELLA -> {
                    drawArc(
                        color = tint,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(w * 0.14f, h * 0.18f),
                        size = Size(w * 0.72f, h * 0.56f)
                    )
                    drawLine(
                        color = tint,
                        start = Offset(w * 0.50f, h * 0.14f),
                        end = Offset(w * 0.50f, h * 0.82f),
                        strokeWidth = w * 0.06f,
                        cap = StrokeCap.Round
                    )
                    drawArc(
                        color = tint,
                        startAngle = 0f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(w * 0.50f, h * 0.74f),
                        size = Size(w * 0.16f, h * 0.14f),
                        style = stroke
                    )
                }

                ClothingIconType.SCARF_BEANIE -> {
                    // Beanie
                    drawArc(
                        color = tint,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(w * 0.22f, h * 0.18f),
                        size = Size(w * 0.56f, h * 0.52f)
                    )
                    drawCircle(tint, radius = w * 0.07f * pulse, center = Offset(w * 0.50f, h * 0.13f))
                    drawRoundRect(
                        color = tint.copy(alpha = 0.4f),
                        topLeft = Offset(w * 0.18f, h * 0.44f),
                        size = Size(w * 0.64f, h * 0.14f),
                        cornerRadius = CornerRadius(w * 0.06f)
                    )
                    // Scarf tail
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(w * 0.26f, h * 0.64f),
                        size = Size(w * 0.48f, h * 0.12f),
                        cornerRadius = CornerRadius(w * 0.05f)
                    )
                    drawRoundRect(
                        color = tint.copy(alpha = 0.75f),
                        topLeft = Offset(w * 0.54f, h * 0.68f),
                        size = Size(w * 0.14f, h * 0.22f),
                        cornerRadius = CornerRadius(w * 0.04f)
                    )
                }

                ClothingIconType.SUNGLASSES -> {
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(w * 0.12f, h * 0.36f),
                        size = Size(w * 0.32f, h * 0.24f),
                        cornerRadius = CornerRadius(w * 0.08f)
                    )
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(w * 0.56f, h * 0.36f),
                        size = Size(w * 0.32f, h * 0.24f),
                        cornerRadius = CornerRadius(w * 0.08f)
                    )
                    drawLine(
                        color = tint,
                        start = Offset(w * 0.44f, h * 0.44f),
                        end = Offset(w * 0.56f, h * 0.44f),
                        strokeWidth = w * 0.06f
                    )
                }
            }
        }
    }
}
