package com.br.persistentcalculator.feature.graph.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.feature.graph.data.local.GraphDatabase
import com.br.persistentcalculator.feature.graph.domain.model.StoredGraphFunction
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class) // UnconfinedTestDispatcher
@RunWith(AndroidJUnit4::class)
class RoomGraphFunctionRepositoryTest {
    private val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), GraphDatabase::class.java)
        .allowMainThreadQueries()
        .build()

    @After
    fun tearDown() {
        database.close()
    }

    private val functions = listOf(
        StoredGraphFunction("b", "sin(x)", colorIndex = 1, isVisible = true),
        StoredGraphFunction("a", "", colorIndex = 0, isVisible = false),
        StoredGraphFunction("c", "x^2-4", colorIndex = 4, isVisible = true),
    )

    @Test
    fun `given functions saved when read then text color visibility and order come back`() = runTest {
        val repository = RoomGraphFunctionRepository(database.graphFunctionDao(), UnconfinedTestDispatcher(testScheduler))

        repository.replaceAll(functions)

        assertEquals(functions, repository.getAll())
    }

    @Test
    fun `given saved functions when cleared then nothing is read`() = runTest {
        val repository = RoomGraphFunctionRepository(database.graphFunctionDao(), UnconfinedTestDispatcher(testScheduler))
        repository.replaceAll(functions)

        repository.clear()

        assertTrue(repository.getAll().isEmpty())
    }
}
