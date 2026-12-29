package com.eva.departure.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eva.departure.domain.StationRepository
import com.eva.departure.domain.StationSuggestion
import com.eva.departure.domain.SuggestionsResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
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

/**
 * Haltestelle suchen, mit Vorschlägen während der Eingabe.
 *
 * Die Logik gibt es schon: im DeparturesViewModel (`onQueryChange`,
 * `observeSuggestions`, `loadSuggestions`). Sie zieht hierher um. Einfacher
 * wird sie dabei auch: Nach der Wahl schliesst sich der ganze Screen, eine
 * Liste, die wieder aufgeht, gibt es nicht mehr.
 *
 * Lebt nur, solange der Suchscreen offen ist (eigener ViewModelStore pro
 * Eintrag im Backstack). Jede Suche beginnt darum mit einem leeren Feld.
 */
class SearchViewModel(
    private val stationRepository: StationRepository,
    private val stationSelection: StationSelection,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    /**
     * Nur [onQueryChange] schreibt hier hinein, wie im DeparturesViewModel.
     * Der Flow darauf liefert die Vorschläge.
     */
    private val searchQuery = MutableStateFlow("")

    init {
        observeSuggestions()
    }

    fun onQueryChange(query: String) {
        _uiState.update { it.copy(query = query) }
        searchQuery.value = query
    }

    /** Der Screen schliesst sich danach selbst (SearchScreen). */
    fun onSuggestionClick(suggestion: StationSuggestion) {
        // Mehr braucht es nicht: Die Tafel lädt, sobald der Name ankommt.
        stationSelection.select(suggestion.name)
    }

    /**
     * Lupe auf der Tastatur: den eingetippten Text so absenden, wie er ist.
     * Die API löst ihn auf ("bern" → "Bern").
     *
     * @return `true`, wenn etwas gewählt wurde und sich der Screen schliessen
     *   soll; `false` bei leerem Feld – dann bleibt man in der Suche.
     */
    fun onSubmit(): Boolean {
        val stationName = _uiState.value.query.trim()
        if (stationName.isEmpty()) return false

        stationSelection.select(stationName)
        return true
    }

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    private fun observeSuggestions() {
        searchQuery
            .debounce { query ->
                // Kurze Eingaben brauchen keine Anfrage, also auch kein Warten:
                // Wer das Feld leert, sieht die Liste sofort verschwinden statt
                // erst nach 300 ms.
                if (query.trim().length < MIN_QUERY_LENGTH) 0L else SUGGESTION_DEBOUNCE_MS
            }
            .map { it.trim() }
            .distinctUntilChanged()
            .mapLatest { query -> loadSuggestions(query) }
            .onEach { suggestions -> _uiState.update { it.copy(suggestions = suggestions) } }
            .launchIn(viewModelScope)
    }

    private suspend fun loadSuggestions(query: String): List<StationSuggestion> {
        if (query.length < MIN_QUERY_LENGTH) return emptyList()
        return when (val result = stationRepository.searchStations(query)) {
            is SuggestionsResult.Success -> result.suggestions
            // Fehler still schlucken: Ohne Vorschläge lässt sich der Text
            // trotzdem absenden, und dann meldet die Tafel das Netzproblem.
            is SuggestionsResult.Failure -> emptyList()
        }
    }

    private companion object {
        const val SUGGESTION_DEBOUNCE_MS = 300L
        const val MIN_QUERY_LENGTH = 2
    }
}
