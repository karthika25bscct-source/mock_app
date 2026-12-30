package com.tyretrack.app.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object TyreTrackSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

private val AutomotiveShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(28.dp)
)

private val AutomotiveTypography = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 36.sp),
    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 32.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 28.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 14.sp)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFFE85D04),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDBCC),
    onPrimaryContainer = Color(0xFF3A0A00),
    secondary = Color(0xFF455A64),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDDE8ED),
    onSecondaryContainer = Color(0xFF17252B),
    tertiary = Color(0xFF3F51B5),
    background = Color(0xFFF5F7F8),
    onBackground = Color(0xFF1B1F22),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1B1F22),
    surfaceVariant = Color(0xFFE4E8EA),
    onSurfaceVariant = Color(0xFF596267),
    outline = Color(0xFF899196)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFAB78),
    onPrimary = Color(0xFF531E00),
    primaryContainer = Color(0xFF772D00),
    onPrimaryContainer = Color(0xFFFFDBCC),
    secondary = Color(0xFFB7CAD3),
    onSecondary = Color(0xFF24343B),
    secondaryContainer = Color(0xFF3B4A51),
    onSecondaryContainer = Color(0xFFDDE8ED),
    tertiary = Color(0xFFB7C2FF),
    background = Color(0xFF111518),
    onBackground = Color(0xFFE6EAEC),
    surface = Color(0xFF181D20),
    onSurface = Color(0xFFE6EAEC),
    surfaceVariant = Color(0xFF394045),
    onSurfaceVariant = Color(0xFFBEC6CA),
    outline = Color(0xFF879095)
)

@Composable
fun TyreTrackTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AutomotiveTypography,
        shapes = AutomotiveShapes,
        content = content
    )
}
