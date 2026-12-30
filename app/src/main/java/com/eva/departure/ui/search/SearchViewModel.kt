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
 * Search for a stop, with suggestions while typing.
 *
 * The logic used to live in DeparturesViewModel and moved here. It got
 * simpler on the way: after a choice the whole screen closes, so there is no
 * longer a list that opens up again.
 *
 * Lives only while the search screen is open (its own ViewModelStore per
 * back stack entry). Every search therefore starts with an empty field.
 */
class SearchViewModel(
    private val stationRepository: StationRepository,
    private val stationSelection: StationSelection,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    /**
     * Only [onQueryChange] writes to this. The flow built on it delivers the
     * suggestions.
     */
    private val searchQuery = MutableStateFlow("")

    init {
        observeSuggestions()
    }

    fun onQueryChange(query: String) {
        _uiState.update { it.copy(query = query) }
        searchQuery.value = query
    }

    /** The screen closes itself afterwards (SearchScreen). */
    fun onSuggestionClick(suggestion: StationSuggestion) {
        // Nothing more is needed: the board loads as soon as the name arrives.
        stationSelection.select(suggestion.name)
    }

    /**
     * Search key on the keyboard: submit the typed text as it is. The API
     * resolves it ("bern" → "Bern").
     *
     * @return `true` if something was chosen and the screen should close;
     *   `false` for an empty field – then you stay in the search.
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
                // Short input needs no request, so no waiting either: whoever
                // clears the field sees the list disappear immediately
                // instead of only after 300 ms.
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
            // Swallow errors silently: without suggestions the text can still
            // be submitted, and then the board reports the network problem.
            is SuggestionsResult.Failure -> emptyList()
        }
    }

    private companion object {
        const val SUGGESTION_DEBOUNCE_MS = 300L
        const val MIN_QUERY_LENGTH = 2
    }
}
