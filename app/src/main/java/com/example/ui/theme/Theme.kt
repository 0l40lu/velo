package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.AppThemeMode

private val ObsidianDarkScheme = darkColorScheme(
  primary = AccentDark,
  onPrimary = ObsidianBlack,
  primaryContainer = CarbonElevated,
  onPrimaryContainer = InkWhite,
  secondary = InkMutedDark,
  onSecondary = ObsidianBlack,
  secondaryContainer = CarbonContainerHighest,
  onSecondaryContainer = InkWhite,
  tertiary = EmeraldVerified,
  onTertiary = ObsidianBlack,
  background = ObsidianBlack,
  onBackground = InkWhite,
  surface = CarbonSurface,
  onSurface = InkWhite,
  surfaceVariant = CarbonElevated,
  onSurfaceVariant = InkSubtleDark,
  surfaceContainerLowest = ObsidianBlack,
  surfaceContainerLow = CarbonSurface,
  surfaceContainer = CarbonElevated,
  surfaceContainerHigh = CarbonContainerHighest,
  outline = DarkLineStrong,
  outlineVariant = DarkLine,
  error = RoseAlert,
  onError = InkWhite,
  errorContainer = RoseAlertContainerDark,
  onErrorContainer = RoseAlert,
)

private val CrispLightScheme = lightColorScheme(
  primary = AccentLight,
  onPrimary = PureCanvas,
  primaryContainer = MistElevated,
  onPrimaryContainer = InkObsidian,
  secondary = InkMutedLight,
  onSecondary = PureCanvas,
  secondaryContainer = MistContainerHighest,
  onSecondaryContainer = InkObsidian,
  tertiary = EmeraldVerified,
  onTertiary = PureCanvas,
  background = PureCanvas,
  onBackground = InkObsidian,
  surface = MistSurface,
  onSurface = InkObsidian,
  surfaceVariant = MistElevated,
  onSurfaceVariant = InkSubtleLight,
  surfaceContainerLowest = PureCanvas,
  surfaceContainerLow = MistSurface,
  surfaceContainer = MistElevated,
  surfaceContainerHigh = MistContainerHighest,
  outline = LightLineStrong,
  outlineVariant = LightLine,
  error = RoseAlert,
  onError = PureCanvas,
  errorContainer = RoseAlertContainerLight,
  onErrorContainer = RoseAlert,
)

@Immutable
data class VeloTrustColors(
  val fg2: Color,
  val fg3: Color,
  val line: Color,
  val lineStrong: Color,
  val accentSoft: Color,
  val verified: Color,
  val verifiedContainer: Color,
  val escrow: Color,
  val escrowContainer: Color,
  val alert: Color,
  val alertContainer: Color,
  val isDark: Boolean,
)

val LocalVeloTrustColors = staticCompositionLocalOf {
  VeloTrustColors(
    fg2 = InkMutedDark,
    fg3 = InkSubtleDark,
    line = DarkLine,
    lineStrong = DarkLineStrong,
    accentSoft = AccentSoftDark,
    verified = EmeraldVerified,
    verifiedContainer = EmeraldVerifiedContainerDark,
    escrow = AmberEscrow,
    escrowContainer = AmberEscrowContainerDark,
    alert = RoseAlert,
    alertContainer = RoseAlertContainerDark,
    isDark = true,
  )
}

private val VeloShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun VeloDriveTheme(
  themeMode: AppThemeMode = AppThemeMode.DARK,
  content: @Composable () -> Unit,
) {
  val systemDark = isSystemInDarkTheme()
  val useDark = when (themeMode) {
    AppThemeMode.DARK -> true
    AppThemeMode.LIGHT -> false
    AppThemeMode.SYSTEM -> systemDark
  }

  val colorScheme = if (useDark) ObsidianDarkScheme else CrispLightScheme
  val trustColors = if (useDark) {
    VeloTrustColors(
      fg2 = InkMutedDark,
      fg3 = InkSubtleDark,
      line = DarkLine,
      lineStrong = DarkLineStrong,
      accentSoft = AccentSoftDark,
      verified = EmeraldVerified,
      verifiedContainer = EmeraldVerifiedContainerDark,
      escrow = AmberEscrow,
      escrowContainer = AmberEscrowContainerDark,
      alert = RoseAlert,
      alertContainer = RoseAlertContainerDark,
      isDark = true,
    )
  } else {
    VeloTrustColors(
      fg2 = InkMutedLight,
      fg3 = InkSubtleLight,
      line = LightLine,
      lineStrong = LightLineStrong,
      accentSoft = AccentSoftLight,
      verified = EmeraldVerified,
      verifiedContainer = EmeraldVerifiedContainerLight,
      escrow = AmberEscrow,
      escrowContainer = AmberEscrowContainerLight,
      alert = RoseAlert,
      alertContainer = RoseAlertContainerLight,
      isDark = false,
    )
  }

  CompositionLocalProvider(LocalVeloTrustColors provides trustColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = VeloDriveTypography,
      shapes = VeloShapes,
      content = content,
    )
  }
}
