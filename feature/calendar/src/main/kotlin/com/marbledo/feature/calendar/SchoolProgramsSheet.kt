package com.marbledo.feature.calendar

import com.marbledo.core.designsystem.MarbleSpacing
import com.marbledo.core.designsystem.IosSheetHeader
import com.marbledo.core.designsystem.IosSectionFooter
import com.marbledo.core.designsystem.IosMetrics
import com.marbledo.core.designsystem.IosTextButton
import com.marbledo.core.designsystem.IosSeparator
import com.marbledo.core.designsystem.IosRow
import com.marbledo.core.designsystem.IosGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import com.marbledo.core.designsystem.IosSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SchoolProgramsSheet(
    catalog: OccasionCatalog,
    languageTag: String,
    onPlan: (OccasionPlanRequest) -> Unit,
    onDismiss: () -> Unit,
) {
    IosSheet(onDismissRequest = onDismiss) {
        IosSheetHeader(
            title = stringResource(R.string.school_programs_title),
            modifier = Modifier.padding(horizontal = MarbleSpacing.sm),
            leading = { IosTextButton(onClick = onDismiss) { Text(stringResource(R.string.calendar_close)) } },
        )
        LazyColumn(
            Modifier.fillMaxWidth().navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = MarbleSpacing.lg, vertical = MarbleSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(IosMetrics.groupGap),
        ) {
            item { IosSectionFooter(stringResource(R.string.school_programs_caveat)) }
            items(catalog.schoolPrograms, key = { it.id }) { program ->
                IosGroup {
                    Column(
                        Modifier.fillMaxWidth().padding(IosMetrics.inset),
                        verticalArrangement = Arrangement.spacedBy(MarbleSpacing.xs),
                    ) {
                        Text(program.title(languageTag), style = MaterialTheme.typography.titleMedium)
                        Text(program.note(languageTag), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    catalog.sources.filter { it.id in program.sourceIds }.forEach {
                        IosSeparator()
                        ReferenceLink(it, languageTag)
                    }
                    IosSeparator()
                    IosRow(
                        title = stringResource(R.string.school_program_draft),
                        titleColor = MaterialTheme.colorScheme.primary,
                        onClick = {
                            onPlan(OccasionPlanRequest(
                                title = program.title(languageTag), dateIso = null, asCountdown = false,
                                checklist = OccasionTemplates.checklist(PreparationTemplate.SCHOOL, languageTag),
                                description = program.note(languageTag),
                            ))
                        },
                    )
                }
            }
        }
    }
}
