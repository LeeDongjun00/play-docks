package me.magnum.melonds.ui.theme

import androidx.compose.material.darkColors
import androidx.compose.material.lightColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import me.magnum.melonds.R

val uncheckedThumbColor: Color @Composable get() = colorResource(id = R.color.switchThumbUnselected)
val gameMasteryColor: Color get() = Color(0xFFFFD700)

val LightMelonColors @Composable get() = lightColors(
    primary = Color(0xFF172331),          // R.color.colorPrimary
    primaryVariant = Color(0xFF123E40),   // R.color.colorPrimaryDark
    secondary = Color(0xFF149B8B),        // R.color.colorAccent
    secondaryVariant = Color(0xFF149B8B), // R.color.colorAccent
    background = Color(0xFFFFFFFF),       // R.color.colorBackground
    surface = Color(0xFFFAFAFA),          // R.color.colorSurface
    onPrimary = Color(0xFFFFFFFF),        // R.color.colorOnSecondary
    onSecondary = Color(0xFFFFFFFF),      // R.color.colorOnSecondary
    onSurface = Color(0xFF222222),        // R.color.textColorPrimary
    onBackground = Color(0xFF767676),     // R.color.textColorSecondary
)

val DarkMelonColors @Composable get() = darkColors(
    primary = Color(0xFF172331),          // R.color.colorPrimary,
    primaryVariant = Color(0xFF0D1520),   // R.color.colorPrimaryDark,
    secondary = Color(0xFF57DDCA),        // R.color.colorAccent,
    secondaryVariant = Color(0xFF57DDCA), // R.color.colorAccent,
    background = Color(0xFF0D1520),       // R.color.colorBackground,
    surface = Color(0xFF172331),          // R.color.colorSurface,
    onPrimary = Color(0xFFFFFFFF),        // R.color.colorOnSecondary,
    onSecondary = Color(0xFFFFFFFF),      // R.color.colorOnSecondary,
    onSurface = Color(0xFFFFFFFF),        // R.color.textColorPrimary,
    onBackground = Color(0xFFFFFFFF),
)
