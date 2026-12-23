package com.marbledo.feature.calendar

import androidx.compose.ui.text.font.FontWeight
import com.marbledo.core.designsystem.MarbleSpacing
import com.marbledo.core.designsystem.IosSheetBody
import com.marbledo.core.designsystem.IosSheetHeader
import com.marbledo.core.designsystem.IosCheckRow
import com.marbledo.core.designsystem.IosTextButton
import com.marbledo.core.designsystem.IosSeparator
import com.marbledo.core.designsystem.IosGroup
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import com.marbledo.core.designsystem.IosSheet
import androidx.compose.material3.Text
import com.marbledo.domain.model.OccasionCulture
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OccasionFilterSheet(
    category: OccasionCategory?,
    calendar: OccasionCalendar?,
    enabledCategories: Set<OccasionCategory>,
    onCategory: (OccasionCategory?) -> Unit,
    onCalendar: (OccasionCalendar?) -> Unit,
    onDismiss: () -> Unit,
    culture: OccasionCulture? = null,
    enabledCultures: Set<OccasionCulture> = OccasionCulture.all,
    onCulture: (OccasionCulture?) -> Unit = {},
) {
    IosSheet(onDismissRequest = onDismiss) {
        IosSheetHeader(
            title = stringResource(R.string.calendar_filters_title),
            modifier = Modifier.padding(horizontal = MarbleSpacing.sm),
            trailing = { IosTextButton(onClick = onDismiss) { Text(stringResource(R.string.picker_confirm), fontWeight = FontWeight.SemiBold) } },
        )
        IosSheetBody {
            FilterGroup(R.string.calendar_filters_category, OccasionCategory.entries.filter { it in enabledCategories }, category, ::categoryLabelRes, onCategory)
            FilterGroup(R.string.calendar_filters_calendar, OccasionCalendar.entries, calendar, ::calendarLabelRes, onCalendar)
            FilterGroup(R.string.culture_title, OccasionCulture.entries.filter { it in enabledCultures }, culture, ::cultureLabelRes, onCulture)
        }
    }
}

/** One filter as a block of rows with a tick; "all" is the first row and stands for no filter. */
@Composable
private fun <T> FilterGroup(title: Int, options: List<T>, selected: T?, label: (T) -> Int, onSelect: (T?) -> Unit) {
    IosGroup(header = stringResource(title)) {
        IosCheckRow(title = stringResource(R.string.calendar_filter_all), selected = selected == null, onSelect = { onSelect(null) })
        options.forEach { option ->
            IosSeparator()
            IosCheckRow(title = stringResource(label(option)), selected = selected == option, onSelect = { onSelect(option) })
        }
    }
}

internal fun calendarLabelRes(calendar: OccasionCalendar): Int = when (calendar) {
    OccasionCalendar.JALALI -> R.string.picker_calendar_persian
    OccasionCalendar.LUNAR -> R.string.picker_calendar_islamic
    OccasionCalendar.GREGORIAN -> R.string.picker_calendar_gregorian
}
