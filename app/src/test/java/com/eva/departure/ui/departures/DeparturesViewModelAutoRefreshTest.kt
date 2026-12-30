package com.eva.departure.ui.departures

import com.eva.departure.domain.DataError
import com.eva.departure.domain.Departure
import com.eva.departure.domain.DepartureRepository
import com.eva.departure.domain.DepartureResult
import com.eva.departure.domain.FavoritesRepository
import com.eva.departure.domain.LocationProvider
import com.eva.departure.domain.Station
import com.eva.departure.domain.StationRepository
import com.eva.departure.domain.SuggestionsResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import java.time.Instant
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Automatic refresh every 60 s while the screen is visible.
 *
 * Caution: while the refresh is running, never call `advanceUntilIdle()`. The
 * loop keeps scheduling a new `delay`, so it never becomes "idle" – the test
 * would hang. Instead, fast-forward deliberately with [tick] and call
 * `stopAutoRefresh()` at the end.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DeparturesViewModelAutoRefreshTest {

    private val departureRepository: DepartureRepository = mockk()
    private val stationRepository: StationRepository = mockk()
    private val favoritesRepository: FavoritesRepository = mockk()
    private val locationProvider: LocationProvider = mockk()

    private val departure = Departure(
        id = "1",
        line = "S 4",
        destination = "Thun",
        scheduledDeparture = Instant.ofEpochSecond(1797694920),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        every { favoritesRepository.observeFavorites() } returns MutableStateFlow(emptyList<Station>())
        coEvery { stationRepository.searchStations(any()) } returns
            SuggestionsResult.Success(emptyList())
        coEvery { departureRepository.getDepartures(any()) } returns
            DepartureResult.Success(TEST_STATION, listOf(departure))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /**
     * `testScheduler.timeSource` instead of the real clock: that way the
     * ViewModel measures "how long ago" in the same virtual time `delay` runs in.
     */
    private fun TestScope.viewModel() = DeparturesViewModel(
        departureRepository = departureRepository,
        stationRepository = stationRepository,
        favoritesRepository = favoritesRepository,
        locationProvider = locationProvider,
        timeSource = testScheduler.timeSource,
    )

    /** Fast-forward virtual time and run everything that is due at exactly that moment. */
    private fun TestScope.tick(duration: Duration) {
        advanceTimeBy(duration)
        runCurrent()
    }

    private fun assertRequests(count: Int) {
        coVerify(exactly = count) { departureRepository.getDepartures(any()) }
    }

    @Test
    fun refreshesEveryMinuteWhileStarted() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle() // Start-Ladevorgang
        assertRequests(1)

        viewModel.startAutoRefresh()
        // Board is fresh: no immediate reload.
        runCurrent()
        assertRequests(1)

        tick(60.seconds)
        assertRequests(2)

        tick(60.seconds)
        assertRequests(3)

        viewModel.stopAutoRefresh()
    }

    @Test
    fun stopsRefreshingWhenStopped() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.startAutoRefresh()
        tick(30.seconds)
        viewModel.stopAutoRefresh()

        tick(10.minutes)
        assertRequests(1)
    }

    @Test
    fun refreshesImmediatelyWhenBoardIsStaleOnStart() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        // App in the background for a quarter of an hour, no refresh.
        tick(15.minutes)
        assertRequests(1)

        viewModel.startAutoRefresh()
        runCurrent()
        assertRequests(2)

        viewModel.stopAutoRefresh()
    }

    @Test
    fun startingTwiceDoesNotDoubleTheRequests() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.startAutoRefresh()
        viewModel.startAutoRefresh()
        tick(60.seconds)
        assertRequests(2)

        viewModel.stopAutoRefresh()
    }

    /**
     * After an error the board counts as "never loaded". If only a success
     * counted, the waiting time would always be 0, and the loop would request
     * without a pause.
     */
    @Test
    fun errorsAreRetriedOncePerMinuteNotInALoop() = runTest {
        coEvery { departureRepository.getDepartures(any()) } returns
            DepartureResult.Failure(DataError.Unknown)
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.startAutoRefresh()
        tick(59.seconds)
        assertRequests(1)

        tick(1.seconds)
        assertRequests(2)

        viewModel.stopAutoRefresh()
    }

    @Test
    fun autoRefreshKeepsTheBoardAndShowsNoIndicator() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        val pending = CompletableDeferred<DepartureResult>()
        coEvery { departureRepository.getDepartures(any()) } coAnswers { pending.await() }

        viewModel.startAutoRefresh()
        tick(60.seconds)

        // Request running: old board stays, no spinner, no indicator.
        val during = viewModel.uiState.value
        assertEquals(DeparturesUiState.Content.Success(listOf(departure)), during.content)
        assertFalse(during.isRefreshing)
        assertEquals(TEST_STATION, during.currentStation)

        viewModel.stopAutoRefresh()
    }
}
