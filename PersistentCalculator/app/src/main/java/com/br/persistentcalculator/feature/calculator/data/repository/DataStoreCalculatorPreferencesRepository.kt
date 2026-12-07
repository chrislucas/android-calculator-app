package com.br.persistentcalculator.feature.calculator.data.repository

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.feature.calculator.domain.model.CalculatorPreferences
import com.br.persistentcalculator.feature.calculator.domain.repository.CalculatorPreferencesRepository
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Preferências da calculadora no DataStore único do app (chaves com prefixo `calculator_`). */
internal class DataStoreCalculatorPreferencesRepository(
    private val dataStore: DataStore<Preferences>,
    private val ioDispatcher: CoroutineDispatcher,
) : CalculatorPreferencesRepository {
    override val preferences: Flow<CalculatorPreferences> = dataStore.data
        .catch { error ->
            // R3.4: arquivo ilegível não trava a calculadora; segue com os padrões.
            if (error !is IOException) throw error
            Log.w(TAG, "Falha ao ler as preferências; usando os padrões", error)
            emit(emptyPreferences())
        }
        .map(::toModel)
        .distinctUntilChanged()
        .flowOn(ioDispatcher)

    override suspend fun setAngleMode(angleMode: AngleMode) = edit { it[ANGLE_MODE] = angleMode.name }

    override suspend fun setScientificPanelVisible(isVisible: Boolean) = edit { it[SCIENTIFIC_PANEL_VISIBLE] = isVisible }

    private suspend fun edit(transform: (MutablePreferences) -> Unit) {
        withContext(ioDispatcher) {
            try {
                dataStore.edit(transform)
            } catch (error: IOException) {
                Log.w(TAG, "Falha ao gravar as preferências", error)
            }
        }
    }

    private fun toModel(preferences: Preferences): CalculatorPreferences {
        val defaults = CalculatorPreferences()
        return CalculatorPreferences(
            angleMode = AngleMode.entries.firstOrNull { it.name == preferences[ANGLE_MODE] } ?: defaults.angleMode,
            isScientificPanelVisible = preferences[SCIENTIFIC_PANEL_VISIBLE] ?: defaults.isScientificPanelVisible,
        )
    }

    internal companion object {
        private const val TAG = "CalculatorPreferences"
        val ANGLE_MODE = stringPreferencesKey("calculator_angle_mode")
        val SCIENTIFIC_PANEL_VISIBLE = booleanPreferencesKey("calculator_scientific_panel_visible")
    }
}
