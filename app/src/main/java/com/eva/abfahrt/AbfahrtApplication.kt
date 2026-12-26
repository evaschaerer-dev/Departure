package com.eva.abfahrt

import android.app.Application
import com.eva.abfahrt.di.databaseModule
import com.eva.abfahrt.di.locationModule
import com.eva.abfahrt.di.networkModule
import com.eva.abfahrt.di.repositoryModule
import com.eva.abfahrt.di.viewModelModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin

class AbfahrtApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger()
            androidContext(this@AbfahrtApplication)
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
