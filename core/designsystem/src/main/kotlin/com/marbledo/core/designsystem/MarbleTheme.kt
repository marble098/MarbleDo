@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.marbledo.core.designsystem

import android.content.Context
import android.os.Build
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marbledo.domain.model.NumeralMode
import com.marble098.marbledo.core.designsystem.R

/**
 * The single spacing scale for the whole app (docs/UI_COUNCIL_REVIEW.md, DS-2).
 *
 * Before this existed the three main screens used 29 distinct dp values, many off the 4dp grid
 * (9, 11, 13, 17, 19, 3.5…), which is why paddings and gaps never lined up. New layout code must
 * take its gaps and paddings from here instead of inventing literals.
 */
object MarbleSpacing {
    /** Hairline gaps inside a single visual unit (dot rows, stacked micro-labels). */
    val xxs = 2.dp

    /** Inner gaps between an icon and its label, or stacked lines of one row. */
    val xs = 4.dp

    /** Default gap between rows, chips and inline controls. */
    val sm = 8.dp

    /** Gap between blocks inside one card, and the vertical rhythm of lists. */
    val md = 12.dp

    /** Card content padding and the screen's horizontal margin. */
    val lg = 16.dp

    /** Section breaks and empty-state padding. */
    val xl = 24.dp

    /** Minimum interactive size for any touch target (Material / WCAG). */
    val touchTarget = 48.dp
}

val LocalReduceMotion = staticCompositionLocalOf { false }
val LocalAppFontScale = staticCompositionLocalOf { 1f }
val LocalNumeralMode = staticCompositionLocalOf { NumeralMode.PERSIAN }

// The palettes speak iOS: a grouped page, plain cells on it, one tint for everything that can be
// tapped, and neutral greys for the rest. A theme only ever changes the tint, so Ocean, Forest,
// Sunset and Rose are the same Settings-style screens with a different accent, exactly as an iOS app
// with its own tint colour would look.
//
// Two values differ from the system table on purpose. The light tint is `#006EE6` instead of
// `#007AFF`, and secondary text is `#6D6D72` (the colour iOS uses for group headers) instead of the
// 60% label: both originals fall under the 4.5:1 text bar on a white cell.

private fun iosLight(
    tint: Color,
    tintContainer: Color,
    onTintContainer: Color,
): ColorScheme = lightColorScheme(
    primary = tint,
    onPrimary = Color.White,
    primaryContainer = tintContainer,
    onPrimaryContainer = onTintContainer,
    inversePrimary = Color(0xFF409CFF),
    secondary = Color(0xFF6D6D72),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE9E9EC),
    onSecondaryContainer = Color(0xFF1C1C1E),
    tertiary = Color(0xFF5856D6),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE6E5FA),
    onTertiaryContainer = Color(0xFF2B2A7A),
    background = Color(0xFFF2F2F7),
    onBackground = Color(0xFF000000),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF000000),
    surfaceVariant = Color(0xFFEFEFF0),
    onSurfaceVariant = Color(0xFF6D6D72),
    surfaceTint = Color.Transparent,
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE5E5EA),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F2F7),
    surfaceContainer = Color(0xFFF7F7FA),
    surfaceContainerHigh = Color(0xFFF9F9FB),
    surfaceContainerHighest = Color(0xFFE9E9EC),
    inverseSurface = Color(0xFF2C2C2E),
    inverseOnSurface = Color(0xFFFFFFFF),
    outline = Color(0xFF8E8E93),
    outlineVariant = Color(0xFFC6C6C8),
    scrim = Color.Black,
    error = Color(0xFFD70015),
    onError = Color.White,
    errorContainer = Color(0xFFFFE3E1),
    onErrorContainer = Color(0xFF8A0010),
)

