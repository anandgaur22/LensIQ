package com.anandgaur.lensiq.presentation.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.anandgaur.lensiq.presentation.camera.CameraScreen
import com.anandgaur.lensiq.presentation.common.AppBackground
import com.anandgaur.lensiq.presentation.common.GlassCard
import com.anandgaur.lensiq.presentation.gallery.GalleryScreen
import com.anandgaur.lensiq.presentation.settings.SettingsScreen
import com.anandgaur.lensiq.ui.theme.Indigo
import com.anandgaur.lensiq.ui.theme.InkSoft

private enum class Dest(val route: String, val label: String, val icon: ImageVector) {
    Camera("camera", "Camera", Icons.Filled.PhotoCamera),
    Gallery("gallery", "Gallery", Icons.Filled.PhotoLibrary),
    Settings("settings", "Settings", Icons.Filled.Settings),
}

@Composable
fun LensIQApp() {
    val navController = rememberNavController()

    AppBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentDest = backStackEntry?.destination
                GlassNavBar(
                    isSelected = { route -> currentDest?.hierarchy?.any { it.route == route } == true },
                    onSelect = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            },
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = Dest.Camera.route,
                modifier = Modifier.fillMaxSize().padding(padding),
            ) {
                composable(Dest.Camera.route) { CameraScreen() }
                composable(Dest.Gallery.route) { GalleryScreen() }
                composable(Dest.Settings.route) { SettingsScreen() }
            }
        }
    }
}

@Composable
private fun GlassNavBar(
    isSelected: (String) -> Boolean,
    onSelect: (String) -> Unit,
) {
    GlassCard(
        modifier = Modifier
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .fillMaxWidth(),
        cornerRadius = 28.dp,
        alpha = 0.82f,
        elevation = 18.dp,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Dest.entries.forEach { dest ->
                NavItem(
                    dest = dest,
                    selected = isSelected(dest.route),
                    onClick = { onSelect(dest.route) },
                )
            }
        }
    }
}

@Composable
private fun NavItem(dest: Dest, selected: Boolean, onClick: () -> Unit) {
    val tint by animateColorAsState(if (selected) Indigo else InkSoft, label = "navTint")
    val pill = if (selected) Indigo.copy(alpha = 0.12f) else Color.Transparent
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .background(pill, RoundedCornerShape(50))
            .padding(horizontal = 18.dp, vertical = 8.dp)
            .semantics { contentDescription = dest.label },
    ) {
        Icon(dest.icon, contentDescription = null, tint = tint)
        Text(
            dest.label,
            color = tint,
            style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}
