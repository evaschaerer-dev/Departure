package com.eva.departure.domain

/**
 * Mode of transport of a departure. Determines how the UI labels the
 * departure point: platform, bay or pier.
 *
 * Derived from the API's `category` (checked against real responses): `B` bus,
 * `T` tram, `BAT` ship; trains are `S`, `IC`, `IR`, `RE`, `R`, `EC`, `ICE`
 * etc. Unknown categories count as trains – most categories are train
 * categories.
 */
enum class TransportMode {
    Train,
    Bus,
    Tram,
    Ship,
}