private fun iosDark(
    tint: Color,
    onTint: Color,
    tintContainer: Color,
    onTintContainer: Color,
): ColorScheme = darkColorScheme(
    primary = tint,
    onPrimary = onTint,
    primaryContainer = tintContainer,
    onPrimaryContainer = onTintContainer,
    inversePrimary = Color(0xFF006EE6),
    secondary = Color(0xFF98989F),
    onSecondary = Color(0xFF1C1C1E),
    secondaryContainer = Color(0xFF3A3A3C),
    onSecondaryContainer = Color(0xFFFFFFFF),
    tertiary = Color(0xFF9E9CFF),
    onTertiary = Color(0xFF17164A),
    tertiaryContainer = Color(0xFF34336B),
    onTertiaryContainer = Color(0xFFE3E2FF),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF1C1C1E),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF2C2C2E),
    onSurfaceVariant = Color(0xFF98989F),
    surfaceTint = Color.Transparent,
    surfaceBright = Color(0xFF3A3A3C),
    surfaceDim = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF1C1C1E),
    surfaceContainer = Color(0xFF242426),
    surfaceContainerHigh = Color(0xFF2C2C2E),
    surfaceContainerHighest = Color(0xFF3A3A3C),
    inverseSurface = Color(0xFFF2F2F7),
    inverseOnSurface = Color(0xFF1C1C1E),
    outline = Color(0xFF8E8E93),
    outlineVariant = Color(0xFF48484A),
    scrim = Color.Black,
    error = Color(0xFFFF6961),
    onError = Color(0xFF3A0306),
    errorContainer = Color(0xFF4A1C1D),
    onErrorContainer = Color(0xFFFFD7D5),
)

internal val LightColors: ColorScheme = iosLight(
    tint = Color(0xFF006EE6),
    tintContainer = Color(0xFFDCEBFF),
    onTintContainer = Color(0xFF0A4FA8),
)

/** Always light, with the slightly brighter page iOS uses for elevated sheets. */
internal val GlassColors: ColorScheme = LightColors.copy(
    background = Color(0xFFF6F6FA),
    surfaceContainerLow = Color(0xFFF6F6FA),
)

internal val DarkColors: ColorScheme = iosDark(
    tint = Color(0xFF0A84FF),
    onTint = Color.White,
    tintContainer = Color(0xFF0F3A66),
    onTintContainer = Color(0xFFCFE4FF),
)

// iOS dark mode already puts its cells on true black. AMOLED goes one step further and drops the
// cells to a near-black too, so most of an OLED panel is off; the cell still has to be a plate on
// the page, and the outline is lifted until a 1 dp line is visible against it.
internal val AmoledColors: ColorScheme = DarkColors.copy(
    surface = Color(0xFF0E0E10),
    surfaceVariant = Color(0xFF1C1C1E),
    surfaceContainerLow = Color(0xFF0E0E10),
    surfaceContainer = Color(0xFF141416),
    surfaceContainerHigh = Color(0xFF1C1C1E),
    surfaceContainerHighest = Color(0xFF2C2C2E),
    outlineVariant = Color(0xFF6E6E73),
)

// The named tints are the iOS system colours in their readable ("increased contrast") variants.
internal val OceanLight: ColorScheme = iosLight(Color(0xFF006B9E), Color(0xFFD6EEF9), Color(0xFF004A6E))
internal val OceanDark: ColorScheme = iosDark(Color(0xFF40C8E0), Color(0xFF00242B), Color(0xFF0B4450), Color(0xFFCDF3FA))
internal val ForestLight: ColorScheme = iosLight(Color(0xFF1F8038), Color(0xFFDDF3E2), Color(0xFF12561F))
internal val ForestDark: ColorScheme = iosDark(Color(0xFF30D158), Color(0xFF00260C), Color(0xFF12441F), Color(0xFFD0F7DA))
internal val SunsetLight: ColorScheme = iosLight(Color(0xFFC93400), Color(0xFFFFE6DB), Color(0xFF8A2400))
internal val SunsetDark: ColorScheme = iosDark(Color(0xFFFF9F0A), Color(0xFF2B1A00), Color(0xFF553505), Color(0xFFFFE8C7))
internal val RoseLight: ColorScheme = iosLight(Color(0xFFD30F45), Color(0xFFFFE0E7), Color(0xFF8E0A2E))
internal val RoseDark: ColorScheme = iosDark(Color(0xFFFF6482), Color(0xFF35000D), Color(0xFF5C1C2B), Color(0xFFFFDBE2))

