package com.br.persistentcalculator.feature.theme.data.repository

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.br.persistentcalculator.feature.theme.domain.repository.ThemePreferencesRepository
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Escolha de tema no DataStore único do app (chave com prefixo `theme_`, spec 13 R2.1). */
internal class DataStoreThemePreferencesRepository(
    private val dataStore: DataStore<Preferences>,
    private val ioDispatcher: CoroutineDispatcher,
) : ThemePreferencesRepository {
    override val isDarkTheme: Flow<Boolean?> = dataStore.data
        .catch { error ->
            // R2.4: arquivo ilegível não trava o app; segue o tema do sistema.
            if (error !is IOException) throw error
            Log.w(TAG, "Falha ao ler o tema; seguindo o sistema", error)
            emit(emptyPreferences())
        }
        .map { it[IS_DARK] }
        .distinctUntilChanged()
        .flowOn(ioDispatcher)

    /** Lança [IOException] se não conseguir gravar: quem chama decide (o ViewModel mantém o tema na sessão). */
    override suspend fun setDarkTheme(isDark: Boolean) {
        withContext(ioDispatcher) { dataStore.edit { it[IS_DARK] = isDark } }
    }

    internal companion object {
        private const val TAG = "ThemePreferences"
        val IS_DARK = booleanPreferencesKey("theme_is_dark")
    }
}
