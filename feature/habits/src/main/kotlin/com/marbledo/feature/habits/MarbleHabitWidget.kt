package com.marbledo.feature.habits

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.marbledo.core.data.db.MarbleDatabase
import com.marbledo.core.data.repository.RoomHabitRepository
import com.marbledo.core.data.settings.SettingsRepository
import com.marbledo.core.designsystem.MarblePalettes
import com.marbledo.core.designsystem.WidgetCorner
import com.marbledo.core.designsystem.hostReadsRightToLeft
import com.marbledo.core.designsystem.widgetPlate
import com.marbledo.domain.model.AppSettings
import com.marbledo.domain.model.AppThemeMode
import com.marbledo.domain.model.Habit
import com.marbledo.domain.model.HabitEntry
import com.marbledo.domain.model.HabitKind
import com.marbledo.domain.model.HabitTheme
import com.marbledo.domain.model.NumeralMode
import com.marbledo.domain.repository.HabitsSnapshot
import com.marbledo.domain.util.HabitAnalytics
import com.marbledo.domain.util.TextNormalizer
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** What is above the rows, with the margins of the plate; a Persian line is about a sixth taller. */
private val HEADER_HEIGHT = 124.dp

/** A row with the gap under it. */
private val ROW_HEIGHT = 57.dp

/** The line that counts the habits that did not fit. */
private val MORE_HEIGHT = 20.dp

private fun valueToday(habit: Habit, entries: Map<Long, List<HabitEntry>>, today: LocalDate): Int =
    HabitAnalytics.valueOn(HabitAnalytics.entriesByDate(entries[habit.id].orEmpty()), today)

private val HABIT_ID_KEY = ActionParameters.Key<Long>("habitId")

/**
 * The habit widget, second generation.
 *
 * The old card repeated the day's score three times — a name line, a progress line and a footer
 * line that counted the same habits again in a different denominator — around rows that each had
 * their own surface. It now reads as a scoreboard: one headline number, one short status word, a
 * streak, and the rows themselves, with no footer restating the header.
 *
 * Ticking a habit still writes straight to the same database the app reads, so the widget and the
 * cabinet can never disagree.
 */
