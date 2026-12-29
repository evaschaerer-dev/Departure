package com.eva.departure.data.repo

import com.eva.departure.data.local.FavoriteDao
import com.eva.departure.data.local.FavoriteEntity
import com.eva.departure.domain.FavoritesRepository
import com.eva.departure.domain.Station
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock

class FavoritesRepositoryImpl(
    private val dao: FavoriteDao,
    /** Injiziert statt `System.currentTimeMillis()`, damit Tests die Zeit festlegen können. */
    private val clock: Clock = Clock.systemUTC(),
) : FavoritesRepository {

    override fun observeFavorites(): Flow<List<Station>> =
        dao.observeAll().map { entities -> entities.map { it.toStation() } }

    override suspend fun add(station: Station) {
        dao.insert(
            FavoriteEntity(
                stationId = station.id,
                name = station.name,
                addedAt = clock.millis(),
            ),
        )
    }

    override suspend fun remove(stationId: String) {
        dao.delete(stationId)
    }
}

private fun FavoriteEntity.toStation() = Station(id = stationId, name = name)
