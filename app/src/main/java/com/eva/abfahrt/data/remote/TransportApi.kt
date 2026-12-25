package com.eva.abfahrt.data.remote

import com.eva.abfahrt.data.remote.dto.LocationsResponseDto
import com.eva.abfahrt.data.remote.dto.StationboardResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Zugriff auf https://transport.opendata.ch/v1 – öffentlich, kein API-Key.
 *
 * Die `suspend`-Funktion gibt das DTO direkt zurück (nicht `Response<…>`):
 * Retrofit wirft bei HTTP- und Netzwerkfehlern eine Exception, die das
 * Repository in ein `Result` übersetzt, damit keine Exception bis in die UI
 * durchschlägt.
 */
interface TransportApi {

    @GET("v1/stationboard")
    suspend fun getStationboard(
        @Query("station") station: String,
        @Query("limit") limit: Int = DEFAULT_LIMIT,
    ): StationboardResponseDto

    /**
     * Orte in der Naehe von Koordinaten. `x` ist der Breitengrad (latitude),
     * `y` der Laengengrad (longitude) - die Reihenfolge ist also umgekehrt zu
     * dem, was man von "x = horizontal" erwarten wuerde.
     */
    @GET("v1/locations")
    suspend fun getLocations(
        @Query("x") latitude: Double,
        @Query("y") longitude: Double,
    ): LocationsResponseDto

    companion object {
        const val BASE_URL = "https://transport.opendata.ch/"
        const val DEFAULT_LIMIT = 20
    }
}
