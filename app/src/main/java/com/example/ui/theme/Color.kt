package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class AppThemeStyle(
    val displayName: String,
    val isDark: Boolean,
    val previewSurface: Color,
    val previewPrimary: Color,
    val previewInk: Color
) {
    PAPER_INK(
        displayName = "Paper Ink",
        isDark = false,
        previewSurface = Color(0xFFFAF8F4),
        previewPrimary = Color(0xFF1D4ED8),
        previewInk = Color(0xFF181C24)
    ),
    MIDNIGHT_SLATE(
        displayName = "Midnight",
        isDark = true,
        previewSurface = Color(0xFF11141C),
        previewPrimary = Color(0xFF60A5FA),
        previewInk = Color(0xFFF1F5F9)
    ),
    SAGE_ZEN(
        displayName = "Sage Zen",
        isDark = false,
        previewSurface = Color(0xFFF3F7F4),
        previewPrimary = Color(0xFF15803D),
        previewInk = Color(0xFF182A20)
    ),
    SEPIA_JOURNAL(
        displayName = "Sepia",
        isDark = false,
        previewSurface = Color(0xFFF6EFE2),
        previewPrimary = Color(0xFFB45309),
        previewInk = Color(0xFF2C2117)
    ),
    OCEAN_DUSK(
        displayName = "Ocean Dusk",
        isDark = true,
        previewSurface = Color(0xFF0C1526),
        previewPrimary = Color(0xFF38BDF8),
        previewInk = Color(0xFFE2E8F0)
    );

    companion object {
        fun fromName(name: String?): AppThemeStyle =
            entries.firstOrNull { it.name == name } ?: PAPER_INK
    }
}

@Immutable
data class SudokuBoardColors(
    val boardSurface: Color,
    val cellSurface: Color,
    val cellCircleBorder: Color,
    val selectedCell: Color,
    val peerHighlight: Color,
    val sameDigitHighlight: Color,
    val conflictCell: Color,
    val conflictText: Color,
    val givenDigit: Color,
    val userDigit: Color,
    val noteDigit: Color,
    val noteHighlightDigit: Color,
    val thinGridLine: Color,
    val thickGridLine: Color,
    val outerBorder: Color,
    val cageStroke: Color,
    val cageLabel: Color,
    val inequalityMarker: Color,
    val hintTargetCell: Color,
    val hintEliminatorCell: Color,
    val hintAccent: Color,
    val pinnedAccent: Color,
    val successAccent: Color,
    val goldAccent: Color
)

