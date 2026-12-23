@file:OptIn(ExperimentalMaterial3Api::class)

package com.marble098.marbledo

import com.marbledo.core.designsystem.IosSheetBody
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddTask
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.marbledo.core.designsystem.IosAlert
import com.marbledo.core.designsystem.IosButton
import com.marbledo.core.designsystem.IosButtonStyle
import com.marbledo.core.designsystem.IosChip
import com.marbledo.core.designsystem.IosColors
import com.marbledo.core.designsystem.IosGroup
import com.marbledo.core.designsystem.IosIconTile
import com.marbledo.core.designsystem.IosMetrics
import com.marbledo.core.designsystem.IosProgressBar
import com.marbledo.core.designsystem.IosRow
import com.marbledo.core.designsystem.IosSegmentedControl
import com.marbledo.core.designsystem.IosSeparator
import com.marbledo.core.designsystem.IosSheet
import com.marbledo.core.designsystem.IosSheetHeader
import com.marbledo.core.designsystem.IosStepper
import com.marbledo.core.designsystem.IosTextButton
import com.marbledo.core.designsystem.IosTextField
import com.marbledo.core.designsystem.LocalNumeralMode
import com.marbledo.core.designsystem.MarbleSpacing
import com.marbledo.core.designsystem.iosPositive
import com.marbledo.domain.model.AppSettings
import com.marbledo.domain.model.CalendarDisplayMode
import com.marbledo.domain.model.Check
import com.marbledo.domain.model.Debt
import com.marbledo.domain.model.NumeralMode
import com.marbledo.domain.model.Task
import com.marbledo.domain.util.FinanceAmountParser
import com.marbledo.domain.util.FinanceInsights
import com.marbledo.domain.util.FinancePayments
import com.marbledo.domain.util.TextNormalizer
import com.marbledo.feature.calendar.SchedulePickerDialog
import com.marbledo.feature.calendar.SchedulePickerMode
import com.marbledo.feature.calendar.formatCalendarDate
import com.marbledo.feature.calendar.formatScheduleSummary
import com.marbledo.feature.calendar.plusCalendarMonths
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.launch

/**
 * One record, opened: what is left, the facts that were written down, and everything that can be
 * done with it. Editing is one step further, so a tap on a row can never change an amount.
 */
