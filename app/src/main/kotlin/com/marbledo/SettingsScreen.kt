package com.marble098.marbledo

import kotlin.math.roundToInt
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyListScope
import com.marbledo.core.designsystem.MarbleMotion
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.AnimatedContent
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Numbers
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.Star
import com.marbledo.core.designsystem.IosSectionHeader
import com.marbledo.core.designsystem.IosIconTile
import com.marbledo.core.designsystem.iosPositive
import com.marbledo.core.designsystem.iosFill
import com.marbledo.core.designsystem.IosTextButton
import com.marbledo.core.designsystem.IosSwitchRow
import com.marbledo.core.designsystem.IosStepper
import com.marbledo.core.designsystem.IosSeparator
import com.marbledo.core.designsystem.IosSectionFooter
import com.marbledo.core.designsystem.IosSearchField
import com.marbledo.core.designsystem.IosRow
import com.marbledo.core.designsystem.IosPageHeader
import com.marbledo.core.designsystem.IosMetrics
import com.marbledo.core.designsystem.IosMenuRow
import com.marbledo.core.designsystem.IosLargeTitle
import com.marbledo.core.designsystem.IosGroup
import com.marbledo.core.designsystem.IosColors
import com.marbledo.core.designsystem.IosCheckRow
import com.marbledo.core.designsystem.IosAlert
import androidx.compose.ui.draw.scale
import android.content.Context
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.marble098.marbledo.notifications.NotificationArtwork
import com.marble098.marbledo.notifications.NotificationChipFills
import com.marble098.marbledo.notifications.NotificationLook
import com.marble098.marbledo.notifications.NotificationMood
import com.marble098.marbledo.notifications.PersistentCalendarNotification
import com.marble098.marbledo.notifications.iconRes
import com.marble098.marbledo.notifications.notificationPalette
import com.marble098.marbledo.notifications.stateHue
import com.marbledo.core.data.backup.AutomaticBackupStatus
import com.marbledo.core.designsystem.LocalGlassNavInset
import com.marbledo.core.designsystem.MarbleBoxBorder
import com.marbledo.core.designsystem.MarbleContrast
import com.marbledo.core.designsystem.MarblePalettes
import com.marbledo.core.designsystem.MarbleSpacing
import com.marbledo.core.designsystem.MarbleTextStyles
import com.marbledo.domain.model.AppSettings
import com.marbledo.domain.model.AppThemeMode
import com.marbledo.domain.model.CalendarDisplayMode
import com.marbledo.domain.model.CountdownTheme
import com.marbledo.domain.model.NumeralMode
import com.marbledo.domain.model.StatusBarIconStyle
import com.marbledo.domain.model.Task
import com.marbledo.domain.util.TextNormalizer
import com.marbledo.feature.calendar.OccasionCategory
import com.marbledo.feature.calendar.OccasionCultureSelector
import com.marbledo.feature.calendar.OccasionSourceStatus
import com.marbledo.feature.calendar.OccasionState
import com.marbledo.feature.calendar.PersianDateUtils
import com.marbledo.feature.calendar.SchedulePickerDialog
import com.marbledo.feature.calendar.SchedulePickerMode
import com.marbledo.feature.calendar.formatClock
import com.marbledo.feature.countdown.CountdownThemeGallerySheet
import com.marbledo.feature.countdown.countdownThemeLabel
import com.marbledo.feature.tasks.localizedTaskDateTime
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    settings: AppSettings,
    notificationsGranted: Boolean,
    exactAlarmGranted: Boolean,
    occasionState: OccasionState,
    onUpdate: (AppSettings) -> Unit,
    onAddWidget: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onRestoreAutomatic: () -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestExactAlarm: () -> Unit,
    onRefreshOccasions: () -> Unit = {},
    onCheckUpdates: () -> Unit,
    modifier: Modifier = Modifier,
    tasks: List<Task> = emptyList(),
    dayExtras: PersistentCalendarNotification.DayExtras = PersistentCalendarNotification.DayExtras(),
) {
    val context = LocalContext.current
    val lastBackup by produceState<LastBackup?>(initialValue = null) {
        value = LastBackup(withContext(Dispatchers.IO) { AutomaticBackupStatus.latestBackupMillis(context) })
    }
    var page by rememberSaveable { mutableStateOf(SettingsPage.ROOT) }
    var query by rememberSaveable { mutableStateOf("") }
    var showCountdownThemeGallery by rememberSaveable { mutableStateOf(false) }
    val listedCatalog = remember(occasionState.catalog, settings.educationModeEnabled) {
        if (settings.educationModeEnabled) occasionState.catalog else occasionState.catalog.copy(
            occasions = occasionState.catalog.occasions.filter { it.category != OccasionCategory.EDUCATIONAL },
        )
    }
    val rootList = rememberLazyListState()
    BackHandler(enabled = page != SettingsPage.ROOT) { page = SettingsPage.ROOT }

    // A row pushes its page in from the trailing edge, and back slides it out again.
    val towardsEnd = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
    val slide = MarbleMotion.spatial<androidx.compose.ui.unit.IntOffset>()
    AnimatedContent(
        targetState = page,
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        label = "settingsPage",
        transitionSpec = {
            if (settings.reduceMotion) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                val forward = targetState != SettingsPage.ROOT
                val enter = slideInHorizontally(slide) { width -> if (forward) width * towardsEnd else -width * towardsEnd / 3 }
                val exit = slideOutHorizontally(slide) { width -> if (forward) -width * towardsEnd / 3 else width * towardsEnd }
                (enter togetherWith exit).apply { targetContentZIndex = if (forward) 1f else 0f }
            }.using(SizeTransform(clip = false))
        },
    ) { current ->
        SettingsPageList(
            state = if (current == SettingsPage.ROOT) rootList else rememberLazyListState(),
        ) {
            if (current != SettingsPage.ROOT) {
                item(key = "header") {
                    IosPageHeader(
                        title = stringResource(current.title),
                        backLabel = stringResource(R.string.settings_back),
                        onBack = { page = SettingsPage.ROOT },
                    )
                }
            }
            when (current) {
                SettingsPage.ROOT -> settingsRoot(
                    settings = settings,
                    notificationsGranted = notificationsGranted,
                    exactAlarmGranted = exactAlarmGranted,
                    query = query,
                    onQueryChange = { query = it },
                    onOpen = { page = it },
                    onOpenCountdownThemes = { showCountdownThemeGallery = true },
                    onAddWidget = onAddWidget,
                    onRequestNotifications = onRequestNotifications,
                    onRequestExactAlarm = onRequestExactAlarm,
                )
                SettingsPage.APPEARANCE -> item { AppearancePage(settings, onUpdate) }
                SettingsPage.NOTIFICATIONS -> item {
                    NotificationsPage(settings, notificationsGranted, exactAlarmGranted, onUpdate, onRequestNotifications, onRequestExactAlarm)
                }
                // Items of their own: the preview and the icon picker build bitmaps, so each is only
                // composed when it is scrolled to (docs/UI_COUNCIL_REVIEW.md, S-1).
                SettingsPage.NOTIFICATION_LOOK -> {
                    item { NotificationDesignBlock(settings, onUpdate) }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(MarbleSpacing.sm)) {
                            IosSectionHeader(stringResource(R.string.settings_notification_preview))
                            NotificationLivePreviewCard(
                                context = context,
                                settings = settings,
                                tasks = tasks,
                                catalog = listedCatalog,
                                extras = dayExtras,
                            )
                        }
                    }
                    item { StatusBarBlock(settings, onUpdate) }
                }
                SettingsPage.CALENDAR -> item { CalendarPage(settings, onUpdate) }
                SettingsPage.OCCASIONS -> item { OccasionsPage(settings, onUpdate) }
                SettingsPage.SOURCES -> item { SourcesPage(settings, occasionState, onRefreshOccasions) }
                SettingsPage.BACKUP -> item { BackupPage(lastBackup, onExport, onImport, onRestoreAutomatic) }
                SettingsPage.ABOUT -> item { AboutPage(onCheckUpdates) }
            }
        }
    }

    if (showCountdownThemeGallery) {
        CountdownThemeGallerySheet(
            selectedThemeId = settings.countdownTheme,
            previewTitle = stringResource(R.string.app_name),
            previewDueAtEpochMillis = remember { System.currentTimeMillis() + 6L * 24L * 60L * 60L * 1000L },
            onThemeSelected = { themeId -> onUpdate(settings.copy(countdownTheme = themeId)) },
            onDismiss = { showCountdownThemeGallery = false },
        )
    }
}

