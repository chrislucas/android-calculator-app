package com.br.persistentcalculator.core.ui.format

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.br.persistentcalculator.R

/** Itens de uma lista na mesma frase (`f₁, f₂, f₃`), com o separador dos resources. */
@Composable
fun listText(items: List<String>): String = items.joinToString(stringResource(R.string.list_separator))
