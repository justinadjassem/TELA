package com.tela.app.feature.team

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.tela.app.auth.PhoneRules
import com.tela.app.data.Apprenticeship
import com.tela.app.data.ExamResult
import com.tela.app.data.FeeItem
import com.tela.app.data.Format
import com.tela.app.data.repository.ApprenticeshipRepository
import com.tela.app.feature.order.CheckCircle
import com.tela.app.photos.LocalPhoto
import com.tela.app.resources.Res
import com.tela.app.resources.*
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.BottomSheet
import com.tela.app.ui.ChoiceChip
import com.tela.app.ui.CollapsibleHeader
import com.tela.app.ui.DateWheel
import com.tela.app.ui.Hairline
import com.tela.app.ui.LabeledField
import com.tela.app.ui.LineTextField
import com.tela.app.ui.LinkButton
import com.tela.app.ui.PageScaffold
import com.tela.app.ui.PhoneTextField
import com.tela.app.ui.PrimaryButton
import com.tela.app.ui.TelaIcon
import com.tela.app.ui.TelaIcons
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

// ---------------------------------------------------------------- Modification du contrat

/** Dates du contrat qui se choisissent à la roue. */
enum class ContractDate { Signed, Start, Extended, Exam, RegistrationDue, TrainingDue }

data class ContractState(
    val contract: Apprenticeship? = null,
    val durationInput: String = "",
    val thanksInput: String = "",
    val registrationInput: String = "",
    val trainingInput: String = "",
    val guardianPhoneDigits: String = "",
    val picking: ContractDate? = null,
    val saved: Boolean = false,
)

class ContractViewModel(memberId: String, private val apprenticeships: ApprenticeshipRepository) : ViewModel() {
    private val _state = MutableStateFlow(ContractState())
    val state: StateFlow<ContractState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val a = apprenticeships.observe(memberId).filterNotNull().first()
            _state.value = ContractState(
                contract = a,
                durationInput = a.durationMonths.takeIf { it > 0 }?.toString().orEmpty(),
                thanksInput = a.thanksMonths.takeIf { it > 0 }?.toString().orEmpty(),
                registrationInput = a.registrationFee.takeIf { it > 0 }?.toString().orEmpty(),
                trainingInput = a.trainingFee.takeIf { it > 0 }?.toString().orEmpty(),
                guardianPhoneDigits = PhoneRules.nationalDigits(a.guardianPhone),
            )
        }
    }

    fun update(change: (ContractState) -> ContractState) = _state.update(change)

    fun updateContract(change: (Apprenticeship) -> Apprenticeship) = _state.update { s -> s.copy(contract = s.contract?.let(change)) }

    fun setDate(field: ContractDate, date: LocalDate?) = updateContract { a ->
        when (field) {
            ContractDate.Signed -> a.copy(signedOn = date)
            ContractDate.Start -> a.copy(startDate = date)
            ContractDate.Extended -> a.copy(extendedEndDate = date)
            ContractDate.Exam -> a.copy(examDate = date)
            ContractDate.RegistrationDue -> a.copy(registrationDue = date)
            ContractDate.TrainingDue -> a.copy(trainingDue = date)
        }
    }

    // Saisies une par une (interface iPhone : pas de copie de données Kotlin depuis Swift).
    fun setDuration(text: String) = update { it.copy(durationInput = digits(text, 3)) }
    fun setThanks(text: String) = update { it.copy(thanksInput = digits(text, 3)) }
    fun setRegistration(text: String) = update { it.copy(registrationInput = digits(text, 9)) }
    fun setTraining(text: String) = update { it.copy(trainingInput = digits(text, 9)) }
    fun setGuardianPhone(text: String) = update { it.copy(guardianPhoneDigits = digits(text, PhoneRules.NATIONAL_LENGTH)) }
    fun setConditions(text: String) = updateContract { it.copy(conditions = text.take(500)) }
    fun setGuardianName(text: String) = updateContract { it.copy(guardianName = text.take(60)) }
    fun setGuardianRelation(text: String) = updateContract { it.copy(guardianRelation = text.take(40)) }

    fun save() {
        val s = _state.value
        val a = s.contract ?: return
        apprenticeships.save(
            a.copy(
                durationMonths = s.durationInput.toIntOrNull() ?: 0,
                thanksMonths = s.thanksInput.toIntOrNull() ?: 0,
                registrationFee = s.registrationInput.toLongOrNull() ?: 0,
                trainingFee = s.trainingInput.toLongOrNull() ?: 0,
                guardianPhone = if (s.guardianPhoneDigits.isEmpty()) "" else PhoneRules.international(s.guardianPhoneDigits),
                conditions = a.conditions.trim(),
                guardianName = a.guardianName.trim(),
                guardianRelation = a.guardianRelation.trim(),
            )
        )
        _state.update { it.copy(saved = true) }
    }
}