@Composable
internal fun FinanceDetailSheet(
    record: FinanceRecord,
    today: LocalDate,
    zone: ZoneId,
    settings: AppSettings,
    onEdit: () -> Unit,
    onToggle: () -> Unit,
    onRecordPayment: suspend (Double) -> Unit,
    onAddTask: (Task) -> Unit,
    onDelete: suspend () -> Unit,
    onDismiss: () -> Unit,
) {
    val numeralMode = LocalNumeralMode.current
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var paymentText by rememberSaveable(record.key) { mutableStateOf("") }
    var reminderAdded by rememberSaveable(record.key) { mutableStateOf(false) }
    var confirmDelete by rememberSaveable(record.key) { mutableStateOf(false) }
    var failed by rememberSaveable(record.key) { mutableStateOf(false) }
    val payment = remember(paymentText) { FinanceAmountParser.parse(paymentText) }
    val state = FinanceInsights.dueState(record.dueAtEpochMillis, record.settled, today, zone)
    val due = record.dueDate(zone)

    @Composable
    fun money(amount: Double) = financeMoney(amount, record.currency, settings.languageTag, numeralMode)

    fun attempt(after: () -> Unit = {}, action: suspend () -> Unit) {
        failed = false
        scope.launch { runCatching { action() }.onSuccess { after() }.onFailure { failed = true } }
    }

    IosSheet(onDismissRequest = onDismiss, modifier = Modifier.imePadding()) {
        IosSheetHeader(
            title = stringResource(record.kindLabel()),
            modifier = Modifier.padding(horizontal = MarbleSpacing.sm),
            leading = { IosTextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_close)) } },
            trailing = { IosTextButton(onClick = onEdit) { Text(stringResource(R.string.finance_edit), fontWeight = FontWeight.SemiBold) } },
        )
        IosSheetBody {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = IosMetrics.inset),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(MarbleSpacing.xs),
            ) {
                IosIconTile(record.kindIcon(), record.kindColor(), size = 56.dp)
                Text(
                    record.title,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = MarbleSpacing.xs),
                )
                Text(
                    money(record.shownAmount),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (record.isReceivable && !record.settled) iosPositive() else colors.onBackground,
                    textAlign = TextAlign.Center,
                )
                Text(
                    financeDueLabel(record, today, zone, settings, numeralMode),
                    style = MaterialTheme.typography.bodyMedium,
                    color = financeStateColor(state),
                )
            }

            if (record.isPartlyPaid) {
                IosGroup(contentPadding = financeCellPadding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(
                            if (record.isReceivable) R.string.finance_received_of else R.string.finance_paid_of,
                            money(record.paidAmount),
                            money(record.amount),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    IosProgressBar((record.paidAmount / record.amount).toFloat(), color = IosColors.Green, height = 8.dp)
                }
            }

            val facts = listOfNotNull(
                due?.let {
                    R.string.finance_due_date to
                        formatScheduleSummary(it, null, settings.countdownCalendar, settings.languageTag, numeralMode, zone)
                },
                record.detail.takeIf { it.isNotBlank() }?.let { (if (record.isDebt) R.string.finance_counterparty else R.string.finance_fact_bank) to it },
                record.accountNumber.takeIf { it.isNotBlank() }?.let { R.string.finance_fact_account to TextNormalizer.formatDigits(it, numeralMode) },
                record.description.takeIf { it.isNotBlank() }?.let { R.string.finance_fact_note to it },
            )
            if (facts.isNotEmpty()) {
                IosGroup {
                    facts.forEachIndexed { index, (label, value) ->
                        if (index > 0) IosSeparator()
                        Column(Modifier.fillMaxWidth().padding(financeCellPadding), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stringResource(label), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            Text(value, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }

            if (record.isDebt && !record.settled && record.shownAmount > 0.0) {
                IosGroup(
                    header = stringResource(if (record.isReceivable) R.string.finance_record_receipt else R.string.finance_record_payment),
                ) {
                    FinanceAmountField(
                        text = paymentText,
                        onTextChange = { paymentText = it },
                        currency = record.currency,
                        numeralMode = numeralMode,
                    )
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = IosMetrics.inset).padding(bottom = MarbleSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
                    ) {
                        val half = remember(record.shownAmount) {
                            BigDecimal.valueOf(record.shownAmount)
                                .divide(BigDecimal(2), financeDecimals(record.currency), RoundingMode.DOWN).toDouble()
                        }
                        if (half > 0.0) {
                            IosChip(selected = payment == half, onClick = { paymentText = amountInputText(half) }, label = {
                                Text(stringResource(R.string.finance_payment_half))
                            })
                        }
                        IosChip(selected = payment == record.shownAmount, onClick = { paymentText = amountInputText(record.shownAmount) }, label = {
                            Text(stringResource(R.string.finance_payment_all))
                        })
                    }
                    IosSeparator()
                    IosRow(
                        title = stringResource(R.string.finance_payment_save),
                        titleColor = if (payment == null) colors.onSurfaceVariant else colors.primary,
                        enabled = payment != null,
                        onClick = {
                            payment?.let { amount -> attempt(after = { paymentText = "" }) { onRecordPayment(amount) } }
                        },
                    )
                }
            }

            if (!record.settled) {
                val taskTitle = stringResource(if (record.isReceivable) R.string.finance_task_receive else R.string.finance_task_pay, record.title)
                val taskNote = listOf(money(record.shownAmount), record.detail).filter { it.isNotBlank() }.joinToString(" · ")
                IosGroup {
                    IosRow(
                        title = stringResource(if (reminderAdded) R.string.finance_remind_added else R.string.finance_remind_task),
                        icon = Icons.Outlined.AddTask,
                        iconColor = IosColors.Blue,
                        enabled = !reminderAdded,
                        onClick = {
                            reminderAdded = true
                            // A late payment is something to do today, not a task that starts out overdue.
                            val day = due?.takeUnless { it.isBefore(today) } ?: today
                            onAddTask(
                                Task(
                                    title = taskTitle,
                                    description = taskNote,
                                    dueAtEpochMillis = day.atStartOfDay(zone).toInstant().toEpochMilli(),
                                    isAllDay = true,
                                    countdownEnabled = false,
                                ),
                            )
                        },
                    )
                }
            }

            if (failed) FinanceError(R.string.finance_save_failed)
            IosButton(
                text = stringResource(
                    when {
                        record.settled -> R.string.finance_reopen
                        record.isDebt -> R.string.finance_settle
                        else -> R.string.finance_check_clear
                    },
                ),
                onClick = onToggle,
                style = if (record.settled) IosButtonStyle.GRAY else IosButtonStyle.FILLED,
                modifier = Modifier.fillMaxWidth(),
            )
            IosGroup {
                IosRow(
                    title = stringResource(R.string.finance_delete),
                    titleColor = colors.error,
                    icon = Icons.Outlined.DeleteOutline,
                    iconColor = IosColors.Red,
                    onClick = { confirmDelete = true },
                )
            }
        }
    }

    if (confirmDelete) {
        IosAlert(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.finance_delete_title)) },
            text = { Text(listOf(record.title, stringResource(R.string.finance_delete_body)).joinToString("\n")) },
            confirmButton = {
                IosTextButton(onClick = { confirmDelete = false; attempt(after = onDismiss, action = onDelete) }) {
                    Text(stringResource(R.string.finance_delete), color = colors.error)
                }
            },
            dismissButton = { IosTextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.finance_cancel)) } },
        )
    }
}

