package com.eva.abfahrt.data.local

import androidx.room3.AutoMigration
import androidx.room3.Database
import androidx.room3.RoomDatabase

/**
 * Die lokale Datenbank der App. Room erzeugt die Implementierung per KSP.
 *
 * `version` muss bei jeder Schemaänderung erhöht werden, zusammen mit einer
 * Migration – sonst stürzt die App bei bestehenden Nutzern beim Start ab.
 *
 * Version 2 bringt den Cache für die Offline-Anzeige. Die Migration von 1
 * schreibt Room selbst (`AutoMigration`): Es vergleicht dafür
 * `schemas/…/1.json` mit dem neuen Schema. Für neue Tabellen reicht das;
 * umbenannte oder gelöschte Spalten bräuchten eine `AutoMigrationSpec`.
 */
@Database(
    entities = [
        FavoriteEntity::class,
        CachedBoardEntity::class,
        CachedDepartureEntity::class,
    ],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun favoriteDao(): FavoriteDao

    abstract fun boardCacheDao(): BoardCacheDao

    companion object {
        const val NAME = "departure.db"
    }
}