private fun digits(value: String, max: Int) = value.filter(Char::isDigit).take(max)

private fun dateOf(a: Apprenticeship, field: ContractDate): LocalDate? = when (field) {
    ContractDate.Signed -> a.signedOn
    ContractDate.Start -> a.startDate
    ContractDate.Extended -> a.extendedEndDate
    ContractDate.Exam -> a.examDate
    ContractDate.RegistrationDue -> a.registrationDue
    ContractDate.TrainingDue -> a.trainingDue
}

@Composable
fun ContractScreen(viewModel: ContractViewModel, memberName: String, onDone: () -> Unit, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) { if (state.saved) onDone() }
    val a = state.contract ?: return
    val type = TelaTheme.typography
    Box(Modifier.fillMaxSize()) {
        PageScaffold(
            title = stringResource(Res.string.contract_title),
            onBack = onBack,
            breadcrumb = listOf(memberName),
            bottomAction = { PrimaryButton(stringResource(Res.string.action_save), viewModel::save) },
        ) {
            FormLabel(stringResource(Res.string.contract_dates))
            DateRow(stringResource(Res.string.contract_signed_on), a.signedOn) { viewModel.update { it.copy(picking = ContractDate.Signed) } }
            DateRow(stringResource(Res.string.contract_start), a.startDate) { viewModel.update { it.copy(picking = ContractDate.Start) } }
            NumberField(stringResource(Res.string.contract_duration), state.durationInput) { v -> viewModel.update { it.copy(durationInput = digits(v, 3)) } }
            DateRow(stringResource(Res.string.contract_extended), a.extendedEndDate, stringResource(Res.string.contract_extended_none)) {
                viewModel.update { it.copy(picking = ContractDate.Extended) }
            }
            NumberField(stringResource(Res.string.contract_thanks), state.thanksInput) { v -> viewModel.update { it.copy(thanksInput = digits(v, 3)) } }
            DateRow(stringResource(Res.string.contract_exam), a.examDate) { viewModel.update { it.copy(picking = ContractDate.Exam) } }

            FormLabel(stringResource(Res.string.contract_fees))
            NumberField(stringResource(Res.string.contract_registration_fee), state.registrationInput) { v -> viewModel.update { it.copy(registrationInput = digits(v, 9)) } }
            DateRow(stringResource(Res.string.contract_registration_due), a.registrationDue) { viewModel.update { it.copy(picking = ContractDate.RegistrationDue) } }
            NumberField(stringResource(Res.string.contract_training_fee), state.trainingInput) { v -> viewModel.update { it.copy(trainingInput = digits(v, 9)) } }
            DateRow(stringResource(Res.string.contract_training_due), a.trainingDue) { viewModel.update { it.copy(picking = ContractDate.TrainingDue) } }

            FormLabel(stringResource(Res.string.app_conditions))
            LineTextField(
                value = a.conditions,
                onValueChange = { v -> viewModel.updateContract { it.copy(conditions = v.take(500)) } },
                placeholder = stringResource(Res.string.contract_conditions_placeholder),
                textStyle = type.body15,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )

            FormLabel(stringResource(Res.string.contract_guardian))
            LabeledField(stringResource(Res.string.contract_guardian_name)) {
                LineTextField(
                    value = a.guardianName,
                    onValueChange = { v -> viewModel.updateContract { it.copy(guardianName = v.take(60)) } },
                    placeholder = "",
                    textStyle = type.body15,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                )
            }
            Spacer(Modifier.height(12.dp))
            LabeledField(stringResource(Res.string.new_client_phone_label)) {
                PhoneTextField(state.guardianPhoneDigits, { v -> viewModel.update { it.copy(guardianPhoneDigits = v) } }, stringResource(Res.string.details_phone_placeholder), imeAction = ImeAction.Next)
            }
            Spacer(Modifier.height(12.dp))
            LabeledField(stringResource(Res.string.contract_guardian_relation)) {
                LineTextField(
                    value = a.guardianRelation,
                    onValueChange = { v -> viewModel.updateContract { it.copy(guardianRelation = v.take(40)) } },
                    placeholder = stringResource(Res.string.contract_guardian_relation_placeholder),
                    textStyle = type.body15,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                )
            }
        }
        state.picking?.let { field ->
            val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
            val current = dateOf(a, field) ?: today
            // Les dates passées (signature, entrée) restent choisissables : la roue part de 3 ans avant.
            val from = LocalDate(today.year - 3, 1, 1)
            BottomSheet(stringResource(Res.string.contract_pick_date), onDismiss = { viewModel.update { it.copy(picking = null) } }) {
                DateWheel(selected = current, onSelect = { viewModel.setDate(field, it) }, from = from, days = 365 * 8)
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    LinkButton(stringResource(Res.string.contract_no_date), {
                        viewModel.setDate(field, null)
                        viewModel.update { it.copy(picking = null) }
                    })
                    PrimaryButton(stringResource(Res.string.action_ok), { viewModel.update { it.copy(picking = null) } })
                }
            }
        }
    }
}

