# Departure

Ein Abfahrtsmonitor für den Schweizer öffentlichen Verkehr: Haltestelle suchen
oder orten lassen, die nächsten Abfahrten mit Linie, Ziel, Gleis und
Verspätung sehen und jede Fahrt mit all ihren Halten aufklappen.

Android-App in Kotlin und Jetpack Compose. Portfolio-Projekt – entsteht
öffentlich, Schritt für Schritt.

> **Status (Dezember 2026):** Alle geplanten Funktionen laufen: drei Screens
> (Abfahrtstafel, Haltestellensuche, Fahrtdetail) mit Navigation 3, lokal
> gespeicherte Favoriten und eine Offline-Anzeige der zuletzt geladenen Tafel.

## Screenshots

| Abfahrtstafel | Haltestellensuche | Fahrtdetail | Fahrtdetail (dunkel) |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/tafel.png" width="200" alt="Abfahrtstafel Luzern mit Favoriten und Abfahrten als Karten"> | <img src="docs/screenshots/suche.png" width="200" alt="Suchscreen mit Vorschlägen zur Eingabe Luzer"> | <img src="docs/screenshots/fahrt.png" width="200" alt="Fahrtdetail IR 75 von Luzern nach Zürich HB mit allen Halten"> | <img src="docs/screenshots/fahrt-dunkel.png" width="200" alt="Dasselbe Fahrtdetail im Dark Mode"> |

## Funktionen

- [x] Abfahrtstafel einer Haltestelle (Linie, Ziel, Zeit, Verspätung, Gleis)
- [x] Nächste Haltestelle über den aktuellen Standort (im Umkreis von 2 km)
- [x] Eigene Fehlertexte für keine Verbindung, unbekannte Haltestelle und
      fehlende Ortung
- [x] Deutsch, Französisch, Italienisch und Englisch, ab Android 13 pro App
      in den Systemeinstellungen wählbar
- [x] Adaptive Icon mit Monochrome-Ebene für Themed Icons
- [x] Eigener Suchscreen mit Vorschlägen während der Eingabe
- [x] Favoriten lokal speichern
- [x] Offline-Anzeige der zuletzt geladenen Daten
- [x] Pull-to-Refresh
- [x] Automatische Aktualisierung der Tafel (alle 60 s, solange sichtbar)
- [x] Fahrtdetail: alle Halte einer Fahrt an einer Linie in der Farbe des
      Verkehrsmittels

## Tech-Stack

| Bereich         | Wahl                                   |
|-----------------|----------------------------------------|
| Sprache         | Kotlin                                 |
| UI              | Jetpack Compose, Material 3            |
| Navigation      | Navigation 3                           |
| Nebenläufigkeit | Coroutines, Flow                       |
| Netzwerk        | Retrofit, kotlinx.serialization, OkHttp|
| Standort        | Fused Location Provider (Play Services)|
| Lokale Daten    | Room 3 (KSP)                           |
| DI              | Koin                                   |
| Tests           | JUnit, MockK, Turbine, Compose UI Test |

## Architektur

MVVM mit unidirektionalem Datenfluss in einem einzigen `app`-Modul.

```
com.eva.departure
├── data
│   ├── remote     Retrofit-API, DTOs, Mapper auf Domain-Modelle
│   ├── repo       Repository-Implementierungen
│   ├── local      Room-Datenbank für Favoriten und Offline-Cache
│   └── location   Standortzugriff über Play Services
├── domain         Modelle, Repository- und LocationProvider-Interfaces
├── ui/departures  Abfahrtstafel: Screen, Composables, ViewModel, UiState
├── ui/journey     Fahrtdetail: Screen, ViewModel, UiState
├── ui/search      Haltestellensuche: Screen, ViewModel, Ergebnis an die Tafel
├── ui/navigation  Navigation 3: Schlüssel der Screens und NavDisplay
└── di             Koin-Module
```

Jeder Screen hat sein ViewModel mit einem `StateFlow<…UiState>`. Bei der Tafel
ist `UiState` eine `data class` mit Haltestelle, Favoriten und Ortung und einem
verschachtelten `sealed interface Content` (`Loading`, `Success`, `Error`). So
bleiben Suchleiste und Favoriten sichtbar, während darunter geladen wird oder
ein Fehler steht.

Die Vorschläge im Suchscreen laufen über einen eigenen Flow der Suchtexte: `debounce` (300 ms) wartet, bis nicht mehr getippt wird, und
`mapLatest` bricht eine noch laufende Anfrage ab, sobald neuer Text kommt. So
kann keine langsame Antwort auf „Be“ die schnellere auf „Bern“ überschreiben.
Eingaben unter zwei Zeichen lösen keine Anfrage aus.

Favoriten liegen in einer Room-Datenbank und werden über die id der
Haltestelle gespeichert, nicht über den eingetippten Namen – die API macht aus
„bern“ die Haltestelle 8507000 „Bern“. Das ViewModel beobachtet die Tabelle als
`Flow`: Nach dem Hinzufügen oder Entfernen sendet Room die neue Liste von
selbst, niemand muss etwas neu laden.

Jede erfolgreich geladene Tafel landet zusätzlich im Offline-Cache. Fehlt die
Verbindung, antwortet das Repository mit der gespeicherten Tafel und dem
Zeitpunkt des Abrufs; die App zeigt dann „Offline – Stand HH:mm“ über den
Abfahrten. Bereits abgefahrene Verbindungen fallen weg, Tafeln älter als ein
Tag werden aufgeräumt. Meldet die API dagegen eine unbekannte Haltestelle,
bleibt der Cache aussen vor – die API hat ja geantwortet.