fun colorSchemeFor(style: AppThemeStyle): ColorScheme = when (style) {
    AppThemeStyle.PAPER_INK -> lightColorScheme(
        primary = Color(0xFF1D4ED8),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFDBEAFE),
        onPrimaryContainer = Color(0xFF1E3A8A),
        secondary = Color(0xFF475569),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE8ECF2),
        onSecondaryContainer = Color(0xFF1E293B),
        tertiary = Color(0xFFD97706),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFEF3C7),
        onTertiaryContainer = Color(0xFF78350F),
        background = Color(0xFFFAF8F4),
        onBackground = Color(0xFF181C24),
        surface = Color(0xFFFAF8F4),
        onSurface = Color(0xFF181C24),
        surfaceVariant = Color(0xFFF0EDE6),
        onSurfaceVariant = Color(0xFF525A69),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF6F3EC),
        surfaceContainer = Color(0xFFEFECE4),
        surfaceContainerHigh = Color(0xFFE7E3D9),
        outline = Color(0xFFD0C9BC),
        outlineVariant = Color(0xFFE4DFD5),
        error = Color(0xFFDC2626),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFEE2E2),
        onErrorContainer = Color(0xFF991B1B)
    )

    AppThemeStyle.MIDNIGHT_SLATE -> darkColorScheme(
        primary = Color(0xFF60A5FA),
        onPrimary = Color(0xFF0A192F),
        primaryContainer = Color(0xFF1E3A5F),
        onPrimaryContainer = Color(0xFFDBEAFE),
        secondary = Color(0xFF94A3B8),
        onSecondary = Color(0xFF0F172A),
        secondaryContainer = Color(0xFF222938),
        onSecondaryContainer = Color(0xFFE2E8F0),
        tertiary = Color(0xFFFBBF24),
        onTertiary = Color(0xFF2D1C00),
        tertiaryContainer = Color(0xFF42300E),
        onTertiaryContainer = Color(0xFFFEF3C7),
        background = Color(0xFF11141C),
        onBackground = Color(0xFFF1F5F9),
        surface = Color(0xFF11141C),
        onSurface = Color(0xFFF1F5F9),
        surfaceVariant = Color(0xFF1D2230),
        onSurfaceVariant = Color(0xFF9CA8BD),
        surfaceContainerLowest = Color(0xFF0D1017),
        surfaceContainerLow = Color(0xFF161A24),
        surfaceContainer = Color(0xFF1C212E),
        surfaceContainerHigh = Color(0xFF252B3B),
        outline = Color(0xFF3E485E),
        outlineVariant = Color(0xFF2A3142),
        error = Color(0xFFF87171),
        onError = Color(0xFF450A0A),
        errorContainer = Color(0xFF5C1A1E),
        onErrorContainer = Color(0xFFFECACA)
    )

    AppThemeStyle.SAGE_ZEN -> lightColorScheme(
        primary = Color(0xFF15803D),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFDCFCE7),
        onPrimaryContainer = Color(0xFF14532D),
        secondary = Color(0xFF4B6356),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE2ECE6),
        onSecondaryContainer = Color(0xFF1C3026),
        tertiary = Color(0xFFB45309),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFEF3C7),
        onTertiaryContainer = Color(0xFF78350F),
        background = Color(0xFFF3F7F4),
        onBackground = Color(0xFF182A20),
        surface = Color(0xFFF3F7F4),
        onSurface = Color(0xFF182A20),
        surfaceVariant = Color(0xFFE5EEE8),
        onSurfaceVariant = Color(0xFF4C6255),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFEDF3EF),
        surfaceContainer = Color(0xFFE4ECE7),
        surfaceContainerHigh = Color(0xFFD9E4DD),
        outline = Color(0xFFB8C9BE),
        outlineVariant = Color(0xFFD5E2DA),
        error = Color(0xFFDC2626),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFEE2E2),
        onErrorContainer = Color(0xFF991B1B)
    )

    AppThemeStyle.SEPIA_JOURNAL -> lightColorScheme(
        primary = Color(0xFFB45309),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFDE7C7),
        onPrimaryContainer = Color(0xFF78350F),
        secondary = Color(0xFF6B5947),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFECE2D2),
        onSecondaryContainer = Color(0xFF33261A),
        tertiary = Color(0xFF0F766E),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFCCFBF1),
        onTertiaryContainer = Color(0xFF134E4A),
        background = Color(0xFFF6EFE2),
        onBackground = Color(0xFF2C2117),
        surface = Color(0xFFF6EFE2),
        onSurface = Color(0xFF2C2117),
        surfaceVariant = Color(0xFFECE3D2),
        onSurfaceVariant = Color(0xFF665645),
        surfaceContainerLowest = Color(0xFFFFFCF7),
        surfaceContainerLow = Color(0xFFF1E8D8),
        surfaceContainer = Color(0xFFEAE0CE),
        surfaceContainerHigh = Color(0xFFE1D5C0),
        outline = Color(0xFFCBBBA2),
        outlineVariant = Color(0xFFDFD3BE),
        error = Color(0xFFB91C1C),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFEE2E2),
        onErrorContainer = Color(0xFF7F1D1D)
    )

    AppThemeStyle.OCEAN_DUSK -> darkColorScheme(
        primary = Color(0xFF38BDF8),
        onPrimary = Color(0xFF042133),
        primaryContainer = Color(0xFF133A54),
        onPrimaryContainer = Color(0xFFE0F2FE),
        secondary = Color(0xFF7DA2BA),
        onSecondary = Color(0xFF081B29),
        secondaryContainer = Color(0xFF16283E),
        onSecondaryContainer = Color(0xFFD8E8F4),
        tertiary = Color(0xFFF59E0B),
        onTertiary = Color(0xFF291800),
        tertiaryContainer = Color(0xFF422C08),
        onTertiaryContainer = Color(0xFFFEF3C7),
        background = Color(0xFF0C1526),
        onBackground = Color(0xFFE2E8F0),
        surface = Color(0xFF0C1526),
        onSurface = Color(0xFFE2E8F0),
        surfaceVariant = Color(0xFF152238),
        onSurfaceVariant = Color(0xFF91A7C2),
        surfaceContainerLowest = Color(0xFF08101E),
        surfaceContainerLow = Color(0xFF111C30),
        surfaceContainer = Color(0xFF17253D),
        surfaceContainerHigh = Color(0xFF1F304D),
        outline = Color(0xFF344C6E),
        outlineVariant = Color(0xFF213452),
        error = Color(0xFFFB7185),
        onError = Color(0xFF4C0519),
        errorContainer = Color(0xFF591529),
        onErrorContainer = Color(0xFFFFE4E6)
    )
}

