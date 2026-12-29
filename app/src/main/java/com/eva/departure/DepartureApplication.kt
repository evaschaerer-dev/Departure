package com.eva.departure

import android.app.Application
import com.eva.departure.di.databaseModule
import com.eva.departure.di.locationModule
import com.eva.departure.di.networkModule
import com.eva.departure.di.repositoryModule
import com.eva.departure.di.viewModelModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin

class DepartureApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger()
            androidContext(this@DepartureApplication)
            modules(
                networkModule,
                databaseModule,
                repositoryModule,
                locationModule,
                viewModelModule,
            )
        }
    }
}