/**
 * Wallpaper colours on Android 12+, reduced to what an iOS app would take from them: the tint. The
 * page, the cells and the greys stay the grouped ones, so DYNAMIC is a tint like every other theme.
 */
private fun ColorScheme.asIosTint(dark: Boolean): ColorScheme {
    val base = if (dark) DarkColors else LightColors
    return base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
    )
}

/**
 * Resolves a theme name to its Material colour scheme.
 *
 * This is the **only** place the mapping from an app theme name to a colour scheme lives:
 * [MarbleTheme] uses it for the Compose tree, and [MarblePalettes] uses it for everything that
 * cannot read Compose colours — the Glance widgets and the RemoteViews notification — so one
 * theme change repaints all three instead of only the app.
 */
internal fun marbleColorScheme(mode: String, dark: Boolean, context: Context?): ColorScheme {
    val dynamic = mode == "DYNAMIC" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && context != null
    return when (mode) {
        "OCEAN" -> if (dark) OceanDark else OceanLight
        "FOREST" -> if (dark) ForestDark else ForestLight
        "SUNSET" -> if (dark) SunsetDark else SunsetLight
        "ROSE" -> if (dark) RoseDark else RoseLight
        "GLASS_LIGHT" -> GlassColors
        "AMOLED" -> AmoledColors
        "DARK" -> DarkColors
        "DYNAMIC" -> if (dynamic && dark) dynamicDarkColorScheme(context!!).asIosTint(dark = true)
            else if (dynamic) dynamicLightColorScheme(context!!).asIosTint(dark = false)
            else if (dark) DarkColors else LightColors
        else -> if (dark) DarkColors else LightColors
    }
}

@Composable
fun MarbleTheme(
    mode: String,
    reduceMotion: Boolean = false,
    fontScale: Float = 1f,
    numeralMode: NumeralMode = NumeralMode.PERSIAN,
    languageTag: String = "fa",
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val baseDensity = LocalDensity.current
    val effectiveFontScale = baseDensity.fontScale * fontScale.coerceIn(0.8f, 1.5f)
    val systemDark = isSystemInDarkTheme()
    val dark = MarblePalettes.isDark(mode, systemDark)
    val scheme = marbleColorScheme(mode, dark, context)
    CompositionLocalProvider(
        LocalDensity provides Density(
            density = baseDensity.density,
            fontScale = effectiveFontScale,
        ),
        LocalReduceMotion provides reduceMotion,
        LocalAppFontScale provides fontScale.coerceIn(0.8f, 1.5f),
        LocalNumeralMode provides numeralMode,
    ) {
        // Material 3 Expressive (material3 1.5.0-beta01): the same colour and type identity, but
        // every stock component now animates on the scheme's springs instead of fixed easing
        // curves — chips, switches, FAB, sheets, the navigation-bar indicator, ripples and state
        // layers all pick it up without touching their call sites. The standard scheme settles
        // without an overshoot, which is how iOS moves its controls.
        MaterialExpressiveTheme(
            colorScheme = scheme,
            motionScheme = MotionScheme.standard(),
            typography = marbleTypography(languageTag),
            // One radius family: 26 dp on a grouped cell block, a sheet or an alert, and smaller
            // steps for what sits inside them. A single 52 dp row therefore reads as a capsule.
            shapes = Shapes(
                extraSmall = RoundedCornerShape(8.dp),
                small = RoundedCornerShape(12.dp),
                medium = RoundedCornerShape(16.dp),
                large = RoundedCornerShape(20.dp),
                extraLarge = RoundedCornerShape(IosMetrics.groupRadius),
            ),
        ) {
            // Touch feedback is a flat grey flash over the whole row, not a spreading ripple. It has
            // to be provided in here: MaterialTheme installs its own ripple on the way in.
            CompositionLocalProvider(
                LocalIndication provides IosPressIndication,
                LocalRippleConfiguration provides RippleConfiguration(color = IosColors.Gray),
                content = content,
            )
        }
    }
}

