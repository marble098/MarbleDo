package com.marbledo.feature.countdown

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.marbledo.core.data.db.MarbleDatabase
import com.marbledo.core.data.repository.RoomTaskRepository
import com.marbledo.core.data.settings.SettingsRepository
import com.marbledo.core.designsystem.CounterBitmap
import com.marbledo.core.designsystem.MarblePalettes
import com.marbledo.core.designsystem.WidgetCorner
import com.marbledo.core.designsystem.hostReadsRightToLeft
import com.marbledo.core.designsystem.widgetPlate
import com.marbledo.domain.model.AppSettings
import com.marbledo.domain.model.AppThemeMode
import com.marbledo.domain.model.Task
import com.marbledo.domain.model.enabledOccasionCultures
import com.marbledo.domain.util.TextNormalizer
import com.marbledo.feature.calendar.OccasionCatalog
import com.marbledo.feature.calendar.OccasionIndex
import com.marbledo.feature.calendar.OccasionRepository
import com.marbledo.feature.calendar.PersianDateUtils
import com.marbledo.feature.calendar.enabledOccasionCategories
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * The daily-planner widget. From the top: today in all three calendars, the next countdown on the only
 * card, and two lines for the occasions and the next task.
 *
 * The time left is told in days and hours. The system redraws a widget every half hour, so a number of
 * minutes was wrong most of the time.
 */
class MarbleCountdownWidget : GlanceAppWidget() {
    /** The real size, so that a small widget drops a line instead of cutting it in half. */
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // Widget updates arrive from launcher broadcasts and background jobs, so every data source
        // falls back to an empty value instead of letting an exception crash the process.
        val settings = runCatching {
            withContext(Dispatchers.IO) { SettingsRepository(context).settings.first() }
        }.getOrDefault(AppSettings())
        val tasks = runCatching {
            withContext(Dispatchers.IO) {
                val database = MarbleDatabase.create(context)
                RoomTaskRepository(database.taskDao()).snapshot()
                    .filter { !it.isCompleted && !it.isArchived }
            }
        }.getOrDefault(emptyList())
        val catalog = runCatching {
            withContext(Dispatchers.IO) {
                OccasionRepository(context).also { it.load() }.state.value.catalog
            }
        }.getOrDefault(OccasionCatalog.EMPTY)
        val state = plannerWidgetState(context, settings, tasks, catalog, System.currentTimeMillis())

        // A tap anywhere on the glance card opens the calendar/planner in the app.
        val launchComponent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.component
        val openApp = launchComponent?.let { component -> actionStartActivity(component) }
        provideContent {
            GlanceTheme { PlannerWidget(state, openApp?.let { GlanceModifier.clickable(it) } ?: GlanceModifier) }
        }
    }
}

/** Everything the widget prints, ready in the language and the digits of the app. */
internal class PlannerWidgetState(
    val palette: WidgetPalette,
    /** The language of the app reads the other way than the launcher that draws the widget. */
    val mirrored: Boolean,
    val weekday: String,
    val date: String,
    val otherDates: String,
    val countdown: Countdown?,
    val emptyCountdown: String,
    val occasions: String,
    val next: String,
) {
    class Countdown(val label: String, val title: String, val readings: List<Reading>)

    /** A number as a picture in the counter font, and the word that says what it counts. */
    class Reading(val picture: Bitmap, val width: Dp, val height: Dp, val value: String, val unit: String)
}

