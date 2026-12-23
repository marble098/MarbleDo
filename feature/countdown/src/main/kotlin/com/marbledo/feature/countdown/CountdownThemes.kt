package com.marbledo.feature.countdown

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.marbledo.core.designsystem.LocalNumeralMode
import com.marbledo.domain.model.CountdownTheme
import com.marbledo.domain.util.TextNormalizer
import kotlinx.coroutines.delay

/** Resolved remaining time for a countdown target. */
@Immutable
data class CountdownUnits(
    val days: Long,
    val hours: Int,
    val minutes: Int,
    val seconds: Int,
    val totalSeconds: Long,
) {
    val isFinished: Boolean get() = totalSeconds <= 0L
}

fun countdownUnits(dueAtEpochMillis: Long, nowMillis: Long = System.currentTimeMillis()): CountdownUnits {
    val remainingMillis = (dueAtEpochMillis - nowMillis).coerceAtLeast(0L)
    val totalSeconds = remainingMillis / 1000L
    return CountdownUnits(
        days = totalSeconds / 86_400L,
        hours = ((totalSeconds / 3_600L) % 24L).toInt(),
        minutes = ((totalSeconds / 60L) % 60L).toInt(),
        seconds = (totalSeconds % 60L).toInt(),
        totalSeconds = totalSeconds,
    )
}

/**
 * A live-updating remaining time; ticks only while the screen is RESUMED, pauses for static
 * compact gallery previews, and slows its cadence when seconds are not displayed.
 */
@Composable
fun rememberCountdownUnits(
    dueAtEpochMillis: Long,
    includeSeconds: Boolean = true,
    live: Boolean = true,
): CountdownUnits {
    var nowMillis by remember(dueAtEpochMillis) { mutableLongStateOf(System.currentTimeMillis()) }
    if (live) {
        val lifecycleOwner = LocalLifecycleOwner.current
        LaunchedEffect(dueAtEpochMillis, includeSeconds, lifecycleOwner) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    val current = System.currentTimeMillis()
                    nowMillis = current
                    val remaining = dueAtEpochMillis - current
                    if (remaining <= 0L) break
                    val step = if (!includeSeconds && remaining > 86_400_000L) 15_000L else 1_000L
                    delay(step)
                }
            }
        }
    }
    return remember(dueAtEpochMillis, nowMillis) { countdownUnits(dueAtEpochMillis, nowMillis) }
}

/**
 * Resource mapping for the redesigned gallery. Each theme resolves to its own name and caption so
 * no two entries read as the same card with a different accent colour.
 */
fun countdownThemeLabelRes(theme: CountdownTheme): Int = when (theme) {
    CountdownTheme.MARBLE_ORB -> R.string.countdown_theme_marble_orb
    CountdownTheme.AURORA_VEIL -> R.string.countdown_theme_aurora_veil
    CountdownTheme.NEON_GRID -> R.string.countdown_theme_neon_grid
    CountdownTheme.FLIP_STUDIO -> R.string.countdown_theme_flip_studio
    CountdownTheme.GLASS_LAYERS -> R.string.countdown_theme_glass_layers
    CountdownTheme.ORBITAL_RINGS -> R.string.countdown_theme_orbital_rings
    CountdownTheme.TERMINAL_MATRIX -> R.string.countdown_theme_terminal_matrix
    CountdownTheme.LIQUID_TIDE -> R.string.countdown_theme_liquid_tide
    CountdownTheme.PAPER_TYPE -> R.string.countdown_theme_paper_type
    CountdownTheme.STELLAR_NIGHT -> R.string.countdown_theme_stellar_night
    CountdownTheme.MOMENT_BLOCKS -> R.string.countdown_theme_moment_blocks
    CountdownTheme.DIAL_GAUGE -> R.string.countdown_theme_dial_gauge
}

fun countdownThemeCaptionRes(theme: CountdownTheme): Int = when (theme) {
    CountdownTheme.MARBLE_ORB -> R.string.countdown_caption_marble_orb
    CountdownTheme.AURORA_VEIL -> R.string.countdown_caption_aurora_veil
    CountdownTheme.NEON_GRID -> R.string.countdown_caption_neon_grid
    CountdownTheme.FLIP_STUDIO -> R.string.countdown_caption_flip_studio
    CountdownTheme.GLASS_LAYERS -> R.string.countdown_caption_glass_layers
    CountdownTheme.ORBITAL_RINGS -> R.string.countdown_caption_orbital_rings
    CountdownTheme.TERMINAL_MATRIX -> R.string.countdown_caption_terminal_matrix
    CountdownTheme.LIQUID_TIDE -> R.string.countdown_caption_liquid_tide
    CountdownTheme.PAPER_TYPE -> R.string.countdown_caption_paper_type
    CountdownTheme.STELLAR_NIGHT -> R.string.countdown_caption_stellar_night
    CountdownTheme.MOMENT_BLOCKS -> R.string.countdown_caption_moment_blocks
    CountdownTheme.DIAL_GAUGE -> R.string.countdown_caption_dial_gauge
}

