package com.lentlog.app.ui.theme

import androidx.compose.ui.graphics.Color
import com.lentlog.app.data.preferences.AccentColor

/**
 * Pure JVM surface-palette identifiers for unit testing accent palettes across Light, Dark, and
 * AMOLED without requiring Android runtime classes.
 */
enum class ThemeSurface {
    LIGHT,
    DARK,
    AMOLED
}

data class AccentHexPalette(
    val primary: Long,
    val onPrimary: Long,
    val primaryContainer: Long,
    val onPrimaryContainer: Long,
    val secondary: Long,
    val onSecondary: Long,
    val secondaryContainer: Long,
    val onSecondaryContainer: Long,
    val tertiary: Long,
    val onTertiary: Long
)

fun accentHexPalette(accent: AccentColor, surface: ThemeSurface): AccentHexPalette = when (surface) {
    ThemeSurface.LIGHT -> when (accent) {
        AccentColor.BLUE -> AccentHexPalette(
            primary = 0xFF2453BEL, onPrimary = 0xFFFFFFFFL,
            primaryContainer = 0xFFDDE6FAL, onPrimaryContainer = 0xFF112A66L,
            secondary = 0xFF4B5F88L, onSecondary = 0xFFFFFFFFL,
            secondaryContainer = 0xFFE3EAF7L, onSecondaryContainer = 0xFF1C2A45L,
            tertiary = 0xFF33558FL, onTertiary = 0xFFFFFFFFL
        )
        AccentColor.EMERALD -> AccentHexPalette(
            primary = 0xFF176D49L, onPrimary = 0xFFFFFFFFL,
            primaryContainer = 0xFFD7F0E3L, onPrimaryContainer = 0xFF083A25L,
            secondary = 0xFF466859L, onSecondary = 0xFFFFFFFFL,
            secondaryContainer = 0xFFDFEDE6L, onSecondaryContainer = 0xFF1A352AL,
            tertiary = 0xFF2A624BL, onTertiary = 0xFFFFFFFFL
        )
        AccentColor.TEAL -> AccentHexPalette(
            primary = 0xFF0D6B75L, onPrimary = 0xFFFFFFFFL,
            primaryContainer = 0xFFD2EFF2L, onPrimaryContainer = 0xFF05383EL,
            secondary = 0xFF44666BL, onSecondary = 0xFFFFFFFFL,
            secondaryContainer = 0xFFDFECEEL, onSecondaryContainer = 0xFF183438L,
            tertiary = 0xFF265D66L, onTertiary = 0xFFFFFFFFL
        )
        AccentColor.VIOLET -> AccentHexPalette(
            primary = 0xFF6145B8L, onPrimary = 0xFFFFFFFFL,
            primaryContainer = 0xFFE9E1FFL, onPrimaryContainer = 0xFF2B156AL,
            secondary = 0xFF62587DL, onSecondary = 0xFFFFFFFFL,
            secondaryContainer = 0xFFECE8F6L, onSecondaryContainer = 0xFF2B233FL,
            tertiary = 0xFF4E3D8CL, onTertiary = 0xFFFFFFFFL
        )
        AccentColor.AMBER -> AccentHexPalette(
            primary = 0xFF8F5A00L, onPrimary = 0xFFFFFFFFL,
            primaryContainer = 0xFFFBE6C2L, onPrimaryContainer = 0xFF422600L,
            secondary = 0xFF6F5D42L, onSecondary = 0xFFFFFFFFL,
            secondaryContainer = 0xFFF2E9DBL, onSecondaryContainer = 0xFF352A18L,
            tertiary = 0xFF7A5314L, onTertiary = 0xFFFFFFFFL
        )
        AccentColor.CORAL -> AccentHexPalette(
            primary = 0xFFA63D5AL, onPrimary = 0xFFFFFFFFL,
            primaryContainer = 0xFFFCE0E8L, onPrimaryContainer = 0xFF4F1225L,
            secondary = 0xFF755760L, onSecondary = 0xFFFFFFFFL,
            secondaryContainer = 0xFFF3E6EAL, onSecondaryContainer = 0xFF382028L,
            tertiary = 0xFF883952L, onTertiary = 0xFFFFFFFFL
        )
        AccentColor.MONO -> AccentHexPalette(
            primary = 0xFF1D222BL, onPrimary = 0xFFFFFFFFL,
            primaryContainer = 0xFFE2E7EEL, onPrimaryContainer = 0xFF161B22L,
            secondary = 0xFF525B69L, onSecondary = 0xFFFFFFFFL,
            secondaryContainer = 0xFFE6EAF0L, onSecondaryContainer = 0xFF1F252EL,
            tertiary = 0xFF3D4552L, onTertiary = 0xFFFFFFFFL
        )
    }

    ThemeSurface.DARK -> when (accent) {
        AccentColor.BLUE -> AccentHexPalette(
            primary = 0xFF9DBBFFL, onPrimary = 0xFF0E255CL,
            primaryContainer = 0xFF1E3A7AL, onPrimaryContainer = 0xFFDCE6FFL,
            secondary = 0xFFB8C5E0L, onSecondary = 0xFF1E293DL,
            secondaryContainer = 0xFF263147L, onSecondaryContainer = 0xFFDCE4F5L,
            tertiary = 0xFFAFC4F2L, onTertiary = 0xFF13274AL
        )
        AccentColor.EMERALD -> AccentHexPalette(
            primary = 0xFF72D6A3L, onPrimary = 0xFF063720L,
            primaryContainer = 0xFF144D33L, onPrimaryContainer = 0xFFC9F5DCL,
            secondary = 0xFFA5CCB8L, onSecondary = 0xFF162C22L,
            secondaryContainer = 0xFF20362CL, onSecondaryContainer = 0xFFD4ECE0L,
            tertiary = 0xFF94D2B4L, onTertiary = 0xFF0A3220L
        )
        AccentColor.TEAL -> AccentHexPalette(
            primary = 0xFF68D3DEL, onPrimary = 0xFF04353BL,
            primaryContainer = 0xFF114B52L, onPrimaryContainer = 0xFFC5F1F6L,
            secondary = 0xFFA4C8CDL, onSecondary = 0xFF142A2DL,
            secondaryContainer = 0xFF1F3437L, onSecondaryContainer = 0xFFD3EAEDL,
            tertiary = 0xFF8CD0D8L, onTertiary = 0xFF0A3035L
        )
        AccentColor.VIOLET -> AccentHexPalette(
            primary = 0xFFC7B6FFL, onPrimary = 0xFF2D1470L,
            primaryContainer = 0xFF462E8EL, onPrimaryContainer = 0xFFE9E1FFL,
            secondary = 0xFFC7BEDDL, onSecondary = 0xFF272136L,
            secondaryContainer = 0xFF312B42L, onSecondaryContainer = 0xFFE6E0F5L,
            tertiary = 0xFFD0C4F5L, onTertiary = 0xFF291A59L
        )
        AccentColor.AMBER -> AccentHexPalette(
            primary = 0xFFF2BD5CL, onPrimary = 0xFF3B2400L,
            primaryContainer = 0xFF5A3A00L, onPrimaryContainer = 0xFFFDE4B5L,
            secondary = 0xFFD8C5A5L, onSecondary = 0xFF2E2414L,
            secondaryContainer = 0xFF3B3120L, onSecondaryContainer = 0xFFF0E4CEL,
            tertiary = 0xFFEBC886L, onTertiary = 0xFF362200L
        )
        AccentColor.CORAL -> AccentHexPalette(
            primary = 0xFFF4A2B8L, onPrimary = 0xFF4C1124L,
            primaryContainer = 0xFF6E243CL, onPrimaryContainer = 0xFFFFDDE6L,
            secondary = 0xFFDBBEC6L, onSecondary = 0xFF322127L,
            secondaryContainer = 0xFF3C2A30L, onSecondaryContainer = 0xFFF2DFE5L,
            tertiary = 0xFFEDB4C4L, onTertiary = 0xFF441625L
        )
        AccentColor.MONO -> AccentHexPalette(
            primary = 0xFFF1F5F9L, onPrimary = 0xFF11151BL,
            primaryContainer = 0xFF2B313BL, onPrimaryContainer = 0xFFF1F5F9L,
            secondary = 0xFFB4BCC8L, onSecondary = 0xFF181C22L,
            secondaryContainer = 0xFF252932L, onSecondaryContainer = 0xFFE2E7EEL,
            tertiary = 0xFFD5DCE4L, onTertiary = 0xFF14181FL
        )
    }

    ThemeSurface.AMOLED -> when (accent) {
        AccentColor.BLUE -> AccentHexPalette(
            primary = 0xFF9DBBFFL, onPrimary = 0xFF0E255CL,
            primaryContainer = 0xFF162C5EL, onPrimaryContainer = 0xFFDCE6FFL,
            secondary = 0xFFB8C5E0L, onSecondary = 0xFF141B29L,
            secondaryContainer = 0xFF1B2333L, onSecondaryContainer = 0xFFDCE4F5L,
            tertiary = 0xFFAFC4F2L, onTertiary = 0xFF10203DL
        )
        AccentColor.EMERALD -> AccentHexPalette(
            primary = 0xFF72D6A3L, onPrimary = 0xFF063720L,
            primaryContainer = 0xFF0F3A26L, onPrimaryContainer = 0xFFC9F5DCL,
            secondary = 0xFFA5CCB8L, onSecondary = 0xFF102019L,
            secondaryContainer = 0xFF172720L, onSecondaryContainer = 0xFFD4ECE0L,
            tertiary = 0xFF94D2B4L, onTertiary = 0xFF082619L
        )
        AccentColor.TEAL -> AccentHexPalette(
            primary = 0xFF68D3DEL, onPrimary = 0xFF04353BL,
            primaryContainer = 0xFF0D393FL, onPrimaryContainer = 0xFFC5F1F6L,
            secondary = 0xFFA4C8CDL, onSecondary = 0xFF0F1E20L,
            secondaryContainer = 0xFF162528L, onSecondaryContainer = 0xFFD3EAEDL,
            tertiary = 0xFF8CD0D8L, onTertiary = 0xFF082428L
        )
        AccentColor.VIOLET -> AccentHexPalette(
            primary = 0xFFC7B6FFL, onPrimary = 0xFF2D1470L,
            primaryContainer = 0xFF35226DL, onPrimaryContainer = 0xFFE9E1FFL,
            secondary = 0xFFC7BEDDL, onSecondary = 0xFF1C1728L,
            secondaryContainer = 0xFF231E30L, onSecondaryContainer = 0xFFE6E0F5L,
            tertiary = 0xFFD0C4F5L, onTertiary = 0xFF201347L
        )
        AccentColor.AMBER -> AccentHexPalette(
            primary = 0xFFF2BD5CL, onPrimary = 0xFF3B2400L,
            primaryContainer = 0xFF452C00L, onPrimaryContainer = 0xFFFDE4B5L,
            secondary = 0xFFD8C5A5L, onSecondary = 0xFF211A0FL,
            secondaryContainer = 0xFF2B2316L, onSecondaryContainer = 0xFFF0E4CEL,
            tertiary = 0xFFEBC886L, onTertiary = 0xFF2C1B00L
        )
        AccentColor.CORAL -> AccentHexPalette(
            primary = 0xFFF4A2B8L, onPrimary = 0xFF4C1124L,
            primaryContainer = 0xFF541B2EL, onPrimaryContainer = 0xFFFFDDE6L,
            secondary = 0xFFDBBEC6L, onSecondary = 0xFF24171CL,
            secondaryContainer = 0xFF2B1D22L, onSecondaryContainer = 0xFFF2DFE5L,
            tertiary = 0xFFEDB4C4L, onTertiary = 0xFF35101CL
        )
        AccentColor.MONO -> AccentHexPalette(
            primary = 0xFFF1F5F9L, onPrimary = 0xFF090B0EL,
            primaryContainer = 0xFF1E232CL, onPrimaryContainer = 0xFFF1F5F9L,
            secondary = 0xFFB4BCC8L, onSecondary = 0xFF111419L,
            secondaryContainer = 0xFF161920L, onSecondaryContainer = 0xFFE2E7EEL,
            tertiary = 0xFFD5DCE4L, onTertiary = 0xFF0F1318L
        )
    }
}

