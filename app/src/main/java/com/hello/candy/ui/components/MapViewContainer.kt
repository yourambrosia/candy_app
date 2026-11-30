/**
 * MapViewContainer.kt
 * 
 * Component that displays a map for route tracking in the Candy app.
 */
package com.hello.candy.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.viewinterop.AndroidView
import com.hello.candy.data.LocationPoint
import com.hello.candy.data.VisitedPlace
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MapViewContainer(
    points: List<LocationPoint>,
    places: List<VisitedPlace>,
    isDarkTheme: Boolean,
    centerTarget: GeoPoint?,
    onCenterTargetFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    
    // Initialize OSM configuration
    Configuration.getInstance().userAgentValue = context.packageName

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(org.osmdroid.views.CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(16.0)
        }
    }

    val myLocationOverlay = remember {
        MyLocationNewOverlay(GpsMyLocationProvider(context), mapView).apply {
            enableMyLocation()
            enableFollowLocation()
            
            // Set custom modern location indicator icons
            try {
                val person = createMyLocationBitmap(context)
                val direction = createMyDirectionBitmap(context)
                setPersonIcon(person)
                setDirectionIcon(direction)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // Centering overlay logic
    LaunchedEffect(centerTarget) {
        centerTarget?.let {
            mapView.controller.animateTo(it, 18.0, 1000L)
            onCenterTargetFinished()
        }
    }

    // Handle dark theme styling of map tile colors via matrix filters
    LaunchedEffect(isDarkTheme) {
        if (isDarkTheme) {
            val inverseMatrix = ColorMatrix(floatArrayOf(
                -1.0f, 0.0f, 0.0f, 0.0f, 255.0f,
                0.0f, -1.0f, 0.0f, 0.0f, 255.0f,
                0.0f, 0.0f, -1.0f, 0.0f, 255.0f,
                0.0f, 0.0f, 0.0f, 1.0f, 0.0f
            ))
            
            val destinationMatrix = ColorMatrix().apply {
                setSaturation(0f)
                postConcat(inverseMatrix)
            }
            
            val filter = ColorMatrixColorFilter(destinationMatrix)
            mapView.getOverlayManager().getTilesOverlay().setColorFilter(filter)
        } else {
            mapView.getOverlayManager().getTilesOverlay().setColorFilter(null)
        }
    }

    // Polylines drawing
    var currentPolyline by remember { mutableStateOf<Polyline?>(null) }
    LaunchedEffect(points) {
        // Clear old polyline
        currentPolyline?.let { mapView.overlays.remove(it) }
        
        if (points.isNotEmpty()) {
            val polyline = Polyline().apply {
                outlinePaint.color = Color.parseColor("#00E5FF") // Original blue/cyan color
                outlinePaint.strokeWidth = 8f
                setPoints(points.map { GeoPoint(it.latitude, it.longitude) })
            }
            mapView.overlays.add(polyline)
            currentPolyline = polyline
            
            // If follow mode is off, center on the latest coordinate
            if (!myLocationOverlay.isFollowLocationEnabled()) {
                mapView.controller.setCenter(GeoPoint(points.last().latitude, points.last().longitude))
            }
        } else {
            currentPolyline = null
        }
        mapView.invalidate()
    }

    // Visited places markers overlay
    val placeMarkers = remember { mutableStateListOf<Marker>() }
    LaunchedEffect(places) {
        placeMarkers.forEach { mapView.overlays.remove(it) }
        placeMarkers.clear()

        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

        places.forEach { place ->
            val marker = Marker(mapView).apply {
                position = GeoPoint(place.latitude, place.longitude)
                title = place.address
                snippet = "Arrival: ${timeFormat.format(Date(place.arrivalTime))}\nDeparture: ${timeFormat.format(Date(place.departureTime))}"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                
                try {
                    icon = createVisitedPlaceDrawable(context)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            mapView.overlays.add(marker)
            placeMarkers.add(marker)
        }
        mapView.invalidate()
    }

    // Map Lifecycle attaching
    DisposableEffect(mapView) {
        if (!mapView.overlays.contains(myLocationOverlay)) {
            mapView.overlays.add(myLocationOverlay)
        }
        
        onDispose {
            myLocationOverlay.disableMyLocation()
            myLocationOverlay.disableFollowLocation()
            mapView.onDetach()
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier.clipToBounds()
    )
}

// Programmatic drawing of custom marker shapes for maps
private fun createMyLocationBitmap(context: Context): Bitmap {
    val size = (24 * context.resources.displayMetrics.density).toInt()
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    
    val paint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
    }
    
    // Outer white ring
    paint.color = Color.WHITE
    canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
    
    // Inner blue dot
    paint.color = Color.parseColor("#00E5FF")
    canvas.drawCircle(size / 2f, size / 2f, size * 0.35f, paint)
    
    return bitmap
}

private fun createMyDirectionBitmap(context: Context): Bitmap {
    val size = (24 * context.resources.displayMetrics.density).toInt()
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    
    val paint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
        color = Color.parseColor("#00E5FF")
    }
    
    // Simple Arrow shape
    val path = android.graphics.Path().apply {
        moveTo(size / 2f, 0f)
        lineTo(size * 0.15f, size.toFloat())
        lineTo(size / 2f, size * 0.75f)
        lineTo(size * 0.85f, size.toFloat())
        close()
    }
    canvas.drawPath(path, paint)
    return bitmap
}

private fun createVisitedPlaceDrawable(context: Context): Drawable {
    val size = (16 * context.resources.displayMetrics.density).toInt()
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    
    val paint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
    }
    
    // Red circle with white border
    paint.color = Color.WHITE
    canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
    
    paint.color = Color.RED
    canvas.drawCircle(size / 2f, size / 2f, size * 0.35f, paint)
    
    return BitmapDrawable(context.resources, bitmap)
}