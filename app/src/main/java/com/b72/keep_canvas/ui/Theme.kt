package com.b72.keep_canvas.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

// the fallback palette, for phones without wallpaper colours (before Android 12) and for when "Match my wallpaper" is off: pink, with a warm tertiary
private val Light = lightColorScheme(
    primary = Color(0xFF8B4A68), onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD8E8), onPrimaryContainer = Color(0xFF3A0B26),
    secondary = Color(0xFF75565F), onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFD9E2), onSecondaryContainer = Color(0xFF2B151C),
    tertiary = Color(0xFF7B5733), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDDB8), onTertiaryContainer = Color(0xFF2B1700),
    background = Color(0xFFFFF8F8), onBackground = Color(0xFF211A1C),
    surface = Color(0xFFFFF8F8), onSurface = Color(0xFF211A1C),
    surfaceVariant = Color(0xFFF2DDE3), onSurfaceVariant = Color(0xFF524347),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFFFF0F3), surfaceContainer = Color(0xFFFBEAEE),
    surfaceContainerHigh = Color(0xFFF5E4E8), surfaceContainerHighest = Color(0xFFEFDEE2),
    outline = Color(0xFF847377), outlineVariant = Color(0xFFD6C2C7),
)
private val Dark = darkColorScheme(
    primary = Color(0xFFFFB0CF), onPrimary = Color(0xFF5A1139),
    primaryContainer = Color(0xFF733351), onPrimaryContainer = Color(0xFFFFD8E8),
    secondary = Color(0xFFE3BDC7), onSecondary = Color(0xFF422932),
    secondaryContainer = Color(0xFF5B3F47), onSecondaryContainer = Color(0xFFFFD9E2),
    tertiary = Color(0xFFE9BF90), onTertiary = Color(0xFF442B09),
    tertiaryContainer = Color(0xFF5C4020), onTertiaryContainer = Color(0xFFFFDDB8),
    background = Color(0xFF191114), onBackground = Color(0xFFEFDFE2),
    surface = Color(0xFF191114), onSurface = Color(0xFFEFDFE2),
    surfaceVariant = Color(0xFF524347), onSurfaceVariant = Color(0xFFD6C2C7),
    surfaceContainerLowest = Color(0xFF130C0F), surfaceContainerLow = Color(0xFF21181B), surfaceContainer = Color(0xFF261C1F),
    surfaceContainerHigh = Color(0xFF312629), surfaceContainerHighest = Color(0xFF3C3034),
    outline = Color(0xFF9F8C91), outlineVariant = Color(0xFF524347),
)

/** Whether the app is drawn dark: the person's choice (System, Light, Dark), not only the phone's. */
val LocalAppDark = androidx.compose.runtime.staticCompositionLocalOf { false }

@Composable
fun isAppDark(): Boolean = LocalAppDark.current

/** Spring motion everywhere via MotionScheme.expressive(); shapes lean large and soft. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun B72Theme(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    UiPrefs.init(ctx)
    val dark = when (UiPrefs.themeMode.value) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    val scheme = when {
        Build.VERSION.SDK_INT >= 31 && UiPrefs.dynamic.value == 1 -> if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        dark -> Dark
        else -> Light
    }
    // the bars' icons follow the app's mode, which can differ from the phone's
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.SideEffect {
        var c = view.context
        while (c is android.content.ContextWrapper && c !is android.app.Activity) c = c.baseContext
        (c as? android.app.Activity)?.window?.let { w ->
            val ic = androidx.core.view.WindowCompat.getInsetsController(w, view)
            ic.isAppearanceLightStatusBars = !dark; ic.isAppearanceLightNavigationBars = !dark
        }
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalAppDark provides dark) { MaterialExpressiveTheme(
        colorScheme = scheme,
        motionScheme = MotionScheme.expressive(),
        shapes = Shapes(
            extraSmall = RoundedCornerShape(8.dp),
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(20.dp),
            large = RoundedCornerShape(28.dp),
            extraLarge = RoundedCornerShape(40.dp),
        ),
        typography = b72Typography(),
        content = content,
    ) }
}
