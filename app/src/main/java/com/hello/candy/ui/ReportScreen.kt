/**
 * ReportScreen.kt
 * 
 * UI screen displaying the user's step history and activity reports.
 * Part of the Candy step tracking app.
 */
package com.hello.candy.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import com.hello.candy.R
import com.hello.candy.data.LocationPoint
import com.hello.candy.data.VisitedPlace
import com.hello.candy.ui.components.MapViewContainer
import org.osmdroid.util.GeoPoint
import java.text.SimpleDateFormat
import java.util.*

data class Route(
    val dateStr: String, // yyyy-MM-dd
    val displayDate: String,
    val points: List<LocationPoint>,
    val distanceKm: Double,
    val startTimeStr: String,
    val endTimeStr: String
)

fun groupPointsIntoRoutes(points: List<LocationPoint>): List<Route> {
    val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val displayFormat = SimpleDateFormat("d MMMM yyyy", Locale.getDefault())
    val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    return points.groupBy { dayFormat.format(Date(it.timestamp)) }
        .map { (dateStr, dayPoints) ->
            val sortedPoints = dayPoints.sortedBy { it.timestamp }
            val first = sortedPoints.firstOrNull()?.timestamp ?: 0L
            val last = sortedPoints.lastOrNull()?.timestamp ?: 0L
            
            // Calculate distance
            var dist = 0.0
            for (i in 0 until sortedPoints.size - 1) {
                val results = FloatArray(1)
                android.location.Location.distanceBetween(
                    sortedPoints[i].latitude, sortedPoints[i].longitude,
                    sortedPoints[i + 1].latitude, sortedPoints[i + 1].longitude,
                    results
                )
                dist += results[0]
            }
            
            val todayStr = dayFormat.format(Date())
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.DAY_OF_YEAR, -1)
            val yesterdayStr = dayFormat.format(calendar.time)
            
            val displayDate = when (dateStr) {
                todayStr -> "Сегодня"
                yesterdayStr -> "Вчера"
                else -> displayFormat.format(Date(first))
            }
            
            Route(
                dateStr = dateStr,
                displayDate = displayDate,
                points = sortedPoints,
                distanceKm = dist / 1000.0,
                startTimeStr = timeFormat.format(Date(first)),
                endTimeStr = timeFormat.format(Date(last))
            )
        }.sortedByDescending { it.dateStr }
}

@Composable
fun ReportScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val points by viewModel.locationPoints.collectAsState()
    val places by viewModel.visitedPlaces.collectAsState()
    val isLocationEnabled by viewModel.isLocationEnabled.collectAsState()

    val routes = remember(points) { groupPointsIntoRoutes(points) }
    var selectedRoute by remember { mutableStateOf<Route?>(null) }
    var centerTarget by remember { mutableStateOf<GeoPoint?>(null) }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasLocationPermission = permissions.values.all { it }
    }

    LaunchedEffect(routes) {
        if (routes.isNotEmpty() && selectedRoute == null) {
            selectedRoute = routes.first()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clipToBounds()
        ) {
            val selectedPoints = selectedRoute?.points ?: emptyList()
            val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val filteredPlaces = if (selectedRoute == null) emptyList() else {
                places.filter { dayFormat.format(Date(it.arrivalTime)) == selectedRoute!!.dateStr }
            }

            if (hasLocationPermission) {
                MapViewContainer(
                    points = selectedPoints,
                    places = filteredPlaces,
                    isDarkTheme = MaterialTheme.colorScheme.background.red < 0.5f,
                    centerTarget = centerTarget,
                    onCenterTargetFinished = { centerTarget = null },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Button(onClick = {
                        launcher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }) {
                        Text(stringResource(R.string.grant_permission))
                    }
                }
            }

            // Controls Card overlay
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.gps_tracking),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!isLocationEnabled) {
                            Button(
                                onClick = { 
                                    if (hasLocationPermission) {
                                        viewModel.toggleLocationEnabled()
                                    } else {
                                        launcher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.LocationOn, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.start_walk))
                            }
                        } else {
                            Button(
                                onClick = { viewModel.toggleLocationEnabled() },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(Icons.Default.Stop, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.finish_walk))
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider()

        Text(
            text = "Routes",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(16.dp),
            fontWeight = FontWeight.Bold
        )

        if (routes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.8f),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.no_routes))
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.8f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(routes) { route ->
                    val isSelected = selectedRoute?.dateStr == route.dateStr
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedRoute = route
                                if (route.points.isNotEmpty()) {
                                    centerTarget = GeoPoint(route.points.last().latitude, route.points.last().longitude)
                                }
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(route.displayDate, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${route.startTimeStr} - ${route.endTimeStr}", style = MaterialTheme.typography.bodyMedium)
                                Text(stringResource(R.string.route_points, route.points.size), style = MaterialTheme.typography.bodySmall)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = String.format(Locale.US, "%.2f km", route.distanceKm),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                IconButton(onClick = { viewModel.deleteRouteByDate(route.dateStr) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete Route")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}