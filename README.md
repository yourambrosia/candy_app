<div align="center">
  <img src="app/src/main/ic_launcher_candy-playstore.png" width="104" alt="Candy" />
  <h1>Candy</h1>
  <p>Простой офлайн-счётчик шагов для Android в стиле Material 3 Expressive</p>
  <p><b>Русский</b> • <a href="README.en.md">English</a></p>
  <p>
    <a href="https://github.com/yourambrosia/candy_app/releases/latest"><b>Скачать APK</b></a>
    &nbsp;•&nbsp;
    <a href="LICENSE">MIT</a>
  </p>
</div>

<p align="center">
  <img src="docs/screenshots/today.png" width="240" alt="Сегодня" />
  &nbsp;&nbsp;
  <img src="docs/screenshots/week.png" width="240" alt="Неделя" />
  &nbsp;&nbsp;
  <img src="docs/screenshots/trophies.png" width="240" alt="Трофеи" />
</p>

## Что внутри

- Шаги считаются через встроенный датчик телефона (`TYPE_STEP_COUNTER`), без интернета, рекламы и аккаунтов.
- Статистика за день (с разбивкой по часам), неделю и по месяцам за год.
- Цвета подтягиваются из обоев (Material You), много пружинных анимаций и фигур.
- 4 стиля волнистого кольца — выбираются при первом запуске или в *Настройки → Стиль кольца*.
- Трофеи за пройденные шаги.
- Один виджет на рабочий стол — сам перестраивается под размер от `1×1` до `4×2` и `3×3`.
- Бэкап и восстановление истории в JSON.
- Языки: русский и английский.

## Сборка

Нужен Android 8.0+ (`minSdk 26`).

```bash
git clone https://github.com/yourambrosia/candy_app.git
cd candy_app
./gradlew assembleDebug
```

Для релизной сборки с подписью нужен `keystore.properties` в корне (`storeFile`, `keyAlias`, `storePassword`, `keyPassword`) и `./gradlew assembleRelease`.
