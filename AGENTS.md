# AGENTS.md — Xtal (`xtal_app`)

## Что за проект
**Xtal** (`com.hello.candy`) — Android-приложение трекера шагов, маршрутов/локаций и активности с виджетами рабочего стола, статистикой по дням/неделям/месяцам, системой достижений и интеграцией с Health Connect и картами OpenStreetMap.

## Стек
- **Язык / SDK:** Kotlin (JVM 17), `minSdk 26`, `compileSdk 35`.
- **UI и виджеты:** Jetpack Compose + Material 3, Navigation Compose, **Jetpack Glance** (`StepWidget`, `CircularStepWidget`, `WeeklyStepWidget`).
- **Данные:** Room (`StepDatabase`, `StepDao`, `LocationDao`, схемы в `app/schemas`), DataStore Preferences.
- **Сенсоры, карты и здоровье:** `StepTrackerService`, `LocationTrackingService` (`play-services-location`), `HealthConnectManager` (`androidx.health.connect`), карты `osmdroid-android` (без платных ключей Google Maps).
- **Размер кодовой базы:** ~7.4 тыс. строк Kotlin (~40 модульных файлов).

## Как запустить и протестировать
- **Сборка APK (Windows / macOS):**
  ```bash
  # Windows:
  gradlew.bat assembleDebug
  # macOS/Linux:
  ./gradlew assembleDebug
  ```
- **Unit-тесты:**
  ```bash
  gradlew.bat testDebugUnitTest
  ```
- Открывается напрямую в **Android Studio** на Windows.

## Что уже сделано
- Полноценный главный экран со статистикой (`TodayScreen`, `WeekView`, `MonthView`, `ReportScreen`, `AchievementsScreen`, `SettingsScreen`).
- 3 типа виджетов на рабочий стол (Glance), фоновые сервисы шагомера и геолокации, карта маршрутов на OSMDroid, синхронизация с Health Connect.

## Что осталось
- Покрытие бизнес-логики (`MainViewModel`, `StepRepository`, `HealthConnectManager`) реальными unit-тестами (сейчас в `test/` только шаблон `ExampleUnitTest`).
