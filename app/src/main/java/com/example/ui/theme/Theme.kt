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

@Immutable
data class StatusBadgeColors(
  val content: Color,
  val container: Color,
)

@Immutable
data class NursingExtendedColors(
  val syncedOrActive: StatusBadgeColors,
  val localPendingOrQueued: StatusBadgeColors,
  val submittedOrProcessing: StatusBadgeColors,
  val retryingOrOffline: StatusBadgeColors,
  val failedOrOut: StatusBadgeColors,
  val manualReview: StatusBadgeColors,
  val obsoleteOrNeutral: StatusBadgeColors,
)

private val LightExtendedColors = NursingExtendedColors(
  syncedOrActive = StatusBadgeColors(EmeraldTextLight, EmeraldContainerLight),
  localPendingOrQueued = StatusBadgeColors(AmberTextLight, AmberContainerLight),
  submittedOrProcessing = StatusBadgeColors(CobaltTextLight, CobaltContainerLight),
  retryingOrOffline = StatusBadgeColors(OrangeTextLight, OrangeContainerLight),
  failedOrOut = StatusBadgeColors(CrimsonTextLight, CrimsonContainerLight),
  manualReview = StatusBadgeColors(IndigoReviewTextLight, IndigoReviewContainerLight),
  obsoleteOrNeutral = StatusBadgeColors(NeutralTextLight, NeutralContainerLight),
)

private val DarkExtendedColors = NursingExtendedColors(
  syncedOrActive = StatusBadgeColors(EmeraldTextDark, EmeraldContainerDark),
  localPendingOrQueued = StatusBadgeColors(AmberTextDark, AmberContainerDark),
  submittedOrProcessing = StatusBadgeColors(CobaltTextDark, CobaltContainerDark),
  retryingOrOffline = StatusBadgeColors(OrangeTextDark, OrangeContainerDark),
  failedOrOut = StatusBadgeColors(CrimsonTextDark, CrimsonContainerDark),
  manualReview = StatusBadgeColors(IndigoReviewTextDark, IndigoReviewContainerDark),
  obsoleteOrNeutral = StatusBadgeColors(NeutralTextDark, NeutralContainerDark),
)

val LocalNursingExtendedColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
  primary = ClinicalTealLight,
  onPrimary = OnClinicalTealLight,
  primaryContainer = ClinicalTealContainerLight,
  onPrimaryContainer = OnClinicalTealContainerLight,
  secondary = SteelSlateLight,
  onSecondary = OnSteelSlateLight,
  secondaryContainer = SteelSlateContainerLight,
  onSecondaryContainer = OnSteelSlateContainerLight,
  background = BackgroundLight,
  onBackground = OnBackgroundLight,
  surface = SurfaceLight,
  onSurface = OnSurfaceLight,
  surfaceVariant = SurfaceVariantLight,
  onSurfaceVariant = OnSurfaceVariantLight,
  outline = OutlineLight,
  outlineVariant = OutlineVariantLight,
  error = CrimsonTextLight,
  errorContainer = CrimsonContainerLight,
  onError = OnClinicalTealLight,
  onErrorContainer = CrimsonTextLight,
)

private val DarkColorScheme = darkColorScheme(
  primary = ClinicalTealDark,
  onPrimary = OnClinicalTealDark,
  primaryContainer = ClinicalTealContainerDark,
  onPrimaryContainer = OnClinicalTealContainerDark,
  secondary = SteelSlateDark,
  onSecondary = OnSteelSlateDark,
  secondaryContainer = SteelSlateContainerDark,
  onSecondaryContainer = OnSteelSlateContainerDark,
  background = BackgroundDark,
  onBackground = OnBackgroundDark,
  surface = SurfaceDark,
  onSurface = OnSurfaceDark,
  surfaceVariant = SurfaceVariantDark,
  onSurfaceVariant = OnSurfaceVariantDark,
  outline = OutlineDark,
  outlineVariant = OutlineVariantDark,
  error = CrimsonTextDark,
  errorContainer = CrimsonContainerDark,
  onError = OnClinicalTealDark,
  onErrorContainer = CrimsonTextDark,
)

val NursingShapes = Shapes(
  small = RoundedCornerShape(6.dp),
  medium = RoundedCornerShape(10.dp),
  large = RoundedCornerShape(14.dp),
)

@Composable
fun NursingStoreTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

  CompositionLocalProvider(LocalNursingExtendedColors provides extendedColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = NursingTypography,
      shapes = NursingShapes,
      content = content,
    )
  }
}

object NursingTheme {
  val extendedColors: NursingExtendedColors
    @Composable get() = LocalNursingExtendedColors.current
}
