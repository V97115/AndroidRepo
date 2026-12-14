# FitTracker — Inteligentny Dziennik Aktywności Fizycznej

FitTracker to natywna aplikacja mobilna na system Android, napisana w języku Kotlin z wykorzystaniem Jetpack Compose oraz Material Design 3. Aplikacja pozwala na kompleksowe zarządzanie treningami siłowymi oraz aktywnościami terenowymi (cardio) z wykorzystaniem lokalnej bazy danych Room, usług lokalizacyjnych GPS oraz powiadomień w tle (WorkManager).

## Główne funkcjonalności

 Pulpit (Dashboard): Podsumowanie aktywności z ostatnich 7 dni (liczba treningów, łączna objętość w kg, przebyty dystans GPS) oraz szybki start treningu.
 Plany treningowe i Edytor: Tworzenie, edycja i usuwanie własnych planów treningowych z listą ćwiczeń, docelową liczbą serii i powtórzeń oraz walidacją formularzy.
 Aktywny trening (2 tryby):
   Tryb Siłowy: Rejestrowanie serii, ciężarów i powtórzeń, dodawanie ćwiczeń w locie, odhaczanie ukończonych serii oraz automatyczny stoper przerwy (60 s).
   Tryb Cardio (GPS): Śledzenie przebytego dystansu w czasie rzeczywistym (z filtrowaniem szumu GPS), pomiar czasu oraz obliczanie średniego tempa (`min/km`).
 Statystyki i Historia: Wizualizacja postępów za pomocą autorskich wykresów: wykres słupkowy objętości treningowej, wykres liniowy szacowanego rekordu 1RM (wzór Epleya) oraz pełna historia sesji.
 Ustawienia i Powiadomienia: Przełącznik motywu jasnego/ciemnego zapisywany w DataStore oraz cykliczne przypomnienia o treningu realizowane przez WorkManager (z możliwością wysłania powiadomienia testowego).

## Stos technologiczny

 Język: Kotlin
 UI: Jetpack Compose, Material 3, Navigation Compose, Canvas API
 Architektura: MVVM (Model-View-ViewModel) + Repository Pattern, Kotlin Coroutines & StateFlow
 Baza danych i preferencje: Room (SQLite), Jetpack DataStore (Preferences)
 Usługi systemowe: Google Play Services Location (`FusedLocationProviderClient`), WorkManager
 Testy: JUnit 4, MockK, Coroutines Test, Room Testing, Compose UI Test / Espresso

## Wymagania środowiskowe

 Android Studio: Ladybug (2024.2) lub nowszy
 JDK: 17
 Min SDK: 26 (Android 8.0 Oreo)
 Target / Compile SDK: 35+
 Urządzenie / Emulator: z obsługą Google Play Services wymagane do działania GPS

## Uruchomienie projektu

1. Sklonuj repozytorium:
   ```bash
   git clone https://github.com/V97115/AndroidRepo
   cd FitTracker
   ```
2. Otwórz projekt w Android Studio i poczekaj na zakończenie synchronizacji Gradle.
3. Wybierz urządzenie lub emulator i kliknij Run (▶) lub zbuduj plik APK z terminala:
   ```powershell
   .\gradlew assembleDebug
   ```
   Plik instalacyjny zostanie wygenerowany w ścieżce: `app/build/outputs/apk/debug/app-debug.apk`.

## Uruchomienie testów automatycznych

 Testy jednostkowe (JVM):
  ```powershell
  .\gradlew testDebugUnitTest
  ```
 Testy instrumentalne (Baza Room + UI Compose — wymaga podłączonego urządzenia lub emulatora):
  ```powershell
  .\gradlew connectedDebugAndroidTest
  ```