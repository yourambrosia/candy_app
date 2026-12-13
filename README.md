<div align="center">
  <img src="app/src/main/ic_launcher_candy-playstore.png" width="112" alt="Candy app icon" />
  <h1>Candy</h1>
  <p><b>Offline Material 3 Expressive step counter & home-screen widgets for Android</b></p>
  <p>
    <a href="https://github.com/yourambrosia/candy_app/actions/workflows/build.yml">
      <img src="https://github.com/yourambrosia/candy_app/actions/workflows/build.yml/badge.svg" alt="Android CI" />
    </a>
    <a href="https://github.com/yourambrosia/candy_app/releases/latest">
      <img src="https://img.shields.io/github/v/release/yourambrosia/candy_app?label=Release" alt="Latest Release" />
    </a>
    <a href="LICENSE">
      <img src="https://img.shields.io/badge/License-MIT-blue.svg" alt="MIT License" />
    </a>
    <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84.svg" alt="Android 8.0+" />
  </p>
  <p>
    <a href="https://github.com/yourambrosia/candy_app/releases/latest"><b>⬇️ Download Latest APK</b></a>
    &nbsp;•&nbsp;
    Supports <a href="https://obtainium.imranr.dev/"><b>Obtainium</b></a> auto-updates
  </p>
</div>

---

## Features

- **Material 3 Expressive & Material You:** Spring-driven physics animations, adaptive wallpaper colors (`Dynamic Color`), floating pill navigation bar with iOS-style hold-and-slide tab switching, and grouped island settings inspired by Android 16.
- **Step Ring Studio:** Long-press the home ring (or open Settings → Step Ring Style) to pick ready-made presets, toggle a spinning flower tip indicator, and tune wave amplitude, frequency, and stroke thickness live.
- **Google Pixel-Style Setup Wizard:** Interactive first-launch onboarding with trampoline bounce shapes, height/weight metrics, daily goal stepper, and quick guide.
- **Day, Week & Year-Back Monthly Stats:** Hardware step counting (`TYPE_STEP_COUNTER`) in the background, hourly walking activity charts, and backward month navigation across your history.
- **Trophies & Streaks:** Unlockable milestone medals with springy jump animations and goal completion confetti.
- **3 Home-Screen Widgets:** Built with Jetpack Glance (`Progress Pill`, `Activity Ring`, and `Weekly History`).
- **100% Private & Offline:** No accounts, no tracking, zero `INTERNET` permission — all step data stays on your device, with one-tap JSON backup & restore.
- **Languages:** English & Русский.

---

## Возможности (RU)

- **Стиль Android 16 Material 3 Expressive:** живые пружинные анимации, адаптивные цвета от обоев (Material You), плавающая нижняя панель и верхний переключатель `Д / Н / М` с проведением пальцем как на iOS.
- **Дизайн кольца шагов:** удерживайте палец на кольце главного экрана (или зайдите в *Настройки → Дизайн кольца шагов*), чтобы выбрать готовый стиль, вращающийся цветок на кончике волны, высоту и частоту волны и толщину линии.
- **Мастер первой настройки:** приветственный экран в стиле Google Pixel с физикой фигур, выбором цели, роста/веса и стиля кольца.
- **Статистика и графики:** подсчёт шагов через встроенный датчик телефона в фоне, график активности по часам, недельный обзор и перелистывание месяцев за год.
- **Трофеи и виджеты:** достижения за рекорды и серии дней подряд, а также 3 вида виджетов на рабочий стол (Jetpack Glance).
- **100% офлайн и приватность:** без доступа к интернету и аккаунтов; данные хранятся только у вас, а резервную копию можно сохранить в JSON-файл.

---

## Tech Stack

- **Kotlin** (JVM 17), `minSdk 26`, `compileSdk 35`, `targetSdk 35`
- **UI:** Jetpack Compose + Material 3 (`MotionScheme.expressive()`, `MaterialShapes`, `LinearWavyProgressIndicator`)
- **Widgets:** Jetpack Glance (`StepWidget`, `CircularStepWidget`, `WeeklyStepWidget`)
- **Storage:** Room (`StepDatabase` v3) + DataStore Preferences
- **Sensors:** Foreground `StepTrackerService` (`Sensor.TYPE_STEP_COUNTER`)

## Build from Source

```bash
git clone https://github.com/yourambrosia/candy_app.git
cd candy_app
./gradlew assembleDebug
```

For a signed release build, place your keystore details in a gitignored `keystore.properties` at the project root (`storeFile`, `keyAlias`, `storePassword`, `keyPassword`) and run `./gradlew assembleRelease`.

## License

Licensed under the [MIT License](LICENSE).