class MarbleHabitWidget : GlanceAppWidget() {
    /** The real size: it decides how many rows are shown, so none is ever cut in half. */
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // Widget updates arrive from launcher broadcasts and background jobs, so every data source
        // falls back to an empty value instead of letting an exception crash the process.
        val settings = runCatching {
            withContext(Dispatchers.IO) { SettingsRepository(context).settings.first() }
        }.getOrDefault(AppSettings())
        val snapshot = runCatching {
            withContext(Dispatchers.IO) {
                val database = MarbleDatabase.create(context)
                RoomHabitRepository(database.habitDao()).snapshot()
            }
        }.getOrDefault(HabitsSnapshot())
        val launchComponent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.component
        val openApp = launchComponent?.let { component -> actionStartActivity(component) }
        provideContent {
            GlanceTheme { HabitWidget(context, settings, snapshot, openApp?.let { GlanceModifier.clickable(it) } ?: GlanceModifier) }
        }
    }

    /** [press] opens the app; it goes on the outer plate, so everything but the ticks is one target. */
    @androidx.compose.runtime.Composable
    internal fun HabitWidget(context: Context, settings: AppSettings, snapshot: HabitsSnapshot, press: GlanceModifier = GlanceModifier) {
        val widgetContext = context.forLanguage(settings.languageTag)
        val today = LocalDate.now()
        val active = snapshot.habits.filter { !it.isArchived }
        val todays = active.filter { it.schedule.isScheduled(today) }
        val byHabit = snapshot.entries.groupBy { it.habitId }
        val done = todays.count { habit ->
            HabitAnalytics.isDone(habit, valueToday(habit, byHabit, today))
        }
        val bestStreak = active.maxOfOrNull { habit ->
            HabitAnalytics.stats(habit, byHabit[habit.id].orEmpty(), today).currentStreak
        } ?: 0
        val theme = HabitTheme.from(settings.habitTheme)
        // The card, its text and its accent follow the app theme; the habit look keeps the heat strip,
        // so switching Ocean/Forest/Sunset/Rose repaints the widget just like the cabinet.
        val palette = habitWidgetPalette(theme, settings.themeMode, context)
        val numeral = settings.numeralMode
        // Glance lays out in the system direction, but the widget must follow the language the
        // user chose inside the app: Persian is right-to-left, English is left-to-right.
        val isRtl = settings.languageTag == "fa"
        val mirrored = isRtl != hostReadsRightToLeft(context)
        val bodyAlignment = if (mirrored) TextAlign.End else TextAlign.Start
        // The open ones first: a finished habit has nothing left to tick. The order of the list is kept
        // otherwise, and rows that do not fit are counted under the last one.
        val room = LocalSize.current.height - HEADER_HEIGHT
        val all = todays.size <= (room / ROW_HEIGHT).toInt()
        val fits = if (all) todays.size else ((room - MORE_HEIGHT) / ROW_HEIGHT).toInt().coerceAtLeast(1)
        val rows = todays.sortedBy { habit -> HabitAnalytics.isDone(habit, valueToday(habit, byHabit, today)) }.take(fits)
        val hidden = (todays.size - rows.size).coerceAtLeast(0)
        val score = widgetContext.getString(
            R.string.habit_widget_score,
            TextNormalizer.formatDigits(done.toString(), numeral),
            TextNormalizer.formatDigits(todays.size.toString(), numeral),
        )
        val status = statusLine(widgetContext, done, todays.size, numeral)

        // Same card geometry as the countdown widget: a 4 dp inset so the plate is not pressed
        // against the launcher's own corner, then a concentric 26 dp radius and even padding, so
        // the text stops colliding with the curve.
        val root = GlanceModifier
            .fillMaxSize()
            .padding(4.dp)
            .widgetPlate(palette.backgroundTop, WidgetCorner.PLATE)
            .padding(16.dp)
            .then(press)
        Column(modifier = root) {
            // The scoreboard: one number, one status word, one streak.
            directionalRow(
                mirrored = mirrored,
                modifier = GlanceModifier.fillMaxWidth(),
                items = listOf(
                    {
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Text(
                                text = widgetContext.getString(R.string.habit_widget_name),
                                modifier = GlanceModifier.fillMaxWidth(),
                                style = TextStyle(color = ColorProvider(palette.accent), fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = bodyAlignment),
                                maxLines = 1,
                            )
                            // With no habit there is nothing to score; the card below says what to do.
                            if (todays.isNotEmpty()) {
                                Spacer(GlanceModifier.height(1.dp))
                                Text(
                                    text = score,
                                    modifier = GlanceModifier.fillMaxWidth(),
                                    style = TextStyle(color = ColorProvider(palette.onCard), fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = bodyAlignment),
                                    maxLines = 1,
                                )
                                Text(
                                    text = status,
                                    modifier = GlanceModifier.fillMaxWidth(),
                                    style = TextStyle(color = ColorProvider(palette.muted), fontSize = 12.sp, textAlign = bodyAlignment),
                                    maxLines = 1,
                                )
                            }
                        }
                    },
                    {
                        if (bestStreak > 0) {
                            Box(
                                modifier = GlanceModifier
                                    .widgetPlate(palette.accentSoft, WidgetCorner.PILL)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = widgetContext.getString(
                                        R.string.habit_widget_streak,
                                        TextNormalizer.formatDigits(bestStreak.toString(), numeral),
                                    ),
                                    style = TextStyle(color = ColorProvider(palette.accent), fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                                    maxLines = 1,
                                )
                            }
                        }
                    },
                ),
            )
            Spacer(GlanceModifier.height(9.dp))
            if (rows.isEmpty()) {
                Column(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .widgetPlate(palette.card, WidgetCorner.CARD)
                        .padding(12.dp),
                ) {
                    Text(
                        text = widgetContext.getString(R.string.habit_widget_empty),
                        modifier = GlanceModifier.fillMaxWidth(),
                        style = TextStyle(color = ColorProvider(palette.onCard), fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = bodyAlignment),
                        maxLines = 1,
                    )
                    Spacer(GlanceModifier.height(3.dp))
                    Text(
                        text = widgetContext.getString(R.string.habit_widget_empty_body),
                        modifier = GlanceModifier.fillMaxWidth(),
                        style = TextStyle(color = ColorProvider(palette.muted), fontSize = 13.sp, textAlign = bodyAlignment),
                        maxLines = 2,
                    )
                }
            } else {
                rows.forEach { habit ->
                    WidgetHabitRow(
                        context = widgetContext,
                        habit = habit,
                        entries = byHabit[habit.id].orEmpty(),
                        today = today,
                        palette = palette,
                        numeral = numeral,
                        mirrored = mirrored,
                        align = bodyAlignment,
                    )
                    Spacer(GlanceModifier.height(5.dp))
                }
                if (hidden > 0) {
                    // One quiet line for the overflow, not a second numerator.
                    Text(
                        text = widgetContext.getString(
                            R.string.habit_widget_more,
                            TextNormalizer.formatDigits(hidden.toString(), numeral),
                        ),
                        modifier = GlanceModifier.fillMaxWidth(),
                        style = TextStyle(color = ColorProvider(palette.muted), fontSize = 12.sp, textAlign = bodyAlignment),
                        maxLines = 1,
                    )
                }
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun WidgetHabitRow(
        context: Context,
        habit: Habit,
        entries: List<HabitEntry>,
        today: LocalDate,
        palette: HabitPalette,
        numeral: NumeralMode,
        mirrored: Boolean,
        align: TextAlign,
    ) {
        val value = HabitAnalytics.valueOn(HabitAnalytics.entriesByDate(entries), today)
        val done = HabitAnalytics.isDone(habit, value)
        val isQuit = habit.kind == HabitKind.QUIT
        directionalRow(
            mirrored = mirrored,
            modifier = GlanceModifier
                .fillMaxWidth()
                .widgetPlate(palette.card, WidgetCorner.ROW)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            items = listOf(
                {
                    Box(
                        modifier = GlanceModifier
                            .size(26.dp)
                            .widgetPlate(palette.accentSoft, WidgetCorner.ICON),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = habit.icon,
                            style = TextStyle(fontSize = 13.sp, textAlign = TextAlign.Center),
                        )
                    }
                },
                { Spacer(GlanceModifier.width(8.dp)) },
                {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = habit.name,
                            modifier = GlanceModifier.fillMaxWidth(),
                            style = TextStyle(color = ColorProvider(palette.onCard), fontSize = 14.sp, fontWeight = FontWeight.Medium, textAlign = align),
                            maxLines = 1,
                        )
                        if (habit.tracking == com.marbledo.domain.model.HabitTracking.COUNT && !isQuit) {
                            Text(
                                text = TextNormalizer.formatDigits("$value/${habit.dailyTarget}", numeral),
                                modifier = GlanceModifier.fillMaxWidth(),
                                style = TextStyle(color = ColorProvider(palette.muted), fontSize = 11.sp, textAlign = align),
                                maxLines = 1,
                            )
                        }
                    }
                },
                { Spacer(GlanceModifier.width(6.dp)) },
                {
                    // The circle is small, the place to touch is not.
                    Box(
                        modifier = GlanceModifier
                            .size(44.dp)
                            .clickable(
                                actionRunCallback<HabitToggleAction>(
                                    actionParametersOf(HABIT_ID_KEY to habit.id),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        fun tint(color: Color) = ColorFilter.tint(ColorProvider(color))
                        val size = GlanceModifier.size(26.dp)
                        val slipped = isQuit && !done
                        val label = context.getString(
                            when {
                                slipped -> R.string.habit_widget_slipped
                                done -> R.string.habit_widget_done
                                else -> R.string.habit_widget_mark
                            },
                            habit.name,
                        )
                        if (done || slipped) {
                            val mark = if (done) R.drawable.ic_widget_tick_check else R.drawable.ic_widget_tick_cross
                            Image(ImageProvider(R.drawable.ic_widget_tick_disc), label, size, colorFilter = tint(if (done) palette.accent else palette.muted))
                            Image(ImageProvider(mark), null, size, colorFilter = tint(palette.backgroundTop))
                        } else {
                            Image(ImageProvider(R.drawable.ic_widget_tick_ring), label, size, colorFilter = tint(palette.muted))
                        }
                    }
                },
            ),
        )
    }

    /**
     * Glance lays rows out in the direction of the launcher. When the app speaks a language that reads
     * the other way, the children are emitted in reverse order.
     */
    @androidx.compose.runtime.Composable
    private fun directionalRow(
        mirrored: Boolean,
        modifier: GlanceModifier = GlanceModifier,
        verticalAlignment: Alignment.Vertical = Alignment.Vertical.CenterVertically,
        items: List<@Composable RowScope.() -> Unit>,
    ) {
        Row(modifier = modifier, verticalAlignment = verticalAlignment) {
            (if (mirrored) items.asReversed() else items).forEach { item -> item() }
        }
    }

    /** One short status word under the score. It never repeats the numbers above it. */
    private fun statusLine(
        context: Context,
        done: Int,
        scheduled: Int,
        numeral: NumeralMode,
    ): String = when {
        scheduled == 0 -> context.getString(R.string.habit_summary_empty)
        done >= scheduled -> context.getString(R.string.habit_widget_all_done)
        else -> context.getString(
            R.string.habit_widget_remaining,
            TextNormalizer.formatDigits((scheduled - done).toString(), numeral),
        )
    }
}

