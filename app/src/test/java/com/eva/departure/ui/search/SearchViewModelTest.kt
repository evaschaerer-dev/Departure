package com.eva.departure.ui.search

import app.cash.turbine.test
import com.eva.departure.domain.DataError
import com.eva.departure.domain.StationRepository
import com.eva.departure.domain.StationSuggestion
import com.eva.departure.domain.SuggestionsResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Taken over from DeparturesViewModelSuggestionsTest, adapted to the
 * separate screen: instead of loading a board, the choice ends up in
 * [StationSelection].
 *
 * Time is virtual: `advanceTimeBy(300)` fast-forwards the test dispatcher's
 * clock instead of waiting 300 ms.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    private val stationRepository: StationRepository = mockk()
    private val stationSelection = StationSelection()

    private val bern = StationSuggestion(id = "8507000", name = "Bern")
    private val bernBahnhof = StationSuggestion(id = "8576646", name = "Bern, Bahnhof")

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        coEvery { stationRepository.searchStations(any()) } returns
            SuggestionsResult.Success(listOf(bern, bernBahnhof))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = SearchViewModel(
        stationRepository = stationRepository,
        stationSelection = stationSelection,
    )

    @Test
    fun startsWithAnEmptyField() {
        // Already passes now: the initial state is defined in SearchUiState.
        assertEquals(SearchUiState(), viewModel().uiState.value)
    }

    @Test
    fun typingShowsTheQuery() = runTest {
        val viewModel = viewModel()

        viewModel.onQueryChange("Ber")

        assertEquals("Ber", viewModel.uiState.value.query)
    }

    @Test
    fun showsSuggestionsOnlyAfterDebounce() = runTest {
        val viewModel = viewModel()

        viewModel.onQueryChange("Ber")
        advanceTimeBy(299)

        assertEquals(emptyList<StationSuggestion>(), viewModel.uiState.value.suggestions)
        coVerify(exactly = 0) { stationRepository.searchStations(any()) }

        advanceTimeBy(2)

        assertEquals(listOf(bern, bernBahnhof), viewModel.uiState.value.suggestions)
    }

    @Test
    fun onlyTheLastQueryWithinTheDebounceIsSearched() = runTest {
        val viewModel = viewModel()

        viewModel.onQueryChange("Be")
        advanceTimeBy(100)
        viewModel.onQueryChange("Ber")
        advanceTimeBy(100)
        viewModel.onQueryChange("Bern")
        advanceUntilIdle()

        coVerify(exactly = 0) { stationRepository.searchStations("Be") }
        coVerify(exactly = 0) { stationRepository.searchStations("Ber") }
        coVerify(exactly = 1) { stationRepository.searchStations("Bern") }
    }

    @Test
    fun trailingSpacesDoNotTriggerASecondSearch() = runTest {
        val viewModel = viewModel()

        viewModel.onQueryChange("Bern")
        advanceUntilIdle()
        viewModel.onQueryChange("Bern ")
        advanceUntilIdle()

        coVerify(exactly = 1) { stationRepository.searchStations(any()) }
    }

    @Test
    fun shortQueryClearsSuggestionsWithoutRequest() = runTest {
        val viewModel = viewModel()
        viewModel.onQueryChange("Bern")
        advanceUntilIdle()

        viewModel.onQueryChange("B")
        advanceUntilIdle()

        assertEquals(emptyList<StationSuggestion>(), viewModel.uiState.value.suggestions)
        coVerify(exactly = 0) { stationRepository.searchStations("B") }
    }

    @Test
    fun failedSearchShowsNoSuggestions() = runTest {
        coEvery { stationRepository.searchStations(any()) } returns
            SuggestionsResult.Failure(DataError.Network)
        val viewModel = viewModel()

        viewModel.onQueryChange("Bern")
        advanceUntilIdle()

        assertEquals(emptyList<StationSuggestion>(), viewModel.uiState.value.suggestions)
    }

    @Test
    fun clickingASuggestionSelectsItsName() = runTest {
        val viewModel = viewModel()

        stationSelection.selections.test {
            viewModel.onSuggestionClick(bernBahnhof)
            assertEquals("Bern, Bahnhof", awaitItem())
        }
    }

    @Test
    fun submitSendsTheTrimmedText() = runTest {
        val viewModel = viewModel()
        viewModel.onQueryChange("  thun ")

        stationSelection.selections.test {
            assertTrue(viewModel.onSubmit())
            // Unchanged except for the whitespace: the API resolves "thun".
            assertEquals("thun", awaitItem())
        }
    }

    @Test
    fun submitWithAnEmptyFieldSelectsNothing() = runTest {
        val viewModel = viewModel()
        viewModel.onQueryChange("   ")

        stationSelection.selections.test {
            assertFalse(viewModel.onSubmit())
            expectNoEvents()
        }
    }
}
