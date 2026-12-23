package com.marble098.marbledo

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.marble098.marbledo.notifications.NotificationCard
import com.marble098.marbledo.notifications.NotificationCardArtwork
import com.marble098.marbledo.notifications.NotificationChipFills
import com.marble098.marbledo.notifications.NotificationDay
import com.marble098.marbledo.notifications.NotificationLine
import com.marble098.marbledo.notifications.NotificationLook
import com.marble098.marbledo.notifications.NotificationPalette
import com.marble098.marbledo.notifications.NotificationTask
import com.marble098.marbledo.notifications.NotificationTiles
import com.marble098.marbledo.notifications.PersistentCalendarNotification
import com.marble098.marbledo.notifications.iconRes
import com.marble098.marbledo.notifications.notificationPalette
import com.marble098.marbledo.notifications.stateHue
import com.marbledo.core.designsystem.MarbleContrast
import com.marbledo.domain.model.AppSettings
import com.marbledo.domain.model.Task
import com.marbledo.feature.calendar.OccasionCatalog
import java.time.LocalDate

/**
 * The in-app twin of the delivered card, days included: a tap on the strip turns it like the real one.
 *
 * It reads the same [NotificationCard], the same [notificationPalette], the same pictures and the same
 * [NotificationLook] flags as the shade, so the preview cannot describe a card the notification no
 * longer draws. The sizes are the ones in `scripts/generate_notification_layouts.py`.
 */
@Composable
internal fun NotificationLivePreviewCard(
    context: Context,
    settings: AppSettings,
    tasks: List<Task>,
    catalog: OccasionCatalog,
    extras: PersistentCalendarNotification.DayExtras,
) {
    val configuration = LocalConfiguration.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val now by produceState(initialValue = System.currentTimeMillis(), key1 = lifecycle) {
        // Refresh immediately after returning to Settings; do no background preview work.
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                val current = System.currentTimeMillis()
                value = current
                kotlinx.coroutines.delay(60_000L - current % 60_000L)
            }
        }
    }
    var picked by remember { mutableStateOf<LocalDate?>(null) }
    val card = remember(settings, tasks, catalog, now, configuration, extras, picked) {
        PersistentCalendarNotification.buildCard(context, settings, tasks, catalog, now, extras, picked)
    }
    val shade = remember(settings.themeMode, configuration) {
        notificationPalette(context, settings.themeMode)
    }
    val look = NotificationLook.from(settings.notificationDesign)
    val direction = if (settings.languageTag == "fa") LayoutDirection.Rtl else LayoutDirection.Ltr
    val shape = RoundedCornerShape(NotificationCardArtwork.BAND_CAP_DP.dp)

    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        // The other day fades in over the old one; the height follows without a jump.
        AnimatedContent(
            targetState = card to look,
            transitionSpec = { fadeIn(tween(FADE_MILLIS)) togetherWith fadeOut(tween(FADE_MILLIS)) },
            contentKey = { (shown, dressed) -> shown.date to dressed },
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Color(shade.background))
                .border(0.5.dp, Color(shade.hairline), shape)
                .clearAndSetSemantics { contentDescription = card.spoken() },
            label = "notification day",
        ) { (shown, dressed) ->
            PreviewCard(shown, dressed, shade, onDay = { picked = it })
        }
    }
}

