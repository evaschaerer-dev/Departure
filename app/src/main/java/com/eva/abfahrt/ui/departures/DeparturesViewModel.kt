package com.eva.abfahrt.ui.departures

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eva.abfahrt.domain.DepartureRepository
import com.eva.abfahrt.domain.DepartureResult
import com.eva.abfahrt.domain.LocationProvider
import com.eva.abfahrt.domain.LocationResult
import com.eva.abfahrt.domain.StationRepository
import com.eva.abfahrt.domain.StationResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DeparturesViewModel(
    private val departureRepository: DepartureRepository,
    private val stationRepository: StationRepository,
    private val locationProvider: LocationProvider,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DeparturesUiState())
    val uiState: StateFlow<DeparturesUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        load(DEFAULT_STATION)
    }

    fun onQueryChange(query: String) {
        // update { } liest den aktuellen Wert und schreibt den neuen in einem
        // Schritt. copy() übernimmt alle übrigen Felder unverändert.
        _uiState.update { it.copy(query = query) }
    }

    fun onSearch() {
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
            _uiState.update { it.copy(content = DeparturesUiState.Content.Loading) }

            val content = when (val result = departureRepository.getDepartures(station)) {
                is DepartureResult.Success ->
                    DeparturesUiState.Content.Success(result.departures)

                is DepartureResult.Failure ->
                    DeparturesUiState.Content.Error(result.error)
            }

            _uiState.update { it.copy(content = content) }
        }
    }
}
