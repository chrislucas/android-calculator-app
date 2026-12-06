package com.br.persistentcalculator.feature.graph.data.repository

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.feature.graph.domain.model.GraphPreferences
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import com.br.persistentcalculator.feature.graph.domain.repository.GraphPreferencesRepository
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** Preferências do gráfico no DataStore único do app (chaves com prefixo `graph_`, spec 12 D2). */
internal class DataStoreGraphPreferencesRepository(
    private val dataStore: DataStore<Preferences>,
    private val ioDispatcher: CoroutineDispatcher,
) : GraphPreferencesRepository {
    override suspend fun read(): GraphPreferences = withContext(ioDispatcher) {
        val preferences = dataStore.data
            .catch { error ->
                if (error !is IOException) throw error
                Log.w(TAG, "Falha ao ler as preferências do gráfico; usando as padrão", error)
                emit(emptyPreferences())
            }
            .first()
        GraphPreferences(
            viewport = preferences.viewport(),
            angleMode = preferences[ANGLE_MODE]?.let { name -> AngleMode.entries.firstOrNull { it.name == name } }
                ?: GraphPreferences.DEFAULT.angleMode,
            isAnalysisEnabled = preferences[ANALYSIS_ENABLED] ?: GraphPreferences.DEFAULT.isAnalysisEnabled,
        )
    }

    override suspend fun saveViewport(viewport: Viewport) = edit {
        it[X_MIN] = viewport.xMin
        it[X_MAX] = viewport.xMax
        it[Y_MIN] = viewport.yMin
        it[Y_MAX] = viewport.yMax
    }

    override suspend fun saveAngleMode(angleMode: AngleMode) = edit { it[ANGLE_MODE] = angleMode.name }

    override suspend fun saveAnalysisEnabled(isEnabled: Boolean) = edit { it[ANALYSIS_ENABLED] = isEnabled }

    private suspend fun edit(transform: (MutablePreferences) -> Unit) {
        withContext(ioDispatcher) { dataStore.edit(transform) }
    }

    /** Os quatro limites são gravados juntos; valores que não formam um viewport válido são ignorados. */
    private fun Preferences.viewport(): Viewport? {
        val limits = listOf(this[X_MIN], this[X_MAX], this[Y_MIN], this[Y_MAX])
        if (limits.any { it == null }) return null
        val (xMin, xMax, yMin, yMax) = limits.map { it!! }
        return runCatching { Viewport(xMin, xMax, yMin, yMax) }.getOrNull()
    }

    internal companion object {
        private const val TAG = "GraphPreferences"
        val X_MIN = doublePreferencesKey("graph_viewport_x_min")
        val X_MAX = doublePreferencesKey("graph_viewport_x_max")
        val Y_MIN = doublePreferencesKey("graph_viewport_y_min")
        val Y_MAX = doublePreferencesKey("graph_viewport_y_max")
        val ANGLE_MODE = stringPreferencesKey("graph_angle_mode")
        val ANALYSIS_ENABLED = booleanPreferencesKey("graph_analysis_enabled")
    }
}