@Composable
fun countdownThemeLabel(theme: CountdownTheme): String = stringResource(countdownThemeLabelRes(theme))

@Composable
fun countdownThemeCaption(theme: CountdownTheme): String = stringResource(countdownThemeCaptionRes(theme))

/** The colours of a theme in one gradient, for tiles and swatches. All of them carry a white glyph. */
@Composable
fun countdownThemeBrush(theme: CountdownTheme): Brush = when (theme) {
    CountdownTheme.MARBLE_ORB -> Brush.linearGradient(listOf(Color(0xFF8E7BFF), Color(0xFF2B2350)))
    CountdownTheme.AURORA_VEIL -> Brush.linearGradient(listOf(Color(0xFF14284F), Color(0xFF1FA58F)))
    CountdownTheme.NEON_GRID -> Brush.linearGradient(listOf(Color(0xFF4A0F6B), Color(0xFFFF7A5C)))
    CountdownTheme.FLIP_STUDIO -> Brush.linearGradient(listOf(Color(0xFF47474A), Color(0xFF1F1F21)))
    CountdownTheme.GLASS_LAYERS -> Brush.linearGradient(listOf(Color(0xFF58A8FF), Color(0xFF7A4BE8), Color(0xFFE8829A)))
    CountdownTheme.ORBITAL_RINGS -> Brush.linearGradient(listOf(Color(0xFF17171C), Color(0xFFF0306B)))
    CountdownTheme.TERMINAL_MATRIX -> Brush.linearGradient(listOf(Color(0xFF06210F), Color(0xFF1F9E52)))
    CountdownTheme.LIQUID_TIDE -> Brush.linearGradient(listOf(Color(0xFF6CC9E6), Color(0xFF0B5C9E)))
    CountdownTheme.PAPER_TYPE -> Brush.linearGradient(listOf(Color(0xFFD8584E), Color(0xFFB02A21)))
    CountdownTheme.STELLAR_NIGHT -> Brush.linearGradient(listOf(Color(0xFF0A0E27), Color(0xFF43408F)))
    CountdownTheme.MOMENT_BLOCKS -> Brush.linearGradient(listOf(Color(0xFFE8452F), Color(0xFFC96A05), Color(0xFF1C8A4C), Color(0xFF2472E8)))
    CountdownTheme.DIAL_GAUGE -> Brush.linearGradient(listOf(Color(0xFF4A4F5E), Color(0xFF14161C)))
}

/** The remaining time as one line, `۲۴ روز · ۰۶:۱۲`, for rows and for the screen reader. */
@Composable
internal fun countdownValueLine(units: CountdownUnits, includeSeconds: Boolean = true): String {
    val numeralMode = LocalNumeralMode.current
    val dayWord = stringResource(if (units.days == 1L) R.string.countdown_unit_day_one else R.string.countdown_unit_days_inline)
    return remember(units, numeralMode, includeSeconds, dayWord) {
        fun pad(value: Int) = value.toString().padStart(2, '0')
        val clock = if (includeSeconds) "${pad(units.hours)}:${pad(units.minutes)}:${pad(units.seconds)}"
        else "${pad(units.hours)}:${pad(units.minutes)}"
        val line = if (units.days > 0L) "${units.days} $dayWord · $clock" else clock
        TextNormalizer.formatDigits(line, numeralMode)
    }
}

// ---------------------------------------------------------------- picker swatch

/** Compact colour signature used by the theme picker rows and the quick-switch strip. */
@Composable
fun CountdownThemeSwatch(
    theme: CountdownTheme,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
) {
    val label = countdownThemeLabel(theme)
    Column(
        modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { if (!showLabel) contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(width = if (showLabel) 62.dp else 40.dp, height = if (showLabel) 46.dp else 40.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(countdownThemeBrush(theme))
                .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(16.dp),
                ),
        )
        if (showLabel) {
            Text(
                countdownThemeLabel(theme),
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp).width(66.dp),
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Small helper used by the hero card to show the target day under the face. */
@Composable
fun CountdownCaption(theme: CountdownTheme, modifier: Modifier = Modifier) {
    Text(
        countdownThemeCaption(theme),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
