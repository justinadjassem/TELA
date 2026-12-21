package com.tela.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tela.app.resources.Res
import com.tela.app.resources.tab_clients
import com.tela.app.resources.tab_home
import com.tela.app.resources.tab_orders
import com.tela.app.resources.tab_search
import com.tela.app.resources.tab_settings
import com.tela.app.resources.tab_templates
import com.tela.app.theme.TelaTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Les quatre onglets de la barre flottante, dans l'ordre de la maquette. */
enum class Tab(internal val icon: ImageVector, internal val label: StringResource) {
    // Accueil ajouté en premier (option A du 2026-12-20) : la barre passe à cinq onglets.
    Home(TelaIcons.Home, Res.string.tab_home),
    Orders(TelaIcons.Orders, Res.string.tab_orders),
    Clients(TelaIcons.Clients, Res.string.tab_clients),
    Templates(TelaIcons.Templates, Res.string.tab_templates),
    Settings(TelaIcons.Settings, Res.string.tab_settings),
}

private val BarHeight = 64.dp
private val BarBottomGap = 8.dp
private val GradientHeight = 150.dp

/**
 * Hauteur à laisser libre en bas d'un écran à onglets pour que la barre ne cache pas
 * le dernier élément d'une liste.
 */
@Composable
fun tabBarClearance(): Dp =
    BarHeight + BarBottomGap + 16.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

/**
 * Navigation flottante (composant « Navigation » de la maquette) : pilule à quatre onglets
 * et bouton Recherche séparé, posés sur un dégradé qui estompe le contenu en bas d'écran.
 */
@Composable
fun TabBar(
    /** null sur l'écran de recherche : c'est alors la loupe qui est active. */
    selected: Tab?,
    onSelect: (Tab) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TelaTheme.colors
    Box(modifier.fillMaxWidth()) {
        // Dégradé : fond transparent en haut, opaque à 70 % de sa hauteur.
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to colors.surface.copy(alpha = 0f),
                        0.7f to colors.surface,
                    )
                )
        )
        BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Cinq onglets : sur un petit écran (moins de 380 dp, courant au Togo), boutons réduits
        // pour que la barre tienne sans déborder.
        val compact = maxWidth < 380.dp
        val tabSize = if (compact) 46.dp else 52.dp
        val searchSize = if (compact) 58.dp else BarHeight
        Column(Modifier.fillMaxWidth()) {
            Box(Modifier.height(GradientHeight - BarHeight - BarBottomGap))
            Row(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = BarBottomGap)
                    .padding(WindowInsets.navigationBars.asPaddingValues()),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier
                        .height(tabSize + 12.dp)
                        .clip(CircleShape)
                        .background(colors.navigation)
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    // Sans droit sur les clients, l'onglet Clients disparaît.
                    Tab.entries.filter { it != Tab.Clients || com.tela.app.data.Session.permissions.seeClients }.forEach { tab ->
                        TabButton(
                            size = tabSize,
                            icon = tab.icon,
                            label = stringResource(tab.label),
                            selected = tab == selected,
                            onClick = { onSelect(tab) },
                        )
                    }
                }
                val searchLabel = stringResource(Res.string.tab_search)
                val searching = selected == null
                Box(
                    Modifier
                        .size(searchSize)
                        .clip(CircleShape)
                        .background(colors.navigation)
                        .padding(if (searching) 6.dp else 0.dp)
                        .clip(CircleShape)
                        .then(if (searching) Modifier.background(colors.active) else Modifier)
                        .clickable(role = Role.Button, onClick = onSearch)
                        .semantics {
                            contentDescription = searchLabel
                            this.selected = searching
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    TelaIcon(TelaIcons.Search, if (searching) colors.textOnAccent else colors.textNavigation)
                }
            }
        }
        }
    }
}

@Composable
private fun TabButton(size: Dp, icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = TelaTheme.colors
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .then(if (selected) Modifier.background(colors.active) else Modifier)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics {
                contentDescription = label
                this.selected = selected
            },
        contentAlignment = Alignment.Center,
    ) {
        TelaIcon(icon, if (selected) colors.textOnAccent else colors.textNavigation)
    }
}
