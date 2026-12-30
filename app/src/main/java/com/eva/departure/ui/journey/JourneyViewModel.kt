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
 * Loads a trip with all its stops.
 *
 * Koin passes the [key] in via `parametersOf(key)` (AppNavigation). Thanks to
 * `rememberViewModelStoreNavEntryDecorator`, each JourneyViewModel belongs to
 * exactly one back stack entry: going back clears it; opening another trip
 * creates a new one.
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

    /** The running request, so that a second "Retry" cancels it. */
    private var loadJob: Job? = null

    private fun load() {
        // Tapped twice quickly: without cancel two requests would run, and
        // the slower one would end up overwriting the result of the faster one.
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            // After an error, Error is still shown – show the spinner first.
            _uiState.value = JourneyUiState.Loading

            val result = journeyRepository.getJourney(
                stationId = key.stationId,
                departureId = key.departureId,
                scheduledDeparture = key.scheduledDeparture,
            )

            // `when` as an expression: if JourneyResult gets a new variant,
            // the compiler reports an error here instead of skipping it.
            _uiState.value = when (result) {
                is JourneyResult.Success -> JourneyUiState.Success(result.journey)
                is JourneyResult.Failure -> JourneyUiState.Error(result.error)
            }
        }
    }
}
