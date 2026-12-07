package com.br.persistentcalculator.feature.calculator.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.feature.calculator.domain.model.CalculatorPreferences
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
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class) // UnconfinedTestDispatcher
class DataStoreCalculatorPreferencesRepositoryTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun TestScope.dataStore(file: File = temporaryFolder.newFile("settings.preferences_pb").apply { delete() }) =
        PreferenceDataStoreFactory.create(scope = backgroundScope, produceFile = { file })

    private fun TestScope.repository(dataStore: DataStore<Preferences>) =
        DataStoreCalculatorPreferencesRepository(dataStore, UnconfinedTestDispatcher(testScheduler))

    @Test
    fun `given empty data store when read then defaults are DEG and closed panel`() = runTest {
        val preferences = repository(dataStore()).preferences.first()

        assertEquals(CalculatorPreferences(angleMode = AngleMode.DEG, isScientificPanelVisible = false), preferences)
    }

    @Test
    fun `given saved preferences when read again then the saved values come back`() = runTest {
        val file = temporaryFolder.newFile("saved.preferences_pb").apply { delete() }
        val dataStore = dataStore(file)
        val repository = repository(dataStore)

        repository.setAngleMode(AngleMode.RAD)
        repository.setScientificPanelVisible(true)

        assertEquals(CalculatorPreferences(angleMode = AngleMode.RAD, isScientificPanelVisible = true), repository.preferences.first())
    }

    @Test
    fun `given unknown angle mode stored when read then the default is used`() = runTest {
        val dataStore = dataStore()
        dataStore.edit { it[DataStoreCalculatorPreferencesRepository.ANGLE_MODE] = "GRAD" }

        assertEquals(AngleMode.DEG, repository(dataStore).preferences.first().angleMode)
    }

    @Test
    fun `given read failure when preferences are read then defaults are used`() = runTest {
        val preferences = repository(FailingDataStore()).preferences.first()

        assertEquals(CalculatorPreferences(), preferences)
    }

    @Test
    fun `given write failure when preference is saved then no exception reaches the caller`() = runTest {
        val repository = repository(FailingDataStore())

        repository.setAngleMode(AngleMode.RAD)
        repository.setScientificPanelVisible(true)
    }

    /** DataStore cujo arquivo não pode ser lido nem gravado. */
    private class FailingDataStore : DataStore<Preferences> {
        override val data: Flow<Preferences> = flow { throw IOException("disco ilegível") }

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences = throw IOException("disco cheio")
    }
}
