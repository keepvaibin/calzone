package com.example.calzone.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// ─── Samsung One UI 6.0 AMOLED dark colour scheme ───────────────────────────
private val OneUiDark = darkColorScheme(
    primary             = OneUiBlue,
    onPrimary           = Color.Black,
    primaryContainer    = Color(0xFF1E3A5F),
    onPrimaryContainer  = Color(0xFFD0E8FF),
    secondary           = OneUiGreen,
    onSecondary         = Color.Black,
    secondaryContainer  = Color(0xFF1B3A28),
    onSecondaryContainer = Color(0xFFB8F0C8),
    background          = OneUiBlack,
    onBackground        = OneUiTextPrimary,
    surface             = OneUiSurface,
    onSurface           = OneUiTextPrimary,
    surfaceVariant      = OneUiCard,
    onSurfaceVariant    = OneUiTextSec,
    outline             = OneUiDivider,
    error               = OneUiRed,
    onError             = Color.White,
    inverseSurface      = Color(0xFFF5F5F5),
    inverseOnSurface    = Color(0xFF121212)
)

// ─── Samsung One UI "Squarcle" shape scale ───────────────────────────────────
private val OneUiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small      = RoundedCornerShape(12.dp),
    medium     = RoundedCornerShape(20.dp),
    large      = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun CalzoneTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = OneUiDark,
        shapes      = OneUiShapes,
        typography  = Typography,
        content     = content
    )
}