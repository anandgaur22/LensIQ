package com.anandgaur.lensiq.presentation.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.anandgaur.lensiq.ui.theme.Indigo
import com.anandgaur.lensiq.ui.theme.Ink

/**
 * Frosted-glass pill toggle for audio descriptions. Screen-reader first:
 * announces its own meaning and on/off state.
 */
@Composable
fun AccessibilityToggle(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(50)
    val bg = if (enabled) Indigo.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.82f)
    val fg = if (enabled) Color.White else Ink
    val label = if (enabled) "Audio on" else "Audio off"

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(shape)
            .background(bg, shape)
            .border(1.dp, Color.White.copy(alpha = 0.6f), shape)
            .clickable { onToggle(!enabled) }
            .padding(horizontal = 14.dp, vertical = 9.dp)
            .semantics {
                contentDescription = "Audio descriptions"
                stateDescription = if (enabled) "On" else "Off"
            },
    ) {
        Icon(
            imageVector = if (enabled) Icons.AutoMirrored.Filled.VolumeUp
            else Icons.AutoMirrored.Filled.VolumeOff,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}
