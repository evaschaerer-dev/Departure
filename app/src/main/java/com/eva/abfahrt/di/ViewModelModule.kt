package com.eva.abfahrt.di

import com.eva.abfahrt.ui.departures.DeparturesViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val viewModelModule = module {

    // viewModelOf(::X) liest die Konstruktor-Parameter selbst aus und löst sie
    // über die anderen Module auf – hier also DepartureRepository.
    viewModelOf(::DeparturesViewModel)
}
