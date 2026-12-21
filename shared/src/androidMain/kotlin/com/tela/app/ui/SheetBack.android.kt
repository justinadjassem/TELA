package com.tela.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable

@Composable
actual fun SheetBackHandler(onBack: () -> Unit) = BackHandler(onBack = onBack)
