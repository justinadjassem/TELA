package com.tela.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tela.app.resources.Res
import com.tela.app.resources.action_back
import com.tela.app.theme.TelaTheme
import org.jetbrains.compose.resources.stringResource

/**
 * Gabarit des écrans de détail et d'étape : en-tête (retour, titre centré, action à droite),
 * fil d'Ariane, grand titre, contenu défilant et action principale en bas à droite.
 */
@Composable
fun PageScaffold(
    title: String,
    onBack: () -> Unit,
    headerTitle: String = "",
    breadcrumb: List<String> = emptyList(),
    headerAction: (@Composable () -> Unit)? = null,
    bottomAction: (@Composable () -> Unit)? = null,
    bottomAlignment: Alignment = Alignment.CenterEnd,
    scrollable: Boolean = true,
    /** Remplace le titre texte (titre modifiable de l'éditeur de gabarit, par exemple). */
    titleContent: (@Composable () -> Unit)? = null,
    /** Faux quand un élément sous la page (pavé numérique) gère lui-même le bas de l'écran. */
    bottomInsets: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(TelaTheme.colors.surface)
            .statusBarsPadding()
            .then(if (bottomInsets) Modifier.navigationBarsPadding().imePadding() else Modifier)
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().height(44.dp)) {
            BackButton(stringResource(Res.string.action_back), onBack, Modifier.align(Alignment.CenterStart))
            if (headerTitle.isNotEmpty()) {
                BasicText(
                    headerTitle,
                    modifier = Modifier.align(Alignment.Center),
                    style = TelaTheme.typography.label13.copy(color = TelaTheme.colors.textSecondary),
                )
            }
            if (headerAction != null) Box(Modifier.align(Alignment.CenterEnd)) { headerAction() }
        }
        val body = Modifier.weight(1f).fillMaxWidth()
        Column(if (scrollable) body.verticalScroll(rememberScrollState()) else body) {
            Spacer(Modifier.height(20.dp))
            if (breadcrumb.isNotEmpty()) {
                Breadcrumb(breadcrumb)
                Spacer(Modifier.height(6.dp))
            }
            if (titleContent != null) {
                titleContent()
                Spacer(Modifier.height(20.dp))
            } else if (title.isNotEmpty()) {
                BasicText(title, style = TelaTheme.typography.title30.copy(color = TelaTheme.colors.textPrimary))
                Spacer(Modifier.height(20.dp))
            } else {
                Spacer(Modifier.height(6.dp))
            }
            content()
            Spacer(Modifier.height(16.dp))
        }
        if (bottomAction != null) {
            Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = bottomAlignment) {
                bottomAction()
            }
        }
    }
}

/** Fil d'Ariane : « Nouveau client • Fiche ». */
@Composable
fun Breadcrumb(parts: List<String>, modifier: Modifier = Modifier) {
    val colors = TelaTheme.colors
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        parts.forEachIndexed { i, part ->
            if (i > 0) Box(Modifier.size(5.dp).clip(CircleShape).background(colors.track))
            BasicText(part, style = TelaTheme.typography.label13.copy(color = colors.textSecondary))
        }
    }
}

/** Bouton icône rond de l'en-tête (appel, par exemple). */
@Composable
fun HeaderIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit) {
    val colors = TelaTheme.colors
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(colors.neutral)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        TelaIcon(icon, colors.textPrimary)
    }
}

/** Bouton icône plein : rond sombre (« + » de la liste des clients). */
@Composable
fun FilledIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = TelaTheme.colors
    Box(
        modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(colors.inverse)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        TelaIcon(icon, colors.textInverse)
    }
}

/** Carte d'action : icône dans un rond, titre, sous-titre et chevron optionnel. */
@Composable
fun ActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showChevron: Boolean = false,
) {
    val colors = TelaTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.soft)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(colors.surface), contentAlignment = Alignment.Center) {
            TelaIcon(icon, colors.textPrimary)
        }
        Column(Modifier.weight(1f)) {
            BasicText(title, style = TelaTheme.typography.body15Medium.copy(color = colors.textPrimary))
            Spacer(Modifier.height(2.dp))
            BasicText(subtitle, style = TelaTheme.typography.label13.copy(color = colors.textSecondary))
        }
        if (showChevron) TelaIcon(TelaIcons.ChevronRight, colors.textTertiary)
    }
}

/** Séparateur avec libellé centré : « —— ou saisir —— ». */
@Composable
fun LabeledDivider(label: String, modifier: Modifier = Modifier) {
    val colors = TelaTheme.colors
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).height(1.dp).background(colors.hairline))
        BasicText(
            label,
            modifier = Modifier.padding(horizontal = 12.dp),
            style = TelaTheme.typography.label13.copy(color = colors.textSecondary),
        )
        Box(Modifier.weight(1f).height(1.dp).background(colors.hairline))
    }
}

/** Filet horizontal pleine largeur. */
@Composable
fun Hairline(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(TelaTheme.colors.hairline))
}

/** Petit point de couleur (commande en cours, statut). */
@Composable
fun Dot(color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Box(modifier.size(7.dp).clip(CircleShape).background(color))
}