/** The form for a new record or an old one. A new debt can be split into monthly instalments. */
@Composable
internal fun FinanceEditorSheet(
    new: FinanceNew?,
    debt: Debt?,
    check: Check?,
    settings: AppSettings,
    knownPeople: List<String>,
    onCalendarDisplaySelected: (CalendarDisplayMode) -> Unit,
    onSaveDebts: suspend (List<Debt>) -> Unit,
    onSaveCheck: suspend (Check) -> Unit,
    onDismiss: () -> Unit,
) {
    val zone = remember { ZoneId.systemDefault() }
    val numeralMode = LocalNumeralMode.current
    val calendarMode = settings.countdownCalendar
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val isDebt = new?.isDebt ?: (debt != null)
    val key = new?.name ?: debt?.let { "debt:${it.id}" } ?: "check:${check?.id}"

    var isReceivable by rememberSaveable(key) { mutableStateOf(new?.isReceivable ?: debt?.isReceivable ?: check?.isReceivable ?: false) }
    var title by rememberSaveable(key) { mutableStateOf(debt?.title ?: check?.title.orEmpty()) }
    var amountText by rememberSaveable(key) { mutableStateOf((debt?.amount ?: check?.amount)?.let(::amountInputText).orEmpty()) }
    var currency by rememberSaveable(key) { mutableStateOf(debt?.currency ?: check?.currency ?: "IRT") }
    var detail by rememberSaveable(key) { mutableStateOf(debt?.creditor ?: check?.bankName.orEmpty()) }
    var accountNumber by rememberSaveable(key) { mutableStateOf(check?.accountNumber.orEmpty()) }
    var description by rememberSaveable(key) { mutableStateOf(debt?.description ?: check?.description.orEmpty()) }
    var dueDateIso by rememberSaveable(key) {
        mutableStateOf((debt?.dueAtEpochMillis ?: check?.dueAtEpochMillis)?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate().toString() })
    }
    var installments by rememberSaveable(key) { mutableIntStateOf(1) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var showSaveError by rememberSaveable { mutableStateOf(false) }

    val currencies = remember(debt, check) {
        // Toman is the only Iranian currency: legacy Rial records arrive already folded into Toman.
        (listOf("IRT", "USD", "EUR") + listOfNotNull(debt?.currency ?: check?.currency)).distinct()
    }
    val amount = remember(amountText) { FinanceAmountParser.parse(amountText) }
    val dueDate = remember(dueDateIso) { dueDateIso?.let(LocalDate::parse) }
    // Without a first date there is nothing to count the months from, so the plan is one payment.
    val payments = if (new != null && isDebt && dueDate != null) installments else 1
    val canSave = title.isNotBlank() && amount != null && !isSaving
    val installmentTitles = (1..payments).map { index ->
        TextNormalizer.formatDigits(
            stringResource(R.string.finance_installment_title, title.trim(), index.toString(), payments.toString()),
            numeralMode,
        )
    }

    fun save() {
        val total = amount ?: return
        if (!canSave) return
        isSaving = true
        showSaveError = false
        val now = System.currentTimeMillis()
        fun millis(date: LocalDate?) = date?.atStartOfDay(zone)?.toInstant()?.toEpochMilli()
        scope.launch {
            runCatching {
                if (!isDebt) {
                    onSaveCheck(
                        (check ?: Check(title = title.trim(), createdAtEpochMillis = now)).copy(
                            title = title.trim(), amount = total, currency = currency, dueAtEpochMillis = millis(dueDate),
                            bankName = detail.trim(), accountNumber = accountNumber.trim(), description = description.trim(),
                            isReceivable = isReceivable, updatedAtEpochMillis = now,
                        ),
                    )
                } else {
                    // A copy, not a new record: whatever this form does not show stays as it was.
                    val edited = (debt ?: Debt(title = title.trim(), createdAtEpochMillis = now)).copy(
                        title = title.trim(), amount = total, currency = currency, dueAtEpochMillis = millis(dueDate),
                        creditor = detail.trim(), description = description.trim(), isReceivable = isReceivable, updatedAtEpochMillis = now,
                    )
                    val parts = if (payments > 1 && dueDate != null) {
                        val dates = FinancePayments.monthlyDates(dueDate, payments) { date, months -> plusCalendarMonths(date, months, calendarMode, zone) }
                        FinancePayments.split(total, payments, financeDecimals(currency)).mapIndexed { index, part ->
                            edited.copy(title = installmentTitles[index], amount = part, dueAtEpochMillis = millis(dates[index]))
                        }
                    } else {
                        listOf(FinancePayments.reconcile(edited))
                    }
                    onSaveDebts(parts)
                }
            }.onSuccess { onDismiss() }.onFailure {
                isSaving = false
                showSaveError = true
            }
        }
    }

    IosSheet(onDismissRequest = onDismiss, modifier = Modifier.imePadding()) {
        IosSheetHeader(
            title = stringResource(
                new?.label ?: if (isDebt) R.string.finance_edit_debt else R.string.finance_edit_check,
            ),
            modifier = Modifier.padding(horizontal = MarbleSpacing.sm),
            leading = { IosTextButton(onClick = onDismiss, enabled = !isSaving) { Text(stringResource(R.string.finance_cancel)) } },
            trailing = {
                IosTextButton(onClick = ::save, enabled = canSave) {
                    Text(stringResource(if (isSaving) R.string.finance_saving else R.string.finance_save_short), fontWeight = FontWeight.SemiBold)
                }
            },
        )
        IosSheetBody {
            if (showSaveError) FinanceError(R.string.finance_save_failed)
            if (new == null) {
                IosSegmentedControl(
                    options = if (isDebt) {
                        listOf(stringResource(R.string.finance_new_debt_owed), stringResource(R.string.finance_new_debt_lent))
                    } else {
                        listOf(stringResource(R.string.finance_new_check_written), stringResource(R.string.finance_new_check_received))
                    },
                    selectedIndex = if (isReceivable) 1 else 0,
                    onSelect = { isReceivable = it == 1 },
                )
            }
            IosGroup {
                FinanceField(title, { title = it.take(80) }, R.string.finance_title_label)
                IosSeparator()
                FinanceAmountField(amountText, { amountText = it }, currency, numeralMode)
            }
            IosSegmentedControl(
                options = currencies.map { code -> financeCurrencyRes(code)?.let { stringResource(it) } ?: code },
                selectedIndex = currencies.indexOf(currency),
                onSelect = { currency = currencies[it] },
            )
            IosGroup {
                IosRow(
                    title = stringResource(R.string.finance_due_date),
                    subtitle = dueDate?.let { formatScheduleSummary(it, null, calendarMode, settings.languageTag, numeralMode, zone) }
                        ?: stringResource(R.string.finance_due_not_set),
                    icon = Icons.Outlined.Event,
                    iconColor = IosColors.Red,
                    chevron = true,
                    onClick = { showDatePicker = true },
                )
                if (new != null && isDebt) {
                    IosSeparator(startInset = IosMetrics.tileSeparatorInset)
                    IosRow(
                        title = stringResource(R.string.finance_installments),
                        subtitle = if (payments == 1) {
                            stringResource(R.string.finance_installments_off)
                        } else {
                            TextNormalizer.formatDigits(stringResource(R.string.finance_installments_count, payments.toString()), numeralMode)
                        },
                        icon = Icons.Outlined.EventRepeat,
                        iconColor = IosColors.Indigo,
                        trailing = {
                            IosStepper(
                                value = payments,
                                onValueChange = { installments = it },
                                range = if (dueDate == null) 1..1 else 1..FinancePayments.MAX_INSTALLMENTS,
                                decreaseLabel = stringResource(R.string.finance_decrease),
                                increaseLabel = stringResource(R.string.finance_increase),
                            )
                        },
                    )
                    val note = when {
                        dueDate == null -> stringResource(R.string.finance_installments_need_date)
                        payments > 1 && amount != null -> stringResource(
                            R.string.finance_installments_preview,
                            TextNormalizer.formatDigits(payments.toString(), numeralMode),
                            financeMoney(
                                FinancePayments.split(amount, payments, financeDecimals(currency)).first(),
                                currency, settings.languageTag, numeralMode,
                            ),
                            formatCalendarDate(
                                plusCalendarMonths(dueDate, payments - 1, calendarMode, zone),
                                calendarMode, settings.languageTag, numeralMode, zone,
                            ),
                        )
                        else -> null
                    }
                    if (note != null) {
                        Text(
                            note,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(start = IosMetrics.inset, end = IosMetrics.inset, bottom = 12.dp),
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(MarbleSpacing.sm)) {
                IosGroup {
                    FinanceField(detail, { detail = it.take(80) }, if (isDebt) R.string.finance_counterparty else R.string.finance_bank_name)
                    if (!isDebt) {
                        IosSeparator()
                        FinanceField(accountNumber, { accountNumber = it.take(40) }, R.string.finance_account_number)
                    }
                    IosSeparator()
                    FinanceField(description, { description = it.take(280) }, R.string.finance_description, singleLine = false)
                }
                // The same spelling of a name keeps one person's records together.
                if (isDebt && detail.isBlank() && knownPeople.isNotEmpty()) {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(MarbleSpacing.sm),
                    ) {
                        knownPeople.forEach { name -> IosChip(selected = false, onClick = { detail = name }, label = { Text(name) }) }
                    }
                }
            }
            Text(
                stringResource(R.string.finance_local_storage_note),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = IosMetrics.inset),
            )
        }
    }

    if (showDatePicker) {
        SchedulePickerDialog(
            title = stringResource(R.string.finance_due_date),
            mode = SchedulePickerMode.DATE_ONLY,
            initialDate = dueDate,
            initialTime = null,
            languageTag = settings.languageTag,
            numeralMode = numeralMode,
            weekStartsSaturday = settings.weekStartsSaturday,
            calendarMode = calendarMode,
            onCalendarModeChange = onCalendarDisplaySelected,
            onConfirm = { selected, _ -> dueDateIso = selected.toString(); showDatePicker = false },
            onClear = { dueDateIso = null; showDatePicker = false },
            onDismiss = { showDatePicker = false },
            allowAnyTime = false,
        )
    }
}

/** A text field that is one cell of a group: no block of its own, the group already is one. */
@Composable
private fun FinanceField(value: String, onValueChange: (String) -> Unit, label: Int, singleLine: Boolean = true) {
    IosTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(label)) },
        singleLine = singleLine,
        maxLines = if (singleLine) 1 else 4,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = if (singleLine) ImeAction.Next else ImeAction.Default,
        ),
        shape = RectangleShape,
        containerColor = Color.Transparent,
    )
}

