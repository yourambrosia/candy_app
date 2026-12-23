<div align="center">
  <img src="app/src/main/ic_launcher_candy-playstore.png" width="112" alt="Иконка Candy" />
  <h1>Candy</h1>
  <p><b>Офлайн-счётчик шагов в стиле Material 3 Expressive с адаптивным виджетом Material You для Android</b></p>
  <p>
    <b>Русский</b> • <a href="README.en.md">English</a>
  </p>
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
    <a href="https://github.com/yourambrosia/candy_app/releases/latest"><b>Скачать последний APK</b></a>
  </p>
</div>

---

## Скриншоты

<p align="center">
  <img src="docs/screenshots/today.png" width="240" alt="Экран «Сегодня»" />
  &nbsp;&nbsp;
  <img src="docs/screenshots/week.png" width="240" alt="Экран «Неделя»" />
  &nbsp;&nbsp;
  <img src="docs/screenshots/trophies.png" width="240" alt="Экран «Трофеи»" />
</p>

---

## Возможности

- **Стиль Android 16 Material 3 Expressive:** живые пружинные анимации, адаптивные цвета от обоев (Material You), заполненные иконки, плавающая нижняя панель со случайными фигурами при нажатии и проведением пальцем как на iOS.
- **4 пресета кольца шагов:** выберите один из 4 стилей волнистого кольца при первой настройке или в любой момент в *Настройки → Стиль кольца*.
- **Мастер первой настройки:** приветственный экран в стиле Google Pixel с физикой прыгающих фигур, выбором темы, цели, роста/веса и стиля кольца.
- **Статистика и графики:** подсчёт шагов через встроенный датчик телефона в фоне, график активности по часам, недельный обзор и перелистывание месяцев за год.
- **Трофеи и единый адаптивный виджет:** достижения за рекорды с волнистым прогрессом и **один** виджет на рабочий стол (Jetpack Glance), который сам меняет раскладку при растягивании под любой размер (`1×1`, `1×2`, `2×1`, `2×2`, `2×3`, `3×3`, `4×1`, `4×2`).
- **100% офлайн и приватность:** без доступа к интернету и аккаунтов; данные хранятся только у вас, а резервную копию можно сохранить в JSON-файл.
- **Языки:** Русский и English.

---

## Стек

- **Kotlin** (JVM 17), `minSdk 26`, `compileSdk 35`, `targetSdk 35`
- **UI:** Jetpack Compose + Material 3 (`MotionScheme.expressive()`, `MaterialShapes`, `LinearWavyProgressIndicator`)
- **Виджет:** Jetpack Glance (`StepWidget` с `SizeMode.Exact`)
- **Хранение:** Room (`StepDatabase` v3) + DataStore Preferences
- **Сенсоры:** Foreground `StepTrackerService` (`Sensor.TYPE_STEP_COUNTER`)

## Сборка из исходников

```bash
git clone https://github.com/yourambrosia/candy_app.git
cd candy_app
./gradlew assembleDebug
```

Для подписанной релизной сборки укажите параметры keystore в файле `keystore.properties` в корне проекта (он в `.gitignore`: `storeFile`, `keyAlias`, `storePassword`, `keyPassword`) и выполните `./gradlew assembleRelease`.

## Лицензия

Проект распространяется под лицензией [MIT License](LICENSE).
