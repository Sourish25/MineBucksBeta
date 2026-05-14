package com.Sourish25.MineBucks.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.graphics.Color

import android.graphics.drawable.ColorDrawable
import com.Sourish25.MineBucks.ui.theme.Color as MyColor

// ===== Theme selection =====
enum class UiTheme(val displayName: String) {
    ORE_OBSIDIAN("Ore & Obsidian"),
    MATERIAL_CLASSIC("Material Classic")
}

@Composable
fun MineBucksTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    uiTheme: UiTheme = UiTheme.ORE_OBSIDIAN,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when (uiTheme) {
        UiTheme.ORE_OBSIDIAN -> if (darkTheme) OreObsidianDarkScheme else OreObsidianLightScheme
        UiTheme.MATERIAL_CLASSIC -> if (darkTheme) ClassicDarkScheme else ClassicLightScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            window.decorView.setBackgroundColor(colorScheme.background.toArgb())
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}

// ===== ORE & OBSIDIAN SCHEMES =====
private val OreObsidianDarkScheme = darkColorScheme(
    primary = MyColor.GoldOre,
    onPrimary = MyColor.ObsidianBlack,
    primaryContainer = MyColor.GoldOre.copy(alpha = 0.15f),
    onPrimaryContainer = MyColor.GoldOre,
    secondary = MyColor.DiamondBlue,
    onSecondary = MyColor.ObsidianBlack,
    secondaryContainer = MyColor.DiamondBlue.copy(alpha = 0.15f),
    onSecondaryContainer = MyColor.DiamondBlue,
    tertiary = MyColor.EmeraldGreen,
    onTertiary = MyColor.ObsidianBlack,
    tertiaryContainer = MyColor.EmeraldGreen.copy(alpha = 0.15f),
    onTertiaryContainer = MyColor.EmeraldGreen,
    error = MyColor.RedstoneRed,
    onError = MyColor.ObsidianBlack,
    errorContainer = MyColor.RedstoneRed.copy(alpha = 0.15f),
    onErrorContainer = MyColor.RedstoneRed,
    background = MyColor.ObsidianBlack,
    onBackground = Color.White,
    surface = MyColor.ObsidianDark,
    onSurface = Color.White,
    surfaceVariant = MyColor.ObsidianSurface,
    onSurfaceVariant = MyColor.StoneGrey,
    outline = MyColor.IronGrey,
    outlineVariant = MyColor.ObsidianVariant,
)

private val OreObsidianLightScheme = lightColorScheme(
    primary = MyColor.GoldOre,
    onPrimary = MyColor.ObsidianBlack,
    primaryContainer = MyColor.GoldOre.copy(alpha = 0.15f),
    onPrimaryContainer = MyColor.ObsidianBlack,
    secondary = MyColor.DiamondBlue,
    onSecondary = Color.White,
    secondaryContainer = MyColor.DiamondBlue.copy(alpha = 0.15f),
    onSecondaryContainer = MyColor.DiamondBlue,
    tertiary = MyColor.EmeraldGreen,
    onTertiary = Color.White,
    tertiaryContainer = MyColor.EmeraldGreen.copy(alpha = 0.15f),
    onTertiaryContainer = MyColor.EmeraldGreen,
    error = MyColor.RedstoneRed,
    onError = Color.White,
    errorContainer = MyColor.RedstoneRed.copy(alpha = 0.15f),
    onErrorContainer = MyColor.RedstoneRed,
    background = Color(0xFFFFFBFE),
    onBackground = Color(0xFF1C1B1F),
    surface = Color(0xFFFFFBFE),
    onSurface = Color(0xFF1C1B1F),
    surfaceVariant = Color(0xFFE7E0EC),
    onSurfaceVariant = Color(0xFF4A4458),
    outline = Color(0xFF79708C),
    outlineVariant = Color(0xFFCAC4D0),
)

// ===== MATERIAL CLASSIC SCHEMES =====
private val ClassicDarkScheme = darkColorScheme(
    primary = MyColor.ClassicPurple80,
    onPrimary = Color.Black,
    primaryContainer = MyColor.ClassicPurple80.copy(alpha = 0.15f),
    onPrimaryContainer = MyColor.ClassicPurple80,
    secondary = MyColor.ClassicPurpleGrey80,
    onSecondary = Color.Black,
    secondaryContainer = MyColor.ClassicPurpleGrey80.copy(alpha = 0.15f),
    onSecondaryContainer = MyColor.ClassicPurpleGrey80,
    tertiary = MyColor.ClassicPink80,
    onTertiary = Color.Black,
    tertiaryContainer = MyColor.ClassicPink80.copy(alpha = 0.15f),
    onTertiaryContainer = MyColor.ClassicPink80,
    background = Color(0xFF1C1B1F),
    surface = Color(0xFF1C1B1F),
)

private val ClassicLightScheme = lightColorScheme(
    primary = MyColor.ClassicPurple40,
    onPrimary = Color.White,
    primaryContainer = MyColor.ClassicPurple40.copy(alpha = 0.15f),
    onPrimaryContainer = MyColor.ClassicPurple40,
    secondary = MyColor.ClassicPurpleGrey40,
    onSecondary = Color.White,
    secondaryContainer = MyColor.ClassicPurpleGrey40.copy(alpha = 0.15f),
    onSecondaryContainer = MyColor.ClassicPurpleGrey40,
    tertiary = MyColor.ClassicPink40,
    onTertiary = Color.White,
    tertiaryContainer = MyColor.ClassicPink40.copy(alpha = 0.15f),
    onTertiaryContainer = MyColor.ClassicPink40,
    background = Color(0xFFFFFBFE),
    surface = Color(0xFFFFFBFE),
)
