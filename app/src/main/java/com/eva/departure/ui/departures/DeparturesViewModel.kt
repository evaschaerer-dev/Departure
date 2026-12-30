package com.eva.departure.ui.departures

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eva.departure.domain.DepartureRepository
import com.eva.departure.domain.DepartureResult
import com.eva.departure.domain.FavoritesRepository
import com.eva.departure.domain.LocationProvider
import com.eva.departure.domain.LocationResult
import com.eva.departure.domain.Station
import com.eva.departure.domain.StationRepository
import com.eva.departure.domain.StationResult
import com.eva.departure.ui.search.StationSelection
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

class DeparturesViewModel(
    private val departureRepository: DepartureRepository,
    private val stationRepository: StationRepository,
    private val favoritesRepository: FavoritesRepository,
    private val locationProvider: LocationProvider,
    /**
     * Delivers the stop chosen in the search screen. In the app this is the
     * same `single` as in SearchViewModel (see viewModelModule); the default
     * only serves tests that have nothing to do with search.
     */
    private val stationSelection: StationSelection = StationSelection(),
    /**
     * Where "how long ago was that" comes from. In the app the monotonic
     * system clock, in tests `testScheduler.timeSource` – then it follows the
     * virtual time of `delay` and `advanceTimeBy`.
     */
    private val timeSource: TimeSource.WithComparableMarks = TimeSource.Monotonic,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DeparturesUiState())
    val uiState: StateFlow<DeparturesUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    private var autoRefreshJob: Job? = null

    /** When the shown board was loaded; `null` as long as there is none. */
    private var lastLoaded: ComparableTimeMark? = null

    init {
        load(DEFAULT_STATION)
        observeFavorites()
        observeStationSelection()
    }

    /** Like a choice in the search screen: load the board of the favorite stop. */
    fun onFavoriteClick(station: Station) = selectStation(station.name)

    /**
     * Star next to the stop. The favorites list in the state is deliberately
     * not touched here: it comes back via [observeFavorites].
     */
    fun onToggleFavorite() {
        val state = _uiState.value
        // Without a resolved stop (still loading, error) there is nothing to save.
        val station = state.currentStation ?: return

        viewModelScope.launch {
            if (state.isFavorite) {
                favoritesRepository.remove(station.id)
            } else {
                favoritesRepository.add(station)
            }
        }
    }

    fun onRetry() {
        load(_uiState.value.station)
    }

    /**
     * Pull-to-refresh: reload the same stop without replacing the board
     * with a spinner.
     */
    fun onRefresh() {
        load(station = stationToRefresh(), mode = LoadMode.PullToRefresh)
    }

    /**
     * Called by the screen as soon as it becomes visible (`LifecycleStartEffect`).
     */
    fun startAutoRefresh() {
        // onStart can arrive twice without onStop in between – then the loop
        // is already running, and a second one would double the requests.
        if (autoRefreshJob?.isActive == true) return

        // launch starts a coroutine and returns its Job immediately. The Job
        // lets us cancel it later (stopAutoRefresh).
        autoRefreshJob = viewModelScope.launch {
            // Endless on purpose: the loop ends when the job is cancelled.
            // delay() and join() check for that and then throw a
            // CancellationException, which ends the coroutine cleanly.
            while (true) {
                // Something is loading (start, search, pull-to-refresh): wait
                // for it instead of cancelling it. The waiting time then counts
                // from its end.
                loadJob?.join()
                delay(timeUntilNextRefresh())

                // Another stop searched while waiting? Then don't interfere,
                // wait for it at the top instead.
                if (loadJob?.isActive == true) continue

                load(station = stationToRefresh(), mode = LoadMode.Silent)
            }
        }
    }

    /** Called by the screen as soon as it is no longer visible. */
    fun stopAutoRefresh() {
        // Only cancels the waiting loop. A request in flight is a separate
        // job (loadJob) and may still finish.
        autoRefreshJob?.cancel()
        autoRefreshJob = null
    }

    fun dismissLocationProblem() {
        _uiState.update { it.copy(locationProblem = null) }
    }

    /**
     * Determines the location and loads the departures of the nearest stop.
     *
     * The UI requests the permission before calling this function.
     * [LocationProvider] still checks it again and reports
     * [com.eva.departure.domain.LocationResult.PermissionDenied] if it is missing.
     *
     * Both steps return a sealed type. The `when` over them yields either a
     * [LocationProblem] or `null` for "worked" – so `isLocating` is reset in
     * exactly one place instead of in every branch.
     */
    fun useCurrentLocation() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLocating = true, locationProblem = null) }

            val problem = when (val location = locationProvider.currentLocation()) {
                LocationResult.PermissionDenied -> LocationProblem.PermissionDenied
                LocationResult.Unavailable -> LocationProblem.NoLocation
                is LocationResult.Success -> loadNearestStation(location)
            }

            _uiState.update { it.copy(isLocating = false, locationProblem = problem) }
        }
    }

    /**
     * Runs as long as the ViewModel lives – also while the search screen is
     * on top. Whoever picks a stop there finds the board already loaded or
     * loading when coming back.
     */
    private fun observeStationSelection() {
        stationSelection.selections
            .onEach { stationName -> selectStation(stationName) }
            .launchIn(viewModelScope)
    }

    /** Favorite tapped or chosen in the search screen: load the board of this stop. */
    private fun selectStation(stationName: String) {
        _uiState.update { it.copy(station = stationName, locationProblem = null) }
        load(stationName)
    }

    /**
     * Room emits the complete new list on every change of the table. Here it
     * is only copied into the state – after add/remove nobody needs to
     * reload anything.
     */
    private fun observeFavorites() {
        favoritesRepository.observeFavorites()
            .onEach { favorites -> _uiState.update { it.copy(favorites = favorites) } }
            .launchIn(viewModelScope)
    }

    /**
     * Canonical name if a board is shown. After an error there is no
     * currentStation – then the last chosen input.
     */
    private fun stationToRefresh(): String {
        val state = _uiState.value
        return state.currentStation?.name ?: state.station
    }

    /**
     * Remaining time until the next refresh. If the board is already older
     * than the interval (app was in the background), immediately.
     */
    private fun timeUntilNextRefresh(): Duration {
        val elapsed = lastLoaded?.elapsedNow() ?: return AUTO_REFRESH_INTERVAL
        return (AUTO_REFRESH_INTERVAL - elapsed).coerceAtLeast(Duration.ZERO)
    }

    /** Returns `null` if a stop was found and loaded. */
    private suspend fun loadNearestStation(
        location: LocationResult.Success,
    ): LocationProblem? {
        val result = stationRepository.findNearestStation(
            latitude = location.latitude,
            longitude = location.longitude,
        )

        return when (result) {
            is StationResult.Failure -> LocationProblem.NoStationFound(result.error)

            is StationResult.Success -> {
                val name = result.station.name
                // Set before loading: the search bar shows the found stop
                // right away, not only after the response.
                _uiState.update { it.copy(station = name) }
                load(name)
                null
            }
        }
    }

    /**
     * @param mode What is visible while loading, see [LoadMode].
     *
     * `isRefreshing` is reset without `finally`: a load is only cancelled by
     * the next `load()`, and that one sets the value itself. A `finally` in
     * the old job, on the other hand, would run *after* the new one started –
     * pulled twice in quick succession, it would switch off the indicator of
     * the second refresh while that one is still loading.
     */
    private fun load(station: String, mode: LoadMode = LoadMode.Initial) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update {
                when (mode) {
                    // Reset currentStation: otherwise the star would still show
                    // the favorite status of the previous stop while loading.
                    LoadMode.Initial -> it.copy(
                        content = DeparturesUiState.Content.Loading,
                        currentStation = null,
                        isRefreshing = false,
                    )

                    LoadMode.PullToRefresh -> it.copy(isRefreshing = true)

                    // Show nothing: a spinner every minute would be annoying.
                    LoadMode.Silent -> it
                }
            }

            val result = departureRepository.getDepartures(station)
            // Also after an error: otherwise the board would always be "too
            // old" for timeUntilNextRefresh(), and the loop would request
            // again and again without a pause.
            lastLoaded = timeSource.markNow()

            _uiState.update {
                when (result) {
                    // Set station to the canonical name: whoever types "bern"
                    // sees "Bern" above the board.
                    is DepartureResult.Success -> it.copy(
                        station = result.station.name,
                        currentStation = result.station,
                        content = DeparturesUiState.Content.Success(
                            departures = result.departures,
                            cachedAt = result.cachedAt,
                        ),
                        isRefreshing = false,
                    )

                    // Also after a refresh: without network the board comes
                    // from the cache anyway (Success with cachedAt). Only what
                    // the cache cannot answer either ends up here.
                    is DepartureResult.Failure -> it.copy(
                        content = DeparturesUiState.Content.Error(result.error),
                        currentStation = null,
                        isRefreshing = false,
                    )
                }
            }
        }
    }

    /**
     * How [load] shows the board while it is loading. An enum instead of two
     * booleans: "pull-to-refresh and silent at the same time" cannot exist,
     * and the compiler checks the `when` above for exhaustiveness.
     */
    private enum class LoadMode {
        /** New stop: spinner instead of the board. */
        Initial,

        /** Pulled: old board stays, indicator spins. */
        PullToRefresh,

        /** Automatic: old board stays, nothing shown. */
        Silent,
    }

    private companion object {
        val AUTO_REFRESH_INTERVAL = 60.seconds
    }
}
