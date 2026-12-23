package com.marbledo.feature.calendar

import com.marbledo.core.designsystem.IosSwitchRow
import com.marbledo.core.designsystem.IosSeparator
import com.marbledo.core.designsystem.IosGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.marbledo.domain.model.OccasionCulture

/** One persisted selection, used by the calendar, radar, exports, notifications, and widget. */
@Composable
fun OccasionCultureSelector(selectedIds: List<String>, onChange: (List<String>) -> Unit) {
    IosGroup(
        header = stringResource(R.string.culture_title),
        footer = stringResource(if (selectedIds.isEmpty()) R.string.culture_none else R.string.culture_hint),
    ) {
        OccasionCulture.entries.forEachIndexed { index, culture ->
            if (index > 0) IosSeparator()
            IosSwitchRow(
                title = stringResource(cultureLabelRes(culture)),
                checked = culture.key in selectedIds,
                onCheckedChange = { on -> onChange(if (on) selectedIds + culture.key else selectedIds - culture.key) },
            )
        }
    }
}

fun cultureLabelRes(culture: OccasionCulture): Int = when (culture) {
    OccasionCulture.IRANIAN -> R.string.culture_iranian
    OccasionCulture.GLOBAL -> R.string.culture_global
    OccasionCulture.WESTERN -> R.string.culture_western
    OccasionCulture.NORTH_AMERICA -> R.string.culture_north_america
    OccasionCulture.EUROPE -> R.string.culture_europe
    OccasionCulture.OCEANIA -> R.string.culture_oceania
}
