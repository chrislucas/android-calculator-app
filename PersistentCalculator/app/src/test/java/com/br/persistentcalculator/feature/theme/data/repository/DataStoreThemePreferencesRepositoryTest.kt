package com.br.persistentcalculator.feature.theme.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import java.io.File
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class) // UnconfinedTestDispatcher
class DataStoreThemePreferencesRepositoryTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun TestScope.dataStore(file: File = temporaryFolder.newFile("settings.preferences_pb").apply { delete() }) =
        PreferenceDataStoreFactory.create(scope = backgroundScope, produceFile = { file })

    private fun TestScope.repository(dataStore: DataStore<Preferences>) =
        DataStoreThemePreferencesRepository(dataStore, UnconfinedTestDispatcher(testScheduler))

    @Test
    fun `given nothing saved when read then the choice is null and the app follows the system`() = runTest {
        assertNull(repository(dataStore()).isDarkTheme.first())
    }

    @Test
    fun `given dark saved when read then true comes back under the theme key`() = runTest {
        val dataStore = dataStore()
        val repository = repository(dataStore)

        repository.setDarkTheme(true)

        assertEquals(true, repository.isDarkTheme.first())
        assertEquals(true, dataStore.data.first()[DataStoreThemePreferencesRepository.IS_DARK])
        assertEquals("theme_is_dark", DataStoreThemePreferencesRepository.IS_DARK.name)
    }

    @Test
    fun `given light saved after dark when read then false comes back`() = runTest {
        val repository = repository(dataStore())

        repository.setDarkTheme(true)
        repository.setDarkTheme(false)

        assertEquals(false, repository.isDarkTheme.first())
    }

    @Test
    fun `given read failure when read then the choice is null`() = runTest {
        assertNull(repository(FailingDataStore()).isDarkTheme.first())
    }

    @Test
    fun `given write failure when saved then the error reaches the caller`() = runTest {
        val result = runCatching { repository(FailingDataStore()).setDarkTheme(true) }

        assertTrue(result.exceptionOrNull() is IOException)
    }

    /** DataStore cujo arquivo não pode ser lido nem gravado. */
    private class FailingDataStore : DataStore<Preferences> {
        override val data: Flow<Preferences> = flow { throw IOException("disco ilegível") }

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences = throw IOException("disco cheio")
    }
}
