package com.anandgaur.lensiq.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anandgaur.lensiq.presentation.common.GlassCard
import com.anandgaur.lensiq.presentation.common.GradientTitle
import com.anandgaur.lensiq.ui.theme.Indigo
import com.anandgaur.lensiq.ui.theme.Ink
import com.anandgaur.lensiq.ui.theme.InkSoft
import com.anandgaur.lensiq.ui.theme.Teal

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val s by viewModel.settings.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 120.dp),
    ) {
        Column(modifier = Modifier.padding(top = 12.dp, bottom = 18.dp)) {
            GradientTitle("Settings")
            Text(
                "Tune LensIQ to how you like to see, hear, and feel.",
                color = InkSoft,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 2.dp),
            )
        }

        SectionHeader("AI FEATURES")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                ToggleRow(
                    icon = Icons.Filled.AutoAwesome,
                    title = "Scene understanding",
                    subtitle = "On-device detection + Gemini descriptions",
                    checked = s.sceneAiEnabled,
                    onCheckedChange = viewModel::setSceneAi,
                )
                Divider()
                ToggleRow(
                    icon = Icons.Filled.Sell,
                    title = "Auto-tagging",
                    subtitle = "Instant tags on capture, deep AI tags on WiFi",
                    checked = s.autoTaggingEnabled,
                    onCheckedChange = viewModel::setAutoTagging,
                )
            }
        }

        SectionHeader("ACCESSIBILITY")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                ToggleRow(
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    title = "Audio descriptions",
                    subtitle = "Speak what the camera sees and any text",
                    checked = s.narrationEnabled,
                    onCheckedChange = viewModel::setNarration,
                )
                Divider()
                ToggleRow(
                    icon = Icons.Filled.Straighten,
                    title = "Distance estimation",
                    subtitle = "Approximate distance to objects (ARCore only)",
                    checked = s.distanceEnabled,
                    onCheckedChange = viewModel::setDistance,
                )
            }
        }

        SectionHeader("HAPTIC FEEDBACK")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                ToggleRow(
                    icon = Icons.Filled.Vibration,
                    title = "Haptic feedback",
                    subtitle = "Feel what the AI detects. Toggle if distracting.",
                    checked = s.hapticsEnabled,
                    onCheckedChange = viewModel::setHaptics,
                )
                Divider()
                HapticVocabulary()
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = Indigo,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 6.dp, top = 20.dp, bottom = 10.dp),
    )
}

@Composable
private fun Divider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .size(1.dp)
            .background(Color(0x14000000))
    )
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .semantics {
                contentDescription = title
                stateDescription = if (checked) "On" else "Off"
            },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .background(Indigo.copy(alpha = 0.10f), RoundedCornerShape(12.dp)),
        ) {
            Icon(icon, contentDescription = null, tint = Indigo, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Ink)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkSoft)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Indigo,
                checkedBorderColor = Indigo,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFFCED2E2),
                uncheckedBorderColor = Color(0xFFCED2E2),
            ),
        )
    }
}

@Composable
private fun HapticVocabulary() {
    Column(modifier = Modifier.padding(top = 6.dp)) {
        Text(
            "What each buzz means",
            style = MaterialTheme.typography.labelLarge,
            color = Teal,
            modifier = Modifier.padding(bottom = 8.dp, start = 2.dp),
        )
        val entries = listOf(
            "Face detected" to "One gentle pulse",
            "Text detected" to "Two short pulses",
            "Object detected" to "Strength scales with confidence",
            "AI uncertain" to "One slow, soft pulse",
            "Photo captured" to "One strong, clear buzz",
        )
        entries.forEach { (meaning, pattern) ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(6.dp)
                        .background(Teal, RoundedCornerShape(50)),
                )
                Text(
                    meaning,
                    modifier = Modifier.weight(1f).padding(start = 10.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ink,
                )
                Text(pattern, style = MaterialTheme.typography.bodySmall, color = InkSoft)
            }
        }
    }
}
