package com.eva.departure.di

import com.eva.departure.data.location.FusedLocationProvider
import com.eva.departure.domain.LocationProvider
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val locationModule = module {

    single<LocationProvider> {
        FusedLocationProvider(context = androidContext())
    }
}
