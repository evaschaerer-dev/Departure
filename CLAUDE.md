# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

# Departure – ÖV-Abfahrtsmonitor (Android)

## Ziel
Portfolio-Projekt: Kotlin + Jetpack Compose, Daten von transport.opendata.ch/v1
(/locations, /stationboard).

Die App heisst **Departure** (`app_name`, in allen Sprachen gleich). Repo,
Package `com.eva.abfahrt` und Klassen wie `AbfahrtApplication` oder
`AbfahrtTheme` tragen weiter den alten Namen.

## Stand (Dezember 2026)
Vertikale Scheibe läuft: Haltestelle eingeben oder orten → Abfahrtstafel.
Beide API-Endpunkte sind angebunden, 19 Unit-Tests grün, UI dreisprachig.

- `domain/`: `Departure`, `DataError`, `DepartureResult`, `DepartureRepository`,
  `NearbyStation`, `StationResult`, `StationRepository`, `LocationProvider`
- `data/remote/`: `TransportApi` (`getStationboard`, `getLocations`),
  DTOs und Mapper für beide Endpunkte
- `data/repo/`: `DepartureRepositoryImpl`, `StationRepositoryImpl`
  (verwirft Treffer über 2 km, sonst meldet der Emulator Brest)
- `ui/departures/`: `DeparturesViewModel`, `DeparturesScreen`,
  `StationSearchField`, `DeparturesHeader`
  (Hero-Bild `res/drawable-nodpi/hero_train.jpg`)
- `data/location/`: `FusedLocationProvider` (Play Services, Interface in domain)
- `di/`: NetworkModule, RepositoryModule, LocationModule, ViewModelModule

API-Eigenheiten (geprüft, nicht vermutet):
- Unbekannte Haltestelle → HTTP 200 mit `station: null`, **kein 404**
- `/v1/locations` liefert auch Adressen (`id: null`) und ist nicht nach
  Distanz sortiert – beides filtert `NearbyStationMapper`
- In `/v1/locations` ist `x` die Breite und `y` die Länge, nicht umgekehrt

Offen:
- Room, Navigation Compose
- Eigener Suchscreen über `/v1/locations` mit `debounce`/`flatMapLatest`
- Ungenutzte Template-Farben (`purple_*`, `teal_*`) aus `colors.xml` räumen

## Sprachen
Deutsch (`values/`, Schweizer Orthografie ohne ß), Französisch (`values-fr/`),
Italienisch (`values-it/`), Englisch (`values-en/`). Regeln:

- **Keine Literale in Composables**, alles über `stringResource(R.string.…)`.
  `when` über Sealed Types liefert die `@StringRes`-ID, nicht den fertigen
  Text – so bleibt die Prüfung auf Vollständigkeit erhalten.
- Eigennamen (`app_name`) mit `translatable="false"` markieren, sonst meldet
  Lint `MissingTranslation`.
- Im Französischen steht vor `?` und `!` ein geschütztes Leerzeichen,
  geschrieben als ` `. Apostroph als `’`, nicht `'` – das gerade
  Zeichen müsste in XML escaped werden.
- Haltestellennamen bleiben unübersetzt: Sie gehen so an die API zurück.
  `DEFAULT_STATION` ist deshalb „Bern“, nicht „Berne“.
- Uhrzeit bewusst fest auf `HH:mm` statt `ofLocalizedTime` – Schweizer
  Fahrpläne sind in allen drei Sprachregionen 24-Stunden-Zeiten.
- `androidResources { generateLocaleConfig = true }` plus
  `res/resources.properties` (`unqualifiedResLocale=de-CH`) erzeugen
  `locales_config.xml` und das `android:localeConfig` im Manifest. Damit
  erscheint die App ab Android 13 in der systemweiten Sprachwahl. Die
  Option ist in AGP 9 noch `@Incubating`.

## Launcher-Icon
Quelle ist `art/OEV-App-Logo.svg`. Daraus abgeleitet:
`drawable/ic_launcher_foreground.xml` und `ic_launcher_monochrome.xml`
(Vektoren, kein PNG), Hintergrund als `@color/ic_launcher_background`
(`#050A24`, Wert stammt aus dem SVG). Fenster und Räder sind `evenOdd`-Löcher,
nicht übermalte Flächen – nur so funktioniert die Monochrome-Ebene.
Das Motiv liegt auf 72 dp der 108-dp-Fläche; Launcher-Masken schneiden
alles ausserhalb von 72 dp weg.

## Stack (Ziel)
Kotlin (kein Java), Compose Material 3, Navigation Compose, Koin,
Retrofit + kotlinx.serialization, Room, Coroutines/Flow,
Tests: JUnit, Turbine, MockK

## Architektur
- MVVM mit unidirektionalem Datenfluss, ein `app`-Modul
- Packages unter `com.eva.abfahrt`: data (remote, repo, location), domain, ui, di
- Repository als Interface in `domain`, Impl in `data`, in Tests gefaket.
  Gilt auch für Plattformzugriffe wie `LocationProvider`.
