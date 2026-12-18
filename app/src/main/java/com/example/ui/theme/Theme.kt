package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.core.model.ThemeMode

private val CampusLightColorScheme = lightColorScheme(
  primary = MitsNavy800,
  onPrimary = Color.White,
  primaryContainer = MitsIndigo100,
  onPrimaryContainer = MitsNavy900,
  secondary = CampusTeal600,
  onSecondary = Color.White,
  secondaryContainer = CampusTeal100,
  onSecondaryContainer = CampusTeal900,
  tertiary = SandstoneAmber600,
  onTertiary = Color.White,
  tertiaryContainer = SandstoneAmber100,
  onTertiaryContainer = SandstoneAmber900,
  background = LightBackground,
  onBackground = LightOnSurface,
  surface = LightSurface,
  onSurface = LightOnSurface,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = LightOnSurfaceVariant,
  outline = LightOutline,
  outlineVariant = LightOutline,
  error = AlertCrimson,
  onError = Color.White,
  errorContainer = AlertCrimsonContainer,
  onErrorContainer = AlertCrimson,
)

private val CampusDarkColorScheme = darkColorScheme(
  primary = Color(0xFF60A5FA),
  onPrimary = MitsNavy900,
  primaryContainer = MitsNavy700,
  onPrimaryContainer = Color(0xFFE0F2FE),
  secondary = CampusTeal500,
  onSecondary = CampusTeal900,
  secondaryContainer = CampusTeal900,
  onSecondaryContainer = CampusTeal100,
  tertiary = SandstoneAmber500,
  onTertiary = SandstoneAmber900,
  tertiaryContainer = SandstoneAmber900,
  onTertiaryContainer = SandstoneAmber100,
  background = DarkBackground,
  onBackground = DarkOnSurface,
  surface = DarkSurface,
  onSurface = DarkOnSurface,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkOnSurfaceVariant,
  outline = DarkOutline,
  outlineVariant = DarkOutline,
  error = Color(0xFFF87171),
  onError = AlertCrimsonDarkContainer,
  errorContainer = AlertCrimsonDarkContainer,
  onErrorContainer = Color(0xFFFECACA),
)

val CampusOneShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CampusOneTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  content: @Composable () -> Unit,
) {
  val isDark = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
  }

  val colorScheme = if (isDark) CampusDarkColorScheme else CampusLightColorScheme
  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDark
        WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !isDark
      }
    }
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = CampusOneTypography,
    shapes = CampusOneShapes,
    content = content,
  )
}
