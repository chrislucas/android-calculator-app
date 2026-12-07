package com.br.persistentcalculator.feature.graph.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.feature.graph.domain.model.GraphPreferences
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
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
class DataStoreGraphPreferencesRepositoryTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun TestScope.dataStore(file: File = temporaryFolder.newFile("settings.preferences_pb").apply { delete() }) =
        PreferenceDataStoreFactory.create(scope = backgroundScope, produceFile = { file })

    private fun TestScope.repository(dataStore: DataStore<Preferences>) =
        DataStoreGraphPreferencesRepository(dataStore, UnconfinedTestDispatcher(testScheduler))

    @Test
    fun `given nothing saved when read then the defaults come back`() = runTest {
        assertEquals(GraphPreferences.DEFAULT, repository(dataStore()).read())
    }

    @Test
    fun `given viewport angle mode and analysis saved when read then they come back`() = runTest {
        val repository = repository(dataStore())
        val viewport = Viewport(xMin = -3.5, xMax = 12.25, yMin = -0.001, yMax = 4e6)

        repository.saveViewport(viewport)
        repository.saveAngleMode(AngleMode.DEG)
        repository.saveAnalysisEnabled(true)

        assertEquals(GraphPreferences(viewport, AngleMode.DEG, isAnalysisEnabled = true), repository.read())
    }

    @Test
    fun `given the keys when listed then all use the graph prefix`() = runTest {
        val dataStore = dataStore()
        val repository = repository(dataStore)
        repository.saveViewport(Viewport(-1.0, 1.0, -1.0, 1.0))
        repository.saveAngleMode(AngleMode.RAD)
        repository.saveAnalysisEnabled(false)

        val names = dataStore.data.first().asMap().keys.map { it.name }

        assertEquals(6, names.size)
        assertTrue(names.toString(), names.all { it.startsWith("graph_") })
    }

    @Test
    fun `given stored limits that do not form a viewport when read then the viewport is null`() = runTest {
        val dataStore = dataStore()
        dataStore.edit {
            it[DataStoreGraphPreferencesRepository.X_MIN] = 5.0
            it[DataStoreGraphPreferencesRepository.X_MAX] = 1.0
            it[DataStoreGraphPreferencesRepository.Y_MIN] = 0.0
            it[DataStoreGraphPreferencesRepository.Y_MAX] = 1.0
        }

        assertNull(repository(dataStore).read().viewport)
    }

    @Test
    fun `given read failure when read then the defaults come back`() = runTest {
        val failing = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = flow { throw IOException("disco ilegível") }

            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences = error("não usado")
        }

        assertEquals(GraphPreferences.DEFAULT, repository(failing).read())
    }
}
