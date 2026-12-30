# UTM Survey & Mining – Sagaing Offline Edition

Android Studio project for field GPS/UTM surveying. The app defaults to Myanmar language and includes a Settings button to switch between Myanmar and English. The selected language is saved on the device.

## Features
- WGS84 latitude/longitude to UTM conversion with automatic UTM zone selection.
- GPS coordinates, altitude, and reported GPS accuracy.
- Save survey/sample waypoints locally.
- Export saved points as CSV.
- Online road, topographic, and satellite tile sources (network required).
- Import offline XYZ tile ZIP archives and select offline topographic or satellite layers.
- Myanmar / English interface language setting.

## Build APK
1. Open this folder in Android Studio.
2. Allow Gradle sync and install the Android SDK required by the project (compileSdk 35).
3. Select **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
4. The debug APK is normally created at `app/build/outputs/apk/debug/app-debug.apk`.

## Offline map data
The project does **not** bundle Sagaing Region map tiles. Obtain or create licensed XYZ tile archives separately and import them in the app. Topographic tiles must be PNG and satellite tiles JPG, arranged as `{z}/{x}/{y}.png` or `{z}/{x}/{y}.jpg`. Map tile archives can be large. Confirm the provider's licensing and offline-use terms before downloading or distributing tiles.

## Field accuracy note
A phone's GPS accuracy varies with terrain, canopy, weather, and device quality. For cadastral or engineering-grade survey work, use a suitable survey GNSS receiver and verify the coordinate reference system and datum.
