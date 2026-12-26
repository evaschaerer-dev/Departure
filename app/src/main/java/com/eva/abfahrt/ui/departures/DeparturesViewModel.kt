package com.eva.abfahrt.ui.departures

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eva.abfahrt.domain.DepartureRepository
import com.eva.abfahrt.domain.DepartureResult
import com.eva.abfahrt.domain.FavoritesRepository
import com.eva.abfahrt.domain.LocationProvider
import com.eva.abfahrt.domain.LocationResult
import com.eva.abfahrt.domain.Station
import com.eva.abfahrt.domain.StationRepository
import com.eva.abfahrt.domain.StationResult
import com.eva.abfahrt.domain.StationSuggestion
import com.eva.abfahrt.domain.SuggestionsResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DeparturesViewModel(
    private val departureRepository: DepartureRepository,
    private val stationRepository: StationRepository,
    private val favoritesRepository: FavoritesRepository,
    private val locationProvider: LocationProvider,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DeparturesUiState())
    val uiState: StateFlow<DeparturesUiState> = _uiState.asStateFlow()

    private val searchQuery = MutableStateFlow("")
    private var loadJob: Job? = null

    init {
        load(DEFAULT_STATION)
        observeSuggestions()
        observeFavorites()
    }

    fun onQueryChange(query: String) {
        // update { } liest den aktuellen Wert und schreibt den neuen in einem
        // Schritt. copy() übernimmt alle übrigen Felder unverändert.
        _uiState.update { it.copy(query = query) }
        searchQuery.value = query
    }

    fun onSuggestionClick(suggestion: StationSuggestion) {
        clearSuggestions()
        _uiState.update {
            it.copy(query = suggestion.name, station = suggestion.name, locationProblem = null)
        }
        load(suggestion.name)
    }

    fun dismissSuggestions() = clearSuggestions()

    /** Wie ein Vorschlag: Tafel der Favoriten-Haltestelle laden. */
    fun onFavoriteClick(station: Station) {
        clearSuggestions()
        _uiState.update {
            it.copy(query = station.name, station = station.name, locationProblem = null)
        }
        load(station.name)
    }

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

    fun onSearch() {
        clearSuggestions()
        val station = _uiState.value.query.trim()
        if (station.isEmpty()) return

        _uiState.update { it.copy(station = station, locationProblem = null) }
        load(station)
    }

    fun onRetry() {
        load(_uiState.value.station)
    }

    fun dismissLocationProblem() {
        _uiState.update { it.copy(locationProblem = null) }
    }

    /**
     * Ermittelt den Standort und lädt die Abfahrten der nächsten Haltestelle.
     *
     * Die Berechtigung holt die UI ein, bevor sie diese Funktion aufruft.
     * [LocationProvider] prüft sie trotzdem nochmal und meldet
     * [com.eva.abfahrt.domain.LocationResult.PermissionDenied], falls sie fehlt.
     *
     * Beide Schritte liefern einen Sealed Type. Das `when` darüber ergibt
     * entweder ein [LocationProblem] oder `null` für "hat geklappt" – so wird
     * `isLocating` an genau einer Stelle zurückgesetzt statt in jedem Zweig.
     */
    fun useCurrentLocation() {
        clearSuggestions()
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

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    private fun observeSuggestions() {
        searchQuery
            .debounce { query ->
                // Kurze Eingaben brauchen keine Anfrage, also auch kein Warten.
                // So bricht "" (aus clearSuggestions) eine laufende Suche sofort
                // ab, statt erst nach 300 ms – sonst ginge die Liste nach dem
                // Antippen eines Vorschlags kurz wieder auf.
                if (query.trim().length < MIN_QUERY_LENGTH) 0L else SUGGESTION_DEBOUNCE_MS
            }
            .map { it.trim() }
            .distinctUntilChanged()
            .mapLatest { query -> loadSuggestions(query) }
            .onEach { suggestions -> _uiState.update { it.copy(suggestions = suggestions) } }
            .launchIn(viewModelScope)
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
                // query mitsetzen, damit das Textfeld die gefundene
                // Haltestelle anzeigt statt der alten Eingabe.
                _uiState.update { it.copy(query = name, station = name) }
                load(name)
                null
            }
        }
    }

    private fun load(station: String) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            // currentStation zurücksetzen: Sonst zeigt der Stern während des
            // Ladens noch den Favoritenstatus der vorherigen Haltestelle.
            _uiState.update {
                it.copy(content = DeparturesUiState.Content.Loading, currentStation = null)
            }

            val result = departureRepository.getDepartures(station)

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
                    )

                    is DepartureResult.Failure -> it.copy(
                        content = DeparturesUiState.Content.Error(result.error),
                    )
                }
            }
        }
    }

    private suspend fun loadSuggestions(query: String): List<StationSuggestion> {
        if (query.length < MIN_QUERY_LENGTH) return emptyList()
        return when (val result = stationRepository.searchStations(query)) {
            is SuggestionsResult.Success -> result.suggestions
            // Fehler hier still schlucken: Die Tafel meldet Netzprobleme ohnehin.
            is SuggestionsResult.Failure -> emptyList()
        }
    }

    private fun clearSuggestions() {
        searchQuery.value = ""
        _uiState.update { it.copy(suggestions = emptyList()) }
    }

    private companion object {
        const val SUGGESTION_DEBOUNCE_MS = 300L
        const val MIN_QUERY_LENGTH = 2
    }
}
