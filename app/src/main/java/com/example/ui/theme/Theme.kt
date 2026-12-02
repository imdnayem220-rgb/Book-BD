package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val BookBDLightColorScheme = lightColorScheme(
    primary = BookPrimaryGreen,
    onPrimary = BookWhite,
    primaryContainer = BookPrimarySoft,
    onPrimaryContainer = BookDarkGreen,
    secondary = BookDarkGreen,
    onSecondary = BookWhite,
    secondaryContainer = BookSurfaceVariant,
    onSecondaryContainer = BookTextPrimary,
    tertiary = BookAccentGold,
    onTertiary = BookTextPrimary,
    tertiaryContainer = BookAccentSoft,
    onTertiaryContainer = BookAccentDark,
    background = BookBackground,
    onBackground = BookTextPrimary,
    surface = BookWhite,
    onSurface = BookTextPrimary,
    surfaceVariant = BookSurfaceVariant,
    onSurfaceVariant = BookTextSecondary,
    outline = BookBorder,
    outlineVariant = Color(0xFFD5DDD7),
    error = BookError,
    onError = BookWhite,
    errorContainer = BookErrorSoft,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val BookBDDarkColorScheme = darkColorScheme(
    primary = Color(0xFF22C55E),
    onPrimary = BookOnPrimaryDark,
    primaryContainer = Color(0xFF14532D),
    onPrimaryContainer = BookPrimarySoft,
    secondary = Color(0xFF4ADE80),
    onSecondary = BookOnPrimaryDark,
    secondaryContainer = BookDarkSurfaceVariant,
    onSecondaryContainer = BookDarkTextPrimary,
    tertiary = BookAccentGold,
    onTertiary = BookTextPrimary,
    tertiaryContainer = Color(0xFF422006),
    onTertiaryContainer = BookAccentSoft,
    background = BookDarkBackground,
    onBackground = BookDarkTextPrimary,
    surface = BookDarkSurface,
    onSurface = BookDarkTextPrimary,
    surfaceVariant = BookDarkSurfaceVariant,
    onSurfaceVariant = BookDarkTextSecondary,
    outline = BookDarkBorder,
    outlineVariant = Color(0xFF203027),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = BookErrorSoft
)

val BookBDShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BookBDTheme(
    darkTheme: Boolean = false,
    isBangla: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) BookBDDarkColorScheme else BookBDLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = bookBdTypography(isBangla = isBangla),
        shapes = BookBDShapes,
        content = content
    )
}
