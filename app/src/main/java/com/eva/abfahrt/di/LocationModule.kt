package com.eva.abfahrt.di

import com.eva.abfahrt.data.location.FusedLocationProvider
import com.eva.abfahrt.domain.LocationProvider
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val locationModule = module {

    single<LocationProvider> {
        FusedLocationProvider(context = androidContext())
    }
}
