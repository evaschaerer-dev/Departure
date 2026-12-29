package com.eva.departure.di

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.eva.departure.data.local.AppDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val databaseModule = module {

    // single: Eine RoomDatabase ist teuer und hält Verbindungen offen –
    // pro Prozess genau eine Instanz.
    single {
        Room.databaseBuilder<AppDatabase>(androidContext(), AppDatabase.NAME)
            // Room 3 verlangt einen Treiber. AndroidSQLiteDriver nutzt das
            // SQLite des Systems; BundledSQLiteDriver brächte eine eigene
            // Version mit (gleich auf allen Geräten, aber ~1 MB grösser).
            .setDriver(AndroidSQLiteDriver())
            .build()
    }

    single { get<AppDatabase>().favoriteDao() }
    single { get<AppDatabase>().boardCacheDao() }
}
