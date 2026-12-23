package com.marbledo.feature.calendar

import androidx.compose.foundation.layout.imePadding
import com.marbledo.core.designsystem.MarbleSpacing
import com.marbledo.core.designsystem.IosSheetBody
import com.marbledo.core.designsystem.IosSheetHeader
import com.marbledo.core.designsystem.IosSwitchRow
import com.marbledo.core.designsystem.IosButton
import com.marbledo.core.designsystem.IosMetrics
import com.marbledo.core.designsystem.IosTextButton
import com.marbledo.core.designsystem.IosSeparator
import com.marbledo.core.designsystem.IosRow
import com.marbledo.core.designsystem.IosGroup
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import com.marbledo.core.designsystem.IosSheet
import com.marbledo.core.designsystem.IosTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.marbledo.core.designsystem.LocalNumeralMode
import com.marbledo.domain.model.CalendarDisplayMode
import com.marbledo.domain.model.Task
import com.marbledo.domain.util.TextNormalizer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PreparationTimelineSheet(
    occasion: Occasion,
    epochMillis: Long,
    languageTag: String,
    tasks: List<Task>,
    holidays: Set<LocalDate>,
    thursdayClosed: Boolean,
    onCreate: (List<Task>) -> Unit,
    onDismiss: () -> Unit,
) {
    val zone = ZoneId.systemDefault()
    val eventDate = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
    val today = LocalDate.now(zone)
    val numeral = LocalNumeralMode.current
    var avoidClosed by rememberSaveable { mutableStateOf(true) }
    val suggested = remember(occasion, eventDate, today, tasks, avoidClosed, holidays, thursdayClosed, languageTag) {
        PreparationTimeline.suggest(occasion, eventDate, today, tasks, languageTag, holidays, avoidClosed, thursdayClosed)
    }
    var selected by rememberSaveable(occasion.id, eventDate.toString()) {
        mutableStateOf(suggested.filter { !it.isPast && !it.alreadyExists && it.workingDateFound }.map { it.stage.key })
    }
    var titles by rememberSaveable(occasion.id, eventDate.toString()) { mutableStateOf(suggested.map { it.title }) }
    var dateOverrides by rememberSaveable(occasion.id, eventDate.toString()) { mutableStateOf(List(4) { "" }) }
    var editingStage by rememberSaveable { mutableStateOf<Int?>(null) }
    var pickerCalendar by rememberSaveable { mutableStateOf(CalendarDisplayMode.PERSIAN) }
    val steps = suggested.mapIndexed { i, step ->
        val date = dateOverrides[i].takeIf { it.isNotBlank() }?.let(LocalDate::parse) ?: step.date
        step.copy(title = titles[i], date = date, isPast = date < today, workingDateFound = step.workingDateFound || dateOverrides[i].isNotBlank())
    }
    val chosen = steps.filter { it.stage.key in selected && !it.isPast && !it.alreadyExists && it.workingDateFound }
    val colors = MaterialTheme.colorScheme
    fun create() {
        onCreate(chosen.map { PreparationTimeline.draft(occasion, eventDate, it, languageTag, zone) })
        onDismiss()
    }
    IosSheet(onDismissRequest = onDismiss, modifier = Modifier.imePadding()) {
        IosSheetHeader(
            title = stringResource(R.string.timeline_title),
            subtitle = occasion.title(languageTag),
            modifier = Modifier.padding(horizontal = MarbleSpacing.sm),
            leading = { IosTextButton(onClick = onDismiss) { Text(stringResource(R.string.picker_cancel)) } },
        )
        IosSheetBody {
            IosGroup(footer = stringResource(R.string.timeline_hint)) {
                IosSwitchRow(
                    title = stringResource(R.string.timeline_avoid_closed),
                    checked = avoidClosed,
                    onCheckedChange = { avoidClosed = it },
                )
            }
            steps.forEachIndexed { i, step ->
                val enabled = !step.alreadyExists && !step.isPast && step.workingDateFound
                val problem = when {
                    step.alreadyExists -> R.string.timeline_duplicate
                    step.isPast -> R.string.timeline_past
                    !step.workingDateFound -> R.string.timeline_no_workday
                    else -> null
                }
                val shifted = step.date != step.originalDate && dateOverrides[i].isBlank()
                IosGroup(footer = stringResource(R.string.timeline_shifted).takeIf { shifted && problem == null }) {
                    IosSwitchRow(
                        title = stringResource(stageLabel(step.stage)),
                        checked = step.stage.key in selected && enabled,
                        enabled = enabled,
                        onCheckedChange = { selected = if (it) selected + step.stage.key else selected - step.stage.key },
                    )
                    IosSeparator()
                    IosTextField(
                        titles[i],
                        onValueChange = { value -> titles = titles.toMutableList().also { it[i] = value } },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.timeline_task_title)) },
                        isError = titles[i].isBlank(),
                        enabled = !step.alreadyExists,
                        maxLines = 3,
                    )
                    IosSeparator()
                    IosRow(
                        title = stringResource(R.string.timeline_change_date),
                        subtitle = PersianDateUtils.fullDateWithWeekday(step.date.atStartOfDay(zone).toInstant().toEpochMilli(), languageTag, numeral, zone),
                        enabled = !step.alreadyExists,
                        chevron = true,
                        onClick = { editingStage = i },
                    )
                    if (problem != null) {
                        IosSeparator()
                        Text(
                            stringResource(problem),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.error,
                            modifier = Modifier.padding(horizontal = IosMetrics.inset, vertical = MarbleSpacing.md),
                        )
                    }
                }
            }
            IosButton(
                text = TextNormalizer.formatDigits(stringResource(R.string.timeline_create, chosen.size), numeral),
                onClick = ::create,
                enabled = chosen.isNotEmpty() && chosen.all { it.title.isNotBlank() },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    editingStage?.let { i ->
        SchedulePickerDialog(stringResource(R.string.timeline_change_date), SchedulePickerMode.DATE_ONLY, steps[i].date, null,
            languageTag, numeral, true, pickerCalendar, { pickerCalendar = it },
            onConfirm = { date, _ -> dateOverrides = dateOverrides.toMutableList().also { it[i] = date.toString() }; editingStage = null },
            onDismiss = { editingStage = null }, allowAnyTime = false)
    }
}

private fun stageLabel(stage: PreparationStage): Int = when (stage) {
    PreparationStage.PLAN -> R.string.timeline_stage_plan
    PreparationStage.COORDINATE -> R.string.timeline_stage_coordinate
    PreparationStage.PREPARE -> R.string.timeline_stage_prepare
    PreparationStage.DAY -> R.string.timeline_stage_day
}