@Composable
private fun FormLabel(text: String) {
    BasicText(text, modifier = Modifier.padding(top = 20.dp, bottom = 4.dp), style = TelaTheme.typography.body15Medium.copy(color = TelaTheme.colors.textPrimary))
    Hairline()
}

@Composable
private fun DateRow(label: String, date: LocalDate?, emptyLabel: String? = null, onClick: () -> Unit) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)) {
        Row(Modifier.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText(label, modifier = Modifier.weight(1f), style = type.body15.copy(color = colors.textSecondary))
            val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
            BasicText(
                date?.let { Format.dayDateWithYear(it, today) } ?: emptyLabel ?: stringResource(Res.string.contract_pick_date),
                style = type.body15Medium.copy(color = if (date == null) colors.textTertiary else colors.textPrimary),
            )
            Spacer(Modifier.size(6.dp))
            TelaIcon(TelaIcons.ChevronRight, colors.textTertiary)
        }
        Hairline()
    }
}

@Composable
private fun NumberField(label: String, value: String, onChange: (String) -> Unit) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Column {
        Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText(label, modifier = Modifier.weight(1f), style = type.body15.copy(color = colors.textSecondary))
            LineTextField(
                value = value,
                onValueChange = onChange,
                placeholder = "—",
                modifier = Modifier.size(width = 130.dp, height = 48.dp),
                textStyle = type.body17Medium,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
            )
        }
        Hairline()
    }
}

// ---------------------------------------------------------------- Sections de la fiche d'un apprenti

private fun daysProgress(from: LocalDate?, to: LocalDate?, today: LocalDate): Float {
    if (from == null || to == null) return 0f
    val total = from.daysUntil(to).coerceAtLeast(1)
    return (from.daysUntil(today).toFloat() / total).coerceIn(0f, 1f)
}

/** Frise « Apprentissage → Examen → Remerciement » : où en est l'apprenti. */
@Composable
internal fun ApprenticeTimeline(a: Apprenticeship, today: LocalDate) {
    val training = daysProgress(a.startDate, a.endDate, today)
    val thanks = daysProgress(a.endDate, a.thanksEndDate, today)
    val examDone = a.examResult != ExamResult.Pending || (a.examDate != null && a.examDate < today)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Segment(Modifier.weight(3f), training, stringResource(Res.string.app_timeline_training), a.endDate?.let { Format.dateWithYear(it, today) })
        Segment(Modifier.weight(1f), if (examDone) 1f else 0f, stringResource(Res.string.app_timeline_exam), a.examDate?.let { Format.dateWithYear(it, today) })
        Segment(Modifier.weight(2f), thanks, stringResource(Res.string.app_timeline_thanks), a.thanksEndDate?.let { Format.dateWithYear(it, today) })
    }
}

@Composable
private fun Segment(modifier: Modifier, progress: Float, label: String, until: String?) {
    val colors = TelaTheme.colors
    Column(modifier) {
        Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(colors.track)) {
            Box(Modifier.fillMaxWidth(progress).height(4.dp).clip(CircleShape).background(if (progress >= 1f) colors.inverse else colors.accent))
        }
        BasicText(label, modifier = Modifier.padding(top = 6.dp), maxLines = 1, style = TelaTheme.typography.label12Strong.copy(color = colors.textPrimary))
        if (until != null) BasicText(until, maxLines = 1, style = TelaTheme.typography.label12.copy(color = colors.textSecondary))
    }
}

@Composable
internal fun InfoLine(label: String, value: String) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.Top) {
        BasicText(label, modifier = Modifier.weight(1f), style = type.body15.copy(color = colors.textSecondary))
        BasicText(value, style = type.body15.copy(color = colors.textPrimary))
    }
}

