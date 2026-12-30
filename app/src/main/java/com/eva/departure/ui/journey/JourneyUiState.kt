package com.eva.departure.ui.journey

import com.eva.departure.domain.DataError
import com.eva.departure.domain.Journey

/**
 * State of the journey detail. Here the sealed type may be the outer type:
 * the screen has no input fields that would have to stay visible across
 * loading and errors (see CLAUDE.md, Architektur).
 */
sealed interface JourneyUiState {

    data object Loading : JourneyUiState

    data class Success(val journey: Journey) : JourneyUiState

    data class Error(val error: DataError) : JourneyUiState
}
