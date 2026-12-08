package lv.kind.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KiNDColorScheme = lightColorScheme(
    primary = KiNDColors.Orange,
    onPrimary = KiNDColors.DarkOlive,
    primaryContainer = KiNDColors.Yellow,
    onPrimaryContainer = KiNDColors.DarkOlive,
    secondary = KiNDColors.DarkOlive,
    onSecondary = KiNDColors.OffWhite,
    secondaryContainer = KiNDColors.WarmBeige,
    onSecondaryContainer = KiNDColors.DarkOlive,
    tertiary = KiNDColors.Lime,
    onTertiary = KiNDColors.DarkOlive,
    background = KiNDColors.Cream,
    onBackground = KiNDColors.DarkOlive,
    surface = KiNDColors.OffWhite,
    onSurface = KiNDColors.DarkOlive,
    surfaceVariant = KiNDColors.WarmBeige,
    onSurfaceVariant = KiNDColors.SecondaryOlive,
    outline = KiNDColors.OutlineSubtle,
    error = KiNDColors.ErrorRed,
    onError = KiNDColors.OffWhite
)

val KiNDShapes = Shapes(
    small = RoundedCornerShape(14.dp),   // Input radius
    medium = RoundedCornerShape(22.dp),  // Card radius
    large = RoundedCornerShape(28.dp)
)

@Composable
fun KiNDTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KiNDColorScheme,
        typography = KiNDTypography,
        shapes = KiNDShapes,
        content = content
    )
}
