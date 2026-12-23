<div align="center">
  <img src="app/src/main/ic_launcher_candy-playstore.png" width="112" alt="Candy app icon" />
  <h1>Candy</h1>
  <p><b>Offline Material 3 Expressive step counter & adaptive Material You widget for Android</b></p>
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
    <a href="https://github.com/yourambrosia/candy_app/releases/latest"><b>Download Latest APK</b></a>
    &nbsp;•&nbsp;
    Supports <a href="https://obtainium.imranr.dev/"><b>Obtainium</b></a> auto-updates
  </p>
</div>

---

## Screenshots

<p align="center">
  <img src="docs/screenshots/today.png" width="240" alt="Today screen" />
  &nbsp;&nbsp;
  <img src="docs/screenshots/week.png" width="240" alt="Week screen" />
  &nbsp;&nbsp;
  <img src="docs/screenshots/trophies.png" width="240" alt="Trophies screen" />
</p>

---

## Features

- **Material 3 Expressive & Material You:** Spring-driven physics animations, adaptive wallpaper colors (`Dynamic Color`), filled icons, floating pill navigation bar with random Expressive shapes on tap and iOS-style hold-and-slide tab switching, and grouped island settings inspired by Android 16.
- **4 Step Ring Presets:** Choose from 4 wavy progress ring styles during onboarding or anytime in *Settings → Ring style*.
- **Google Pixel-Style Setup Wizard:** Interactive first-launch onboarding with trampoline bounce shapes, theme selection, daily goal, height/weight metrics, ring style, and quick guide.
- **Day, Week & Year-Back Monthly Stats:** Hardware step counting (`TYPE_STEP_COUNTER`) in the background, hourly walking activity charts, and backward month navigation across your history.
- **Trophies & Streaks:** Unlockable milestone medals with springy jump animations and wavy progress indicators.
- **One Adaptive Home-Screen Widget:** Built with Jetpack Glance (`SizeMode.Exact`) — automatically transforms across `1×1`, `1×2`, `2×1`, `2×2`, `2×3`, `3×3`, `4×1`, and `4×2` grid sizes as you resize it, using Material You colors.
- **100% Private & Offline:** No accounts, no tracking, zero `INTERNET` permission — all step data stays on your device, with one-tap JSON backup & restore.
- **Languages:** English & Русский.

---

## Возможности (RU)

- **Стиль Android 16 Material 3 Expressive:** живые пружинные анимации, адаптивные цвета от обоев (Material You), заполненные иконки, плавающая нижняя панель со случайными фигурами при нажатии и проведением пальцем как на iOS.
- **4 пресета кольца шагов:** выберите один из 4 стилей волнистого кольца при первой настройке или в любой момент в *Настройки → Стиль кольца*.
- **Мастер первой настройки:** приветственный экран в стиле Google Pixel с физикой прыгающих фигур, выбором темы, цели, роста/веса и стиля кольца.
- **Статистика и графики:** подсчёт шагов через встроенный датчик телефона в фоне, график активности по часам, недельный обзор и перелистывание месяцев за год.
- **Трофеи и единый адаптивный виджет:** достижения за рекорды с волнистым прогрессом и **один** виджет на рабочий стол (Jetpack Glance), который сам меняет раскладку при растягивании под любой размер (`1×1`, `1×2`, `2×1`, `2×2`, `2×3`, `3×3`, `4×1`, `4×2`).
- **100% офлайн и приватность:** без доступа к интернету и аккаунтов; данные хранятся только у вас, а резервную копию можно сохранить в JSON-файл.

---

## Tech Stack

- **Kotlin** (JVM 17), `minSdk 26`, `compileSdk 35`, `targetSdk 35`
- **UI:** Jetpack Compose + Material 3 (`MotionScheme.expressive()`, `MaterialShapes`, `LinearWavyProgressIndicator`)
- **Widget:** Jetpack Glance (`StepWidget` with `SizeMode.Exact`)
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