/** Records today from the widget: tick, count-to-target, or note a slip on a quit habit. */
class HabitToggleAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val habitId = parameters[HABIT_ID_KEY] ?: return
        val today = LocalDate.now().toString()
        // A widget tap must never crash the app, even if the database is momentarily unavailable.
        runCatching {
            withContext(Dispatchers.IO) {
                val database = MarbleDatabase.create(context)
                val repository = RoomHabitRepository(database.habitDao())
                val snapshot = repository.snapshot()
                val habit = snapshot.habits.firstOrNull { it.id == habitId } ?: return@withContext
                val current = snapshot.entries.firstOrNull { it.habitId == habitId && it.date == today }?.value ?: 0
                val next = when (habit.kind) {
                    HabitKind.QUIT -> if (current > 0) 0 else 1
                    HabitKind.BUILD -> if (current >= habit.dailyTarget) 0 else habit.dailyTarget
                }
                repository.setEntry(habitId, today, next)
            }
            updateMarbleHabitWidgets(context)
        }
    }
}

class MarbleHabitWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MarbleHabitWidget()
}

enum class HabitWidgetPinResult { REQUESTED, UNSUPPORTED, FAILED }

/** Asks the launcher to pin the habit widget; mirrors the countdown widget's flow. */
fun requestHabitWidgetPin(context: Context): HabitWidgetPinResult {
    val manager = AppWidgetManager.getInstance(context)
    if (!manager.isRequestPinAppWidgetSupported) return HabitWidgetPinResult.UNSUPPORTED
    val accepted = runCatching {
        manager.requestPinAppWidget(ComponentName(context, MarbleHabitWidgetReceiver::class.java), null, null)
    }.getOrDefault(false)
    return if (accepted) HabitWidgetPinResult.REQUESTED else HabitWidgetPinResult.FAILED
}

