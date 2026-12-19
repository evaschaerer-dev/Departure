# Abfahrt

Ein Abfahrtsmonitor für den Schweizer öffentlichen Verkehr: Haltestelle suchen,
nächste Abfahrten mit Linie, Ziel und Verspätung sehen.

Android-App in Kotlin und Jetpack Compose. Portfolio-Projekt – entsteht
öffentlich, Schritt für Schritt.

> **Status:** früher Projektstart. Das Gradle-Setup steht, die App zeigt aktuell
> noch den Template-Screen. Die unten beschriebene Architektur ist der
> Zielzustand.

## Geplante Funktionen

- [ ] Haltestellensuche mit Vorschlägen während der Eingabe
- [ ] Abfahrtstafel einer Haltestelle (Linie, Ziel, Zeit, Verspätung, Gleis)
- [ ] Favoriten lokal speichern
- [ ] Offline-Anzeige der zuletzt geladenen Daten
- [ ] Pull-to-Refresh und automatische Aktualisierung

## Tech-Stack

| Bereich        | Wahl                                      |
|----------------|-------------------------------------------|
| Sprache        | Kotlin                                     |
| UI             | Jetpack Compose, Material 3                |
| Navigation     | Navigation Compose                         |
| Nebenläufigkeit| Coroutines, Flow                           |
| Netzwerk       | Retrofit, kotlinx.serialization            |
| Persistenz     | Room                                       |
| DI             | Koin                                       |
| Tests          | JUnit, Turbine, MockK                      |

## Architektur

MVVM mit unidirektionalem Datenfluss in einem einzigen `app`-Modul.

```
com.eva.abfahrt
├── data
│   ├── remote   API-Service und DTOs
│   ├── local    Room-Datenbank, DAOs
│   └── repo     Repository-Implementierungen
├── domain       Modelle und Geschäftslogik
├── ui           Screens, Composables, ViewModels
└── di           Koin-Module
```

Die UI liest einen `StateFlow<UiState>` aus dem ViewModel, wobei `UiState` ein
Sealed Interface mit `Loading`, `Success` und `Error` ist. Repositories sind als
Interface definiert, damit sie in Tests durch Fakes ersetzt werden können.
Fehler werden als Werte durchgereicht, nicht als Exceptions bis in die UI.

## Datenquelle

[Swiss public transport API](https://transport.opendata.ch) – öffentlich und
ohne API-Key nutzbar. Verwendete Endpunkte:

```
GET https://transport.opendata.ch/v1/locations?query=Bern
GET https://transport.opendata.ch/v1/stationboard?station=Bern&limit=10
```

## Entwicklung

**Voraussetzungen:** Android Studio (aktuelle Version), Android SDK 37.
Das passende JDK (Toolchain 25) lädt Gradle bei Bedarf selbst herunter.

```bash
./gradlew assembleDebug   # Debug-APK bauen
./gradlew test            # Unit-Tests
./gradlew lint            # Lint-Report unter app/build/reports/
```

Einzelnen Test ausführen:

```bash
./gradlew :app:testDebugUnitTest --tests "com.eva.abfahrt.ExampleUnitTest"
```

Instrumentierte Tests brauchen ein angeschlossenes Gerät oder einen Emulator:

```bash
./gradlew :app:connectedDebugAndroidTest
```

Alle Abhängigkeiten werden im Version Catalog unter
[`gradle/libs.versions.toml`](gradle/libs.versions.toml) gepflegt.

**Eckdaten:** minSdk 28, targetSdk 37, AGP 9.5.3, Gradle 9.6, Kotlin 2.2.10.
