package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core Luxury Obsidian & Champagne Gold Palette
val ObsidianBlack = Color(0xFF0A0B0E)
val MidnightSurface = Color(0xFF111319)
val SlateSurface = Color(0xFF171A22)
val ElevatedSurface = Color(0xFF1F232E)
val SurfaceHairline = Color(0xFF2B303D)

val ChampagneGold = Color(0xFFD8B46C)
val WarmGoldBright = Color(0xFFECD092)
val AntiqueBronze = Color(0xFF9C7B42)
val GoldContainer = Color(0xFF2B2416)

val WarmIvory = Color(0xFFF2ECE1)
val MutedParchment = Color(0xFFB7B0A4)
val SubtleTaupe = Color(0xFF7E786E)

// Walnut Bookshelf Palette
val WalnutDark = Color(0xFF1B130F)
val WalnutMid = Color(0xFF2D1F18)
val WalnutEdge = Color(0xFF422F24)
val WalnutHighlight = Color(0xFF594032)

// Semantic Accents
val EmeraldAccent = Color(0xFF4CA583)
val SapphireAccent = Color(0xFF6B93D6)
val AmberAccent = Color(0xFFE0A458)
val RoseAccent = Color(0xFFD47B86)
val CrimsonError = Color(0xFFD96B6B)

// Book Spine / Cover Colors
val CoverMidnight = Color(0xFF182235)
val CoverEmerald = Color(0xFF162C25)
val CoverTerracotta = Color(0xFF3E221D)
val CoverBurgundy = Color(0xFF351722)
val CoverPlum = Color(0xFF281D36)
val CoverGraphite = Color(0xFF22252C)

// Eye-Comfort Reader Themes
data class ReaderPalette(
    val background: Color,
    val surface: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val highlightFill: Color,
    val divider: Color,
    val isDark: Boolean
)

val ObsidianReaderPalette = ReaderPalette(
    background = Color(0xFF0E1014),
    surface = Color(0xFF161920),
    textPrimary = Color(0xFFDCD6CC),
    textSecondary = Color(0xFF8B867E),
    accent = ChampagneGold,
    highlightFill = Color(0x33D8B46C),
    divider = Color(0xFF252934),
    isDark = true
)

val SepiaReaderPalette = ReaderPalette(
    background = Color(0xFF241D15),
    surface = Color(0xFF2F261C),
    textPrimary = Color(0xFFE4D5BF),
    textSecondary = Color(0xFFA8967D),
    accent = Color(0xFFE2B56E),
    highlightFill = Color(0x38E2B56E),
    divider = Color(0xFF423628),
    isDark = true
)

val DuskReaderPalette = ReaderPalette(
    background = Color(0xFF131823),
    surface = Color(0xFF1B2231),
    textPrimary = Color(0xFFD2DAE8),
    textSecondary = Color(0xFF8492A8),
    accent = Color(0xFF8AB0E8),
    highlightFill = Color(0x338AB0E8),
    divider = Color(0xFF283247),
    isDark = true
)

val SoftPaperReaderPalette = ReaderPalette(
    background = Color(0xFFF3ECE0),
    surface = Color(0xFFEAE1D2),
    textPrimary = Color(0xFF2A241E),
    textSecondary = Color(0xFF6B6054),
    accent = Color(0xFF8C6228),
    highlightFill = Color(0x40D8B46C),
    divider = Color(0xFFD7CBB8),
    isDark = false
)
