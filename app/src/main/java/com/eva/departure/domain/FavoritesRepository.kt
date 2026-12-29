package com.eva.departure.domain

import kotlinx.coroutines.flow.Flow

/**
 * Lokal gespeicherte Lieblingshaltestellen.
 *
 * Anders als die Netz-Repositories ohne Result-Typ: Lokale Datenbankzugriffe
 * scheitern praktisch nur bei vollem Speicher oder kaputter Datei, und dafür
 * hätte die UI ohnehin keine sinnvolle Reaktion.
 */
interface FavoritesRepository {

    /**
     * Alle Favoriten in der Reihenfolge, in der sie hinzugefügt wurden.
     *
     * Ein Flow, kein einmaliges Lesen: Room sendet bei jeder Änderung der
     * Tabelle automatisch eine neue Liste. Das ViewModel muss nach
     * [add] oder [remove] also nichts neu laden.
     */
    fun observeFavorites(): Flow<List<Station>>

    /** Ist die Haltestelle schon Favorit, passiert nichts – auch die Reihenfolge bleibt. */
    suspend fun add(station: Station)

    suspend fun remove(stationId: String)
}
