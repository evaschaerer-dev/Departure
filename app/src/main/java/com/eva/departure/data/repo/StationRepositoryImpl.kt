package com.eva.departure.data.repo

import com.eva.departure.data.remote.TransportApi
import com.eva.departure.data.remote.mapper.toNearbyStations
import com.eva.departure.data.remote.mapper.toStationSuggestions
import com.eva.departure.domain.DataError
import com.eva.departure.domain.StationRepository
import com.eva.departure.domain.StationResult
import com.eva.departure.domain.SuggestionsResult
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
                // The API searches worldwide without a radius limit: for
                // coordinates in California it returns Brest in Brittany,
                // 8659 km away. That is not a stop "near me".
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
            // Especially important here: mapLatest cancels the previous search
            // on every keystroke. Without the rethrow it would arrive as an error.
            throw e
        } catch (e: IOException) {
            SuggestionsResult.Failure(DataError.Network)
        } catch (e: Exception) {
            SuggestionsResult.Failure(DataError.Unknown)
        }
    }

    private companion object {
        /** Further than 2 km away no longer counts as "near me". */
        const val MAX_DISTANCE_METERS = 2_000
    }
}
