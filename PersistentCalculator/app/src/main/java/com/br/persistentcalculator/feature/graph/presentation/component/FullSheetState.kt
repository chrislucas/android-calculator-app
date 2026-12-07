package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable

/**
 * Estado das folhas do gráfico (lista de pontos e tabela): abrem inteiras ou fecham, sem a meia altura. Substitui
 * `rememberModalBottomSheetState(skipPartiallyExpanded = true)`, depreciado no Material 3 1.5.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun rememberFullSheetState(): SheetState = rememberBottomSheetState(
    initialValue = SheetValue.Hidden,
    enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
)