internal fun plannerWidgetState(
    context: Context,
    settings: AppSettings,
    tasks: List<Task>,
    catalog: OccasionCatalog,
    nowMillis: Long,
): PlannerWidgetState {
    val widgetContext = context.forLanguage(settings.languageTag)
    val zone = java.time.ZoneId.systemDefault()
    val numerals = settings.numeralMode
    val today = PersianDateUtils.today(zone, nowMillis)
    val occasionIndex = runCatching {
        OccasionIndex.build(
            catalog = catalog,
            jalaliYears = listOf(today.year),
            lunarOffsetDays = settings.lunarOffsetDays,
            enabledCategories = settings.enabledOccasionCategories(),
            enabledCultures = settings.enabledOccasionCultures(),
            zone = zone,
        )
    }.getOrDefault(OccasionIndex.EMPTY)
    val todayOccasions = occasionIndex.on(today.year, today.month, today.day)
    val names = todayOccasions.take(MAX_OCCASION_NAMES).map { it.title(settings.languageTag) }
    val more = todayOccasions.size - names.size
    val occasions = when {
        names.isEmpty() -> widgetContext.getString(R.string.widget_no_occasions)
        more > 0 -> widgetContext.getString(
            R.string.widget_meta_occasions,
            names.joinToString(" · ") + " · " +
                widgetContext.getString(R.string.widget_more_occasions, TextNormalizer.formatDigits(more.toString(), numerals)),
        )
        else -> widgetContext.getString(R.string.widget_meta_occasions, names.joinToString(" · "))
    }
    fun dates(millis: Long) = PersianDateUtils.tripleDate(
        epochMillis = millis,
        languageTag = settings.languageTag,
        numeralMode = numerals,
        lunarOffsetDays = settings.lunarOffsetDays,
        zone = zone,
        lunarAnchors = catalog.lunarAnchors,
    ).split(DATE_SEPARATOR)

    // The widget colours come from the app theme, exactly like the screens: a theme switch now
    // repaints the home-screen card instead of leaving it on the old indigo.
    val palette = widgetPalette(widgetContext, settings.themeMode)
    val task = tasks.asSequence()
        .filter { it.countdownEnabled && !it.isCompleted && !it.isArchived }
        .filter { (it.dueAtEpochMillis ?: Long.MIN_VALUE) >= nowMillis }
        .minByOrNull { it.dueAtEpochMillis ?: Long.MAX_VALUE }
    val countdown = task?.let {
        val due = it.dueAtEpochMillis ?: nowMillis
        val left = countdownUnits(due, nowMillis)
        val density = context.resources.displayMetrics.density
        fun reading(value: Long, unit: Int, size: Float, color: Color): PlannerWidgetState.Reading {
            val text = TextNormalizer.formatDigits(value.toString(), numerals)
            val picture = CounterBitmap.draw(context, text, size * density, color.toArgb())
            return PlannerWidgetState.Reading(picture, (picture.width / density).dp, (picture.height / density).dp, text, widgetContext.getString(unit))
        }
        val readings = when {
            // Nobody plans by the hour a hundred days ahead, and three digits need the width.
            left.days >= 100L -> listOf(reading(left.days, R.string.widget_unit_days, NUMBER_SIZE, palette.onBackground))
            left.days > 0L -> listOf(
                reading(left.days, R.string.widget_unit_days, NUMBER_SIZE, palette.onBackground),
                reading(left.hours.toLong(), R.string.widget_unit_hours, NUMBER_SIZE / 2, palette.secondaryText),
            )
            left.hours > 0 -> listOf(reading(left.hours.toLong(), R.string.widget_unit_hours, NUMBER_SIZE, palette.onBackground))
            else -> listOf(reading(left.minutes.toLong(), R.string.widget_unit_minutes, NUMBER_SIZE, palette.onBackground))
        }
        val target = dates(due)[settings.countdownCalendar.ordinal.coerceIn(0, 2)]
        PlannerWidgetState.Countdown(
            label = widgetContext.getString(R.string.widget_countdown_label, target),
            title = it.title,
            readings = readings,
        )
    }
    val nextTask = nextWidgetTask(tasks, nowMillis)
    val dates = dates(nowMillis)
    // Glance lays out in the system direction, but the widget must follow the language the
    // user chose inside the app: Persian is right-to-left, English is left-to-right.
    val isRtl = settings.languageTag == "fa"
    return PlannerWidgetState(
        palette = palette,
        mirrored = isRtl != hostReadsRightToLeft(context),
        weekday = PersianDateUtils.weekdayName(today.weekdayIndex, settings.languageTag),
        date = dates.first(),
        otherDates = dates.drop(1).joinToString(" · "),
        countdown = countdown,
        emptyCountdown = widgetContext.getString(R.string.widget_empty),
        occasions = occasions,
        next = nextTask?.title?.let { widgetContext.getString(R.string.widget_meta_next, it) }
            ?: widgetContext.getString(R.string.widget_no_next_task),
    )
}

