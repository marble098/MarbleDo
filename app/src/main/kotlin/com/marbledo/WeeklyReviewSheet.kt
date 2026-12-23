package com.marble098.marbledo

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import com.marbledo.core.designsystem.MarbleSpacing
import com.marbledo.core.designsystem.IosSheetBody
import com.marbledo.core.designsystem.IosSheetHeader
import com.marbledo.core.designsystem.IosProgressBar
import com.marbledo.core.designsystem.IosTextButton
import com.marbledo.core.designsystem.IosMetrics
import com.marbledo.core.designsystem.IosSeparator
import com.marbledo.core.designsystem.IosColors
import com.marbledo.core.designsystem.IosRow
import com.marbledo.core.designsystem.IosGroup
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import com.marbledo.core.designsystem.IosSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.marbledo.domain.model.AppSettings
import com.marbledo.domain.model.Task
import com.marbledo.domain.util.ReviewAdvice
import com.marbledo.domain.util.TextNormalizer
import com.marbledo.domain.util.WeeklyReviewPlanner
import com.marbledo.feature.calendar.PersianDateUtils
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WeeklyReviewSheet(
    tasks: List<Task>,
    now: Instant,
    settings: AppSettings,
    onOpenTask: (Task) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val zone = ZoneId.systemDefault()
    val review = remember(tasks, now, zone) { WeeklyReviewPlanner.review(tasks, now, zone) }
    fun digits(text: String) = TextNormalizer.formatDigits(text, settings.numeralMode)
    fun dateLabel(date: java.time.LocalDate) = PersianDateUtils.fullDate(date.atStartOfDay(zone).toInstant().toEpochMilli(), settings.languageTag, settings.numeralMode, zone)
    val title = stringResource(R.string.review_title)
    val range = "${dateLabel(review.recent.start)} – ${dateLabel(review.recent.end)}"
    val summary = digits(stringResource(R.string.review_summary, review.recent.completed, review.recent.scheduled))
    val advice = stringResource(adviceLabel(review.advice))
    val shareText = "$title\n$range\n$summary\n$advice"
    val colors = MaterialTheme.colorScheme
    IosSheet(onDismissRequest = onDismiss) {
        IosSheetHeader(
            title = title,
            subtitle = range,
            modifier = Modifier.padding(horizontal = MarbleSpacing.sm),
            leading = { IosTextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_close)) } },
        )
        IosSheetBody {
            IosGroup(footer = stringResource(R.string.review_semantics)) {
                val percent = review.recent.completionPercent
                Column(Modifier.fillMaxWidth().padding(IosMetrics.inset), verticalArrangement = Arrangement.spacedBy(MarbleSpacing.sm)) {
                    Text(summary, style = MaterialTheme.typography.titleMedium)
                    if (percent == null) {
                        Text(stringResource(R.string.review_empty), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    } else {
                        IosProgressBar(percent / 100f, color = IosColors.Green)
                        Text(digits(stringResource(R.string.review_percent, percent)), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                }
                val changePoints = review.changePercentagePoints
                IosSeparator(startInset = IosMetrics.tileSeparatorInset)
                IosRow(
                    title = if (changePoints != null) digits(stringResource(R.string.review_trend, changePoints)) else stringResource(R.string.review_no_baseline),
                    icon = if ((changePoints ?: 0) < 0) Icons.Outlined.TrendingDown else Icons.Outlined.TrendingUp,
                    iconColor = when {
                        changePoints == null -> IosColors.Gray
                        changePoints < 0 -> IosColors.Orange
                        else -> IosColors.Green
                    },
                )
                IosSeparator(startInset = IosMetrics.tileSeparatorInset)
                IosRow(
                    title = digits(stringResource(R.string.review_focus, review.recent.plannedFocusMinutes)),
                    icon = Icons.Outlined.Timer,
                    iconColor = IosColors.Indigo,
                )
            }
            IosGroup {
                review.days.forEachIndexed { index, day ->
                    if (index > 0) IosSeparator()
                    val total = day.completed + day.open
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = IosMetrics.inset, vertical = MarbleSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(MarbleSpacing.xs),
                    ) {
                        Row(Modifier.fillMaxWidth()) {
                            Text(dateLabel(day.date), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            Text(digits("${day.completed} / $total"), style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant)
                        }
                        IosProgressBar(if (total == 0) 0f else day.completed.toFloat() / total, color = IosColors.Green)
                    }
                }
            }
            val actionTask = review.overdueTasks.firstOrNull() ?: review.unscheduledTasks.firstOrNull()
                ?: if (review.advice == ReviewAdvice.REDUCE_LOAD) {
                    val today = now.atZone(zone).toLocalDate()
                    tasks.filter { task -> !task.isCompleted && !task.isArchived && task.dueAtEpochMillis?.let {
                        Instant.ofEpochMilli(it).atZone(zone).toLocalDate() in today..today.plusDays(6)
                    } == true }.minWithOrNull(compareBy<Task> { it.priority.ordinal }.thenBy { it.dueAtEpochMillis })
                } else null
            IosGroup(footer = advice) {
                Text(
                    digits(stringResource(R.string.review_next, review.nextWeekOpen, review.overdueTasks.size, review.unscheduledTasks.size)),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(IosMetrics.inset),
                )
                if (actionTask != null) {
                    IosSeparator()
                    IosRow(
                        title = stringResource(R.string.review_take_action),
                        subtitle = actionTask.title,
                        titleColor = colors.primary,
                        chevron = true,
                        onClick = { onOpenTask(actionTask); onDismiss() },
                    )
                }
                IosSeparator()
                IosRow(
                    title = stringResource(R.string.review_share),
                    titleColor = colors.primary,
                    onClick = {
                        runCatching { context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"; putExtra(Intent.EXTRA_TEXT, shareText)
                        }, null)) }
                    },
                )
            }
        }
    }
}

private fun adviceLabel(advice: ReviewAdvice): Int = when (advice) {
    ReviewAdvice.START_PLANNING -> R.string.review_advice_start
    ReviewAdvice.CLEAR_BACKLOG -> R.string.review_advice_backlog
    ReviewAdvice.SCHEDULE_UNDATED -> R.string.review_advice_undated
    ReviewAdvice.REDUCE_LOAD -> R.string.review_advice_reduce
    ReviewAdvice.KEEP_RHYTHM -> R.string.review_advice_keep
}
