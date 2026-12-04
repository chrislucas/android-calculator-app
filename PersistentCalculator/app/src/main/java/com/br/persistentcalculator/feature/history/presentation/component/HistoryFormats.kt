package com.br.persistentcalculator.feature.history.presentation.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import com.br.persistentcalculator.core.ui.format.NumberFormatter
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Formatadores do histórico no locale da configuração (números, `3 de dezembro de 2026`, hora curta). */
internal class HistoryFormats(locale: Locale) {
    val numbers = NumberFormatter(locale)
    val day: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale)
    val time: DateTimeFormatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)
    val dateTime: DateTimeFormatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.LONG, FormatStyle.MEDIUM).withLocale(locale)
}

@Composable
internal fun rememberHistoryFormats(): HistoryFormats {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale) { HistoryFormats(locale) }
}
