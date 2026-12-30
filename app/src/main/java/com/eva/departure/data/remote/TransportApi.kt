package com.eva.departure.data.remote

import com.eva.departure.data.remote.dto.LocationsResponseDto
import com.eva.departure.data.remote.dto.StationboardResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Access to https://transport.opendata.ch/v1 – public, no API key.
 *
 * The `suspend` functions return the DTO directly (not `Response<…>`):
 * Retrofit throws an exception on HTTP and network errors, which the
 * repository translates into a result type, so that no exception reaches
 * the UI.
 */
interface TransportApi {

    @GET("v1/stationboard")
    suspend fun getStationboard(
        @Query("station") station: String,
        @Query("limit") limit: Int = DEFAULT_LIMIT,
    ): StationboardResponseDto

    /**
     * Board from a given point in time, by id instead of name. This way the
     * journey detail still finds a trip even after it has left.
     *
     * Checked against the real API: [datetime] in the format
     * `yyyy-MM-dd HH:mm`, Swiss local time, the minute itself is included.
     */
    @GET("v1/stationboard")
    suspend fun getStationboardAt(
        @Query("id") stationId: String,
        @Query("datetime") datetime: String,
        @Query("limit") limit: Int = DEFAULT_LIMIT,
    ): StationboardResponseDto

    /**
     * Places near coordinates. `x` is the latitude, `y` the longitude – the
     * opposite of what you would expect from "x = horizontal".
     */
    @GET("v1/locations")
    suspend fun getLocations(
        @Query("x") latitude: Double,
        @Query("y") longitude: Double,
    ): LocationsResponseDto

    /**
     * Text search for stops. Same endpoint as above, different parameters.
     *
     * Checked against the real API: empty input returns HTTP 200 with an
     * empty list, "zurich" finds "Zürich HB", "Zuer" finds nothing. Despite
     * `type=station`, addresses (`id: null`) may be included.
     */
    @GET("v1/locations")
    suspend fun searchLocations(
        @Query("query") query: String,
        @Query("type") type: String = TYPE_STATION,
    ): LocationsResponseDto

    companion object {
        const val BASE_URL = "https://transport.opendata.ch/"
        const val DEFAULT_LIMIT = 20
        const val TYPE_STATION = "station"
    }
}
