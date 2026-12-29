package com.eva.departure.domain

/**
 * Fehlerfälle beim Laden von Abfahrten.
 *
 * Bewusst ohne Retrofit-Bezug: `IOException` und `HttpException` werden im
 * Repository hierhin übersetzt, damit ViewModel und UI nichts vom
 * Netzwerk-Stack wissen müssen.
 */
sealed interface DataError {

    /** Kein Netz, Timeout oder Server nicht erreichbar. */
    data object Network : DataError

    /** Haltestelle unbekannt oder ohne Abfahrtstafel. */
    data object NotFound : DataError

    /** Alles Übrige: unerwarteter Statuscode, unlesbare Antwort. */
    data object Unknown : DataError
}
