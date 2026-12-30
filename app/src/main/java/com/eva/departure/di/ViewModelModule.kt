package com.eva.departure.di

import com.eva.departure.ui.departures.DeparturesViewModel
import com.eva.departure.ui.journey.JourneyViewModel
import com.eva.departure.ui.search.SearchViewModel
import com.eva.departure.ui.search.StationSelection
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val viewModelModule = module {

    // `single`: there must be exactly one instance, otherwise the search puts
    // its choice into a channel the board doesn't even know about.
    single { StationSelection() }

    // Spelled out instead of viewModelOf(::DeparturesViewModel): viewModelOf
    // would call get() for timeSource as well and ignore the default value.
    // This way the default applies, and only the tests set a different clock.
    viewModel {
        DeparturesViewModel(
            departureRepository = get(),
            stationRepository = get(),
            favoritesRepository = get(),
            locationProvider = get(),
            // Passed explicitly: the default in the constructor would be a
            // separate, second instance – the choice would never arrive.
            stationSelection = get(),
        )
    }

    viewModel {
        SearchViewModel(
            stationRepository = get(),
            stationSelection = get(),
        )
    }

    // `params` are the values from koinViewModel(parameters = { parametersOf(key) }).
    // params.get() fetches the first of them, matching the type JourneyKey.
    viewModel { params ->
        JourneyViewModel(
            key = params.get(),
            journeyRepository = get(),
        )
    }
}