fun boardColorsFor(style: AppThemeStyle): SudokuBoardColors = when (style) {
    AppThemeStyle.PAPER_INK -> SudokuBoardColors(
        boardSurface = Color(0xFFFFFFFF),
        cellSurface = Color(0xFFFFFFFF),
        cellCircleBorder = Color(0xFFE2DDD3),
        selectedCell = Color(0xFFBFDBFE),
        peerHighlight = Color(0xFFEEF4FC),
        sameDigitHighlight = Color(0xFFD6E6FD),
        conflictCell = Color(0xFFFEE2E2),
        conflictText = Color(0xFFDC2626),
        givenDigit = Color(0xFF181C24),
        userDigit = Color(0xFF1D4ED8),
        noteDigit = Color(0xFF64748B),
        noteHighlightDigit = Color(0xFF1D4ED8),
        thinGridLine = Color(0xFFD8D4CB),
        thickGridLine = Color(0xFF2A3140),
        outerBorder = Color(0xFF1E2430),
        cageStroke = Color(0xFF64748B),
        cageLabel = Color(0xFF475569),
        inequalityMarker = Color(0xFF1D4ED8),
        hintTargetCell = Color(0xFFBBF7D0),
        hintEliminatorCell = Color(0xFFFEF08A),
        hintAccent = Color(0xFF15803D),
        pinnedAccent = Color(0xFF1D4ED8),
        successAccent = Color(0xFF15803D),
        goldAccent = Color(0xFFD97706)
    )

    AppThemeStyle.MIDNIGHT_SLATE -> SudokuBoardColors(
        boardSurface = Color(0xFF161B26),
        cellSurface = Color(0xFF161B26),
        cellCircleBorder = Color(0xFF2E374B),
        selectedCell = Color(0xFF254B7A),
        peerHighlight = Color(0xFF1E2636),
        sameDigitHighlight = Color(0xFF273F61),
        conflictCell = Color(0xFF4C1D24),
        conflictText = Color(0xFFF87171),
        givenDigit = Color(0xFFF1F5F9),
        userDigit = Color(0xFF60A5FA),
        noteDigit = Color(0xFF8B9AB2),
        noteHighlightDigit = Color(0xFF93C5FD),
        thinGridLine = Color(0xFF2A3244),
        thickGridLine = Color(0xFF7B8CA6),
        outerBorder = Color(0xFF94A3B8),
        cageStroke = Color(0xFF8191AA),
        cageLabel = Color(0xFFCBD5E1),
        inequalityMarker = Color(0xFF60A5FA),
        hintTargetCell = Color(0xFF164E35),
        hintEliminatorCell = Color(0xFF4D3E15),
        hintAccent = Color(0xFF4ADE80),
        pinnedAccent = Color(0xFF60A5FA),
        successAccent = Color(0xFF4ADE80),
        goldAccent = Color(0xFFFBBF24)
    )

    AppThemeStyle.SAGE_ZEN -> SudokuBoardColors(
        boardSurface = Color(0xFFFFFFFF),
        cellSurface = Color(0xFFFFFFFF),
        cellCircleBorder = Color(0xFFD5E2DA),
        selectedCell = Color(0xFFBBF7D0),
        peerHighlight = Color(0xFFECF7F0),
        sameDigitHighlight = Color(0xFFD1F2DC),
        conflictCell = Color(0xFFFEE2E2),
        conflictText = Color(0xFFDC2626),
        givenDigit = Color(0xFF182A20),
        userDigit = Color(0xFF15803D),
        noteDigit = Color(0xFF5D7567),
        noteHighlightDigit = Color(0xFF15803D),
        thinGridLine = Color(0xFFCDE0D4),
        thickGridLine = Color(0xFF254231),
        outerBorder = Color(0xFF182E22),
        cageStroke = Color(0xFF557360),
        cageLabel = Color(0xFF335240),
        inequalityMarker = Color(0xFF15803D),
        hintTargetCell = Color(0xFF99F6E4),
        hintEliminatorCell = Color(0xFFFEF08A),
        hintAccent = Color(0xFF0F766E),
        pinnedAccent = Color(0xFF15803D),
        successAccent = Color(0xFF15803D),
        goldAccent = Color(0xFFB45309)
    )

    AppThemeStyle.SEPIA_JOURNAL -> SudokuBoardColors(
        boardSurface = Color(0xFFFFFCF6),
        cellSurface = Color(0xFFFFFCF6),
        cellCircleBorder = Color(0xFFDFD2BC),
        selectedCell = Color(0xFFFCD9A8),
        peerHighlight = Color(0xFFF7EEDF),
        sameDigitHighlight = Color(0xFFF9E2BE),
        conflictCell = Color(0xFFFCDAD7),
        conflictText = Color(0xFFB91C1C),
        givenDigit = Color(0xFF2C2117),
        userDigit = Color(0xFFB45309),
        noteDigit = Color(0xFF7D6B57),
        noteHighlightDigit = Color(0xFFB45309),
        thinGridLine = Color(0xFFDCCEB7),
        thickGridLine = Color(0xFF4A3828),
        outerBorder = Color(0xFF33261A),
        cageStroke = Color(0xFF7D6B57),
        cageLabel = Color(0xFF574432),
        inequalityMarker = Color(0xFFB45309),
        hintTargetCell = Color(0xFFC6F6D5),
        hintEliminatorCell = Color(0xFFFEF08A),
        hintAccent = Color(0xFF0F766E),
        pinnedAccent = Color(0xFFB45309),
        successAccent = Color(0xFF15803D),
        goldAccent = Color(0xFFB45309)
    )

    AppThemeStyle.OCEAN_DUSK -> SudokuBoardColors(
        boardSurface = Color(0xFF111D33),
        cellSurface = Color(0xFF111D33),
        cellCircleBorder = Color(0xFF273E63),
        selectedCell = Color(0xFF194B73),
        peerHighlight = Color(0xFF172742),
        sameDigitHighlight = Color(0xFF1B3A5C),
        conflictCell = Color(0xFF4D1A2B),
        conflictText = Color(0xFFFB7185),
        givenDigit = Color(0xFFEAF2FA),
        userDigit = Color(0xFF38BDF8),
        noteDigit = Color(0xFF819BB8),
        noteHighlightDigit = Color(0xFF7DD3FC),
        thinGridLine = Color(0xFF223757),
        thickGridLine = Color(0xFF6B8EB8),
        outerBorder = Color(0xFF8EB0D9),
        cageStroke = Color(0xFF6C8DB5),
        cageLabel = Color(0xFFBAE6FD),
        inequalityMarker = Color(0xFF38BDF8),
        hintTargetCell = Color(0xFF134E4A),
        hintEliminatorCell = Color(0xFF4C3A12),
        hintAccent = Color(0xFF2DD4BF),
        pinnedAccent = Color(0xFF38BDF8),
        successAccent = Color(0xFF34D399),
        goldAccent = Color(0xFFF59E0B)
    )
}