// Style A + B neutral surface tokens: stronger step between canvas & card + crisp 1dp border.

// Light surfaces
val NeutralLightBackground = Color(0xFFEEF1F5)
val NeutralLightOnBackground = Color(0xFF14181F)
val NeutralLightSurface = Color(0xFFEEF1F5)
val NeutralLightOnSurface = Color(0xFF14181F)
val NeutralLightSurfaceVariant = Color(0xFFE6EAF0)
val NeutralLightOnSurfaceVariant = Color(0xFF56606E)

val NeutralLightSurfaceContainerLowest = Color(0xFFFFFFFF)
val NeutralLightSurfaceContainerLow = Color(0xFFFFFFFF)
val NeutralLightSurfaceContainer = Color(0xFFF2F4F8)
val NeutralLightSurfaceContainerHigh = Color(0xFFE6EAF0)
val NeutralLightSurfaceContainerHighest = Color(0xFFDCE2EA)

val NeutralLightOutline = Color(0xFFC2CBD6)
val NeutralLightOutlineVariant = Color(0xFFD5DCE4)
val CardBorderLight = Color(0xFFD5DCE4)

// Dark surfaces
val NeutralDarkBackground = Color(0xFF0F1114)
val NeutralDarkOnBackground = Color(0xFFF1F5F9)
val NeutralDarkSurface = Color(0xFF0F1114)
val NeutralDarkOnSurface = Color(0xFFF1F5F9)
val NeutralDarkSurfaceVariant = Color(0xFF252932)
val NeutralDarkOnSurfaceVariant = Color(0xFFA0A8B5)