/**
 * Vazirmatn's single bundled variable face is registered at every common `wght` axis value.
 * Compose can then pick a real variable weight instead of synthesizing bold text.
 */
@OptIn(ExperimentalTextApi::class)
val MarbleFontFamily: FontFamily = FontFamily(
    Font(R.font.vazirmatn_variable, weight = FontWeight.Thin, variationSettings = FontVariation.Settings(FontVariation.weight(100))),
    Font(R.font.vazirmatn_variable, weight = FontWeight.ExtraLight, variationSettings = FontVariation.Settings(FontVariation.weight(200))),
    Font(R.font.vazirmatn_variable, weight = FontWeight.Light, variationSettings = FontVariation.Settings(FontVariation.weight(300))),
    Font(R.font.vazirmatn_variable, weight = FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.vazirmatn_variable, weight = FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.vazirmatn_variable, weight = FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.vazirmatn_variable, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    Font(R.font.vazirmatn_variable, weight = FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(800))),
    Font(R.font.vazirmatn_variable, weight = FontWeight.Black, variationSettings = FontVariation.Settings(FontVariation.weight(900))),
)

/**
 * The nine registered Vazirmatn weights, each reserved for a specific role in the app:
 * Thin/ExtraLight/Light carry oversized display numerals where the large size keeps them
 * legible, Normal carries prose, Medium/SemiBold carry UI chrome, and Bold/ExtraBold/Black
 * carry titles from card level up to screen heroes.
 */
object MarbleTextStyles {
    /** Giant live-countdown digits — Vazirmatn Thin (wght 100). */
    val heroDigits: TextStyle = TextStyle(
        fontFamily = MarbleFontFamily,
        fontWeight = FontWeight.Thin,
        fontSize = 56.sp,
        lineHeight = 64.sp,
    )

    /** Calendar year numerals and month navigators — Vazirmatn ExtraLight (wght 200). */
    val yearDigits: TextStyle = TextStyle(
        fontFamily = MarbleFontFamily,
        fontWeight = FontWeight.ExtraLight,
        fontSize = 30.sp,
        lineHeight = 36.sp,
    )

    /** Large day-of-month numerals and date subtitles — Vazirmatn Light (wght 300). */
    val dateDigits: TextStyle = TextStyle(
        fontFamily = MarbleFontFamily,
        fontWeight = FontWeight.Light,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    )

    /** Long-form body copy — Vazirmatn Normal (wght 400). */
    val bodyPrimary: TextStyle = TextStyle(
        fontFamily = MarbleFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 24.sp,
    )

    /** Chips, metadata and captions — Vazirmatn Medium (wght 500). */
    val metaLabel: TextStyle = TextStyle(
        fontFamily = MarbleFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 18.sp,
    )

    /** List and row titles — Vazirmatn SemiBold (wght 600). */
    val itemTitle: TextStyle = TextStyle(
        fontFamily = MarbleFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    )

    /** Card titles and emphasized counters — Vazirmatn Bold (wght 700). */
    val cardTitle: TextStyle = TextStyle(
        fontFamily = MarbleFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 26.sp,
    )

    /** Section headers across the app — Vazirmatn ExtraBold (wght 800). */
    val sectionTitle: TextStyle = TextStyle(
        fontFamily = MarbleFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    )

    /** Screen-level hero titles and greetings — Vazirmatn Black (wght 900). */
    val screenTitle: TextStyle = TextStyle(
        fontFamily = MarbleFontFamily,
        fontWeight = FontWeight.Black,
        fontSize = 24.sp,
        lineHeight = 32.sp,
    )

    // Roles the screens used to improvise with `.copy(fontSize = …)` on the styles above
    // (docs/UI_COUNCIL_REVIEW.md, DS-3). They reuse existing weights, so the nine-weight
    // one-to-one mapping of the core roles is unchanged.

    /** Full-date line under the dashboard greeting — Vazirmatn Light (wght 300). */
    val dateCaption: TextStyle = TextStyle(
        fontFamily = MarbleFontFamily,
        fontWeight = FontWeight.Light,
        fontSize = 15.sp,
        lineHeight = 21.sp,
    )