/**
 * The pages of Settings. [ROOT] is the list everything hangs from, as in the iPhone's own Settings:
 * a row shows its current value and pushes the page that changes it.
 */
private enum class SettingsPage(val title: Int) {
    ROOT(R.string.settings_title),
    APPEARANCE(R.string.settings_appearance),
    NOTIFICATIONS(R.string.settings_notifications),
    NOTIFICATION_LOOK(R.string.settings_notification_design),
    CALENDAR(R.string.settings_calendar),
    OCCASIONS(R.string.settings_occasions_page),
    SOURCES(R.string.settings_occasion_sources),
    BACKUP(R.string.settings_backup),
    ABOUT(R.string.settings_about),
}

/** What the search field finds: the name of a setting and the page it lives on. */
private val SETTINGS_INDEX: List<Pair<Int, SettingsPage>> = listOf(
    R.string.settings_theme to SettingsPage.APPEARANCE,
    R.string.settings_language to SettingsPage.APPEARANCE,
    R.string.settings_numerals to SettingsPage.APPEARANCE,
    R.string.settings_font_size to SettingsPage.APPEARANCE,
    R.string.settings_reduce_motion to SettingsPage.APPEARANCE,
    R.string.settings_persistent_date_notification to SettingsPage.NOTIFICATIONS,
    R.string.settings_overdue_notifications to SettingsPage.NOTIFICATIONS,
    R.string.settings_today_reminders to SettingsPage.NOTIFICATIONS,
    R.string.settings_occasion_channel to SettingsPage.NOTIFICATIONS,
    R.string.settings_reminder_lead to SettingsPage.NOTIFICATIONS,
    R.string.settings_quiet_hours to SettingsPage.NOTIFICATIONS,
    R.string.settings_battery_guide_title to SettingsPage.NOTIFICATIONS,
    R.string.settings_notification_design to SettingsPage.NOTIFICATION_LOOK,
    R.string.settings_notification_preview to SettingsPage.NOTIFICATION_LOOK,
    R.string.settings_status_calendar to SettingsPage.NOTIFICATION_LOOK,
    R.string.settings_status_icon_style to SettingsPage.NOTIFICATION_LOOK,
    R.string.settings_countdown_calendar to SettingsPage.CALENDAR,
    R.string.settings_saturday_start to SettingsPage.CALENDAR,
    R.string.settings_thursday_weekend to SettingsPage.CALENDAR,
    R.string.settings_lunar_offset_title to SettingsPage.CALENDAR,
    R.string.settings_education_mode to SettingsPage.CALENDAR,
    R.string.settings_official_events to SettingsPage.OCCASIONS,
    R.string.settings_national_events to SettingsPage.OCCASIONS,
    R.string.settings_religious_events to SettingsPage.OCCASIONS,
    R.string.settings_personal_events to SettingsPage.OCCASIONS,
    R.string.settings_international_events to SettingsPage.OCCASIONS,
    R.string.settings_occasion_reminder to SettingsPage.OCCASIONS,
    R.string.settings_occasion_sources to SettingsPage.SOURCES,
    R.string.settings_export to SettingsPage.BACKUP,
    R.string.settings_import to SettingsPage.BACKUP,
    R.string.settings_restore_automatic to SettingsPage.BACKUP,
    R.string.settings_privacy to SettingsPage.ABOUT,
    R.string.settings_update to SettingsPage.ABOUT,
)

@Composable
private fun SettingsPageList(state: LazyListState, content: LazyListScope.() -> Unit) {
    LazyColumn(
        state = state,
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = MarbleSpacing.lg,
            end = MarbleSpacing.lg,
            top = MarbleSpacing.md,
            bottom = MarbleSpacing.lg + LocalGlassNavInset.current,
        ),
        verticalArrangement = Arrangement.spacedBy(IosMetrics.groupGap),
        content = content,
    )
}

