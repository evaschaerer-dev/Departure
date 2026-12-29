package com.eva.departure.ui.journey

import app.cash.turbine.test
import com.eva.departure.domain.DataError
import com.eva.departure.domain.Journey
import com.eva.departure.domain.JourneyRepository
import com.eva.departure.domain.JourneyResult
import com.eva.departure.domain.JourneyStop
import com.eva.departure.domain.Station
import com.eva.departure.domain.TransportMode
import com.eva.departure.ui.navigation.JourneyKey
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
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

@OptIn(ExperimentalCoroutinesApi::class)
class JourneyViewModelTest {

    private val repository: JourneyRepository = mockk()

    private val key = JourneyKey(
        stationId = "8507000",
        departureId = "000735",
        scheduledDepartureEpochSecond = 1798317060,
    )

    private val journey = Journey(
        line = "IC 1",
        destination = "St. Gallen",
        mode = TransportMode.Train,
        stops = listOf(
            JourneyStop(
                station = Station("8507000", "Bern"),
                arrival = null,
                departure = Instant.ofEpochSecond(1798317060),
            ),
        ),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = JourneyViewModel(key = key, journeyRepository = repository)

    @Test
    fun loadsTheJourneyFromTheKey() = runTest {
        coEvery { repository.getJourney(any(), any(), any()) } returns JourneyResult.Success(journey)

        viewModel().uiState.test {
            assertEquals(JourneyUiState.Loading, awaitItem())
            assertEquals(JourneyUiState.Success(journey), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        // Alle drei Teile des Keys müssen beim Repository ankommen.
        coVerify {
            repository.getJourney("8507000", "000735", Instant.ofEpochSecond(1798317060))
        }
    }

    @Test
    fun showsTheErrorFromTheRepository() = runTest {
        coEvery { repository.getJourney(any(), any(), any()) } returns
            JourneyResult.Failure(DataError.NotFound)

        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals(JourneyUiState.Error(DataError.NotFound), viewModel.uiState.value)
    }

    @Test
    fun retryShowsLoadingAgainAndThenTheJourney() = runTest {
        coEvery { repository.getJourney(any(), any(), any()) } returns
            JourneyResult.Failure(DataError.Network)
        val viewModel = viewModel()
        advanceUntilIdle()

        coEvery { repository.getJourney(any(), any(), any()) } returns JourneyResult.Success(journey)

        viewModel.uiState.test {
            assertEquals(JourneyUiState.Error(DataError.Network), awaitItem())
            viewModel.onRetry()
            assertEquals(JourneyUiState.Loading, awaitItem())
            assertEquals(JourneyUiState.Success(journey), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
