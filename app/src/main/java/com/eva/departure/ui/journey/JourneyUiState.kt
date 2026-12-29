package com.eva.departure.ui.journey

import com.eva.departure.domain.DataError
import com.eva.departure.domain.Journey

/**
 * Zustand des Fahrtdetails. Hier darf der Sealed Type aussen stehen: Der
 * Screen hat keine Eingabefelder, die über Laden und Fehler hinweg sichtbar
 * bleiben müssten (siehe CLAUDE.md, Architektur).
 */
sealed interface JourneyUiState {

    data object Loading : JourneyUiState

    data class Success(val journey: Journey) : JourneyUiState

    data class Error(val error: DataError) : JourneyUiState
}
