package com.tyretrack.app.presentation.components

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
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TyreLogo(size: Dp = 148.dp, accent: Color = Color(0xFFE85D04)) {
    val pulse by rememberInfiniteTransition(label = "logo-pulse").animateFloat(
        initialValue = 0.97f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo-scale"
    )

    Canvas(Modifier.size(size)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val radius = this.size.minDimension * 0.43f
        val treadRadius = radius * 0.92f
        val treadLength = radius * 0.22f
        val treadWidth = radius * 0.12f

        drawCircle(color = Color(0xFF15191C), radius = radius * pulse)
        drawCircle(color = Color(0xFF2D3438), radius = radius * 0.77f)
        drawCircle(color = accent, radius = radius * 0.56f)
        drawCircle(color = Color(0xFF15191C), radius = radius * 0.39f)
        drawCircle(color = accent, radius = radius * 0.12f)

        for (index in 0 until 24) {
            val angle = index * 15f
            val radians = Math.toRadians(angle.toDouble())
            val x = center.x + cos(radians).toFloat() * treadRadius
            val y = center.y + sin(radians).toFloat() * treadRadius
            rotate(angle + 90f, pivot = Offset(x, y)) {
                drawRoundRect(
                    color = Color(0xFF15191C),
                    topLeft = Offset(x - treadWidth / 2f, y - treadLength / 2f),
                    size = Size(treadWidth, treadLength),
                    cornerRadius = CornerRadius(treadWidth * 0.25f)
                )
            }
        }

        val textPaint = Paint().asFrameworkPaint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.create(
                android.graphics.Typeface.DEFAULT,
                android.graphics.Typeface.BOLD
            )
            textSize = radius * 0.42f
            color = Color.White.toArgb()
        }
        drawContext.canvas.nativeCanvas.drawText(
            "TT",
            center.x,
            center.y + radius * 0.13f,
            textPaint
        )
    }
}