private fun LazyListScope.settingsRoot(
    settings: AppSettings,
    notificationsGranted: Boolean,
    exactAlarmGranted: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onOpen: (SettingsPage) -> Unit,
    onOpenCountdownThemes: () -> Unit,
    onAddWidget: () -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestExactAlarm: () -> Unit,
) {
    item(key = "title") {
        Column(verticalArrangement = Arrangement.spacedBy(MarbleSpacing.md)) {
            IosLargeTitle(title = stringResource(R.string.settings_title))
            IosSearchField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = stringResource(R.string.settings_search),
                clearLabel = stringResource(R.string.dash_clear_search),
            )
        }
    }
    if (query.isNotBlank()) {
        item(key = "results") {
            val key = TextNormalizer.searchKey(query)
            val found = SETTINGS_INDEX.map { (label, page) -> stringResource(label) to page }
                .filter { (label, page) -> key in TextNormalizer.searchKey(label) || key in TextNormalizer.searchKey(stringResource(page.title)) }
            if (found.isEmpty()) {
                IosSectionFooter(stringResource(R.string.settings_search_none))
            } else {
                IosGroup {
                    found.forEachIndexed { index, (label, page) ->
                        if (index > 0) IosSeparator()
                        IosRow(title = label, subtitle = stringResource(page.title), chevron = true, onClick = { onOpen(page) })
                    }
                }
            }
        }
        return
    }
    item(key = "app") {
        IosGroup {
            IosRow(
                title = stringResource(R.string.app_name),
                titleStyle = MaterialTheme.typography.titleLarge,
                subtitle = stringResource(R.string.settings_app_card_hint),
                leading = { AppIcon() },
                chevron = true,
                onClick = { onOpen(SettingsPage.ABOUT) },
            )
        }
    }
    if (!notificationsGranted || !exactAlarmGranted) {
        item(key = "permissions") { PermissionBlock(notificationsGranted, exactAlarmGranted, onRequestNotifications, onRequestExactAlarm) }
    }
    item(key = "notifications") {
        IosGroup {
            IosRow(
                title = stringResource(R.string.settings_notifications),
                icon = Icons.Outlined.NotificationsActive,
                iconColor = IosColors.Red,
                value = stringResource(if (settings.persistentDateNotificationEnabled && notificationsGranted) R.string.settings_value_on else R.string.settings_value_off),
                chevron = true,
                onClick = { onOpen(SettingsPage.NOTIFICATIONS) },
            )
            IosSeparator(startInset = IosMetrics.tileSeparatorInset)
            IosRow(
                title = stringResource(R.string.settings_notification_design),
                icon = Icons.Outlined.ViewAgenda,
                iconColor = IosColors.Indigo,
                chevron = true,
                onClick = { onOpen(SettingsPage.NOTIFICATION_LOOK) },
            )
        }
    }
    item(key = "look") {
        IosGroup {
            IosRow(
                title = stringResource(R.string.settings_appearance),
                icon = Icons.Outlined.Palette,
                iconColor = IosColors.Blue,
                value = themeLabel(settings.themeMode),
                chevron = true,
                onClick = { onOpen(SettingsPage.APPEARANCE) },
            )
            IosSeparator(startInset = IosMetrics.tileSeparatorInset)
            IosRow(
                title = stringResource(R.string.settings_countdown_theme),
                icon = Icons.Outlined.Timer,
                iconColor = IosColors.Orange,
                value = countdownThemeLabel(CountdownTheme.from(settings.countdownTheme)),
                chevron = true,
                onClick = onOpenCountdownThemes,
            )
            IosSeparator(startInset = IosMetrics.tileSeparatorInset)
            IosRow(
                title = stringResource(R.string.settings_home_widget),
                subtitle = stringResource(R.string.settings_home_widget_hint),
                icon = Icons.Outlined.Widgets,
                iconColor = IosColors.Teal,
                chevron = true,
                onClickLabel = stringResource(R.string.settings_add_widget),
                onClick = onAddWidget,
            )
        }
    }
    item(key = "calendar") {
        IosGroup {
            IosRow(
                title = stringResource(R.string.settings_calendar),
                icon = Icons.Outlined.CalendarMonth,
                iconColor = IosColors.Red,
                value = countdownCalendarLabel(settings.countdownCalendar),
                chevron = true,
                onClick = { onOpen(SettingsPage.CALENDAR) },
            )
            IosSeparator(startInset = IosMetrics.tileSeparatorInset)
            IosRow(
                title = stringResource(R.string.settings_occasions_page),
                icon = Icons.Outlined.Star,
                iconColor = IosColors.Yellow,
                value = TextNormalizer.formatDigits(settings.favoriteOccasionIds.size.toString(), settings.numeralMode)
                    .takeIf { settings.favoriteOccasionIds.isNotEmpty() },
                chevron = true,
                onClick = { onOpen(SettingsPage.OCCASIONS) },
            )
            IosSeparator(startInset = IosMetrics.tileSeparatorInset)
            IosRow(
                title = stringResource(R.string.settings_occasion_sources),
                icon = Icons.Outlined.Public,
                iconColor = IosColors.Blue,
                chevron = true,
                onClick = { onOpen(SettingsPage.SOURCES) },
            )
        }
    }
    item(key = "data") {
        IosGroup {
            IosRow(
                title = stringResource(R.string.settings_backup),
                icon = Icons.Outlined.Backup,
                iconColor = IosColors.Green,
                chevron = true,
                onClick = { onOpen(SettingsPage.BACKUP) },
            )
            IosSeparator(startInset = IosMetrics.tileSeparatorInset)
            IosRow(
                title = stringResource(R.string.settings_about),
                icon = Icons.Outlined.Info,
                iconColor = IosColors.Gray,
                value = TextNormalizer.formatDigits(BuildConfig.VERSION_NAME, settings.numeralMode),
                chevron = true,
                onClick = { onOpen(SettingsPage.ABOUT) },
            )
        }
    }
}

/** The launcher icon, drawn from its own layers because an adaptive icon has no painter. */
@Composable
private fun AppIcon() {
    Box(Modifier.size(56.dp).clip(RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
        Image(painterResource(R.drawable.ic_launcher_background), contentDescription = null, modifier = Modifier.fillMaxSize().scale(1.5f))
        Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = null, modifier = Modifier.fillMaxSize().scale(1.5f))
    }
}

/** What the phone has not allowed yet, said once at the top instead of deep inside a page. */
@Composable
private fun PermissionBlock(
    notificationsGranted: Boolean,
    exactAlarmGranted: Boolean,
    onRequestNotifications: () -> Unit,
    onRequestExactAlarm: () -> Unit,
) {
    IosGroup {
        if (!notificationsGranted) {
            IosRow(
                title = stringResource(R.string.settings_request_notifications),
                titleColor = MaterialTheme.colorScheme.primary,
                icon = Icons.Outlined.NotificationsActive,
                iconColor = IosColors.Red,
                chevron = true,
                onClick = onRequestNotifications,
            )
        }
        if (!notificationsGranted && !exactAlarmGranted) IosSeparator(startInset = IosMetrics.tileSeparatorInset)
        if (!exactAlarmGranted) {
            IosRow(
                title = stringResource(R.string.settings_request_exact_alarm),
                titleColor = MaterialTheme.colorScheme.primary,
                icon = Icons.Outlined.Alarm,
                iconColor = IosColors.Orange,
                chevron = true,
                onClick = onRequestExactAlarm,
            )
        }
    }
}

@Composable
private fun SettingsBlocks(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(IosMetrics.groupGap), content = content)

@Composable
private fun AppearancePage(settings: AppSettings, onUpdate: (AppSettings) -> Unit) = SettingsBlocks {
    IosGroup {
        IosMenuRow(
            title = stringResource(R.string.settings_theme),
            options = AppThemeMode.entries.filter { it != AppThemeMode.DYNAMIC || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S },
            selected = settings.themeMode,
            label = { themeLabel(it) },
            swatch = { themeSwatch(it) },
            onSelect = { onUpdate(settings.copy(themeMode = it)) },
            icon = Icons.Outlined.Palette,
            iconColor = IosColors.Blue,
        )
    }
    IosGroup {
        IosMenuRow(
            title = stringResource(R.string.settings_language),
            options = listOf("fa", "en"),
            selected = settings.languageTag,
            label = { stringResource(if (it == "fa") R.string.language_persian else R.string.language_english) },
            onSelect = { onUpdate(settings.copy(languageTag = it)) },
            icon = Icons.Outlined.Language,
            iconColor = IosColors.Indigo,
        )
        IosSeparator(startInset = IosMetrics.tileSeparatorInset)
        IosMenuRow(
            title = stringResource(R.string.settings_numerals),
            options = NumeralMode.entries,
            selected = settings.numeralMode,
            label = { numeralLabel(it) },
            onSelect = { onUpdate(settings.copy(numeralMode = it)) },
            icon = Icons.Outlined.Numbers,
            iconColor = IosColors.Teal,
        )
    }
    IosGroup {
        IosRow(
            title = stringResource(R.string.settings_font_size),
            subtitle = TextNormalizer.formatDigits(stringResource(R.string.settings_percent, (settings.fontScale * 100).roundToInt()), settings.numeralMode),
            icon = Icons.Outlined.TextFields,
            iconColor = IosColors.Orange,
            trailing = {
                IosStepper(
                    value = (settings.fontScale * 10).roundToInt(),
                    onValueChange = { onUpdate(settings.copy(fontScale = it / 10f)) },
                    range = 8..15,
                    decreaseLabel = stringResource(R.string.settings_font_smaller),
                    increaseLabel = stringResource(R.string.settings_font_larger),
                )
            },
        )
        IosSeparator(startInset = IosMetrics.tileSeparatorInset)
        IosSwitchRow(
            title = stringResource(R.string.settings_reduce_motion),
            checked = settings.reduceMotion,
            onCheckedChange = { onUpdate(settings.copy(reduceMotion = it)) },
            icon = Icons.Outlined.Animation,
            iconColor = IosColors.Green,
        )
    }
}

