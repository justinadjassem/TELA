package com.tela.app.feature.orders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.tela.app.data.Format
import com.tela.app.data.Payment
import com.tela.app.resources.Res
import com.tela.app.resources.collect_all
import com.tela.app.resources.collect_amount
import com.tela.app.resources.collect_deliver_without
import com.tela.app.resources.collect_deliver_question
import com.tela.app.resources.collect_note
import com.tela.app.resources.collect_note_placeholder
import com.tela.app.resources.collect_other
import com.tela.app.resources.collect_payment_line
import com.tela.app.resources.collect_remaining
import com.tela.app.resources.collect_save
import com.tela.app.resources.collect_save_deliver
import com.tela.app.resources.collect_title
import com.tela.app.resources.collect_too_much
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.BottomSheet
import com.tela.app.ui.ChoiceChip
import com.tela.app.ui.Hairline
import com.tela.app.ui.LabeledField
import com.tela.app.ui.LineTextField
import com.tela.app.ui.LinkButton
import com.tela.app.ui.PrimaryButton
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/**
 * Feuille « Encaisser » : montant proposé = tout le reste, ou un versement partiel saisi.
 * [deliverAfter] : ouverte en passant la commande à « Livré » ; on peut livrer sans encaisser.
 */
data class CollectDraft(
    val remaining: Long,
    val amountInput: String,
    val note: String = "",
    val deliverAfter: Boolean = false,
) {
    val amount: Long get() = amountInput.toLongOrNull() ?: 0
    val all: Boolean get() = amount == remaining
    val valid: Boolean get() = amount in 1..remaining

    companion object {
        fun of(remaining: Long, deliverAfter: Boolean = false) = CollectDraft(remaining, remaining.toString(), deliverAfter = deliverAfter)
    }
}

@Composable
fun CollectSheet(
    draft: CollectDraft,
    onChange: (CollectDraft) -> Unit,
    onSave: () -> Unit,
    onDeliverWithout: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    BottomSheet(stringResource(Res.string.collect_title), onDismiss = onDismiss) {
        if (draft.deliverAfter) {
            BasicText(stringResource(Res.string.collect_deliver_question), modifier = Modifier.padding(bottom = 12.dp), style = type.body15.copy(color = colors.textSecondary))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(stringResource(Res.string.collect_remaining), modifier = Modifier.weight(1f), style = type.body15.copy(color = colors.textSecondary))
            BasicText(Format.amount(draft.remaining), style = type.body17Medium.copy(color = colors.textPrimary))
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChoiceChip(stringResource(Res.string.collect_all, Format.amount(draft.remaining)), draft.all, { onChange(draft.copy(amountInput = draft.remaining.toString())) })
            ChoiceChip(stringResource(Res.string.collect_other), !draft.all, { onChange(draft.copy(amountInput = "")) })
        }
        Spacer(Modifier.height(16.dp))
        LabeledField(stringResource(Res.string.collect_amount)) {
            LineTextField(
                value = draft.amountInput,
                onValueChange = { v -> onChange(draft.copy(amountInput = v.filter(Char::isDigit).take(9))) },
                placeholder = "0",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
            )
        }
        if (draft.amount > draft.remaining) {
            BasicText(stringResource(Res.string.collect_too_much), modifier = Modifier.padding(top = 8.dp), style = type.label13.copy(color = colors.textAccent))
        }
        Spacer(Modifier.height(16.dp))
        LabeledField(stringResource(Res.string.collect_note)) {
            LineTextField(
                value = draft.note,
                onValueChange = { v -> onChange(draft.copy(note = v.take(60))) },
                placeholder = stringResource(Res.string.collect_note_placeholder),
                textStyle = type.body15,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            )
        }
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            if (draft.deliverAfter) LinkButton(stringResource(Res.string.collect_deliver_without), onDeliverWithout) else Spacer(Modifier.height(1.dp))
            PrimaryButton(
                stringResource(if (draft.deliverAfter) Res.string.collect_save_deliver else Res.string.collect_save),
                onSave,
                enabled = draft.valid,
            )
        }
    }
}

/** Lignes « Versement du dim. 20 déc. · note — 25 000 F » du détail d'une commande ou d'un groupe. */
@Composable
fun PaymentLines(payments: List<Payment>, today: LocalDate) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    payments.sortedBy { it.paidOn }.forEach { p ->
        Column {
            Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    listOfNotNull(stringResource(Res.string.collect_payment_line, Format.dayDateWithYear(p.paidOn, today)), p.note.ifBlank { null }).joinToString(" · "),
                    modifier = Modifier.weight(1f),
                    style = type.body15.copy(color = colors.textSecondary),
                )
                BasicText(Format.amount(p.amount), style = type.body15.copy(color = colors.textPrimary))
            }
            Hairline()
        }
    }
}
