package com.anandgaur.lensiq.presentation.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.anandgaur.lensiq.ui.theme.Indigo
import com.anandgaur.lensiq.ui.theme.Sky
import com.anandgaur.lensiq.ui.theme.Teal
import com.anandgaur.lensiq.ui.theme.Violet

/** The LensIQ signature gradient — indigo → violet → teal. */
val BrandGradient: Brush
    get() = Brush.linearGradient(
        colors = listOf(Indigo, Violet, Teal),
        start = Offset(0f, 0f),
        end = Offset(900f, 900f),
    )

val BrandGradientHorizontal: Brush
    get() = Brush.linearGradient(listOf(Indigo, Sky, Teal))

/**
 * Airy "aurora" backdrop: a soft light gradient with two faint accent blooms so
 * frosted-glass panels read clearly on top. Wrap a screen's content in this.
 */
@Composable
fun AppBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to Color(0xFFF3F5FF),
                    0.5f to Color(0xFFF7F8FE),
                    1f to Color(0xFFFDFDFF),
                )
            )
    ) {
        // Accent blooms — very low alpha for a premium, subtle glow.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Indigo.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(120f, 80f),
                        radius = 720f,
                    )
                )
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Teal.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(1000f, 1700f),
                        radius = 820f,
                    )
                )
        )
        content()
    }
}

/**
 * A frosted-glass panel: translucent white fill, hairline highlight border, soft
 * tinted shadow. The backbone of the whole redesign.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    alpha: Float = 0.72f,
    elevation: Dp = 14.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = Indigo.copy(alpha = 0.25f),
                spotColor = Indigo.copy(alpha = 0.25f),
            )
            .clip(shape)
            .background(Color.White.copy(alpha = alpha))
            .border(1.dp, Color.White.copy(alpha = 0.6f), shape)
            .padding(contentPadding)
    ) {
        content()
    }
}

/** App wordmark rendered with the brand gradient. */
@Composable
fun GradientTitle(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.headlineMedium,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style.copy(brush = BrandGradientHorizontal),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