/** Refreshes every pinned habit widget. A failed refresh is silent, never fatal. */
suspend fun updateMarbleHabitWidgets(context: Context) {
    runCatching {
        val appContext = context.applicationContext
        val ids = AppWidgetManager.getInstance(appContext).getAppWidgetIds(
            ComponentName(appContext, MarbleHabitWidgetReceiver::class.java),
        )
        if (ids.isEmpty()) return
        MarbleHabitWidget().updateAll(appContext)
    }
}

internal fun isDark(context: Context): Boolean =
    context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

/**
 * The habit widget in the app theme.
 *
 * Every surface, text colour and the accent come from [MarblePalettes] — the same table the screens
 * paint themselves from — so changing the app theme visibly changes the widget. The habit look still
 * owns the heat strip, which is the only place a habit's own colour is informational.
 */
private fun habitWidgetPalette(theme: HabitTheme, mode: AppThemeMode, context: Context): HabitPalette {
    val habit = habitPalette(theme, MarblePalettes.isDark(mode.name, isDark(context)))
    val app = MarblePalettes.resolve(mode, MarblePalettes.isDark(mode.name, isDark(context)), context.applicationContext)
    return habit.copy(
        backgroundTop = Color(app.background),
        backgroundBottom = Color(app.surfaceContainer),
        card = Color(app.surface),
        onCard = Color(app.onBackground),
        muted = Color(app.onSurfaceVariant),
        track = Color(app.outlineVariant),
        accent = Color(app.primary),
        accentSoft = Color(app.primaryContainer),
    )
}

private fun Context.forLanguage(languageTag: String): Context {
    val locale = java.util.Locale.forLanguageTag(languageTag)
    val configuration = Configuration(resources.configuration).apply {
        setLocale(locale)
        @Suppress("DEPRECATION")
        setLayoutDirection(locale)
    }
    return createConfigurationContext(configuration)
}
