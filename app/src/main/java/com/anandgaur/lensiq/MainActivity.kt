package com.anandgaur.lensiq

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.anandgaur.lensiq.presentation.navigation.LensIQApp
import com.anandgaur.lensiq.ui.theme.LensIQTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LensIQTheme {
                LensIQApp()
            }
        }
    }
}
