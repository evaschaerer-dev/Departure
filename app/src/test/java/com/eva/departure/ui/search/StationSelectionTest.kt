package com.eva.departure.ui.search

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class StationSelectionTest {

    private val selection = StationSelection()

    @Test
    fun deliversASelectionMadeBeforeAnyoneCollects() = runTest {
        // So läuft es in der App nicht, aber nach dem Drehen sammelt das
        // DeparturesViewModel kurz nicht – dann darf nichts verloren gehen.
        selection.select("Bern")

        selection.selections.test {
            assertEquals("Bern", awaitItem())
        }
    }

    @Test
    fun deliversTheSameStationTwice() = runTest {
        selection.selections.test {
            selection.select("Bern")
            assertEquals("Bern", awaitItem())
            selection.select("Bern")
            assertEquals("Bern", awaitItem())
        }
    }

    @Test
    fun keepsOnlyTheLatestSelectionWhileNobodyCollects() = runTest {
        selection.select("Bern")
        selection.select("Thun")

        selection.selections.test {
            assertEquals("Thun", awaitItem())
            expectNoEvents()
        }
    }
}
