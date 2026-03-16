package com.example.artfinder.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Typography

// ── Luxury Dark Palette ───────────────────────────────────────────────────────
// Deeper, richer blacks + warm whites — no more cold #0A0A0A
val Black        = Color(0xFF080808)   // velvet black
val Surface      = Color(0xFF0F0F0F)   // barely lifted surface
val CardSurface  = Color(0xFF141414)   // card background
val CardBorder   = Color(0xFF222222)   // subtle card border
val Gold         = Color(0xFFC9A84C)   // primary gold
val GoldLight    = Color(0xFFF5D78E)   // shimmer gold (gradient end)
val GoldDim      = Color(0xFF7A5C1E)   // muted gold for placeholders
val TextPrimary  = Color(0xFFFAF6F0)   // warm white (not cold #FFFFFF)
val TextMuted    = Color(0xFF6A6A6A)   // dimmer muted
val TextSubtle   = Color(0xFF3A3A3A)   // near-invisible secondary
val DividerLine  = Color(0xFF1E1E1E)   // very dark divider
val GreenVisited = Color(0xFF4CAF75)
val ErrorRed     = Color(0xFFCF6679)
val NavBarBg     = Color(0xFF0C0C0C)   // nav bar slightly lifted from black

// ── Gradient helpers (use these anywhere you want shimmer gold) ───────────────
val GoldGradientH = Brush.horizontalGradient(listOf(Gold, GoldLight, Gold))
val GoldGradientV = Brush.verticalGradient(listOf(Gold, GoldLight))
fun goldRadial(center: Offset = Offset(100f, 50f)) =
    Brush.radialGradient(listOf(GoldLight, Gold), center = center, radius = 200f)

private val ArtFinderColors = darkColorScheme(
    primary          = Gold,
    onPrimary        = Black,
    secondary        = GoldDim,
    background       = Black,
    surface          = Surface,
    surfaceVariant   = CardSurface,
    onBackground     = TextPrimary,
    onSurface        = TextPrimary,
    onSurfaceVariant = TextMuted,
    outline          = DividerLine,
    error            = ErrorRed
)

// ── Typography — system Serif for display, Default for body ──────────────────
val SerifDisplay = FontFamily.Serif
val SansBody     = FontFamily.Default

private val ArtFinderTypography = Typography(
    displayLarge = TextStyle(
        fontFamily    = SerifDisplay,
        fontWeight    = FontWeight.Normal,
        fontSize      = 42.sp,
        letterSpacing = (-1.0).sp,
        lineHeight    = 48.sp
    ),
    displayMedium = TextStyle(
        fontFamily    = SerifDisplay,
        fontWeight    = FontWeight.Normal,
        fontSize      = 30.sp,
        letterSpacing = (-0.5).sp,
        lineHeight    = 36.sp
    ),
    headlineMedium = TextStyle(
        fontFamily    = SerifDisplay,
        fontWeight    = FontWeight.Normal,
        fontSize      = 22.sp,
        letterSpacing = 0.sp,
        lineHeight    = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily    = SansBody,
        fontWeight    = FontWeight.Medium,
        fontSize      = 15.sp,
        letterSpacing = 0.1.sp
    ),
    titleSmall = TextStyle(
        fontFamily    = SansBody,
        fontWeight    = FontWeight.Normal,
        fontSize      = 13.sp,
        letterSpacing = 0.3.sp
    ),
    bodyMedium = TextStyle(
        fontFamily    = SansBody,
        fontWeight    = FontWeight.Normal,
        fontSize      = 14.sp,
        lineHeight    = 22.sp
    ),
    bodySmall = TextStyle(
        fontFamily    = SansBody,
        fontWeight    = FontWeight.Normal,
        fontSize      = 12.sp,
        lineHeight    = 18.sp
    ),
    labelSmall = TextStyle(
        fontFamily    = SansBody,
        fontWeight    = FontWeight.Medium,
        fontSize      = 10.sp,
        letterSpacing = 1.5.sp
    )
)

@Composable
fun ArtFinderTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ArtFinderColors,
        typography  = ArtFinderTypography,
        content     = content
    )
}