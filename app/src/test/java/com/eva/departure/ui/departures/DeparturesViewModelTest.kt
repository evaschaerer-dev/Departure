package com.eva.departure.ui.departures

import app.cash.turbine.test
import com.eva.departure.domain.DataError
import com.eva.departure.domain.Departure
import com.eva.departure.domain.DepartureRepository
import com.eva.departure.domain.DepartureResult
import com.eva.departure.domain.FavoritesRepository
import com.eva.departure.domain.Station
import com.eva.departure.domain.LocationProvider
import com.eva.departure.domain.StationRepository
import com.eva.departure.domain.SuggestionsResult
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.Instant

// setMain/resetMain are marked experimental, but they are the official way
// to replace Dispatchers.Main in a JVM test.
@OptIn(ExperimentalCoroutinesApi::class)
class DeparturesViewModelTest {

    private val departureRepository: DepartureRepository = mockk()
    private val stationRepository: StationRepository = mockk()
    private val favoritesRepository: FavoritesRepository = mockk()
    private val locationProvider: LocationProvider = mockk()

    private val departure = Departure(
        id = "015458",
        line = "S 4",
        destination = "Thun",
        scheduledDeparture = Instant.ofEpochSecond(1797694920),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        every { favoritesRepository.observeFavorites() } returns MutableStateFlow(emptyList<Station>())
        // Every input of 2 or more characters searches for suggestions. They
        // are not the topic here (see DeparturesViewModelSuggestionsTest), but
        // the strict mock needs an answer.
        coEvery { stationRepository.searchStations(any()) } returns
            SuggestionsResult.Success(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = DeparturesViewModel(
        departureRepository = departureRepository,
        stationRepository = stationRepository,
        favoritesRepository = favoritesRepository,
        locationProvider = locationProvider,
    )

    @Test
    fun loadsDefaultStationOnStart() = runTest {
        coEvery { departureRepository.getDepartures(DEFAULT_STATION) } returns
            DepartureResult.Success(TEST_STATION, listOf(departure))

        viewModel().uiState.test {
            assertEquals(DeparturesUiState.Content.Loading, awaitItem().content)

            val loaded = awaitItem()
            assertEquals(DEFAULT_STATION, loaded.station)
            assertEquals(
                DeparturesUiState.Content.Success(listOf(departure)),
                loaded.content,
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun emitsErrorWhenRepositoryFails() = runTest {
        coEvery { departureRepository.getDepartures(any()) } returns
            DepartureResult.Failure(DataError.Network)

        viewModel().uiState.test {
            assertEquals(DeparturesUiState.Content.Loading, awaitItem().content)
            assertEquals(
                DeparturesUiState.Content.Error(DataError.Network),
                awaitItem().content,
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun passesCachedAtFromRepositoryToContent() = runTest {
        val cachedAt = Instant.parse("2026-12-26T07:55:00Z")
        coEvery { departureRepository.getDepartures(DEFAULT_STATION) } returns
            DepartureResult.Success(TEST_STATION, listOf(departure), cachedAt = cachedAt)

        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals(
            DeparturesUiState.Content.Success(listOf(departure), cachedAt = cachedAt),
            viewModel.uiState.value.content,
        )
    }
}