@Composable
private fun PreviewCard(card: NotificationCard, look: NotificationLook, shade: NotificationPalette, onDay: (LocalDate) -> Unit) {
    val accent = Color(shade.accent)
    val text = Color(shade.text)
    val muted = Color(shade.muted)
    val urgent = Color(shade.overdue)
    Column(Modifier.fillMaxWidth()) {
        if (look.band) {
            Box(
                Modifier.fillMaxWidth().heightIn(min = NotificationCardArtwork.BAND_CAP_HEIGHT_DP.dp).background(accent).padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) { PreviewHeader(card, look, shade) }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, top = if (look.band) 0.dp else 10.dp, bottom = 10.dp),
        ) {
            if (!look.band) PreviewHeader(card, look, shade)
            if (look.headerDivider) {
                Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(1.dp).background(Color(shade.hairline)))
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                card.days.forEach { PreviewDay(it, shade, Modifier.weight(1f), onDay) }
            }
            PreviewProgress(card.progress, accent, Color(shade.hairline))
            Column(Modifier.padding(top = 2.dp)) {
                if (card.tasks.isEmpty()) {
                    Row(Modifier.heightIn(min = 30.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(card.emptyText, style = cardText(15), color = muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                card.tasks.forEachIndexed { index, task -> PreviewTask(task, first = index == 0, text = text, muted = muted, urgent = urgent) }
            }
            if (card.lines.isNotEmpty()) {
                Box(Modifier.padding(top = 2.dp).fillMaxWidth().height(1.dp).background(Color(shade.hairline)))
                PreviewLine(card.occasions, R.drawable.ic_notification_occasion_star, NotificationTiles.OCCASION, text, Color(shade.occasion), urgent)
                PreviewLine(card.payment, R.drawable.ic_notification_payment, NotificationTiles.PAYMENT, text, muted, urgent)
                PreviewLine(card.habits, R.drawable.ic_notification_habit, NotificationTiles.HABITS, text, muted, urgent)
            }
        }
    }
}

/** The text of the card: the size in the layouts, on a line that leaves room for Persian letters. */
@Composable
private fun cardText(size: Int, bold: Boolean = false): TextStyle = MaterialTheme.typography.bodyMedium.copy(
    fontSize = size.sp,
    lineHeight = (size * 1.45f).sp,
    fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
)

@Composable
private fun Picture(bitmap: Bitmap?, width: Dp, height: Dp, modifier: Modifier = Modifier) {
    if (bitmap != null) Image(bitmap.asImageBitmap(), contentDescription = null, modifier = modifier.size(width, height))
}

@Composable
private fun PreviewHeader(card: NotificationCard, look: NotificationLook, shade: NotificationPalette) {
    val context = LocalContext.current
    val onAccent = Color(shade.onAccent)
    val accent = shade.accent.toInt()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (look.badge) {
            val side = NotificationCardArtwork.TILE_DP.dp
            Picture(remember(card.weekday, card.dayNumber, card.isHoliday, shade.isDark) {
                NotificationCardArtwork.calendarTile(context, card.weekday, card.dayNumber, card.isHoliday, shade.isDark)
            }, side, side)
        }
        if (look.numeral) {
            val ink = if (card.isHoliday) shade.overdue.toInt() else accent
            val picture = remember(card.dayNumber, ink) { NotificationCardArtwork.numeral(context, card.dayNumber, ink) }
            val height = NotificationCardArtwork.NUMERAL_HEIGHT_DP.dp
            // The picture is as wide as its digits.
            if (picture != null) Picture(picture, height * (picture.width / picture.height.toFloat()), height)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    card.headline(look),
                    style = cardText(if (look.badge || look.band) 16 else 17, bold = true),
                    color = if (look.band) onAccent else Color(shade.text),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                PreviewState(card, look, shade)
            }
            Text(
                card.otherDates,
                style = cardText(12),
                color = if (look.band) onAccent else Color(shade.muted),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The state of the day: a tonal pill, or a dot and a word, with the inks the builder picks. */
@Composable
private fun PreviewState(card: NotificationCard, look: NotificationLook, shade: NotificationPalette) {
    val hue = shade.stateHue(card.state)
    val ink = when {
        look.chipPill -> Color(NotificationChipFills.ink(shade, card.state))
        look.band -> Color(shade.onAccent)
        else -> Color(hue)
    }
    val plate = if (look.chipPill) {
        Modifier
            .clip(CircleShape)
            .background(Color(NotificationChipFills.fill(card.state, shade.isDark)))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    } else {
        Modifier
    }
    Row(plate, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (look.chipPill) 4.dp else 5.dp)) {
        if (look.chipPill) {
            androidx.compose.material3.Icon(painterResource(card.state.iconRes()), contentDescription = null, tint = ink, modifier = Modifier.size(12.dp))
        } else {
            val mark = if (look.band) Color(MarbleContrast.readable(hue, shade.accent, MarbleContrast.UI_MINIMUM)) else ink
            Box(Modifier.size(7.dp).background(mark, CircleShape))
        }
        Text(card.stateLabel, style = cardText(11, bold = true), color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 112.dp))
    }
}

@Composable
private fun PreviewDay(day: NotificationDay, shade: NotificationPalette, modifier: Modifier, onDay: (LocalDate) -> Unit) {
    val accent = Color(shade.accent)
    Column(
        modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDay(day.date) },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(day.name, style = cardText(11).copy(lineHeight = 15.sp), color = Color(shade.muted), maxLines = 1, textAlign = TextAlign.Center)
        Box(
            Modifier
                .size(NotificationCardArtwork.DAY_MARK_DP.dp)
                .then(
                    if (day.isShown) Modifier.background(accent, CircleShape)
                    else if (day.isToday) Modifier.border(1.5.dp, accent, CircleShape)
                    else Modifier,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                day.number,
                style = cardText(14, bold = true),
                color = if (day.isShown) Color(shade.onAccent) else if (day.isHoliday) Color(shade.overdue) else Color(shade.text),
                maxLines = 1,
            )
        }
        Box(Modifier.padding(top = 1.dp).size(4.dp).background(if (day.isBusy) accent else Color.Transparent, CircleShape))
    }
}

/** A hairline until something is done, then a line that fills from the edge the text starts at. */
@Composable
private fun PreviewProgress(fraction: Float, accent: Color, track: Color) {
    Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(3.dp), contentAlignment = Alignment.CenterStart) {
        Box(Modifier.fillMaxWidth().height(if (fraction > 0f) 3.dp else 1.dp).background(track, CircleShape))
        if (fraction > 0f) Box(Modifier.fillMaxWidth(fraction).height(3.dp).background(accent, CircleShape))
    }
}