@Composable
internal fun ApprenticeSections(state: MemberState, viewModel: MemberViewModel, onEditContract: () -> Unit) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val a = state.apprenticeship
    if (a == null) {
        BasicText(stringResource(Res.string.app_no_contract), style = type.body15.copy(color = colors.textSecondary))
        Spacer(Modifier.height(10.dp))
        PrimaryButton(stringResource(Res.string.app_create_contract), viewModel::createApprenticeship)
        return
    }
    val toSet = stringResource(Res.string.app_to_set)
    ApprenticeTimeline(a, state.today)
    Spacer(Modifier.height(16.dp))

    // Contrat
    CollapsibleHeader(stringResource(Res.string.app_section_contract), "contract" in state.collapsed, { viewModel.toggleSection("contract") })
    if ("contract" !in state.collapsed) {
        val today = state.today
        InfoLine(stringResource(Res.string.app_signed), a.signedOn?.let { Format.dayDateWithYear(it, today) } ?: toSet)
        InfoLine(stringResource(Res.string.app_start), a.startDate?.let { Format.dayDateWithYear(it, today) } ?: toSet)
        InfoLine(stringResource(Res.string.app_duration), a.durationMonths.takeIf { it > 0 }?.let { stringResource(Res.string.app_months, it) } ?: toSet)
        InfoLine(stringResource(Res.string.app_end), a.endDate?.let { Format.dayDateWithYear(it, today) } ?: toSet)
        InfoLine(
            stringResource(Res.string.app_thanks),
            a.thanksEndDate?.let { "${stringResource(Res.string.app_months, a.thanksMonths)}, ${stringResource(Res.string.app_thanks_until, Format.dateWithYear(it, today))}" } ?: toSet,
        )
        if (a.guardianName.isNotBlank()) {
            InfoLine(
                stringResource(Res.string.app_guardian),
                listOfNotNull(a.guardianName, a.guardianRelation.ifBlank { null }, a.guardianPhone.ifBlank { null }?.let(PhoneRules::display)).joinToString(" · "),
            )
        }
        if (a.conditions.isNotBlank()) InfoLine(stringResource(Res.string.app_conditions), a.conditions)
        LinkButton(stringResource(Res.string.app_edit_contract), onEditContract)
    }

    // Frais
    Spacer(Modifier.height(16.dp))
    CollapsibleHeader(stringResource(Res.string.app_section_fees), "fees" in state.collapsed, { viewModel.toggleSection("fees") }) {
        if (a.totalFees > 0) {
            BasicText(
                if (a.fullyPaid) stringResource(Res.string.app_fees_paid) else Format.amount(a.remaining),
                modifier = Modifier.clip(CircleShape).background(if (a.fullyPaid) colors.neutral else colors.accentLight).padding(horizontal = 10.dp, vertical = 3.dp),
                style = type.label12Strong.copy(color = colors.textPrimary),
            )
        }
    }
    if ("fees" !in state.collapsed) {
        if (a.totalFees == 0L) {
            BasicText(stringResource(Res.string.app_fees_none), modifier = Modifier.padding(vertical = 10.dp), style = type.body15.copy(color = colors.textSecondary))
        }
        a.feeStatuses.forEach { fee ->
            Column(Modifier.padding(vertical = 8.dp)) {
                BasicText(
                    stringResource(if (fee.item == FeeItem.Registration) Res.string.app_fee_registration else Res.string.app_fee_training),
                    style = type.body15Medium.copy(color = colors.textPrimary),
                )
                val line = stringResource(Res.string.app_fee_line, Format.amount(fee.paid), Format.amount(fee.amount), Format.amount(fee.remaining))
                val due = fee.dueDate?.takeIf { fee.remaining > 0 }?.let { stringResource(Res.string.app_fee_due, Format.dayDateWithYear(it, state.today)) }
                BasicText(listOfNotNull(line, due).joinToString(" · "), style = type.label13.copy(color = colors.textSecondary))
            }
        }
        if (a.payments.isNotEmpty()) {
            BasicText(stringResource(Res.string.app_payments), modifier = Modifier.padding(top = 8.dp), style = type.label13.copy(color = colors.textSecondary))
            a.payments.sortedByDescending { it.paidOn }.forEach { p ->
                InfoLine(listOfNotNull(Format.shortDayDate(p.paidOn), p.note.ifBlank { null }).joinToString(" · "), Format.amount(p.amount))
            }
        }
        if (a.totalFees > 0 && !a.fullyPaid) AddButton(stringResource(Res.string.app_payment_add), viewModel::newPayment)
    }

    // Documents
    Spacer(Modifier.height(16.dp))
    CollapsibleHeader(stringResource(Res.string.app_section_documents), "docs" in state.collapsed, { viewModel.toggleSection("docs") }) {
        BasicText(stringResource(Res.string.app_documents_count, a.documents.count { it.received }, a.documents.size), style = type.label13.copy(color = colors.textSecondary))
    }
    if ("docs" !in state.collapsed) {
        a.documents.forEach { doc ->
            Column {
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.clip(CircleShape).clickable(role = Role.Checkbox) { viewModel.toggleDocument(doc.id) }) { CheckCircle(doc.received) }
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        BasicText(doc.name, style = type.body15.copy(color = colors.textPrimary))
                        doc.receivedOn?.let { BasicText(Format.shortDate(it), style = type.label12.copy(color = colors.textSecondary)) }
                    }
                    if (doc.photo != null) {
                        LocalPhoto(doc.photo, Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)), maxSize = 160)
                        Spacer(Modifier.size(8.dp))
                    }
                    BasicText(
                        stringResource(Res.string.app_document_photo),
                        modifier = Modifier.clip(CircleShape).clickable { viewModel.photographDocument(doc.id) }.padding(6.dp),
                        style = type.label13.copy(color = colors.textPrimary, textDecoration = TextDecoration.Underline),
                    )
                }
                Hairline()
            }
        }
        AddButton(stringResource(Res.string.app_document_add), viewModel::newDocument)
    }

    // Examen
    Spacer(Modifier.height(16.dp))
    CollapsibleHeader(stringResource(Res.string.app_section_exam), "exam" in state.collapsed, { viewModel.toggleSection("exam") })
    if ("exam" !in state.collapsed) {
        InfoLine(stringResource(Res.string.app_exam_date), a.examDate?.let { Format.dayDateWithYear(it, state.today) } ?: toSet)
        Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(ExamResult.Pending to Res.string.app_exam_pending, ExamResult.Passed to Res.string.app_exam_passed, ExamResult.Failed to Res.string.app_exam_failed)
                .forEach { (r, label) -> ChoiceChip(stringResource(label), a.examResult == r, { viewModel.setExamResult(r) }) }
        }
    }

    Spacer(Modifier.height(20.dp))
    LinkButton(stringResource(Res.string.app_recruit), viewModel::askRecruit)
}