@Composable
private fun NotificationsPage(
    settings: AppSettings,
    notificationsGranted: Boolean,
    exactAlarmGranted: Boolean,
    onUpdate: (AppSettings) -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestExactAlarm: () -> Unit,
) = SettingsBlocks {
    val context = LocalContext.current
    var quietEdge by remember { mutableStateOf<QuietEdge?>(null) }
    var showBatteryHelp by remember { mutableStateOf(false) }
    val statusState = remember(settings.persistentDateNotificationEnabled, notificationsGranted) {
        PersistentCalendarNotification.statusIconState(context, settings.persistentDateNotificationEnabled)
    }
    if (!notificationsGranted || !exactAlarmGranted) {
        PermissionBlock(notificationsGranted, exactAlarmGranted, onRequestNotifications, onRequestExactAlarm)
    }
    IosGroup(footer = stringResource(statusStateTextRes(statusState))) {
        IosSwitchRow(
            title = stringResource(R.string.settings_persistent_date_notification),
            subtitle = stringResource(R.string.settings_persistent_date_notification_hint),
            checked = settings.persistentDateNotificationEnabled,
            onCheckedChange = { enabled ->
                onUpdate(settings.copy(persistentDateNotificationEnabled = enabled))
                if (enabled && !notificationsGranted) onRequestNotifications()
            },
            icon = Icons.Outlined.CalendarMonth,
            iconColor = IosColors.Red,
        )
    }
    // One switch per channel. The three reminder kinds arrive with different volume and different
    // urgency, so switching one off must not silence the others — which is exactly what the old
    // single "task reminders" channel did.
    IosGroup {
        IosSwitchRow(
            title = stringResource(R.string.settings_overdue_notifications),
            subtitle = stringResource(R.string.settings_overdue_notifications_hint),
            checked = settings.overdueNotificationsEnabled,
            onCheckedChange = { onUpdate(settings.copy(overdueNotificationsEnabled = it)) },
            icon = Icons.Outlined.History,
            iconColor = IosColors.Orange,
        )
        IosSeparator(startInset = IosMetrics.tileSeparatorInset)
        IosSwitchRow(
            title = stringResource(R.string.settings_today_reminders),
            subtitle = stringResource(R.string.settings_today_reminders_hint),
            checked = settings.todayRemindersEnabled,
            onCheckedChange = { onUpdate(settings.copy(todayRemindersEnabled = it)) },
            icon = Icons.Outlined.NotificationsActive,
            iconColor = IosColors.Blue,
        )
        IosSeparator(startInset = IosMetrics.tileSeparatorInset)
        IosSwitchRow(
            title = stringResource(R.string.settings_occasion_channel),
            subtitle = stringResource(R.string.settings_occasion_channel_hint),
            checked = settings.calendarNotificationsEnabled,
            onCheckedChange = { onUpdate(settings.copy(calendarNotificationsEnabled = it)) },
            icon = Icons.Outlined.Star,
            iconColor = IosColors.Yellow,
        )
        if (settings.calendarNotificationsEnabled) {
            // The briefing is once a day and the user chose the morning; a fixed hour would
            // make the switch a half-truth.
            IosSeparator(startInset = IosMetrics.tileSeparatorInset)
            IosMenuRow(
                title = stringResource(R.string.notification_occasion_hour_title),
                options = OCCASION_HOUR_OPTIONS,
                selected = settings.occasionNotificationHour,
                label = { hour ->
                    TextNormalizer.formatDigits(stringResource(R.string.notification_occasion_hour_value, hour.toString()), settings.numeralMode)
                },
                onSelect = { hour -> onUpdate(settings.copy(occasionNotificationHour = hour)) },
                icon = Icons.Outlined.Schedule,
                iconColor = IosColors.Indigo,
            )
        }
    }
    IosGroup {
        IosMenuRow(
            title = stringResource(R.string.settings_reminder_lead),
            options = REMINDER_LEAD_OPTIONS,
            selected = settings.reminderLeadMinutes,
            label = { leadLabel(it, settings.numeralMode) },
            onSelect = { onUpdate(settings.copy(reminderLeadMinutes = it)) },
            icon = Icons.Outlined.Alarm,
            iconColor = IosColors.Green,
        )
    }
    IosGroup(footer = stringResource(R.string.settings_quiet_hint)) {
        IosSwitchRow(
            title = stringResource(R.string.settings_quiet_hours),
            checked = settings.quietHoursEnabled,
            onCheckedChange = { onUpdate(settings.copy(quietHoursEnabled = it)) },
            icon = Icons.Outlined.DoNotDisturbOn,
            iconColor = IosColors.Indigo,
        )
        if (settings.quietHoursEnabled) {
            IosSeparator(startInset = IosMetrics.tileSeparatorInset)
            IosRow(
                title = stringResource(R.string.settings_quiet_start_title),
                value = formatMinute(settings.quietStartMinute, settings.numeralMode),
                chevron = true,
                onClick = { quietEdge = QuietEdge.START },
            )
            IosSeparator()
            IosRow(
                title = stringResource(R.string.settings_quiet_end_title),
                value = formatMinute(settings.quietEndMinute, settings.numeralMode),
                chevron = true,
                onClick = { quietEdge = QuietEdge.END },
            )
        }
    }
    IosGroup {
        IosRow(
            title = stringResource(R.string.settings_battery_guide_title),
            icon = Icons.Outlined.BatteryChargingFull,
            iconColor = IosColors.Green,
            chevron = true,
            onClick = { showBatteryHelp = true },
        )
    }
    quietEdge?.let { edge ->
        val currentMinute = if (edge == QuietEdge.START) settings.quietStartMinute else settings.quietEndMinute
        SchedulePickerDialog(
            title = stringResource(
                if (edge == QuietEdge.START) R.string.settings_quiet_start_title else R.string.settings_quiet_end_title,
            ),
            mode = SchedulePickerMode.TIME_ONLY,
            initialDate = null,
            initialTime = LocalTime.of(currentMinute.coerceIn(0, 1439) / 60, currentMinute.coerceIn(0, 1439) % 60),
            languageTag = settings.languageTag,
            numeralMode = settings.numeralMode,
            weekStartsSaturday = settings.weekStartsSaturday,
            calendarMode = settings.countdownCalendar,
            onCalendarModeChange = {},
            onConfirm = { _, time ->
                val picked = time?.let { it.hour * 60 + it.minute } ?: currentMinute
                onUpdate(
                    if (edge == QuietEdge.START) settings.copy(quietStartMinute = picked) else settings.copy(quietEndMinute = picked),
                )
                quietEdge = null
            },
            onDismiss = { quietEdge = null },
            allowAnyTime = false,
        )
    }
    if (showBatteryHelp) {
        IosAlert(
            onDismissRequest = { showBatteryHelp = false },
            title = { Text(stringResource(R.string.settings_battery_guide_title)) },
            text = { Text(stringResource(R.string.settings_battery_guide)) },
            confirmButton = { IosTextButton(onClick = { showBatteryHelp = false }) { Text(stringResource(R.string.settings_close)) } },
        )
    }
}

@Composable
private fun NotificationDesignBlock(settings: AppSettings, onUpdate: (AppSettings) -> Unit) {
    IosGroup {
        NotificationDesignSelector(
            selectedDesign = settings.notificationDesign,
            onSelectDesign = { design -> onUpdate(settings.copy(notificationDesign = design)) },
        )
    }
}