@Composable
private fun FinanceAmountField(text: String, onTextChange: (String) -> Unit, currency: String, numeralMode: NumeralMode) {
    val invalid = text.isNotBlank() && FinanceAmountParser.parse(text) == null
    IosTextField(
        value = text,
        onValueChange = { typed -> onTextChange(typed.take(24).filter { it.isDigit() || it in ".,٬٫'’ " }) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.finance_amount_label)) },
        suffix = { Text(financeCurrencyRes(currency)?.let { stringResource(it) } ?: currency) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
        // The typed number is grouped three digits at a time while the field keeps the raw text the
        // parser reads, so the caret never lies.
        visualTransformation = remember(numeralMode) { FinanceAmountGroupingTransformation(numeralMode) },
        isError = invalid,
        supportingText = if (invalid) ({ Text(stringResource(R.string.finance_invalid_amount)) }) else null,
        shape = RectangleShape,
        containerColor = Color.Transparent,
    )
}

@Composable
private fun FinanceError(message: Int) {
    Text(
        stringResource(message),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.padding(horizontal = IosMetrics.inset),
    )
}

private val financeCellPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp)

private fun amountInputText(amount: Double): String = BigDecimal.valueOf(amount).stripTrailingZeros().toPlainString()

/**
 * Shows a typed amount the way banking apps do — one grouping mark every three digits of the
 * integer part, counted from the left — while the field keeps the raw text the parser reads,
 * so editing and the caret keep working.
 */
private class FinanceAmountGroupingTransformation(
    private val numeralMode: NumeralMode,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val display = FinanceAmountParser.groupedDisplay(text.text, numeralMode)
        return TransformedText(
            text = AnnotatedString(display.text),
            offsetMapping = object : OffsetMapping {
                override fun originalToTransformed(offset: Int): Int =
                    display.boundary.getOrElse(offset) { display.text.length }

                override fun transformedToOriginal(offset: Int): Int {
                    var low = 0
                    var high = display.boundary.size - 1
                    while (low < high) {
                        val mid = (low + high + 1) ushr 1
                        if (display.boundary[mid] <= offset) low = mid else high = mid - 1
                    }
                    return low
                }
            },
        )
    }
}