@Composable
internal fun AddButton(label: String, onClick: () -> Unit) {
    val colors = TelaTheme.colors
    Row(
        Modifier.padding(top = 10.dp).height(40.dp).clip(CircleShape).background(colors.neutral)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TelaIcon(TelaIcons.Plus, colors.textPrimary)
        BasicText(label, style = TelaTheme.typography.body15Medium.copy(color = colors.textPrimary))
    }
}

/** Section « Salaire » d'un collaborateur. */
@Composable
internal fun SalarySection(state: MemberState, viewModel: MemberViewModel) {
    val member = state.member ?: return
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val monthName = Format.monthName(state.today)
    CollapsibleHeader(stringResource(Res.string.app_section_salary), "salary" in state.collapsed, { viewModel.toggleSection("salary") })
    if ("salary" in state.collapsed) return
    InfoLine(
        listOfNotNull(
            stringResource(Res.string.app_salary_line, Format.amount(member.monthlySalary)),
            member.hiredOn?.let { stringResource(Res.string.app_salary_since, Format.shortDate(it)) },
        ).joinToString(" · "),
        "",
    )
    if (member.monthlySalary > 0) {
        if (state.currentMonthPaid) {
            BasicText(stringResource(Res.string.app_salary_paid, monthName), style = type.body15Medium.copy(color = colors.textSecondary))
        } else {
            PrimaryButton(stringResource(Res.string.app_salary_pay, monthName), viewModel::paySalary)
        }
    }
    LinkButton(stringResource(Res.string.app_salary_edit), viewModel::editSalary)
    if (state.salaries.isNotEmpty()) {
        BasicText(stringResource(Res.string.app_salary_history), modifier = Modifier.padding(top = 10.dp), style = type.label13.copy(color = colors.textSecondary))
        state.salaries.forEach { p -> InfoLine("${p.month} · ${Format.shortDate(p.paidOn)}", Format.amount(p.amount)) }
    }
}
