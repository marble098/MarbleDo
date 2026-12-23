package com.marbledo.feature.calendar

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.contentDescription
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import com.marbledo.core.designsystem.IosIconButton
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.outlined.Timer
import com.marbledo.core.designsystem.iosPositive
import com.marbledo.core.designsystem.MarbleSpacing
import com.marbledo.core.designsystem.IosSheetBody
import com.marbledo.core.designsystem.IosSheetHeader
import com.marbledo.core.designsystem.IosIconTile
import com.marbledo.core.designsystem.IosMetrics
import com.marbledo.core.designsystem.IosTextButton
import com.marbledo.core.designsystem.IosSeparator
import com.marbledo.core.designsystem.IosColors
import com.marbledo.core.designsystem.IosRow
import com.marbledo.core.designsystem.IosGroup
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import com.marbledo.core.designsystem.IosChip
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import com.marbledo.domain.util.TextNormalizer
import java.time.LocalDate
import com.marbledo.domain.model.Task
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AddTask
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.marbledo.core.designsystem.IosSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.marbledo.core.designsystem.LocalNumeralMode

/** The lead times on offer, in days. */
private val LEAD_DAYS = listOf(0, 1, 3, 7, 14, 30)

/**
 * Turns an occasion into something actionable in one tap: a preparation task, a task on the day
 * itself, a live countdown, or a favourite that later drives the pre-occasion reminder.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OccasionPlanSheet(
    occasion: Occasion,
    epochMillis: Long,
    languageTag: String,
    isFavorite: Boolean,
    prepDays: Int,
    onPlan: (OccasionPlanRequest) -> Unit,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit,
    references: List<CatalogReference> = emptyList(),
    educationModeEnabled: Boolean = false,
    tasks: List<Task> = emptyList(),
    holidays: Set<LocalDate> = emptySet(),
    thursdayClosed: Boolean = false,
    onCreatePreparation: (List<Task>) -> Unit = {},
) {
    // The usual lead time, unless the occasion is nearer than that: then the longest one that still fits,
    // so the sheet does not open on a warning.
    var days by rememberSaveable(occasion.id) {
        val usual = prepDays.coerceIn(0, 30)
        val left = ChronoUnit.DAYS.between(LocalDate.now(), Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate())
        mutableIntStateOf(if (left < 0 || usual <= left) usual else LEAD_DAYS.last { it <= left })
    }
    var template by rememberSaveable(occasion.id) { mutableStateOf(PreparationTemplate.SIMPLE) }
    var showTimeline by rememberSaveable(occasion.id) { mutableStateOf(false) }
    if (showTimeline) {
        PreparationTimelineSheet(occasion, epochMillis, languageTag, tasks, holidays, thursdayClosed,
            onCreate = onCreatePreparation, onDismiss = { showTimeline = false; onDismiss() })
        return
    }
    val numeralMode = LocalNumeralMode.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    val zone = java.time.ZoneId.systemDefault()
    val eventDate = java.time.Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
    IosSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        IosSheetHeader(
            title = stringResource(categoryLabelRes(occasion.category)),
            modifier = Modifier.padding(horizontal = MarbleSpacing.sm),
            leading = { IosTextButton(onClick = onDismiss) { Text(stringResource(R.string.calendar_close)) } },
            trailing = {
                IosIconButton(onClick = onToggleFavorite) {
                    Icon(
                        if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = stringResource(if (isFavorite) R.string.calendar_favorite_remove else R.string.calendar_favorite_add),
                        tint = if (isFavorite) IosColors.Yellow else colors.primary,
                    )
                }
            },
        )
        IosSheetBody {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(MarbleSpacing.xs),
            ) {
                IosIconTile(occasionIcon(occasion.category), occasionTile(occasion.category, occasion.isHoliday), size = 56.dp)
                Text(
                    occasion.title(languageTag),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = MarbleSpacing.xs),
                )
                Text(
                    PersianDateUtils.fullDateWithWeekday(epochMillis, languageTag, numeralMode),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                if (OccasionIntelligence.isPlanned(occasion, eventDate, tasks, zone)) {
                    Text(stringResource(R.string.radar_planned), style = MaterialTheme.typography.bodyMedium, color = iosPositive())
                }
            }

            IosGroup(footer = stringResource(R.string.calendar_plan_hint)) {
                PlanAction(
                    icon = Icons.Outlined.EventAvailable,
                    color = IosColors.Blue,
                    title = stringResource(R.string.calendar_plan_task_on_day),
                    subtitle = null,
                    onClick = { onPlan(OccasionPlanner.planRequest(occasion, epochMillis, languageTag)) },
                )
                IosSeparator(startInset = IosMetrics.tileSeparatorInset)
                PlanAction(
                    icon = Icons.Outlined.Timer,
                    color = IosColors.Orange,
                    title = stringResource(R.string.calendar_plan_countdown),
                    subtitle = stringResource(R.string.calendar_plan_countdown_hint),
                    onClick = {
                        onPlan(OccasionPlanner.planRequest(occasion, epochMillis, languageTag, asCountdown = true))
                    },
                )
                IosSeparator(startInset = IosMetrics.tileSeparatorInset)
                PlanAction(
                    icon = Icons.Outlined.Checklist,
                    color = IosColors.Green,
                    title = stringResource(R.string.timeline_title),
                    subtitle = stringResource(R.string.timeline_short_hint),
                    onClick = { showTimeline = true },
                )
            }

            val prepRequest = OccasionPlanner.planRequest(occasion, epochMillis, languageTag, daysBefore = days)
            val isLate = prepRequest.dateIso?.let { LocalDate.parse(it) < LocalDate.now() } == true
            IosGroup(header = stringResource(R.string.calendar_prepare_lead)) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
                    contentPadding = PaddingValues(horizontal = IosMetrics.inset, vertical = MarbleSpacing.md),
                ) {
                    items(LEAD_DAYS) { lead ->
                        IosChip(selected = days == lead, onClick = { days = lead }, label = {
                            Text(
                                if (lead == 0) stringResource(R.string.calendar_prepare_same_day)
                                else TextNormalizer.formatDigits(pluralStringResource(R.plurals.calendar_prepare_days, lead, lead), numeralMode),
                            )
                        })
                    }
                }
                if (isLate) {
                    Text(
                        stringResource(R.string.calendar_plan_past_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.error,
                        modifier = Modifier.padding(horizontal = IosMetrics.inset).padding(bottom = MarbleSpacing.md),
                    )
                }
                IosSeparator()
                PlanAction(
                    icon = Icons.Outlined.Alarm,
                    color = IosColors.Red,
                    title = if (days == 0) stringResource(R.string.calendar_plan_prepare_same_day)
                    else TextNormalizer.formatDigits(pluralStringResource(R.plurals.calendar_plan_prepare, days, days), numeralMode),
                    subtitle = stringResource(R.string.calendar_plan_prepare_hint),
                    onClick = {
                        onPlan(OccasionPlanner.planRequest(occasion, epochMillis, languageTag, daysBefore = days))
                    },
                )
            }

            IosGroup(header = stringResource(R.string.calendar_template_title)) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
                    contentPadding = PaddingValues(horizontal = IosMetrics.inset, vertical = MarbleSpacing.md),
                ) {
                    items(PreparationTemplate.entries.filter { educationModeEnabled || it != PreparationTemplate.SCHOOL }) { option ->
                        IosChip(selected = template == option, onClick = { template = option },
                            label = { Text(stringResource(templateLabelRes(option))) })
                    }
                }
                Column(
                    Modifier.padding(horizontal = IosMetrics.inset).padding(bottom = MarbleSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(MarbleSpacing.xs),
                ) {
                    OccasionTemplates.checklist(template, languageTag).forEach { step ->
                        Text("• $step", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                }
                IosSeparator()
                PlanAction(
                    icon = Icons.Outlined.AddTask,
                    color = IosColors.Indigo,
                    title = stringResource(R.string.calendar_template_use),
                    subtitle = stringResource(R.string.calendar_template_hint),
                    onClick = {
                        onPlan(prepRequest.copy(
                            checklist = OccasionTemplates.checklist(template, languageTag),
                            description = occasion.note(languageTag),
                        ))
                    },
                )
            }

            val facts = listOfNotNull(
                occasion.note(languageTag).takeIf { it.isNotBlank() },
                stringResource(evidenceLabelRes(occasion.evidence)),
                occasion.cultures.map { stringResource(cultureLabelRes(it)) }.joinToString(" · ").takeIf { it.isNotBlank() },
                TextNormalizer.formatDigits(stringResource(R.string.calendar_window_days, occasion.durationDays), numeralMode)
                    .takeIf { occasion.durationDays > 1 },
                stringResource(R.string.occasion_calculated_date).takeIf { occasion.dateRule != OccasionDateRule.FIXED },
                stringResource(R.string.catalog_lunar_caveat).takeIf { occasion.calendar == OccasionCalendar.LUNAR },
            )
            IosGroup(header = stringResource(R.string.calendar_plan_about)) {
                facts.forEachIndexed { index, fact ->
                    if (index > 0) IosSeparator()
                    Text(
                        fact,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = IosMetrics.inset, vertical = MarbleSpacing.md),
                    )
                }
            }

            if (references.isNotEmpty()) {
                IosGroup(header = stringResource(R.string.catalog_references)) {
                    references.forEachIndexed { index, reference ->
                        if (index > 0) IosSeparator()
                        ReferenceLink(reference, languageTag)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanAction(
    icon: ImageVector,
    color: Color,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
) = IosRow(title = title, subtitle = subtitle, icon = icon, iconColor = color, chevron = true, onClick = onClick)

private fun templateLabelRes(template: PreparationTemplate): Int = when (template) {
    PreparationTemplate.SIMPLE -> R.string.calendar_template_simple
    PreparationTemplate.FAMILY -> R.string.calendar_template_family
    PreparationTemplate.CULTURAL -> R.string.calendar_template_cultural
    PreparationTemplate.SCHOOL -> R.string.calendar_template_school
}
