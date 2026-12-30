package com.eva.departure.ui.search

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class StationSelectionTest {

    private val selection = StationSelection()

    @Test
    fun deliversASelectionMadeBeforeAnyoneCollects() = runTest {
        // It doesn't run like this in the app, but after a rotation the
        // DeparturesViewModel briefly isn't collecting – nothing may get lost then.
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