/** [press] opens the app; it goes on the outer plate, so the whole widget is one target. */
@Composable
internal fun PlannerWidget(state: PlannerWidgetState, press: GlanceModifier = GlanceModifier) {
    val palette = state.palette
    val mirrored = state.mirrored
    val bodyAlignment = if (mirrored) TextAlign.End else TextAlign.Start

    @Composable
    fun line(text: String, size: Int, color: Color, weight: FontWeight = FontWeight.Normal, lines: Int = 1) = Text(
        text = text,
        modifier = GlanceModifier.fillMaxWidth(),
        style = TextStyle(color = ColorProvider(color), fontSize = size.sp, fontWeight = weight, textAlign = bodyAlignment),
        maxLines = lines,
    )

    // The card sits inside the launcher's own rounded shape, so the plate keeps 4 dp on every side and
    // the inner card is concentric with it.
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(4.dp)
            .widgetPlate(palette.background, WidgetCorner.PLATE)
            .padding(16.dp)
            .then(press),
        verticalAlignment = Alignment.Vertical.Top,
    ) {
        // 1. Today: the weekday, the date, and the same day in the two other calendars.
        line(state.weekday, 13, palette.accent, FontWeight.Bold)
        line(state.date, 22, palette.onBackground, FontWeight.Bold)
        Spacer(GlanceModifier.height(2.dp))
        line(state.otherDates, 12, palette.secondaryText)
        Spacer(GlanceModifier.height(12.dp))

        // 2. The countdown: the one filled surface of the widget.
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .widgetPlate(palette.surface, WidgetCorner.CARD)
                .padding(14.dp),
        ) {
            val countdown = state.countdown
            if (countdown == null) {
                line(state.emptyCountdown, 13, palette.onBackground, lines = 3)
            } else {
                line(countdown.title, 16, palette.onBackground, FontWeight.Bold)
                line(countdown.label, 12, palette.secondaryText)
                Spacer(GlanceModifier.height(12.dp))
                // Two numbers and their words are wider than a widget of three cells.
                val scale = if (LocalSize.current.width < 270.dp) 0.8f else 1f
                directionalRow(
                    mirrored = mirrored,
                    modifier = GlanceModifier.fillMaxWidth(),
                    horizontalAlignment = if (mirrored) Alignment.Horizontal.End else Alignment.Horizontal.Start,
                    verticalAlignment = Alignment.Vertical.Bottom,
                    items = countdown.readings.flatMapIndexed { index, reading ->
                        listOf<@Composable RowScope.() -> Unit>(
                            {
                                Image(
                                    provider = ImageProvider(reading.picture),
                                    contentDescription = reading.value,
                                    modifier = GlanceModifier.width(reading.width * scale).height(reading.height * scale),
                                )
                            },
                            { Spacer(GlanceModifier.width(4.dp)) },
                            {
                                Text(
                                    text = reading.unit,
                                    style = TextStyle(color = ColorProvider(palette.secondaryText), fontSize = 12.sp, textAlign = TextAlign.Center),
                                    maxLines = 1,
                                )
                            },
                            { if (index < countdown.readings.lastIndex) Spacer(GlanceModifier.width(12.dp)) },
                        )
                    },
                )
            }
        }

        // 3. Two quiet lines: what comes next, and what the day carries when there is room for it.
        val height = LocalSize.current.height
        if (height >= NEXT_HEIGHT) {
            Spacer(GlanceModifier.height(12.dp))
            line(state.next, 13, palette.onBackground, FontWeight.Medium)
        }
        if (height >= FULL_HEIGHT) {
            Spacer(GlanceModifier.height(4.dp))
            line(state.occasions, 12, palette.secondaryText)
        }
    }
}

/** The height of the big number, in pixels per density: the digits are about seven tenths of it. */
private const val NUMBER_SIZE = 48f