    /** Day-of-month numeral inside calendar cells — Vazirmatn SemiBold (wght 600), Light at rest. */
    val cellNumber: TextStyle = TextStyle(
        fontFamily = MarbleFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 18.sp,
    )

    /** Day numeral in agenda and occasion date chips — Vazirmatn Bold (wght 700). */
    val dayNumber: TextStyle = TextStyle(
        fontFamily = MarbleFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
    )

    /** Dense meta lines: triple-date captions and orbit fractions — Vazirmatn Medium (wght 500). */
    val microLabel: TextStyle = TextStyle(
        fontFamily = MarbleFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
    )

    /** The year in the schedule picker's month grid — Vazirmatn ExtraLight (wght 200). */
    val pickerYear: TextStyle = TextStyle(
        fontFamily = MarbleFontFamily,
        fontWeight = FontWeight.ExtraLight,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    )
}

private val defaultTypography = Typography()

/**
 * The nine Vazirmatn weights in ascending order, used to step a style one weight up.
 *
 * `FontWeight`'s constructor is not public, so the ladder is spelled out with the named constants
 * rather than computed from `weight + 100`.
 */
private val weightLadder = listOf(
    FontWeight.Thin,
    FontWeight.ExtraLight,
    FontWeight.Light,
    FontWeight.Normal,
    FontWeight.Medium,
    FontWeight.SemiBold,
    FontWeight.Bold,
    FontWeight.ExtraBold,
    FontWeight.Black,
)

private fun TextStyle.oneWeightUp(): TextStyle {
    val current = weightLadder.indexOf(fontWeight ?: FontWeight.Normal).coerceAtLeast(0)
    return copy(fontWeight = weightLadder[(current + 1).coerceAtMost(weightLadder.lastIndex)])
}

/**
 * Fills the emphasized half of the Material 3 Expressive type scale.
 *
 * Expressive components ask for the `…Emphasized` slot when they want more weight; left at the
 * library default that slot resolves to the platform's Roboto emphasized token, which would break
 * the nine-weight Vazirmatn ladder mid-screen. Material's own rule is applied instead: same face
 * and same size, one weight step up.
 */
private fun Typography.emphasized(): Typography = copy(
    displayLargeEmphasized = displayLarge.oneWeightUp(),
    displayMediumEmphasized = displayMedium.oneWeightUp(),
    displaySmallEmphasized = displaySmall.oneWeightUp(),
    headlineLargeEmphasized = headlineLarge.oneWeightUp(),
    headlineMediumEmphasized = headlineMedium.oneWeightUp(),
    headlineSmallEmphasized = headlineSmall.oneWeightUp(),
    titleLargeEmphasized = titleLarge.oneWeightUp(),
    titleMediumEmphasized = titleMedium.oneWeightUp(),
    titleSmallEmphasized = titleSmall.oneWeightUp(),
    bodyLargeEmphasized = bodyLarge.oneWeightUp(),
    bodyMediumEmphasized = bodyMedium.oneWeightUp(),
    bodySmallEmphasized = bodySmall.oneWeightUp(),
    labelLargeEmphasized = labelLarge.oneWeightUp(),
    labelMediumEmphasized = labelMedium.oneWeightUp(),
    labelSmallEmphasized = labelSmall.oneWeightUp(),
)

