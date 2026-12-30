package com.eva.departure.ui.departures

import com.eva.departure.domain.DataError
import com.eva.departure.domain.DepartureRepository
import com.eva.departure.domain.DepartureResult
import com.eva.departure.domain.FavoritesRepository
import com.eva.departure.domain.LocationProvider
import com.eva.departure.ui.search.StationSelection
import com.eva.departure.domain.Station
import com.eva.departure.domain.StationRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Favorites in the ViewModel. [favorites] plays the Room table: a new value in
 * it corresponds to what Room emits after an insert or delete.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DeparturesViewModelFavoritesTest {

    private val departureRepository: DepartureRepository = mockk()
    private val stationRepository: StationRepository = mockk()
    private val favoritesRepository: FavoritesRepository = mockk(relaxUnitFun = true)
    private val locationProvider: LocationProvider = mockk()

    private val favorites = MutableStateFlow<List<Station>>(emptyList())

    private val bern = Station(id = "8507000", name = "Bern")
    private val zurich = Station(id = "8503000", name = "Zürich HB")

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        every { favoritesRepository.observeFavorites() } returns favorites
        coEvery { departureRepository.getDepartures(DEFAULT_STATION) } returns
            DepartureResult.Success(bern, emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val stationSelection = StationSelection()

    private fun viewModel() = DeparturesViewModel(
        departureRepository = departureRepository,
        stationRepository = stationRepository,
        favoritesRepository = favoritesRepository,
        locationProvider = locationProvider,
        stationSelection = stationSelection,
    )

    @Test
    fun showsFavoritesFromRepository() = runTest {
        val viewModel = viewModel()
        favorites.value = listOf(bern, zurich)
        advanceUntilIdle()

        assertEquals(listOf(bern, zurich), viewModel.uiState.value.favorites)
    }

    @Test
    fun usesTheStationTheApiResolvedTo() = runTest {
        coEvery { departureRepository.getDepartures("zurich") } returns
            DepartureResult.Success(zurich, emptyList())
        val viewModel = viewModel()
        advanceUntilIdle()

        // As if typed in the search screen and submitted with the magnifier.
        stationSelection.select("zurich")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(zurich, state.currentStation)
        assertEquals("Zürich HB", state.station)
    }

    @Test
    fun toggleAddsStationThatIsNotYetAFavorite() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onToggleFavorite()
        advanceUntilIdle()

        coVerify { favoritesRepository.add(bern) }
    }

    @Test
    fun toggleRemovesStationThatIsAlreadyAFavorite() = runTest {
        favorites.value = listOf(bern)
        val viewModel = viewModel()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isFavorite)

        viewModel.onToggleFavorite()
        advanceUntilIdle()

        coVerify { favoritesRepository.remove("8507000") }
    }

    @Test
    fun toggleDoesNothingWithoutResolvedStation() = runTest {
        coEvery { departureRepository.getDepartures(DEFAULT_STATION) } returns
            DepartureResult.Failure(DataError.Network)
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onToggleFavorite()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.currentStation)
        coVerify(exactly = 0) { favoritesRepository.add(any()) }
        coVerify(exactly = 0) { favoritesRepository.remove(any()) }
    }

    @Test
    fun isFavoriteFollowsTheRepository() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isFavorite)

        // This is how it would come back from Room after add() has saved it.
        favorites.value = listOf(bern)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isFavorite)
    }

    @Test
    fun clickingAFavoriteLoadsItsBoard() = runTest {
        coEvery { departureRepository.getDepartures("Zürich HB") } returns
            DepartureResult.Success(zurich, emptyList())
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onFavoriteClick(zurich)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Zürich HB", state.station)
        assertEquals(zurich, state.currentStation)
    }
}
