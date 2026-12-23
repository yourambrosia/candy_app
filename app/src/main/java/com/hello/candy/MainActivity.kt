/**
 * MainActivity.kt
 * 
 * Entry point for the Candy app. This app tracks user steps and location, 
 * providing daily step goals, route tracking, and achievements.
 */
package com.hello.candy

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.res.stringResource
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.hello.candy.data.StepDatabase
import com.hello.candy.data.StepRepository
import com.hello.candy.data.ThemeSettings
import com.hello.candy.service.StepTrackerService
import com.hello.candy.ui.MainScreen
import com.hello.candy.ui.MainViewModel
import com.hello.candy.ui.OnboardingScreen
import com.hello.candy.ui.SettingsScreen
import com.hello.candy.ui.theme.MyApplicationTheme

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.hello.candy.data.AppLanguage
import com.hello.candy.data.AppTheme
import com.hello.candy.data.HealthConnectManager
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        val database = StepDatabase.getDatabase(this)
        val themeSettings = ThemeSettings(this)
        val repository = StepRepository(database.stepDao(), this)
        val viewModel = ViewModelProvider(this, object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MainViewModel(repository, database, themeSettings) as T
            }
        })[MainViewModel::class.java]

        setContent {
            val appTheme by viewModel.theme.collectAsState()
            val appLanguage by viewModel.language.collectAsState()
            val navController = rememberNavController()
            val isDarkTheme = when (appTheme) {
                AppTheme.LIGHT -> false
                AppTheme.DARK -> true
                AppTheme.SYSTEM -> isSystemInDarkTheme()
            }

            SideEffect {
                val barStyle = if (isDarkTheme) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                }
            }

            LocalizedApp(language = appLanguage) {
                MyApplicationTheme(appTheme = appTheme, dynamicColor = true) {
                    val onboardingCompleted by viewModel.onboardingCompleted.collectAsState()

                    if (!onboardingCompleted) {
                        OnboardingScreen(viewModel)
                    } else {
                        val permissions = mutableListOf<String>()
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            permissions.add(Manifest.permission.ACTIVITY_RECOGNITION)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
                        }

                        var showPermissionDialog by remember { mutableStateOf(false) }

                        // Step counting needs only ACTIVITY_RECOGNITION. Notifications are optional:
                        // the foreground service keeps working even if the notification is hidden.
                        fun hasActivityRecognition(): Boolean =
                            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
                                ContextCompat.checkSelfPermission(
                                    this@MainActivity,
                                    Manifest.permission.ACTIVITY_RECOGNITION
                                ) == PackageManager.PERMISSION_GRANTED

                        val launcher = rememberLauncherForActivityResult(
                            ActivityResultContracts.RequestMultiplePermissions()
                        ) { _ ->
                            if (hasActivityRecognition()) {
                                startStepService()
                            } else {
                                showPermissionDialog = true
                            }
                        }

                        LaunchedEffect(Unit) {
                            if (!packageManager.hasSystemFeature(PackageManager.FEATURE_SENSOR_STEP_COUNTER)) {
                                Toast.makeText(
                                    this@MainActivity,
                                    getString(R.string.no_step_sensor),
                                    Toast.LENGTH_LONG
                                ).show()
                                return@LaunchedEffect
                            }
                            val missing = permissions.filter {
                                ContextCompat.checkSelfPermission(this@MainActivity, it) != PackageManager.PERMISSION_GRANTED
                            }
                            if (hasActivityRecognition()) startStepService()
                            if (missing.isNotEmpty()) launcher.launch(missing.toTypedArray())
                        }

                        if (showPermissionDialog) {
                            AlertDialog(
                                onDismissRequest = { showPermissionDialog = false },
                                title = { Text(stringResource(R.string.permission_required_title)) },
                                text = { Text(stringResource(R.string.permission_required_message)) },
                                confirmButton = {
                                    TextButton(onClick = {
                                        showPermissionDialog = false
                                        startActivity(
                                            Intent(
                                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                Uri.fromParts("package", packageName, null)
                                            )
                                        )
                                    }) { Text(stringResource(R.string.open_settings)) }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showPermissionDialog = false }) {
                                        Text(stringResource(R.string.cancel))
                                    }
                                }
                            )
                        }

                        NavHost(navController = navController, startDestination = "main") {
                            composable("main") {
                                MainScreen(
                                    viewModel = viewModel,
                                    onNavigateToSettings = { }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun startStepService() {
        val intent = Intent(this, StepTrackerService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }
}

@Composable
fun LocalizedApp(
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val registryOwner = (context as? androidx.activity.result.ActivityResultRegistryOwner)
        ?: androidx.activity.compose.LocalActivityResultRegistryOwner.current

    val localizedContext = remember(language, context) {
        val locale = when (language) {
            AppLanguage.ENGLISH -> Locale("en")
            AppLanguage.RUSSIAN -> Locale("ru")
            AppLanguage.SYSTEM -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    android.content.res.Resources.getSystem().configuration.locales[0]
                } else {
                    @Suppress("DEPRECATION")
                    android.content.res.Resources.getSystem().configuration.locale
                }
            }
        }
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        context.createConfigurationContext(config)
    }

    if (registryOwner != null) {
        CompositionLocalProvider(
            LocalContext provides localizedContext,
            androidx.activity.compose.LocalActivityResultRegistryOwner provides registryOwner
        ) {
            content()
        }
    } else {
        CompositionLocalProvider(LocalContext provides localizedContext) {
            content()
        }
    }
}