/** The heights from which on the two lines under the card are shown whole. */
private val NEXT_HEIGHT = 275.dp
private val FULL_HEIGHT = 295.dp

/** A row whose children follow the language of the app, whatever direction the launcher lays out in. */
@Composable
private fun directionalRow(
    mirrored: Boolean,
    modifier: GlanceModifier,
    horizontalAlignment: Alignment.Horizontal,
    verticalAlignment: Alignment.Vertical,
    items: List<@Composable RowScope.() -> Unit>,
) {
    Row(modifier = modifier, horizontalAlignment = horizontalAlignment, verticalAlignment = verticalAlignment) {
        (if (mirrored) items.asReversed() else items).forEach { item -> item() }
    }
}

/** What [PersianDateUtils.tripleDate] puts between its three dates. */
private const val DATE_SEPARATOR = "  ·  "

/** How many occasion names fit the quiet occasion line before it counts the rest. */
private const val MAX_OCCASION_NAMES = 2

/** Next open task that is still ahead of [nowMillis]. Past or finished tasks are never shown here. */
private fun nextWidgetTask(tasks: List<Task>, nowMillis: Long): Task? =
    tasks.asSequence()
        .filter { !it.isCompleted && !it.isArchived }
        .filter { (it.dueAtEpochMillis ?: Long.MIN_VALUE) >= nowMillis }
        .minByOrNull { it.dueAtEpochMillis ?: Long.MAX_VALUE }

class MarbleCountdownWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MarbleCountdownWidget()
}

enum class CountdownWidgetPinResult { REQUESTED, UNSUPPORTED, FAILED }

/** Request the platform launcher to pin the widget without leaking Glance classes to the app UI. */
fun requestCountdownWidgetPin(context: Context): CountdownWidgetPinResult {
    val manager = AppWidgetManager.getInstance(context)
    if (!manager.isRequestPinAppWidgetSupported) return CountdownWidgetPinResult.UNSUPPORTED
    val accepted = runCatching {
        manager.requestPinAppWidget(
            ComponentName(context, MarbleCountdownWidgetReceiver::class.java),
            null,
            null,
        )
    }.getOrDefault(false)
    return if (accepted) CountdownWidgetPinResult.REQUESTED else CountdownWidgetPinResult.FAILED
}

/** Refreshes every pinned countdown widget. A failed refresh is silent, never fatal. */
suspend fun updateMarbleCountdownWidgets(context: Context) {
    runCatching {
        val appContext = context.applicationContext
        val ids = AppWidgetManager.getInstance(appContext).getAppWidgetIds(
            ComponentName(appContext, MarbleCountdownWidgetReceiver::class.java),
        )
        if (ids.isEmpty()) return
        MarbleCountdownWidget().updateAll(appContext)
    }
}

/**
 * The five colours the widget actually paints. `accentContainer` used to be carried here from the
 * old four-box layout and was never read; a palette entry nothing paints is a colour that can
 * silently disagree with the theme, so it is gone.
 */
internal data class WidgetPalette(
    val background: Color,
    val surface: Color,
    val onBackground: Color,
    val secondaryText: Color,
    val accent: Color,
)

private fun widgetPalette(context: Context, mode: AppThemeMode): WidgetPalette {
    val systemIsDark = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    val dark = MarblePalettes.isDark(mode.name, systemIsDark)
    val theme = MarblePalettes.resolve(mode, dark, context.applicationContext)
    return WidgetPalette(
        background = Color(theme.background),
        // The colour of a card in the app. The tint it had before was two steps from the plate.
        surface = Color(theme.surface),
        onBackground = Color(theme.onBackground),
        secondaryText = Color(theme.onSurfaceVariant),
        accent = Color(theme.primary),
    )
}

private fun Context.forLanguage(languageTag: String): Context {
    val locale = Locale.forLanguageTag(languageTag)
    val configuration = Configuration(resources.configuration).apply {
        setLocale(locale)
        @Suppress("DEPRECATION")
        setLayoutDirection(locale)
    }
    return createConfigurationContext(configuration)
}
