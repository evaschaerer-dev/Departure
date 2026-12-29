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
 * Automatische Aktualisierung alle 60 s, solange der Screen sichtbar ist.
 *
 * Achtung: Läuft die Aktualisierung, nie `advanceUntilIdle()` aufrufen. Die
 * Schleife plant immer wieder ein neues `delay` ein, "idle" wird es also nie –
 * der Test hinge. Stattdessen gezielt mit [tick] vorspulen und am Ende
 * `stopAutoRefresh()` aufrufen.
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
     * `testScheduler.timeSource` statt der echten Uhr: So misst das ViewModel
     * "wie lange her" in derselben virtuellen Zeit, in der `delay` läuft.
     */
    private fun TestScope.viewModel() = DeparturesViewModel(
        departureRepository = departureRepository,
        stationRepository = stationRepository,
        favoritesRepository = favoritesRepository,
        locationProvider = locationProvider,
        timeSource = testScheduler.timeSource,
    )

    /** Virtuelle Zeit vorspulen und alles ausführen, was genau dann fällig ist. */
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
        // Tafel ist frisch: Kein sofortiges Neuladen.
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

        // App eine Viertelstunde im Hintergrund, keine Aktualisierung.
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
     * Nach einem Fehler gilt die Tafel als "nie geladen". Zählte nur ein
     * Erfolg, wäre die Wartezeit immer 0, und die Schleife fragte ohne Pause an.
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

        // Anfrage läuft: alte Tafel bleibt, kein Spinner, kein Indikator.
        val during = viewModel.uiState.value
        assertEquals(DeparturesUiState.Content.Success(listOf(departure)), during.content)
        assertFalse(during.isRefreshing)
        assertEquals(TEST_STATION, during.currentStation)

        viewModel.stopAutoRefresh()
    }
}
