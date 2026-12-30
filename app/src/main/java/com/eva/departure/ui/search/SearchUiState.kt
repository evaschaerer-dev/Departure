package com.eva.departure.ui.search

import com.eva.departure.domain.StationSuggestion

/**
 * State of the search screen. A plain data class without Loading/Error: the
 * suggestions are an extra. If the search fails, the list stays empty, and
 * the text can still be submitted – the board then reports the error.
 */
data class SearchUiState(
    /** What's in the text field; changes on every keystroke. */
    val query: String = "",
    val suggestions: List<StationSuggestion> = emptyList(),
)
