package com.eva.departure.ui.journey

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eva.departure.domain.JourneyRepository
import com.eva.departure.domain.JourneyResult
import com.eva.departure.ui.navigation.JourneyKey
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Lädt eine Fahrt mit allen Halten.
 *
 * Den [key] reicht Koin über `parametersOf(key)` herein (AppNavigation). Dank
 * `rememberViewModelStoreNavEntryDecorator` gehört jedes JourneyViewModel zu
 * genau einem Eintrag im Backstack: Wer zurückgeht, räumt es ab; wer eine
 * andere Fahrt öffnet, bekommt ein neues.
 */
class JourneyViewModel(
    private val key: JourneyKey,
    private val journeyRepository: JourneyRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<JourneyUiState>(JourneyUiState.Loading)
    val uiState: StateFlow<JourneyUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun onRetry() {
        load()
    }

    /** Die laufende Anfrage, damit ein zweites "Erneut versuchen" sie abbricht. */
    private var loadJob: Job? = null

    private fun load() {
        // Zweimal schnell getippt: Ohne cancel liefen zwei Anfragen, und die
        // langsamere überschriebe am Ende das Ergebnis der schnelleren.
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            // Nach einem Fehler steht noch Error da – erst den Spinner zeigen.
            _uiState.value = JourneyUiState.Loading

            val result = journeyRepository.getJourney(
                stationId = key.stationId,
                departureId = key.departureId,
                scheduledDeparture = key.scheduledDeparture,
            )

            // `when` als Ausdruck: Kommt in JourneyResult eine Variante dazu,
            // meldet der Compiler hier einen Fehler, statt sie zu übergehen.
            _uiState.value = when (result) {
                is JourneyResult.Success -> JourneyUiState.Success(result.journey)
                is JourneyResult.Failure -> JourneyUiState.Error(result.error)
            }
        }
    }
}
