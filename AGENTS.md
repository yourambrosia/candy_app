# AGENTS.md — Candy (`candy_app`)

## Что за проект
**Candy** (`com.hello.candy`) — полностью офлайн Android-трекер шагов в стиле Android 16 Material 3 Expressive: живые анимации фигур и пружин, настраиваемое кольцо прогресса, статистика по дням (с почасовой активностью), неделям и месяцам (с перелистыванием за год), система достижений, виджеты рабочего стола и экспорт/импорт резервных копий JSON. Разрешения на интернет удалены — все данные хранятся локально на устройстве.

## Стек
- **Язык / SDK:** Kotlin (JVM 17), `minSdk 26`, `compileSdk 35`, `targetSdk 35`.
- **UI и виджеты:** Jetpack Compose + Material 3 (`1.5.0-alpha01`, `MotionScheme.expressive()`, `MaterialShapes`, `LinearWavyProgressIndicator`), Navigation Compose, **Jetpack Glance** (`StepWidget`, `CircularStepWidget`, `WeeklyStepWidget`).
- **Данные:** Room (`StepDatabase` v3, `StepDao`, схемы в `app/schemas`), DataStore Preferences (`ThemeSettings` + быстрый кэш `settings_fast`).
- **Сенсоры и уведомления:** `StepTrackerService` (встроенный аппаратный датчик шагов `TYPE_STEP_COUNTER`), `GoalNotificationHelper` (поздравление с дневной целью).

## Как запустить и протестировать
- **Сборка Debug APK:**
  ```bash
  ./gradlew assembleDebug
  ```
- **Сборка Release APK:**
  ```bash
  ./gradlew assembleRelease
  ```
- **Unit-тесты:**
  ```bash
  ./gradlew testDebugUnitTest
  ```

## Основные экраны и компоненты
- `MainScreen.kt`: верхняя панель (`PeriodToggleGroup` с поддержкой нажатий и проведения пальцем как на iOS) и плавающая нижняя панель (`FloatingBottomBar` с прозрачным фоном, пружинной анимацией и шаговым наклоном иконок).
- `TodayScreen.kt` / `WeekView.kt` / `MonthView.kt`: статистика за день, неделю и месяц с почасовыми графиками (`WalkingCharts.kt`) и перелистыванием по месяцам.
- `RingDesignSheet.kt` / `ExpressiveCircularProgress.kt`: студия кастомизации кольца шагов (пресеты, наконечник в виде вращающегося цветка, амплитуда, частота и толщина волны).
- `OnboardingScreen.kt` / `SetupShapes.kt`: мастер первой настройки в стиле Google Pixel с физикой прыгающих фигур, выбором оформления, шагов, параметров тела и стиля кольца.
- `AchievementsScreen.kt` и `SettingsScreen.kt`: трофеи с пружинной анимацией прыжка и сгруппированные настройки в стиле Android 16.

## Что можно развивать дальше
- Покрытие бизнес-логики (`MainViewModel`, `StepRepository`, `StepMetrics`) unit-тестами.
- Возвращение опциональной синхронизации Health Connect, когда понадобится перенос истории из сторонних приложений.