@Composable
private fun StatusBarBlock(settings: AppSettings, onUpdate: (AppSettings) -> Unit) = SettingsBlocks {
    IosGroup(header = stringResource(R.string.settings_status_bar)) {
        IosMenuRow(
            title = stringResource(R.string.settings_status_calendar),
            options = CalendarDisplayMode.entries,
            selected = settings.statusBarCalendar,
            label = { countdownCalendarLabel(it) },
            onSelect = { onUpdate(settings.copy(statusBarCalendar = it)) },
            icon = Icons.Outlined.CalendarMonth,
            iconColor = IosColors.Red,
        )
    }
    IosGroup(
        header = stringResource(R.string.settings_status_icon_style),
        footer = stringResource(R.string.settings_status_icon_style_hint),
        contentPadding = PaddingValues(IosMetrics.inset),
    ) {
        StatusIconStylePicker(
            selected = settings.statusBarIconStyle,
            numeralMode = settings.numeralMode,
            onSelect = { onUpdate(settings.copy(statusBarIconStyle = it)) },
        )
    }
}

@Composable
private fun CalendarPage(settings: AppSettings, onUpdate: (AppSettings) -> Unit) = SettingsBlocks {
    IosGroup {
        IosMenuRow(
            title = stringResource(R.string.settings_countdown_calendar),
            options = CalendarDisplayMode.entries,
            selected = settings.countdownCalendar,
            label = { countdownCalendarLabel(it) },
            onSelect = { onUpdate(settings.copy(countdownCalendar = it)) },
            icon = Icons.Outlined.CalendarMonth,
            iconColor = IosColors.Red,
        )
    }
    IosGroup {
        IosSwitchRow(
            title = stringResource(R.string.settings_saturday_start),
            checked = settings.weekStartsSaturday,
            onCheckedChange = { onUpdate(settings.copy(weekStartsSaturday = it)) },
            icon = Icons.Outlined.Event,
            iconColor = IosColors.Blue,
        )
        IosSeparator(startInset = IosMetrics.tileSeparatorInset)
        IosSwitchRow(
            title = stringResource(R.string.settings_thursday_weekend),
            checked = settings.thursdayWeekendEnabled,
            onCheckedChange = { onUpdate(settings.copy(thursdayWeekendEnabled = it)) },
            icon = Icons.Outlined.Event,
            iconColor = IosColors.Green,
        )
        IosSeparator(startInset = IosMetrics.tileSeparatorInset)
        IosRow(
            title = stringResource(R.string.settings_lunar_offset_title),
            // Isolated left to right, so the minus sign stays in front of its number in Persian.
            subtitle = TextNormalizer.formatDigits(stringResource(R.string.settings_lunar_offset_value, "\u2066${settings.lunarOffsetDays}\u2069"), settings.numeralMode),
            icon = Icons.Outlined.NightsStay,
            iconColor = IosColors.Indigo,
            trailing = {
                IosStepper(
                    value = settings.lunarOffsetDays,
                    onValueChange = { onUpdate(settings.copy(lunarOffsetDays = it)) },
                    range = -2..2,
                    decreaseLabel = stringResource(R.string.settings_decrease),
                    increaseLabel = stringResource(R.string.settings_increase),
                )
            },
        )
    }
    IosGroup {
        IosSwitchRow(
            title = stringResource(R.string.settings_education_mode),
            subtitle = stringResource(R.string.settings_education_hint),
            checked = settings.educationModeEnabled,
            onCheckedChange = { onUpdate(settings.copy(educationModeEnabled = it)) },
            icon = Icons.Outlined.School,
            iconColor = IosColors.Brown,
        )
    }
}

