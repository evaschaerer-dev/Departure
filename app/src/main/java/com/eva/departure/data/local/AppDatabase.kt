package com.eva.departure.data.local

import androidx.room3.AutoMigration
import androidx.room3.Database
import androidx.room3.RoomDatabase

/**
 * The app's local database. Room generates the implementation via KSP.
 *
 * `version` must be increased on every schema change, together with a
 * migration – otherwise the app crashes on start for existing users.
 *
 * Version 2 adds the cache for the offline view. Room writes the migration
 * from 1 itself (`AutoMigration`): it compares `schemas/…/1.json` with the
 * new schema. That's enough for new tables; renamed or deleted columns would
 * need an `AutoMigrationSpec`.
 *
 * Version 3 adds `cached_departure.transport_mode`. Room can also migrate a
 * new column with a default by itself.
 */
@Database(
    entities = [
        FavoriteEntity::class,
        CachedBoardEntity::class,
        CachedDepartureEntity::class,
    ],
    version = 3,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
    ],
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun favoriteDao(): FavoriteDao

    abstract fun boardCacheDao(): BoardCacheDao

    companion object {
        const val NAME = "departure.db"
    }
}
