package com.eva.abfahrt.data.repo

import com.eva.abfahrt.data.remote.TransportApi
import com.eva.abfahrt.data.remote.mapper.toNearbyStations
import com.eva.abfahrt.data.remote.mapper.toStationSuggestions
import com.eva.abfahrt.domain.DataError
import com.eva.abfahrt.domain.StationRepository
import com.eva.abfahrt.domain.StationResult
import com.eva.abfahrt.domain.SuggestionsResult
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

class StationRepositoryImpl(
    private val api: TransportApi,
) : StationRepository {

    override suspend fun findNearestStation(
        latitude: Double,
        longitude: Double,
    ): StationResult =
        try {
            val nearest = api.getLocations(latitude, longitude)
                .toNearbyStations()
                .firstOrNull()
                // Die API sucht weltweit ohne Umkreisgrenze: Fuer Koordinaten
                // in Kalifornien liefert sie Brest in der Bretagne, 8659 km
                // entfernt. Das ist keine Haltestelle "in meiner Naehe".
                ?.takeIf { it.distanceMeters <= MAX_DISTANCE_METERS }

            if (nearest == null) {
                StationResult.Failure(DataError.NotFound)
            } else {
                StationResult.Success(nearest)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            StationResult.Failure(DataError.Network)
        } catch (e: Exception) {
            StationResult.Failure(DataError.Unknown)
        }

    override suspend fun searchStations(query: String): SuggestionsResult {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return SuggestionsResult.Success(emptyList())

        return try {
            SuggestionsResult.Success(api.searchLocations(trimmed).toStationSuggestions())
        } catch (e: CancellationException) {
            // Wichtig hier besonders: flatMapLatest bricht die alte Suche bei
            // jedem Tastendruck ab. Ohne rethrow kaeme das als Fehler an.
            throw e
        } catch (e: IOException) {
            SuggestionsResult.Failure(DataError.Network)
        } catch (e: Exception) {
            SuggestionsResult.Failure(DataError.Unknown)
        }
    }

    private companion object {
        /** Weiter als 2 km entfernt gilt nicht mehr als "in meiner Naehe". */
        const val MAX_DISTANCE_METERS = 2_000
    }
}
