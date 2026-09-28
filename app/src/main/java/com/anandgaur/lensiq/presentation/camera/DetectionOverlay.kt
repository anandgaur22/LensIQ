package com.anandgaur.lensiq.presentation.camera

import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.anandgaur.lensiq.domain.model.Detection
import com.anandgaur.lensiq.ui.theme.Indigo
import kotlin.math.max

/**
 * Premium detection overlay: rounded accent boxes with a soft glow, and frosted
 * pill labels ("dog · 92%"). Coordinates map from analysis-image space to the
 * FILL_CENTER preview.
 */
@Composable
fun DetectionOverlay(
    detections: List<Detection>,
    modifier: Modifier = Modifier,
    accent: Color = Indigo,
) {
    val labelBgPaint = remember {
        Paint().apply { color = android.graphics.Color.WHITE; isAntiAlias = true }
    }
    val labelTextPaint = remember {
        Paint().apply {
            color = Indigo.toArgb()
            textSize = 36f
            isAntiAlias = true
            isFakeBoldText = true
        }
    }

    Canvas(modifier = modifier) {
        if (detections.isEmpty()) return@Canvas
        val imgW = detections.first().imageWidth.toFloat().coerceAtLeast(1f)
        val imgH = detections.first().imageHeight.toFloat().coerceAtLeast(1f)

        val scale = max(size.width / imgW, size.height / imgH)
        val dx = (size.width - imgW * scale) / 2f
        val dy = (size.height - imgH * scale) / 2f
        val corner = CornerRadius(28f, 28f)

        detections.forEach { d ->
            val left = d.left * scale + dx
            val top = d.top * scale + dy
            val right = d.right * scale + dx
            val bottom = d.bottom * scale + dy
            val w = right - left
            val h = bottom - top

            // Soft outer glow.
            drawRoundRect(
                color = accent.copy(alpha = 0.25f),
                topLeft = Offset(left - 3f, top - 3f),
                size = Size(w + 6f, h + 6f),
                cornerRadius = corner,
                style = Stroke(width = 10f),
            )
            // Crisp accent border.
            drawRoundRect(
                color = accent,
                topLeft = Offset(left, top),
                size = Size(w, h),
                cornerRadius = corner,
                style = Stroke(width = 4f),
            )

            // Frosted label pill above the box.
            val text = "${d.label} · ${d.confidencePercent}%"
            val textW = labelTextPaint.measureText(text)
            val padH = 20f
            val padV = 14f
            val pillH = 52f
            val pillW = textW + padH * 2
            val pillLeft = left
            val pillTop = (top - pillH - 8f).coerceAtLeast(4f)

            labelBgPaint.alpha = 235
            drawContext.canvas.nativeCanvas.drawRoundRect(
                RectF(pillLeft, pillTop, pillLeft + pillW, pillTop + pillH),
                26f, 26f, labelBgPaint,
            )
            drawContext.canvas.nativeCanvas.drawText(
                text,
                pillLeft + padH,
                pillTop + pillH - padV,
                labelTextPaint,
            )
        }
    }
}