- **ViewModel: `StateFlow<UiState>`, wobei `UiState` eine `data class` ist
  mit einem verschachtelten `sealed interface Content`
  (Loading/Success/Error).** Wäre der Sealed Type aussen, müsste jede
  Variante die Eingabefelder (`query`, `station`) mitschleppen – sie sollen
  sichtbar bleiben, während darunter geladen wird oder ein Fehler steht.
  Reine Anzeige-Screens ohne Eingaben dürfen weiter ein Sealed Interface
  als äusseren Typ haben.
- Zustand gehört ins ViewModel, nicht in `remember`/`rememberSaveable`.
  Ausnahme: alles, was an die Activity gebunden ist – etwa der
  Berechtigungs-Launcher (`rememberLauncherForActivityResult`). Ein
  ViewModel darf keine Activity kennen.
- Feldänderungen mit `_uiState.update { it.copy(…) }`, nie `.value =`
  mit neu gebautem Zustand.

## Build-Setup
AGP 9.5.3, Gradle 9.6, Kotlin 2.5.0, JVM-Toolchain 25 (Java-11-Bytecode),
compileSdk/targetSdk 37, minSdk 28. Konfigurationsspezifisches, das von
älteren Android-Projekten abweicht:

- **Alle Dependencies über den Version Catalog** `gradle/libs.versions.toml`,
  nie hartkodierte Versionen in `app/build.gradle.kts`.
- **Kein `kotlin-android`-Plugin**: AGP 9 bringt Kotlin-Support mit, applied
  wird nur `alias(libs.plugins.kotlin.compose)`.
- **compileSdk als Block**: `compileSdk { version = release(37) }`.
- **R8 über den `optimization`-Block** im Release-Build-Type, nicht über
  `isMinifyEnabled`/`proguardFiles`.
- **Keep-Rules liegen in `app/src/main/keepRules/*.keep`**, nicht in
  `proguard-rules.pro`; AGP führt alle Dateien dort zusammen.
- Configuration Cache und Build Cache sind in `gradle.properties` aktiviert.
- **Kotlin nicht unter 2.4 absenken**: kotlinx-serialization ab 1.13 bringt
  kotlin-stdlib 2.4.x mit, dessen Metadaten ein älterer Compiler nicht lesen
  kann (dann scheitern schon `apply` und `::class.java`).
- `buildConfig = true` ist aktiv, `BuildConfig.DEBUG` steuert das OkHttp-Logging.

## Regeln
- `collectAsStateWithLifecycle`, nie `collectAsState`
- Stabile Keys in LazyColumn, `remember`/`derivedStateOf` bewusst einsetzen
- Keine Exceptions bis in die UI, Fehler als Result/sealed class.
  In Repositories `CancellationException` **vor** `catch (e: Exception)`
  abfangen und weiterwerfen – sonst wird ein abgebrochener Screen als
  Fehler gemeldet.
- Kein Business-Code in Composables
- Zu jedem Screen ein zustandsloses Composable, das alles als Parameter
  bekommt und Ereignisse als Lambda meldet – nur das ist previewbar.
  Previews rufen nie die ViewModel-Variante auf (`koinViewModel()` wirft dort).
- `when` über Sealed Types als Zuweisung schreiben (`x = when (…)`), nicht
  als Anweisung: nur dann prüft der Compiler auf Vollständigkeit.
- Idiomatisches Kotlin bevorzugen (sealed, data class, Scope-Functions mit Mass)

## API-Besonderheiten beachten
Das Verhalten von transport.opendata.ch gegen die echte API prüfen, nicht
annehmen, was eine REST-API üblicherweise täte. Konkret schon passiert:
404 wird nie geliefert, und `/v1/locations` mischt Adressen unter die
Haltestellen. Beide Eigenheiten sind in Tests mit echten Antworten
festgehalten.

## Arbeitsweise
- Ich schreibe ViewModels, Flow-Logik und Screens selbst (Lernziel Kotlin).
  Claude erstellt Gerüst, DTOs, Gradle-Setup und reviewt meinen Code.
- Bei neuen Konstrukten kurz erklären, warum.
- Kleine, committbare Schritte.

## Befehle
- Build: `./gradlew assembleDebug`
- Unit-Tests: `./gradlew test` (bzw. `./gradlew :app:testDebugUnitTest`)
- Einzelner Test: `./gradlew :app:testDebugUnitTest --tests "com.eva.abfahrt.ExampleUnitTest"`
  (Methode: `--tests "com.eva.abfahrt.ExampleUnitTest.addition_isCorrect"`)
- Instrumentierte Tests (Gerät/Emulator nötig): `./gradlew :app:connectedDebugAndroidTest`
- Lint: `./gradlew lint` – Report unter `app/build/reports/lint-results-debug.html`
