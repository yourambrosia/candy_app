# Implementation Plan - Location Tracking and Places Diary (OSM)

This plan outlines the integration of OpenStreetMap (OSM) for location tracking and an automated visited places diary in the Step Counter app.

## Proposed Changes

### 1. Permissions & Manifest
#### [MODIFY] [AndroidManifest.xml](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/AndroidManifest.xml)
- Add `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `ACCESS_BACKGROUND_LOCATION`.
- Add `FOREGROUND_SERVICE_LOCATION` (required for Android 14+).
- Declare `LocationTrackingService` with `foregroundServiceType="location"`.

### 2. Data Layer (Room)
#### [NEW] [LocationPoint.kt](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/stepcounter/data/LocationPoint.kt)
- Entity for raw breadcrumbs: `id`, `latitude`, `longitude`, `timestamp`.
#### [NEW] [VisitedPlace.kt](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/stepcounter/data/VisitedPlace.kt)
- Entity for detected stops: `id`, `address`, `arrivalTime`, `departureTime`, `latitude`, `longitude`.
#### [NEW] [LocationDao.kt](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/stepcounter/data/LocationDao.kt)
- DAO for both entities.
#### [MODIFY] [StepDatabase.kt](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/stepcounter/data/StepDatabase.kt)
- Add new entities and update version.

### 3. Background Service
#### [NEW] [LocationTrackingService.kt](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/stepcounter/service/LocationTrackingService.kt)
- Use `FusedLocationProviderClient`.
- Interval: 30-60 seconds.
- Implementation of the stay detection algorithm:
    - Check if points stay within a 20m radius for 7+ minutes.
    - On departure, use `Geocoder` for reverse geocoding.
    - Save results to `VisitedPlace` table.
- Notification management for Foreground Service.

### 4. UI (Jetpack Compose + OSM)
#### [NEW] [MapViewContainer.kt](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/stepcounter/ui/components/MapViewContainer.kt)
- `AndroidView` wrapper for `osmdroid` `MapView`.
- Support for Polyline (route) and Markers (stops).
- Dark theme implementation for the map.
#### [NEW] [ReportScreen.kt](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/stepcounter/ui/ReportScreen.kt)
- Combines `MapViewContainer` and a `LazyColumn` (Timeline).
#### [MODIFY] [MainScreen.kt](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/stepcounter/ui/MainScreen.kt)
- Replace "Report" tab placeholder with `ReportScreen`.

## Verification Plan

### Automated Tests
- Unit tests for the stay detection algorithm (using mocked location streams).
- Database integration tests for `LocationDao`.

### Manual Verification
- Deploy to a physical device/emulator.
- Verify that the notification appears when tracking starts.
- Mock locations using emulator "Extended controls" to simulate a 10-minute stay and a move.
- Check if the address is correctly resolved via Geocoder.
- Verify map theme matches app theme.
