package com.eva.abfahrt.di

import com.eva.abfahrt.ui.departures.DeparturesViewModel
import com.eva.abfahrt.ui.journey.JourneyViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val viewModelModule = module {

    // Ausgeschrieben statt viewModelOf(::DeparturesViewModel): viewModelOf
    // würde auch für timeSource ein get() aufrufen und den Default-Wert
    // ignorieren. So gilt der Default, und nur die Tests setzen eine andere Uhr.
    viewModel {
        DeparturesViewModel(
            departureRepository = get(),
            stationRepository = get(),
            favoritesRepository = get(),
            locationProvider = get(),
        )
    }

    // `params` sind die Werte aus koinViewModel(parameters = { parametersOf(key) }).
    // params.get() holt den ersten davon, passend zum Typ JourneyKey.
    viewModel { params ->
        JourneyViewModel(
            key = params.get(),
            journeyRepository = get(),
        )
    }
}
