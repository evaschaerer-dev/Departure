package com.eva.abfahrt.data.local

import androidx.room3.Database
import androidx.room3.RoomDatabase

/**
 * Die lokale Datenbank der App. Room erzeugt die Implementierung per KSP.
 *
 * `version` muss bei jeder Schemaänderung erhöht werden, zusammen mit einer
 * Migration – sonst stürzt die App bei bestehenden Nutzern beim Start ab.
 */
@Database(entities = [FavoriteEntity::class], version = 1)
abstract class AppDatabase : RoomDatabase() {

    abstract fun favoriteDao(): FavoriteDao

    companion object {
        const val NAME = "departure.db"
    }
}
