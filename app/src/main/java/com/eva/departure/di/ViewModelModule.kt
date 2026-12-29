package com.eva.departure.di

import com.eva.departure.ui.departures.DeparturesViewModel
import com.eva.departure.ui.journey.JourneyViewModel
import com.eva.departure.ui.search.SearchViewModel
import com.eva.departure.ui.search.StationSelection
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val viewModelModule = module {

    // `single`: Es muss genau ein Exemplar geben, sonst legt die Suche ihre
    // Wahl in einen Kanal, den die Tafel gar nicht kennt.
    single { StationSelection() }

    // Ausgeschrieben statt viewModelOf(::DeparturesViewModel): viewModelOf
    // würde auch für timeSource ein get() aufrufen und den Default-Wert
    // ignorieren. So gilt der Default, und nur die Tests setzen eine andere Uhr.
    viewModel {
        DeparturesViewModel(
            departureRepository = get(),
            stationRepository = get(),
            favoritesRepository = get(),
            locationProvider = get(),
            // Ausdrücklich übergeben: Der Default im Konstruktor wäre ein
            // eigenes, zweites Exemplar – die Wahl käme nie an.
            stationSelection = get(),
        )
    }

    viewModel {
        SearchViewModel(
            stationRepository = get(),
            stationSelection = get(),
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