val NeutralDarkSurfaceContainerLowest = Color(0xFF0B0D10)
val NeutralDarkSurfaceContainerLow = Color(0xFF1C1F26)
val NeutralDarkSurfaceContainer = Color(0xFF1C1F26)
val NeutralDarkSurfaceContainerHigh = Color(0xFF252932)
val NeutralDarkSurfaceContainerHighest = Color(0xFF2E333E)

val NeutralDarkOutline = Color(0xFF3E4552)
val NeutralDarkOutlineVariant = Color(0xFF2E333E)
val CardBorderDark = Color(0xFF2E333E)

// AMOLED true-black surfaces
val NeutralAmoledBackground = Color(0xFF000000)
val NeutralAmoledOnBackground = Color(0xFFF4F6F9)
val NeutralAmoledSurface = Color(0xFF000000)
val NeutralAmoledOnSurface = Color(0xFFF4F6F9)
val NeutralAmoledSurfaceVariant = Color(0xFF161920)
val NeutralAmoledOnSurfaceVariant = Color(0xFF9EA6B3)

val NeutralAmoledSurfaceContainerLowest = Color(0xFF000000)
val NeutralAmoledSurfaceContainerLow = Color(0xFF0F1115)
val NeutralAmoledSurfaceContainer = Color(0xFF0F1115)
val NeutralAmoledSurfaceContainerHigh = Color(0xFF161920)
val NeutralAmoledSurfaceContainerHighest = Color(0xFF1F232C)