@Composable
private fun OccasionsPage(settings: AppSettings, onUpdate: (AppSettings) -> Unit) = SettingsBlocks {
    IosGroup(header = stringResource(R.string.settings_occasion_categories)) {
        IosSwitchRow(stringResource(R.string.settings_official_events), settings.officialEventsEnabled, { onUpdate(settings.copy(officialEventsEnabled = it)) })
        IosSeparator()
        IosSwitchRow(stringResource(R.string.settings_national_events), settings.nationalEventsEnabled, { onUpdate(settings.copy(nationalEventsEnabled = it)) })
        IosSeparator()
        IosSwitchRow(stringResource(R.string.settings_religious_events), settings.religiousEventsEnabled, { onUpdate(settings.copy(religiousEventsEnabled = it)) })
        IosSeparator()
        IosSwitchRow(stringResource(R.string.settings_personal_events), settings.personalEventsEnabled, { onUpdate(settings.copy(personalEventsEnabled = it)) })
        IosSeparator()
        IosSwitchRow(stringResource(R.string.settings_international_events), settings.internationalEventsEnabled, { onUpdate(settings.copy(internationalEventsEnabled = it)) })
    }
    OccasionCultureSelector(settings.occasionCultureIds) { onUpdate(settings.copy(occasionCultureIds = it)) }
    IosGroup(
        header = stringResource(R.string.settings_occasion_reminder),
        footer = stringResource(R.string.settings_occasion_reminder_hint),
        headerTrailing = {
            Text(
                TextNormalizer.formatDigits(stringResource(R.string.settings_occasion_favorites, settings.favoriteOccasionIds.size), settings.numeralMode),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    ) {
        OCCASION_REMINDER_OPTIONS.forEachIndexed { index, days ->
            if (index > 0) IosSeparator()
            IosCheckRow(
                title = if (days == 0) {
                    stringResource(R.string.settings_reminder_lead_off)
                } else {
                    TextNormalizer.formatDigits(stringResource(R.string.settings_occasion_reminder_value, days), settings.numeralMode)
                },
                selected = settings.occasionReminderLeadDays == days,
                onSelect = { onUpdate(settings.copy(occasionReminderLeadDays = days)) },
            )
        }
    }
}

@Composable
private fun SourcesPage(settings: AppSettings, occasionState: OccasionState, onRefreshOccasions: () -> Unit) = SettingsBlocks {
    IosGroup(
        footer = stringResource(
            if (occasionState.hasOfficialLunarAnchors) R.string.settings_occasion_anchors_official
            else R.string.settings_occasion_anchors_estimated,
        ),
    ) {
        Text(
            occasionStatusText(occasionState, settings.numeralMode),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(IosMetrics.inset),
        )
        IosSeparator()
        IosRow(
            title = stringResource(R.string.settings_occasions_update_now),
            titleColor = MaterialTheme.colorScheme.primary,
            enabled = !occasionState.isRefreshing,
            onClick = onRefreshOccasions,
        )
    }
    if (occasionState.sourceStatus.isNotEmpty()) {
        IosGroup(footer = stringResource(R.string.settings_occasion_sources_hint)) {
            occasionState.sourceStatus.forEachIndexed { index, source ->
                if (index > 0) IosSeparator()
                IosRow(
                    title = source.id,
                    subtitle = stringResource(tierLabelRes(source.tier)),
                    value = stringResource(sourceRoleLabelRes(source)),
                    valueColor = when {
                        !source.ok -> MaterialTheme.colorScheme.error
                        source.role == OccasionSourceStatus.ROLE_STANDBY -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> iosPositive()
                    },
                )
            }
        }
    }
    if (occasionState.crossCheck.feeds > 0) {
        IosSectionFooter(
            TextNormalizer.formatDigits(
                stringResource(
                    R.string.settings_occasion_crosscheck,
                    occasionState.crossCheck.confirmed.size,
                    occasionState.crossCheck.communityOnly.size,
                ),
                settings.numeralMode,
            ),
        )
    }
}

@Composable
private fun BackupPage(lastBackup: LastBackup?, onExport: () -> Unit, onImport: () -> Unit, onRestoreAutomatic: () -> Unit) = SettingsBlocks {
    IosGroup(footer = stringResource(R.string.settings_drive_optional)) {
        IosRow(
            title = stringResource(R.string.settings_export),
            icon = Icons.Outlined.FileUpload,
            iconColor = IosColors.Blue,
            chevron = true,
            onClick = onExport,
        )
        IosSeparator(startInset = IosMetrics.tileSeparatorInset)
        IosRow(
            title = stringResource(R.string.settings_import),
            icon = Icons.Outlined.FileDownload,
            iconColor = IosColors.Green,
            chevron = true,
            onClick = onImport,
        )
    }
    IosGroup(
        footer = lastBackup?.let { loaded ->
            loaded.millis?.let { stringResource(R.string.settings_last_backup, localizedTaskDateTime(it, allDay = false)) }
                ?: stringResource(R.string.settings_last_backup_none)
        },
    ) {
        IosRow(
            title = stringResource(R.string.settings_restore_automatic),
            icon = Icons.Outlined.History,
            iconColor = IosColors.Orange,
            chevron = true,
            onClick = onRestoreAutomatic,
        )
    }
    IosSectionFooter(stringResource(R.string.settings_local_only))
}

@Composable
private fun AboutPage(onCheckUpdates: () -> Unit) = SettingsBlocks {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MarbleSpacing.xs),
    ) {
        AppIcon()
        Text(
            stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = MarbleSpacing.sm),
        )
        Text(
            stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    IosGroup {
        IosRow(
            title = stringResource(R.string.settings_update),
            icon = Icons.Outlined.SystemUpdate,
            iconColor = IosColors.Blue,
            chevron = true,
            onClick = onCheckUpdates,
        )
    }
    IosGroup(header = stringResource(R.string.settings_privacy)) {
        Row(
            Modifier.fillMaxWidth().padding(IosMetrics.inset),
            horizontalArrangement = Arrangement.spacedBy(IosMetrics.tileGap),
        ) {
            IosIconTile(Icons.Outlined.PrivacyTip, IosColors.Gray)
            Text(stringResource(R.string.settings_privacy_body), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun NotificationDesignSelector(
    selectedDesign: String,
    onSelectDesign: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val options = listOf(
        "classic" to R.string.notification_design_classic,
        "minimal" to R.string.notification_design_minimal,
        "editorial" to R.string.notification_design_editorial,
        "banner" to R.string.notification_design_banner,
    )
    // The four looks read as one horizontal strip of tiles — the same shape the cards themselves
    // now have — and every tile keeps a full-size touch target.
    LazyRow(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        contentPadding = PaddingValues(horizontal = IosMetrics.inset, vertical = MarbleSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
    ) {
        items(options) { (design, labelRes) ->
            val selected = selectedDesign == design
            val shape = MaterialTheme.shapes.large
            Column(
                modifier = Modifier
                    .width(144.dp)
                    .clip(shape)
                    .background(iosFill())
                    .then(if (selected) Modifier.border(2.dp, colors.primary, shape) else Modifier)
                    .selectable(selected = selected, role = Role.RadioButton) { onSelectDesign(design) }
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        stringResource(labelRes),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) colors.primary else colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (selected) {
                        Icon(
                            Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                // Mini schematic of the look's anatomy, drawn from the same flags the layouts and
                // the live preview use.
                DesignSchematic(NotificationLook.from(design))
            }
        }
    }
}

@Composable
private fun DesignSchematic(look: NotificationLook) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    Surface(shape = shape, color = colors.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (look.band) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(colors.primary.copy(alpha = 0.9f)),
                )
            }
            // The header row: badge/date on the start, the state on the end.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (look.badge) {
                    Box(
                        Modifier
                            .size(12.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(colors.primary.copy(alpha = 0.85f)),
                    )
                }
                Box(
                    Modifier
                        .weight(1f)
                        .height(if (look == NotificationLook.EDITORIAL) 5.dp else 4.dp)
                        .clip(CircleShape)
                        .background(colors.onSurface.copy(alpha = 0.6f)),
                )
                if (look.chipPill) {
                    Box(
                        Modifier
                            .width(12.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(colors.primary.copy(alpha = 0.22f)),
                    )
                } else {
                    Box(
                        Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(colors.primary),
                    )
                }
            }
            if (look.headerDivider) {
                HorizontalDivider(color = colors.outline.copy(alpha = 0.3f))
            }
            // The task row: the title keeps the width, the meta sits at the end.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.onSurface.copy(alpha = 0.45f)),
                )
                Box(
                    Modifier
                        .width(10.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(colors.onSurfaceVariant.copy(alpha = 0.4f)),
                )
            }
            Box(
                Modifier
                    .fillMaxWidth(0.55f)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(colors.onSurfaceVariant.copy(alpha = 0.35f)),
            )
        }
    }
}

/**
 * The in-app twin of the delivered card.
 *
 * It reads the same [PersistentCalendarNotification.NotificationBoxContent], the same
 * [notificationPalette] and the same [NotificationLook] flags as the shade, so the preview cannot
 * describe a card the notification no longer draws. Each look is rendered with its own anatomy —
 * badge and pill and panel, dot-and-word, masthead and rule, or band — and every section is a
 * horizontal row, exactly as the generated layouts do, which is what makes picking a look in
 * Settings a real choice.
 */
@Composable
private fun NotificationLivePreviewCard(
    context: Context,
    settings: AppSettings,
    tasks: List<Task>,
    catalog: com.marbledo.feature.calendar.OccasionCatalog,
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
    val content = remember(settings, tasks, catalog, now, configuration, extras) {
        PersistentCalendarNotification.buildContent(context, settings, tasks, catalog, now, extras)
    }
    val shade = remember(settings.themeMode, configuration) {
        notificationPalette(context, settings.themeMode)
    }
    val look = NotificationLook.from(settings.notificationDesign)
    val themeAccent = shade.accent.toInt()
    val badgeBitmap = remember(context, content.badgeDayDigits, content.monthLabel, content.mood, configuration, themeAccent, look) {
        if (look.badge) NotificationArtwork.dateBadge(context, content.badgeDayDigits, content.monthLabel, content.mood, themeAccent) else null
    }
    val cardPlate = Color(shade.background)
    val cardInk = Color(shade.text)
    val cardMuted = Color(shade.muted)
    val cardAccent = Color(shade.accent)
    val cardHairline = Color(shade.hairline)
    val onAccent = Color(shade.onAccent)
    val stateHue = Color(shade.stateHue(content.state))
    // The same three ink rules as the builder: on a pill, the hue re-checked against the pill's
    // fill; on the band, the band's ink; otherwise the hue as it reads on the plate.
    val chipFill = Color(NotificationChipFills.fill(content.state, shade.isDark))
    val stateInk = when {
        look.chipPill -> Color(NotificationChipFills.ink(shade, content.state))
        look.band -> onAccent
        else -> stateHue
    }
    val stateMarkColor = when {
        look.chipPill -> stateInk
        look.band -> Color(MarbleContrast.readable(shade.stateHue(content.state), shade.accent, MarbleContrast.UI_MINIMUM))
        else -> stateHue
    }
    val headerInk = if (look.band) onAccent else cardInk
    val previewDirection = if (settings.languageTag == "fa") LayoutDirection.Rtl else LayoutDirection.Ltr
    val outerShape = RoundedCornerShape(20.dp)
    // The date is the hero of the editorial look and a title everywhere else, so it takes the
    // roles the type scale already reserves instead of improvising a size.
    val dateStyle = when (look) {
        NotificationLook.EDITORIAL -> MarbleTextStyles.dateDigits
        NotificationLook.CLASSIC, NotificationLook.BANNER -> MarbleTextStyles.cardTitle
        NotificationLook.MINIMAL -> MarbleTextStyles.itemTitle
    }

    @Composable
    fun StateChip() {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (look.chipPill) 4.dp else 5.dp),
            modifier = if (look.chipPill) {
                Modifier.clip(RoundedCornerShape(12.dp)).background(chipFill).padding(horizontal = 8.dp, vertical = 3.dp)
            } else {
                Modifier
            },
        ) {
            if (look.chipPill) {
                Icon(painterResource(content.state.iconRes()), contentDescription = null, tint = stateMarkColor, modifier = Modifier.size(12.dp))
            } else {
                Box(Modifier.size(7.dp).clip(CircleShape).background(stateMarkColor))
            }
            Text(
                content.stateLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = stateInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 112.dp),
            )
        }
    }

    @Composable
    fun HeaderRow() {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (look.badge && badgeBitmap != null) {
                Image(
                    bitmap = badgeBitmap.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)),
                )
            }
            Text(
                content.title,
                style = dateStyle,
                fontWeight = FontWeight.Bold,
                color = headerInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            StateChip()
        }
    }

    /**
     * One line of the card: the text keeps the width and *when* sits at the end of the row, as wide
     * as its own words, exactly like the generated layouts.
     */
    @Composable
    fun CardLine(
        text: String,
        meta: String?,
        style: TextStyle,
        metaColor: Color,
        maxLines: Int = 1,
        icon: Int? = null,
        iconTint: Color = cardAccent,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (icon != null) {
                Icon(painterResource(icon), contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
            }
            Text(
                text,
                style = style,
                color = cardInk,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (meta != null) {
                Text(
                    meta,
                    style = MarbleTextStyles.microLabel,
                    color = metaColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 104.dp),
                )
            }
        }
    }

    fun whenColor(late: Boolean): Color = if (late) Color(shade.overdue) else cardMuted

    @Composable
    fun TaskRows() {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            if (content.hasTask) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        content.tasksLabel,
                        style = MarbleTextStyles.metaLabel,
                        fontWeight = FontWeight.Bold,
                        color = cardAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    content.tasksSummary?.let {
                        Text(it, style = MarbleTextStyles.microLabel, color = cardMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            CardLine(
                text = content.taskTitle ?: content.emptyTaskText,
                meta = content.taskMetaLine,
                style = MarbleTextStyles.itemTitle,
                metaColor = whenColor(content.taskOverdue),
                maxLines = 2,
            )
            content.secondTaskTitle?.let { second ->
                CardLine(
                    text = second,
                    meta = content.secondTaskMetaLine,
                    style = MaterialTheme.typography.bodySmall,
                    metaColor = whenColor(content.secondTaskOverdue),
                )
            }
        }
    }

    /** The rest of the day: at most two lines, and nothing at all when there is nothing to say. */
    @Composable
    fun Digest() {
        if (!content.hasDigest) return
        val style = MaterialTheme.typography.bodySmall
        HorizontalDivider(color = cardHairline, modifier = Modifier.padding(top = 8.dp))
        Column(Modifier.padding(top = 7.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            if (content.hasOccasions) {
                CardLine(
                    content.occasionsLine, content.occasionsMeta, style, Color(shade.occasion),
                    icon = R.drawable.ic_notification_occasion_star, iconTint = Color(shade.occasion),
                )
            }
            if (content.hasPayment) {
                CardLine(
                    content.paymentLine, content.paymentMeta, style, whenColor(content.paymentOverdue),
                    icon = R.drawable.ic_notification_payment,
                )
            }
            if (content.hasHabits) {
                CardLine(content.habitsLine, content.habitsMeta, style, cardMuted, icon = R.drawable.ic_notification_habit)
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides previewDirection) {
        Surface(
            shape = outerShape,
            color = cardPlate,
            contentColor = cardInk,
            modifier = Modifier.fillMaxWidth().border(1.dp, cardHairline, outerShape)
                .clearAndSetSemantics { contentDescription = content.accessibilityText(expanded = true) },
        ) {
            Column(Modifier.fillMaxWidth()) {
                if (look.band) {
                    // The band bleeds to the card's edge and carries the header row; the rest of
                    // the card keeps the side padding.
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                            .background(cardAccent)
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                    ) { HeaderRow() }
                }
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp)) {
                    if (!look.band) {
                        HeaderRow()
                        if (look.headerDivider) {
                            HorizontalDivider(color = cardHairline, modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                    // One surface only. The classic look's tonal panel and the editorial look's
                    // vertical rule are gone: the panel read as a box stuck onto the card and the
                    // rule fell on the first letter of the title in RTL.
                    Box(Modifier.fillMaxWidth().padding(top = 6.dp)) { TaskRows() }
                    Digest()
                }
            }
        }
    }
    Text(
        stringResource(R.string.notification_preview_hint),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Reminder lead times offered for starred occasions; 0 keeps the reminder off. */
private val OCCASION_REMINDER_OPTIONS = listOf(0, 1, 2, 3, 7)

@Composable
private fun tierLabelRes(tier: String): Int = when (tier) {
    "official" -> R.string.settings_tier_official
    "unofficial" -> R.string.settings_tier_unofficial
    else -> R.string.settings_tier_open_source
}

/**
 * How one endpoint behaved on the last refresh. A catalog mirror that was never contacted is
 * standby, not a failure: the mirrors carry one document, so the first that answers wins.
 */
private fun sourceRoleLabelRes(source: OccasionSourceStatus): Int = when {
    !source.ok -> R.string.settings_source_failed
    source.role == OccasionSourceStatus.ROLE_STANDBY -> R.string.settings_source_standby
    source.isCatalog -> R.string.settings_source_delivered
    else -> R.string.settings_source_ok
}

@Composable
private fun occasionStatusText(state: OccasionState, numeralMode: NumeralMode): String {
    val locales = LocalConfiguration.current.locales
    val locale = if (!locales.isEmpty) locales[0] else java.util.Locale.forLanguageTag("fa")
    val stamp = state.lastUpdatedEpochMillis
    return when {
        state.isRefreshing -> stringResource(R.string.settings_occasions_updating)
        state.lastRefreshWasOffline -> stringResource(R.string.settings_occasions_offline)
        state.lastError -> stringResource(R.string.settings_occasions_failed)
        stamp != null -> stringResource(R.string.settings_occasions_updated_at, PersianDateUtils.fullDate(stamp, if (locale.language == "fa") "fa" else "en", numeralMode))
        else -> stringResource(R.string.settings_occasions_updated_never)
    }.let { TextNormalizer.formatDigits(it, numeralMode) }
}

@Composable
private fun themeLabel(mode: AppThemeMode): String = when (mode) {
    AppThemeMode.AUTO -> stringResource(R.string.theme_auto)
    AppThemeMode.GLASS_LIGHT -> stringResource(R.string.theme_glass)
    AppThemeMode.DARK -> stringResource(R.string.theme_dark)
    AppThemeMode.AMOLED -> stringResource(R.string.theme_amoled)
    AppThemeMode.DYNAMIC -> stringResource(R.string.theme_dynamic)
    AppThemeMode.OCEAN -> stringResource(R.string.theme_ocean)
    AppThemeMode.FOREST -> stringResource(R.string.theme_forest)
    AppThemeMode.SUNSET -> stringResource(R.string.theme_sunset)
    AppThemeMode.ROSE -> stringResource(R.string.theme_rose)
}

/**
 * The dot next to a theme name, in the colour that theme actually paints.
 *
 * The old dot was a hand-written table copied out of an earlier palette, so several of them no
 * longer matched the theme they named. Resolving the real palette means the dot cannot drift again.
 */
@Composable
private fun themeSwatch(mode: AppThemeMode): Color {
    if (mode == AppThemeMode.DYNAMIC) return MaterialTheme.colorScheme.primary
    val context = LocalContext.current
    // The dot is a *colour sample*, so it has to be painted on a plate it can be seen on.
    // A light theme's primary over a dark menu row is a dot that vanishes.
    val dark = MarblePalettes.isDark(mode.name, isSystemInDarkTheme())
    return remember(mode, dark, context) { Color(MarblePalettes.resolve(mode, dark, context).primary) }
}

@Composable
private fun numeralLabel(mode: NumeralMode): String = when (mode) {
    NumeralMode.PERSIAN -> stringResource(R.string.numerals_persian)
    NumeralMode.LATIN -> stringResource(R.string.numerals_latin)
    NumeralMode.ARABIC -> stringResource(R.string.numerals_arabic)
}

/**
 * Every status-bar icon style, drawn from the same generated bitmap the notification uses and
 * shown twice: at the size the status bar actually renders it, and enlarged so the digits can be
 * judged. The strip is dark because that is where the icon lives on most devices. Six looks do not
 * fit on one line, so they are laid out three per row.
 */
@Composable
private fun StatusIconStylePicker(
    selected: StatusBarIconStyle,
    numeralMode: NumeralMode,
    onSelect: (StatusBarIconStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val digits = TextNormalizer.formatDigits("28", numeralMode)
    Column(modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        StatusBarIconStyle.entries.chunked(STYLES_PER_ROW).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { style ->
                    StatusIconStyleCard(
                        style = style,
                        digits = digits,
                        context = context,
                        isSelected = style == selected,
                        onSelect = onSelect,
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(STYLES_PER_ROW - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** One status-bar look: the icon at its real size in a fake strip, then the same bitmap enlarged. */
@Composable
private fun StatusIconStyleCard(
    style: StatusBarIconStyle,
    digits: String,
    context: Context,
    isSelected: Boolean,
    onSelect: (StatusBarIconStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    val stripBitmap = remember(context, style, digits) {
        NotificationArtwork.statusBitmap(context, digits, NotificationMood.OCCASION, style, NotificationArtwork.STATUS_ICON_DP)
    }
    val bitmap = remember(context, style, digits) {
        NotificationArtwork.statusBitmap(context, digits, NotificationMood.OCCASION, style, NotificationArtwork.PREVIEW_ICON_DP)
    }
    val shape = MaterialTheme.shapes.large
    Column(
        modifier = modifier
            .clip(shape)
            .background(iosFill())
            .then(if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape) else Modifier)
            .selectable(selected = isSelected, role = Role.RadioButton) { onSelect(style) }
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // The strip previews a real status bar, which is dark on most devices — but it needs an
        // edge in the AMOLED scheme, where a black strip on a black page is invisible. The strip
        // keeps its own dark ink and gains a hairline of the surrounding outline.
        val stripInk = MarbleContrast.INK_DARK
        Surface(
            shape = RoundedCornerShape(7.dp),
            color = Color(stripInk),
            border = BorderStroke(1.dp, MarbleBoxBorder(Color(stripInk))),
        ) {
            Row(
                Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StatusIconPreview(stripBitmap, Modifier.size(17.dp), Color(MarbleContrast.INK_LIGHT))
                Box(
                    Modifier
                        .size(width = 20.dp, height = 6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(MarbleContrast.INK_LIGHT).copy(alpha = 0.45f)),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        StatusIconPreview(
            bitmap = bitmap,
            modifier = Modifier.size(44.dp),
            tint = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            statusIconStyleLabel(style),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A generated style bitmap, or the vector fallback for the styles that have no bitmap. */
@Composable
private fun StatusIconPreview(
    bitmap: android.graphics.Bitmap?,
    modifier: Modifier,
    tint: Color,
) {
    if (bitmap != null) {
        Image(bitmap = bitmap.asImageBitmap(), contentDescription = null, modifier = modifier)
    } else {
        Icon(
            painter = painterResource(NotificationArtwork.vectorIconRes(NotificationMood.OCCASION)),
            contentDescription = null,
            tint = tint,
            modifier = modifier,
        )
    }
}

@Composable
private fun statusIconStyleLabel(style: StatusBarIconStyle): String = when (style) {
    StatusBarIconStyle.NUMERAL -> stringResource(R.string.settings_status_icon_style_numeral)
    StatusBarIconStyle.FRAME -> stringResource(R.string.settings_status_icon_style_frame)
    StatusBarIconStyle.TILE -> stringResource(R.string.settings_status_icon_style_tile)
    StatusBarIconStyle.DISC -> stringResource(R.string.settings_status_icon_style_disc)
    StatusBarIconStyle.PAGE -> stringResource(R.string.settings_status_icon_style_page)
    StatusBarIconStyle.ICON_ONLY -> stringResource(R.string.settings_status_icon_style_icon)
}

/** Looks shown per row of the status-bar icon picker. */
private const val STYLES_PER_ROW = 3

private enum class QuietEdge { START, END }

/** Loaded backup status. Null millis means no automatic backup exists yet. */
private class LastBackup(val millis: Long?)

private val REMINDER_LEAD_OPTIONS = listOf(0, 5, 10, 15, 30, 60)

/**
 * The hours the morning briefing can be pinned to. A full 24-hour list is a scroll wheel nobody
 * wants in a settings sheet; the redesign's promise is "one morning briefing", so the choices are
 * the morning hours people actually read a calendar in, plus noon and the evening.
 */
private val OCCASION_HOUR_OPTIONS = listOf(6, 7, 8, 9, 10, 12, 18, 20)

@Composable
private fun leadLabel(minutes: Int, numeralMode: NumeralMode): String =
    if (minutes == 0) {
        stringResource(R.string.settings_reminder_lead_off)
    } else {
        TextNormalizer.formatDigits(stringResource(R.string.settings_reminder_lead_value, minutes), numeralMode)
    }

private fun formatMinute(minuteOfDay: Int, numeralMode: NumeralMode): String {
    val clamped = minuteOfDay.coerceIn(0, 1439)
    return TextNormalizer.formatDigits(formatClock(LocalTime.of(clamped / 60, clamped % 60)), numeralMode)
}

private fun statusStateTextRes(state: PersistentCalendarNotification.StatusIconState): Int = when (state) {
    PersistentCalendarNotification.StatusIconState.ACTIVE -> R.string.settings_status_icon_state_active
    PersistentCalendarNotification.StatusIconState.OFF -> R.string.settings_status_icon_state_off
    PersistentCalendarNotification.StatusIconState.PERMISSION_MISSING -> R.string.settings_status_icon_state_permission
    PersistentCalendarNotification.StatusIconState.BLOCKED -> R.string.settings_status_icon_state_blocked
}

@Composable
private fun countdownCalendarLabel(mode: CalendarDisplayMode): String = when (mode) {
    CalendarDisplayMode.PERSIAN -> stringResource(R.string.calendar_display_persian)
    CalendarDisplayMode.GREGORIAN -> stringResource(R.string.calendar_display_gregorian)
    CalendarDisplayMode.ISLAMIC_CIVIL -> stringResource(R.string.calendar_display_lunar)
}
