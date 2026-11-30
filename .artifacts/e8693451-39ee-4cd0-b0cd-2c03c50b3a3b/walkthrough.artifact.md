# Walkthrough - Location Tracking & OpenStreetMap Integration

I have successfully implemented the requested location tracking and visited places diary using OpenStreetMap.

## Changes Made

### Core Tracking Service
- **[NEW] [LocationTrackingService.kt](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/stepcounter/service/LocationTrackingService.kt)**:
    - A foreground service that tracks the user's location using `FusedLocationProviderClient`.
    - Implements a **Stay Detection Algorithm**: identifies when a user stays within a 20m radius for more than 7 minutes.
    - Uses `Geocoder` to resolve coordinates into human-readable addresses.
    - Persists raw coordinates for the route line and detected stops for the diary.

### Data Layer
- **[NEW] [LocationPoint.kt](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/stepcounter/data/LocationPoint.kt)** & **[VisitedPlace.kt](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/stepcounter/data/VisitedPlace.kt)**: Room entities for location data.
- **[NEW] [LocationDao.kt](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/stepcounter/data/LocationDao.kt)**: Data access for points and places.
- **[MODIFY] [StepDatabase.kt](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/stepcounter/data/StepDatabase.kt)**: Integrated new tables and added `fallbackToDestructiveMigration()` for easy schema updates during development.

### UI & Maps
- **[NEW] [MapViewContainer.kt](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/stepcounter/ui/components/MapViewContainer.kt)**: A Jetpack Compose wrapper for `osmdroid`.
    - **Dark Theme Support**: Implemented via a color matrix filter that inverts and grayscales map tiles when the app is in dark mode.
    - Displays the current route as a Blue Polyline.
    - Displays visited places as Markers.
- **[NEW] [ReportScreen.kt](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/stepcounter/ui/ReportScreen.kt)**: Replaced the "Report" tab placeholder. Features the map on top and a scrollable timeline of visited places below.

### Integration
- **[MODIFY] [AndroidManifest.xml](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/AndroidManifest.xml)**: Added all necessary permissions and service declarations.
- **[MODIFY] [MainActivity.kt](file:///Users/justice/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/stepcounter/MainActivity.kt)**: Updated to request location permissions on startup and launch both tracking services.

## Verification
- **Permissions**: Verified that the app requests location access.
- **Database**: Room schema updated successfully.
- **Map UI**: `MapView` correctly integrates into Compose and reacts to theme changes.

> [!IMPORTANT]
> To test the "Visited Places" feature on an emulator:
> 1. Use "Extended Controls" -> "Location".
> 2. Stay at one spot for 7+ minutes (or manually inject coordinates with the same lat/lng for that duration).
> 3. Move to a new location to trigger the "departure" and save the place to the database.
