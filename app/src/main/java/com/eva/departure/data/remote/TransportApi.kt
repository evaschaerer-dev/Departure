package com.eva.departure.data.remote

import com.eva.departure.data.remote.dto.LocationsResponseDto
import com.eva.departure.data.remote.dto.StationboardResponseDto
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
     * Tafel ab einem bestimmten Zeitpunkt, über die id statt den Namen. So
     * findet das Fahrtdetail eine Fahrt auch dann noch, wenn sie schon
     * abgefahren ist.
     *
     * Geprüft gegen die echte API: [datetime] im Format `yyyy-MM-dd HH:mm`,
     * Schweizer Ortszeit, die Minute selbst ist eingeschlossen.
     */
    @GET("v1/stationboard")
    suspend fun getStationboardAt(
        @Query("id") stationId: String,
        @Query("datetime") datetime: String,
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

    /**
     * Textsuche nach Haltestellen. Gleicher Endpunkt wie oben, andere Parameter.
     *
     * Geprüft gegen die echte API: leere Eingabe gibt HTTP 200 mit leerer
     * Liste, "zurich" findet "Zürich HB", "Zuer" dagegen nichts. Trotz
     * `type=station` können Adressen (`id: null`) dabei sein.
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