@Composable
private fun PreviewTask(task: NotificationTask, first: Boolean, text: Color, muted: Color, urgent: Color) {
    val hue = if (task.isLate) urgent else muted
    Row(Modifier.fillMaxWidth().heightIn(min = 30.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(18.dp).padding(0.2.dp).border(1.6.dp, hue, CircleShape))
        Text(
            task.title,
            style = cardText(if (first) 15 else 14, bold = first),
            color = text,
            maxLines = if (first) 2 else 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        task.due?.let { PreviewValue(it, hue) }
    }
}

@Composable
private fun PreviewValue(value: String, color: Color) = Text(
    value, style = cardText(12), color = color, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 104.dp),
)

@Composable
private fun PreviewLine(line: NotificationLine?, icon: Int, fill: Int, text: Color, valueInk: Color, urgent: Color) {
    if (line == null) return
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth().padding(top = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Picture(remember(icon, fill) { NotificationCardArtwork.iconTile(context, icon, fill) }, 18.dp, 18.dp)
        Text(line.text, style = cardText(13), color = text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        line.value?.let { PreviewValue(it, if (line.isUrgent) urgent else valueInk) }
    }
}

/** A look in miniature, for the tile that picks it: the header it dresses, the strip and two rows. */
@Composable
internal fun DesignSchematic(look: NotificationLook, sampleDay: String) {
    val colors = MaterialTheme.colorScheme
    val line = colors.onSurface.copy(alpha = 0.55f)
    val faint = colors.onSurface.copy(alpha = 0.2f)

    @Composable
    fun Bar(width: Dp?, height: Dp, color: Color, modifier: Modifier = Modifier) =
        Box((if (width == null) modifier else modifier.width(width)).height(height).background(color, CircleShape))

    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(colors.surface)) {
        val header = if (look.band) Modifier.background(colors.primary) else Modifier
        val word = if (look.band) colors.onPrimary else line
        Row(
            header.fillMaxWidth().height(24.dp).padding(horizontal = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (look.badge) {
                Column(
                    Modifier.size(15.dp).clip(RoundedCornerShape(4.dp)).background(colors.surfaceContainerHighest).padding(top = 2.5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Bar(8.dp, 2.dp, colors.error)
                    Box(Modifier.size(7.dp, 6.dp).clip(RoundedCornerShape(1.5.dp)).background(line))
                }
            }
            if (look.numeral) {
                Text(
                    sampleDay,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Light, lineHeight = 18.sp),
                    color = colors.primary,
                    maxLines = 1,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Bar(40.dp, 3.5.dp, word)
                Bar(28.dp, 2.5.dp, word.copy(alpha = word.alpha * 0.5f))
            }
            if (look.chipPill) Bar(16.dp, 7.dp, colors.primary.copy(alpha = 0.24f))
            else Box(Modifier.size(4.dp).background(if (look.band) colors.onPrimary else colors.primary, CircleShape))
        }
        if (look.headerDivider) Box(Modifier.padding(horizontal = 7.dp).fillMaxWidth().height(1.dp).background(faint))
        Row(Modifier.fillMaxWidth().padding(start = 7.dp, end = 7.dp, top = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            repeat(7) { Box(Modifier.size(7.dp).background(if (it == 0) colors.primary else faint, CircleShape)) }
        }
        Column(Modifier.padding(horizontal = 7.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(2) { index ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(6.dp).border(1.dp, line, CircleShape))
                    Bar(if (index == 0) 58.dp else 44.dp, 3.dp, line)
                    Box(Modifier.weight(1f))
                    Bar(12.dp, 2.5.dp, faint)
                }
            }
        }
    }
}

private const val FADE_MILLIS = 180
