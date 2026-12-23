<div align="center">
  <img src="app/src/main/ic_launcher_candy-playstore.png" width="104" alt="Candy" />
  <h1>Candy</h1>
  <p>Simple offline step counter for Android built with Material 3 Expressive</p>
  <p><a href="README.md">Русский</a> • <b>English</b></p>
  <p>
    <a href="https://github.com/yourambrosia/candy_app/releases/latest"><b>Download APK</b></a>
    &nbsp;•&nbsp;
    <a href="LICENSE">MIT</a>
  </p>
</div>

<p align="center">
  <img src="docs/screenshots/today.png" width="240" alt="Today" />
  &nbsp;&nbsp;
  <img src="docs/screenshots/week.png" width="240" alt="Week" />
  &nbsp;&nbsp;
  <img src="docs/screenshots/trophies.png" width="240" alt="Trophies" />
</p>

## What's inside

- Counts steps using the phone's hardware sensor (`TYPE_STEP_COUNTER`). No internet permission, no ads, no accounts.
- Daily stats with hourly activity, weekly overview, and monthly history going back a year.
- Adaptive wallpaper colors (Material You), spring animations, and Expressive shapes.
- 4 wavy ring styles — pick one during setup or anytime in *Settings → Ring style*.
- Trophies for daily step milestones.
- One home-screen widget that adapts as you resize it (`1×1`, `1×2`, `2×1`, `2×2`, `2×3`, `3×3`, `4×1`, `4×2`).
- Local JSON backup and restore.
- Russian and English.

## Build

Requires Android 8.0+ (`minSdk 26`).

```bash
git clone https://github.com/yourambrosia/candy_app.git
cd candy_app
./gradlew assembleDebug
```

For a signed release build, add `keystore.properties` at the project root (`storeFile`, `keyAlias`, `storePassword`, `keyPassword`) and run `./gradlew assembleRelease`.
