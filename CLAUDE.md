# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

# Abfahrt – ÖV-Abfahrtsmonitor (Android)

## Ziel
Portfolio-Projekt: Kotlin + Jetpack Compose, Daten von transport.opendata.ch/v1
(/locations, /stationboard).

## Stand (Dezember 2026)
Das Projekt ist noch das unveränderte Android-Studio-Template:
nur `MainActivity` (Greeting) und `ui/theme`. Der unten beschriebene Stack und
die Paketstruktur sind **Zielzustand, nicht Ist-Zustand** – `data`, `domain`,
`di` existieren noch nicht.

Tatsächlich eingebunden sind bisher nur Compose BOM, activity-compose,
material3, core-ktx, lifecycle-runtime-ktx und junit4/espresso.
Koin, Retrofit, kotlinx.serialization, Room, Turbine und MockK fehlen noch.
Auch `lifecycle-runtime-compose` (liefert `collectAsStateWithLifecycle`) muss
erst ergänzt werden.

## Stack (Ziel)
Kotlin (kein Java), Compose Material 3, Navigation Compose, Koin,
Retrofit + kotlinx.serialization, Room, Coroutines/Flow,
Tests: JUnit, Turbine, MockK

## Architektur (Ziel)
- MVVM mit unidirektionalem Datenfluss, ein `app`-Modul
- Packages unter `com.eva.abfahrt`: data (remote, local, repo), domain, ui, di
- ViewModel: `StateFlow<UiState>` (sealed interface: Loading/Success/Error)
- Repository als Interface, Impl in data, in Tests gefaket

## Build-Setup
AGP 9.5.3, Gradle 9.6, Kotlin 2.2.10, JVM-Toolchain 25 (Java-11-Bytecode),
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

## Regeln
- `collectAsStateWithLifecycle`, nie `collectAsState`
- Stabile Keys in LazyColumn, `remember`/`derivedStateOf` bewusst einsetzen
- Keine Exceptions bis in die UI, Fehler als Result/sealed class
- Kein Business-Code in Composables
- Idiomatisches Kotlin bevorzugen (sealed, data class, Scope-Functions mit Mass)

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
