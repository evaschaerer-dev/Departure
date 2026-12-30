package com.eva.departure.di

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.eva.departure.data.local.AppDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val databaseModule = module {

    // single: a RoomDatabase is expensive and keeps connections open –
    // exactly one instance per process.
    single {
        Room.databaseBuilder<AppDatabase>(androidContext(), AppDatabase.NAME)
            // Room 3 requires a driver. AndroidSQLiteDriver uses the system's
            // SQLite; BundledSQLiteDriver would ship its own version (the same
            // on all devices, but ~1 MB larger).
            .setDriver(AndroidSQLiteDriver())
            .build()
    }

    single { get<AppDatabase>().favoriteDao() }
    single { get<AppDatabase>().boardCacheDao() }
}