/** Full M3 scale in which every one of the nine Vazirmatn weights has a dedicated slot. */
val PersianTypography: Typography = defaultTypography.copy(
    // Oversized display numerals run lightest so big digits stay elegant instead of heavy.
    displayLarge = defaultTypography.displayLarge.copy(fontFamily = MarbleFontFamily, fontWeight = FontWeight.Thin, fontSize = 56.sp, lineHeight = 68.sp, letterSpacing = 0.sp),
    displayMedium = defaultTypography.displayMedium.copy(fontFamily = MarbleFontFamily, fontWeight = FontWeight.ExtraLight, fontSize = 45.sp, lineHeight = 56.sp, letterSpacing = 0.sp),
    displaySmall = defaultTypography.displaySmall.copy(fontFamily = MarbleFontFamily, fontWeight = FontWeight.Light, fontSize = 36.sp, lineHeight = 46.sp, letterSpacing = 0.sp),
    // Titles climb the weight ladder toward the screen hero role.
    headlineLarge = defaultTypography.headlineLarge.copy(fontFamily = MarbleFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 33.sp, lineHeight = 44.sp, letterSpacing = 0.sp),
    headlineMedium = defaultTypography.headlineMedium.copy(fontFamily = MarbleFontFamily, fontWeight = FontWeight.Black, fontSize = 28.sp, lineHeight = 38.sp, letterSpacing = 0.sp),
    headlineSmall = defaultTypography.headlineSmall.copy(fontFamily = MarbleFontFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 32.sp, letterSpacing = 0.sp),
    titleLarge = defaultTypography.titleLarge.copy(fontFamily = MarbleFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 29.sp, letterSpacing = 0.sp),
    titleMedium = defaultTypography.titleMedium.copy(fontFamily = MarbleFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 25.sp, letterSpacing = 0.sp),
    titleSmall = defaultTypography.titleSmall.copy(fontFamily = MarbleFontFamily, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 0.sp),
    // Prose stays calm at Normal.
    bodyLarge = defaultTypography.bodyLarge.copy(fontFamily = MarbleFontFamily, fontWeight = FontWeight.Normal, fontSize = 16.5.sp, lineHeight = 25.sp, letterSpacing = 0.sp),
    bodyMedium = defaultTypography.bodyMedium.copy(fontFamily = MarbleFontFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 0.sp),
    bodySmall = defaultTypography.bodySmall.copy(fontFamily = MarbleFontFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp, letterSpacing = 0.sp),
    // Chrome and labels carry Medium-to-SemiBold for small-size legibility.
    labelLarge = defaultTypography.labelLarge.copy(fontFamily = MarbleFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 0.sp),
    labelMedium = defaultTypography.labelMedium.copy(fontFamily = MarbleFontFamily, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp),
    labelSmall = defaultTypography.labelSmall.copy(fontFamily = MarbleFontFamily, fontWeight = FontWeight.Medium, fontSize = 11.5.sp, lineHeight = 16.sp, letterSpacing = 0.sp),
).emphasized()

/**
 * The same iOS text sizes for English, in the platform's own face: 34 for a large title, 17 for a
 * row, 15 for its second line and 13 for a footnote.
 */
private val LatinTypography: Typography = defaultTypography.copy(
    headlineLarge = defaultTypography.headlineLarge.ios(34, 41, FontWeight.Bold),
    headlineMedium = defaultTypography.headlineMedium.ios(28, 34, FontWeight.Bold),
    headlineSmall = defaultTypography.headlineSmall.ios(22, 28, FontWeight.Bold),
    titleLarge = defaultTypography.titleLarge.ios(20, 25, FontWeight.SemiBold),
    titleMedium = defaultTypography.titleMedium.ios(17, 22, FontWeight.SemiBold),
    titleSmall = defaultTypography.titleSmall.ios(15, 20, FontWeight.SemiBold),
    bodyLarge = defaultTypography.bodyLarge.ios(17, 22, FontWeight.Normal),
    bodyMedium = defaultTypography.bodyMedium.ios(15, 20, FontWeight.Normal),
    bodySmall = defaultTypography.bodySmall.ios(13, 18, FontWeight.Normal),
    labelLarge = defaultTypography.labelLarge.ios(15, 20, FontWeight.SemiBold),
    labelMedium = defaultTypography.labelMedium.ios(13, 18, FontWeight.Medium),
    labelSmall = defaultTypography.labelSmall.ios(12, 16, FontWeight.Medium),
).emphasized()

private fun TextStyle.ios(size: Int, line: Int, weight: FontWeight): TextStyle =
    copy(fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, letterSpacing = 0.sp)

/** Vazirmatn backs the whole Persian scale; English keeps the platform family at the same sizes. */
fun marbleTypography(languageTag: String): Typography =
    if (languageTag == "fa") PersianTypography else LatinTypography
