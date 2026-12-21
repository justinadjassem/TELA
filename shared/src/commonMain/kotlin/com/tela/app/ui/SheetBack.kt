package com.tela.app.ui

import androidx.compose.runtime.Composable

/** Touche Retour du téléphone : ferme la feuille ouverte au lieu de quitter l'écran (Android). */
@Composable
expect fun SheetBackHandler(onBack: () -> Unit)