val NeutralAmoledOutline = Color(0xFF343944)
val NeutralAmoledOutlineVariant = Color(0xFF262A32)
val CardBorderAmoled = Color(0xFF262A32)

// Semantic status accents (fixed and independent of user accent choice)
val SettledGreenLight = Color(0xFF1D7A4C)
val SettledGreenContainerLight = Color(0xFFE3F3EA)
val OnSettledGreenContainerLight = Color(0xFF0F4A2D)

val SettledGreenDark = Color(0xFF6DD49C)
val SettledGreenContainerDark = Color(0xFF133324)
val OnSettledGreenContainerDark = Color(0xFFA5ECC3)

val OverdueAccentLight = Color(0xFFB33F2B)
val OverdueContainerLight = Color(0xFFFBEAE6)
val OnOverdueContainerLight = Color(0xFF702114)

val OverdueAccentDark = Color(0xFFF28B76)
val OverdueContainerDark = Color(0xFF3A1E19)
val OnOverdueContainerDark = Color(0xFFFFCFC4)

val PendingAmberLight = Color(0xFF8A5A12)
val PendingContainerLight = Color(0xFFF8F1E4)
val OnPendingContainerLight = Color(0xFF5A3908)

val PendingAmberDark = Color(0xFFE0B465)
val PendingContainerDark = Color(0xFF2E2414)
val OnPendingContainerDark = Color(0xFFF4D9A2)
