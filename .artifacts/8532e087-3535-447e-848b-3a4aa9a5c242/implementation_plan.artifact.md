# Implementation Plan - OpenStreetMap Tracking & Place Diary

This plan introduces background location tracking using OpenStreetMap (osmdroid) and an automatic diary of visited places.

## Proposed Changes

### Build Configuration & Permissions

#### [MODIFY] [libs.versions.toml](file:///Users/justice/AndroidStudioProjects/MyApplication/gradle/libs.versions.toml)
- Add `osmdroid = "6.1.20"` and `playServicesLocation = "21.3.0"`.

#### [MODIFY] [build.gradle.kts](file:///Users/justice/AndroidStudioProjects/MyApplication/app/build.gradle.kts)
- Add `org.osmdroid:osmdroid-android` and `com.google.android.gms:play-services-location` dependencies.

#### [MODIFY] [AndroidManifest.xml](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/AndroidManifest.xml)
- Add location permissions: `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `ACCESS_BACKGROUND_LOCATION`.
- Add `FOREGROUND_SERVICE_LOCATION` permission.
- Declare `LocationTrackerService`.

### Data Layer (Room)

#### [NEW] [LocationEntities.kt](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/stepcounter/data/LocationEntities.kt)
- `VisitedPlace`: id, address, arrivalTime, departureTime, latitude, longitude.
- `LocationPoint`: latitude, longitude, timestamp (for polyline).

#### [MODIFY] [StepDao.kt](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/stepcounter/data/StepDao.kt)
- Add methods for inserting/querying `VisitedPlace` and `LocationPoint`.

#### [MODIFY] [StepDatabase.kt](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/stepcounter/data/StepDatabase.kt)
- Add new entities and increment version to 2.

### Background Service

#### [NEW] [LocationTrackerService.kt](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/stepcounter/service/LocationTrackerService.kt)
- Implement a Foreground Service.
- Use `FusedLocationProviderClient` for periodic location updates.
- **Stop Detection Logic**: If location stays within 20m for > 7 minutes, record a `VisitedPlace`.
- Use `Geocoder` for reverse geocoding on arrival.
- Save `LocationPoint` for route history.

### UI Components

#### [NEW] [MapView.kt](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/stepcounter/ui/components/MapView.kt)
- Create a `Composable` wrapper for `osmdroid` `MapView`.
- Support Dark Mode tiles and Polyline drawing.

#### [MODIFY] [MainScreen.kt](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/stepcounter/ui/MainScreen.kt)
- Update the "Report" tab to show the `MapView` and a `LazyColumn` for the timeline of `VisitedPlace`.

## Verification Plan

### Manual Verification
- Deploy to device and grant location permissions (including "Allow all the time").
- Verify the map appears in the Report tab.
- Walk around and verify the polyline starts appearing on the map.
- Stay in one place for 10 minutes and verify a new entry appears in the timeline with an address.
