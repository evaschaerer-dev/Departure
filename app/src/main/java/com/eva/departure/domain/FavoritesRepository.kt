package com.eva.departure.domain

import kotlinx.coroutines.flow.Flow

/**
 * Favourite stops stored locally.
 *
 * Unlike the network repositories, without a result type: local database
 * access practically only fails on a full disk or a corrupt file, and the UI
 * would have no sensible reaction to that anyway.
 */
interface FavoritesRepository {

    /**
     * All favourites in the order they were added.
     *
     * A Flow, not a one-off read: Room automatically emits a new list on every
     * change to the table. So the ViewModel doesn't need to reload anything
     * after [add] or [remove].
     */
    fun observeFavorites(): Flow<List<Station>>

    /** If the stop is already a favourite, nothing happens – the order stays too. */
    suspend fun add(station: Station)

    suspend fun remove(stationId: String)
}
