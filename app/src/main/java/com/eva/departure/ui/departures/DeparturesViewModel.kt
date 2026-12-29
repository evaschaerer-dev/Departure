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
     * Bringt die Haltestelle aus dem Suchscreen. In der App derselbe `single`
     * wie im SearchViewModel (siehe viewModelModule); der Default dient nur
     * den Tests, die nichts mit der Suche zu tun haben.
     */
    private val stationSelection: StationSelection = StationSelection(),
    /**
     * Woher "wie lange ist das her" kommt. In der App die monotone Systemuhr,
     * im Test `testScheduler.timeSource` – dann läuft sie mit der virtuellen
     * Zeit von `delay` und `advanceTimeBy` mit.
     */
    private val timeSource: TimeSource.WithComparableMarks = TimeSource.Monotonic,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DeparturesUiState())
    val uiState: StateFlow<DeparturesUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    private var autoRefreshJob: Job? = null

    /** Wann die angezeigte Tafel geladen wurde; `null`, solange keine da ist. */
    private var lastLoaded: ComparableTimeMark? = null

    init {
        load(DEFAULT_STATION)
        observeFavorites()
        observeStationSelection()
    }

    /** Wie eine Wahl im Suchscreen: Tafel der Favoriten-Haltestelle laden. */
    fun onFavoriteClick(station: Station) = selectStation(station.name)

    /**
     * Stern neben der Haltestelle. Die Favoritenliste im Zustand wird hier
     * bewusst nicht angefasst: Sie kommt über [observeFavorites] zurück.
     */
    fun onToggleFavorite() {
        val state = _uiState.value
        // Ohne aufgelöste Haltestelle (lädt noch, Fehler) gibt es nichts zu speichern.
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
     * Pull-to-Refresh: dieselbe Haltestelle neu laden, ohne die Tafel durch
     * einen Spinner zu ersetzen.
     */
    fun onRefresh() {
        load(station = stationToRefresh(), mode = LoadMode.PullToRefresh)
    }

    /**
     * Vom Screen aufgerufen, sobald er sichtbar wird (`LifecycleStartEffect`).
     */
    fun startAutoRefresh() {
        // onStart kann zweimal kommen, ohne onStop dazwischen – dann läuft die
        // Schleife schon, und eine zweite würde die Anfragen verdoppeln.
        if (autoRefreshJob?.isActive == true) return

        // launch startet eine Coroutine und gibt sofort ihren Job zurück. Über
        // den Job lässt sie sich später abbrechen (stopAutoRefresh).
        autoRefreshJob = viewModelScope.launch {
            // Endlos ist hier gewollt: Die Schleife endet, wenn der Job
            // abgebrochen wird. delay() und join() prüfen das und werfen dann
            // eine CancellationException, die die Coroutine sauber beendet.
            while (true) {
                // Lädt gerade etwas (Start, Suche, Pull-to-Refresh), darauf
                // warten statt es abzubrechen. Danach zählt die Wartezeit ab
                // dessen Ende.
                loadJob?.join()
                delay(timeUntilNextRefresh())

                // Während des Wartens eine andere Haltestelle gesucht? Dann
                // nicht dazwischenfunken, sondern oben auf sie warten.
                if (loadJob?.isActive == true) continue

                load(station = stationToRefresh(), mode = LoadMode.Silent)
            }
        }
    }

    /** Vom Screen aufgerufen, sobald er nicht mehr sichtbar ist. */
    fun stopAutoRefresh() {
        // Bricht nur die Warteschleife ab. Eine gerade laufende Anfrage ist
        // ein eigener Job (loadJob) und darf noch fertig werden.
        autoRefreshJob?.cancel()
        autoRefreshJob = null
    }

    fun dismissLocationProblem() {
        _uiState.update { it.copy(locationProblem = null) }
    }

    /**
     * Ermittelt den Standort und lädt die Abfahrten der nächsten Haltestelle.
     *
     * Die Berechtigung holt die UI ein, bevor sie diese Funktion aufruft.
     * [LocationProvider] prüft sie trotzdem nochmal und meldet
     * [com.eva.departure.domain.LocationResult.PermissionDenied], falls sie fehlt.
     *
     * Beide Schritte liefern einen Sealed Type. Das `when` darüber ergibt
     * entweder ein [LocationProblem] oder `null` für "hat geklappt" – so wird
     * `isLocating` an genau einer Stelle zurückgesetzt statt in jedem Zweig.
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
     * Läuft, solange das ViewModel lebt – also auch, während der Suchscreen
     * darüber liegt. Wer dort eine Haltestelle wählt, findet beim Zurückkommen
     * die Tafel schon geladen oder ladend vor.
     */
    private fun observeStationSelection() {
        stationSelection.selections
            .onEach { stationName -> selectStation(stationName) }
            .launchIn(viewModelScope)
    }

    /** Favorit angetippt oder im Suchscreen gewählt: Tafel dieser Haltestelle laden. */
    private fun selectStation(stationName: String) {
        _uiState.update { it.copy(station = stationName, locationProblem = null) }
        load(stationName)
    }

    /**
     * Room sendet bei jeder Änderung der Tabelle die komplette neue Liste.
     * Hier wird sie nur in den Zustand übernommen – nach add/remove muss
     * niemand etwas neu laden.
     */
    private fun observeFavorites() {
        favoritesRepository.observeFavorites()
            .onEach { favorites -> _uiState.update { it.copy(favorites = favorites) } }
            .launchIn(viewModelScope)
    }

    /**
     * Kanonischer Name, falls eine Tafel da ist. Nach einem Fehler gibt es
     * keine currentStation – dann die zuletzt gewählte Eingabe.
     */
    private fun stationToRefresh(): String {
        val state = _uiState.value
        return state.currentStation?.name ?: state.station
    }

    /**
     * Restliche Wartezeit bis zur nächsten Aktualisierung. Ist die Tafel schon
     * älter als das Intervall (App war im Hintergrund), sofort.
     */
    private fun timeUntilNextRefresh(): Duration {
        val elapsed = lastLoaded?.elapsedNow() ?: return AUTO_REFRESH_INTERVAL
        return (AUTO_REFRESH_INTERVAL - elapsed).coerceAtLeast(Duration.ZERO)
    }

    /** Gibt `null` zurück, wenn eine Haltestelle gefunden und geladen wurde. */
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
                // Schon vor dem Laden setzen: Die Suchleiste zeigt sofort die
                // gefundene Haltestelle, nicht erst nach der Antwort.
                _uiState.update { it.copy(station = name) }
                load(name)
                null
            }
        }
    }

    /**
     * @param mode Was während des Ladens zu sehen ist, siehe [LoadMode].
     *
     * `isRefreshing` wird ohne `finally` zurückgesetzt: Abgebrochen wird ein
     * Ladevorgang nur durch den nächsten `load()`, und der setzt den Wert
     * selbst. Ein `finally` im alten Job liefe dagegen *nach* dem Start des
     * neuen – zweimal kurz hintereinander gezogen, schaltete es den
     * Indikator des zweiten Refresh aus, während der noch lädt.
     */
    private fun load(station: String, mode: LoadMode = LoadMode.Initial) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update {
                when (mode) {
                    // currentStation zurücksetzen: Sonst zeigt der Stern während
                    // des Ladens noch den Favoritenstatus der vorherigen Haltestelle.
                    LoadMode.Initial -> it.copy(
                        content = DeparturesUiState.Content.Loading,
                        currentStation = null,
                        isRefreshing = false,
                    )

                    LoadMode.PullToRefresh -> it.copy(isRefreshing = true)

                    // Nichts anzeigen: Ein Spinner jede Minute würde stören.
                    LoadMode.Silent -> it
                }
            }

            val result = departureRepository.getDepartures(station)
            // Auch nach einem Fehler: Sonst wäre die Tafel für
            // timeUntilNextRefresh() immer "zu alt", und die Schleife fragte
            // ohne Pause wieder und wieder an.
            lastLoaded = timeSource.markNow()

            _uiState.update {
                when (result) {
                    // station auf den kanonischen Namen setzen: Wer "bern"
                    // eingibt, sieht über der Tafel "Bern".
                    is DepartureResult.Success -> it.copy(
                        station = result.station.name,
                        currentStation = result.station,
                        content = DeparturesUiState.Content.Success(
                            departures = result.departures,
                            cachedAt = result.cachedAt,
                        ),
                        isRefreshing = false,
                    )

                    // Auch nach einem Refresh: Ohne Netz kommt ohnehin die
                    // Tafel aus dem Cache (Success mit cachedAt). Hier landet
                    // nur, was auch der Cache nicht beantworten kann.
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
     * Wie [load] die Tafel anzeigt, während sie lädt. Ein enum statt zweier
     * Boolean: "Pull-to-Refresh und gleichzeitig still" kann es so gar nicht
     * geben, und das `when` oben prüft der Compiler auf Vollständigkeit.
     */
    private enum class LoadMode {
        /** Neue Haltestelle: Spinner statt Tafel. */
        Initial,

        /** Gezogen: alte Tafel bleibt, Indikator dreht sich. */
        PullToRefresh,

        /** Automatisch: alte Tafel bleibt, keine Anzeige. */
        Silent,
    }

    private companion object {
        val AUTO_REFRESH_INTERVAL = 60.seconds
    }
}
