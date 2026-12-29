package com.eva.departure.ui.search

import com.eva.departure.domain.StationSuggestion

/**
 * Zustand des Suchscreens. Eine einfache data class ohne Loading/Error: Die
 * Vorschläge sind ein Extra. Schlägt die Suche fehl, bleibt die Liste leer,
 * und man kann den Text trotzdem absenden – die Tafel meldet dann den Fehler.
 */
data class SearchUiState(
    /** Was im Textfeld steht; ändert sich bei jedem Tastendruck. */
    val query: String = "",
    val suggestions: List<StationSuggestion> = emptyList(),
)