Pull-to-Refresh lädt die Tafel neu, ohne sie durch einen Ladekreis zu
ersetzen: Der Zustand kennt dafür ein eigenes `isRefreshing` neben
`Content.Loading`. Die alten Abfahrten bleiben sichtbar, bis die neuen da sind.

Alle 60 Sekunden aktualisiert sich die Tafel still von selbst – aber nur,
solange der Screen sichtbar ist. `LifecycleStartEffect` startet die
Schleife bei `ON_START` und beendet sie bei `ON_STOP`; im Hintergrund geht
keine Anfrage raus. Kommt die App nach längerer Pause zurück, lädt sie sofort
neu statt erst nach einer Minute. Die Wartezeit misst eine injizierte
`TimeSource`, im Test die virtuelle Zeit von `kotlinx-coroutines-test`.

Die Navigation läuft über Navigation 3. Der Back-Stack ist eine einfache
Liste von Schlüsseln: Ein Tipp auf eine Abfahrt hängt einen `JourneyKey` an,
Zurück entfernt ihn wieder. Jeder Eintrag bekommt sein eigenes ViewModel,
das beim Zurückgehen weggeräumt wird – die nächste Fahrt startet frisch.

Ein „Ergebnis zurückgeben“ kennt Navigation 3 nicht. Die gewählte Haltestelle
gelangt deshalb über ein kleines gemeinsames Objekt vom Suchscreen zur Tafel:
Die Suche legt den Namen in einen `Channel`, die Tafel nimmt ihn heraus und
lädt – noch während der Suchscreen sich schliesst. Ein `Channel` statt eines
`StateFlow`, weil eine Wahl ein Ereignis ist: Sie soll genau einmal ankommen,
auch wenn man zweimal hintereinander dieselbe Haltestelle wählt.

Einen Endpunkt für eine einzelne Fahrt hat die API nicht. Das Fahrtdetail
fragt deshalb die Tafel der Haltestelle zur geplanten Abfahrtszeit ab und
sucht dort die gewählte Fahrt; ihre Halte liefert die Tafel gleich mit.

Repositories und der Standortzugriff sind als Interface in `domain` definiert
und lassen sich in Tests durch Fakes ersetzen. Fehler werden als Werte
durchgereicht, nicht als Exceptions bis in die UI.

## Datenquelle

[Swiss public transport API](https://transport.opendata.ch) – öffentlich und
ohne API-Key nutzbar. Verwendete Endpunkte:

```
GET https://transport.opendata.ch/v1/stationboard?station=Bern&limit=20
GET https://transport.opendata.ch/v1/stationboard?id=8507000&datetime=2026-12-26 21:31
GET https://transport.opendata.ch/v1/locations?x=46.9480&y=7.4474
GET https://transport.opendata.ch/v1/locations?query=Bern&type=station
```

Einige Eigenheiten der API sind in Unit-Tests mit echten Antworten
festgehalten, weil sie nicht dem entsprechen, was man von einer REST-API
erwarten würde:

- Eine unbekannte Haltestelle liefert **HTTP 200** mit `station: null`, kein 404.
- `/locations` mischt Adressen (ohne `id`) unter die Haltestellen und sortiert
  nicht nach Distanz.
- In `/locations` ist `x` die geografische **Breite** und `y` die Länge.
- Auch die Textsuche mit `type=station` kann Adressen enthalten. Sie ist nach
  Relevanz sortiert, nicht alphabetisch.
- Die Textsuche versteht `zurich` als „Zürich“, die Umschreibung `Zuer`
  dagegen nicht.
- `/stationboard` löst die Eingabe auf und liefert id und kanonischen Namen
  zurück: `station=zurich` ergibt „Zürich HB“.
- `datetime` ist Schweizer Ortszeit und liefert auch schon abgefahrene
  Verbindungen. Jede Fahrt bringt in `passList` ihre Halte mit; ein Gleis
  steht meist nur beim ersten.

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
./gradlew :app:testDebugUnitTest --tests "com.eva.departure.ui.departures.DeparturesViewModelTest"
```

Instrumentierte Tests brauchen ein angeschlossenes Gerät oder einen Emulator:

```bash
./gradlew :app:connectedDebugAndroidTest -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true
```

Ohne die Option deinstalliert Gradle die App nach dem Lauf – samt Favoriten.

**Ortung im Emulator:** Das Emulator-Image braucht Google Play Services. Der
Standard-Standort des Emulators liegt in Kalifornien – dort findet die App im
Umkreis von 2 km keine Haltestelle. Über *Extended Controls → Location* einen
Ort in der Schweiz setzen.

Alle Abhängigkeiten werden im Version Catalog unter
[`gradle/libs.versions.toml`](gradle/libs.versions.toml) gepflegt.

**Eckdaten:** minSdk 28, targetSdk 37, AGP 9.5.3, Gradle 9.6, Kotlin 2.5.0.

## Bildnachweis

Das Titelbild der Abfahrtstafel
([`hero_train.jpg`](app/src/main/res/drawable-nodpi/hero_train.jpg)) ist mit
ChatGPT KI-generiert. Die Quelle des App-Icons liegt als SVG unter
[`art/OEV-App-Logo.svg`](art/OEV-App-Logo.svg).
