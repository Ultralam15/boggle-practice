package com.local.bogglepractice.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Exact color tokens sampled from the user's 7 Netflix Boggle Party phone screenshots
 * combined with interactive/feedback state colors observed in YouTube video L1cwtpBqVXs.
 */
object NetflixColors {
    // Full-screen vertical sky gradient (Standard Party Mode default)
    val SkyTop = Color(0xFF5CD0FF)
    val SkyUpperMid = Color(0xFF3B9BFF)
    val SkyMid = Color(0xFF4288FA)
    val SkyLowerMid = Color(0xFF4E7EFC)
    val SkyBottom = Color(0xFF697EFE)

    // Soft periwinkle-sky rounded board tray backing
    val TrayTop = Color(0xFF74B7FD)
    val TrayBottom = Color(0xFF86AFFE)

    // Idle 3D beveled keycap tile
    val TileFace = Color(0xFF400B63)
    val TileRim = Color(0xFF350657)
    val TileBevel = Color(0xFF2E0352)
    val TileText = Color.White

    // Selected / swiped / highlighted path tile (mint-cyan from video)
    val TileActiveFace = Color(0xFF4CEEE0)
    val TileActiveBevel = Color(0xFF14B4B1)
    val TileActiveText = Color(0xFF310252)

    // Hint tile (gold accent from video)
    val TileHintFace = Color(0xFFFFDE4A)
    val TileHintBevel = Color(0xFFC99200)
    val TileHintText = Color(0xFF310252)

    // Pills, chrome & cards
    val PillDark = Color(0xFF310252)
    val PillAlt = Color(0xFF3D184B)
    val CardDark = Color(0xEB310252)
    val CardBorder = Color.White
    val SubtleText = Color(0xFFDDE8FF)

    // Accent & feedback colors
    val MinBadgeMagenta = Color(0xFFF951FF)
    val ValidMintGreen = Color(0xFF3CEB9A)
    val ValidDarkText = Color(0xFF1E0638)
    val BonusGold = Color(0xFFFFE047)
    val DuplicateAmber = Color(0xFFFFC15E)
    val InvalidCoral = Color(0xFFFF597A)
    val CyanAccent = Color(0xFF6CEEFF)
    val ProgressGreen = Color(0xFF3FE07E)
    val TrailStartPink = Color(0xFFF951FF)
    val TrailEndCyan = Color(0xFF4CEEE0)
    val StripeCyan = Color(0xFF6CEEFF)
    val StripeBlue = Color(0xFF5D76FF)
}

private val NetflixColorScheme = darkColorScheme(
    primary = NetflixColors.CyanAccent,
    secondary = NetflixColors.MinBadgeMagenta,
    tertiary = NetflixColors.BonusGold,
    background = NetflixColors.SkyMid,
    surface = NetflixColors.PillDark,
    onPrimary = NetflixColors.PillDark,
    onSecondary = Color.White,
    onBackground = Color.White,
    onSurface = Color.White,
)

private val RoundedTypography = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = 32.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 16.sp),
    titleSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 14.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 14.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 12.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 14.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 12.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 11.sp),
)

@Composable
fun NetflixBoggleTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NetflixColorScheme,
        typography = RoundedTypography,
        content = content,
    )
}
