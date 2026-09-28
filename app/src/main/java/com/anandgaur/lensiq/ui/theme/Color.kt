package com.anandgaur.lensiq.ui.theme

import androidx.compose.ui.graphics.Color

// ---- LensIQ light "frosted glass" palette ----
// Signature accent: indigo → violet → teal, used in gradients across the app.
val Indigo = Color(0xFF4F5DF3)
val IndigoDeep = Color(0xFF3A46C7)
val Violet = Color(0xFF8A5CF6)
val Teal = Color(0xFF00C2CB)
val Sky = Color(0xFF4F8DF7)

// Neutrals
val Ink = Color(0xFF14151C)          // primary text
val InkSoft = Color(0xFF5A5E6E)      // secondary text
val Cloud = Color(0xFFF5F7FE)        // app background base
val CloudTint = Color(0xFFEAF0FF)    // faint accent wash
val Line = Color(0xFFDDE1EF)         // hairline outline
val GlassStroke = Color(0x99FFFFFF)  // frosted glass border

// Legacy names kept so the generated Theme references still resolve.
val Purple80 = Color(0xFFB9C0FF)
val PurpleGrey80 = Color(0xFFC9CBE0)
val Pink80 = Color(0xFF9FE9EC)
val Purple40 = Indigo
val PurpleGrey40 = InkSoft
val Pink40 = Teal
