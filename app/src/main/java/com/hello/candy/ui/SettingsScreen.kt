/**
 * SettingsScreen.kt
 * 
 * UI screen for app configuration (themes, goals, etc.) in the Candy app.
 */
package com.hello.candy.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import com.hello.candy.ui.utils.HapticHelper
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hello.candy.R
import com.hello.candy.data.AppLanguage
import com.hello.candy.data.AppTheme
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: MainViewModel, onNavigateBack: () -> Unit) {
    var showThemeDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    val currentTheme by viewModel.theme.collectAsState()
    val dynamicColor by viewModel.dynamicColor.collectAsState()
    val currentLanguage by viewModel.language.collectAsState()

    val context = LocalContext.current

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportDataJson(
                context = context,
                uri = uri,
                onSuccess = {
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            context.getString(R.string.export_success)
                        )
                    }
                },
                onError = { err ->
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            context.getString(R.string.export_failed, err)
                        )
                    }
                }
            )
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importDataJson(
                context = context,
                uri = uri,
                onSuccess = { count ->
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            context.getString(R.string.import_success, count)
                        )
                    }
                },
                onError = { err ->
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            context.getString(R.string.import_failed, err)
                        )
                    }
                }
            )
        }
    }
    
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                SettingsSectionHeader(stringResource(R.string.theme_setting))
            }
            
            item {
                SettingsClickableItem(
                    title = stringResource(R.string.theme_setting),
                    subtitle = when (currentTheme) {
                        AppTheme.LIGHT -> stringResource(R.string.theme_light)
                        AppTheme.DARK -> stringResource(R.string.theme_dark)
                        AppTheme.SYSTEM -> stringResource(R.string.theme_system)
                    },
                    icon = Icons.Default.ColorLens,
                    onClick = { showThemeDialog = true }
                )
            }

            item {
                SettingsClickableItem(
                    title = stringResource(R.string.language_setting),
                    subtitle = when (currentLanguage) {
                        AppLanguage.ENGLISH -> stringResource(R.string.language_english)
                        AppLanguage.RUSSIAN -> stringResource(R.string.language_russian)
                        AppLanguage.SYSTEM -> stringResource(R.string.language_system)
                    },
                    icon = Icons.Default.Language,
                    onClick = { showLanguageDialog = true }
                )
            }

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                item {
                    SettingsSwitchItem(
                        title = stringResource(R.string.dynamic_color_title),
                        subtitle = stringResource(R.string.dynamic_color_subtitle),
                        icon = Icons.Default.ColorLens,
                        checked = dynamicColor,
                        onCheckedChange = { viewModel.setDynamicColor(it) }
                    )
                }
            }

            item {
                val floatingBottomBarEnabled by viewModel.floatingBottomBarEnabled.collectAsState()
                SettingsSwitchItem(
                    title = stringResource(R.string.floating_bottom_bar_title),
                    subtitle = stringResource(R.string.floating_bottom_bar_subtitle),
                    icon = Icons.Default.Settings,
                    checked = floatingBottomBarEnabled,
                    onCheckedChange = { viewModel.setFloatingBottomBarEnabled(it) }
                )
            }

            if (com.hello.candy.BuildConfig.DEBUG) {
                item {
                    val showDesignTool by viewModel.showDesignTool.collectAsState()
                    SettingsSwitchItem(
                        title = stringResource(R.string.show_design_tool_title),
                        subtitle = stringResource(R.string.show_design_tool_subtitle),
                        icon = Icons.Default.Edit,
                        checked = showDesignTool,
                        onCheckedChange = { viewModel.setShowDesignTool(it) }
                    )
                }
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = 0.5.dp)
            }

            item {
                SettingsSectionHeader(stringResource(R.string.vibration_header))
            }

            item {
                val vibrationBottomBar by viewModel.vibrationBottomBar.collectAsState()
                SettingsSwitchItem(
                    title = stringResource(R.string.vibration_bottom_bar_title),
                    subtitle = stringResource(R.string.vibration_bottom_bar_subtitle),
                    icon = Icons.Default.Vibration,
                    checked = vibrationBottomBar,
                    onCheckedChange = { viewModel.setVibrationBottomBar(it) }
                )
            }

            item {
                val vibrationTopBar by viewModel.vibrationTopBar.collectAsState()
                SettingsSwitchItem(
                    title = stringResource(R.string.vibration_top_bar_title),
                    subtitle = stringResource(R.string.vibration_top_bar_subtitle),
                    icon = Icons.Default.TouchApp,
                    checked = vibrationTopBar,
                    onCheckedChange = { viewModel.setVibrationTopBar(it) }
                )
            }

            item {
                val vibrationButtons by viewModel.vibrationButtons.collectAsState()
                SettingsSwitchItem(
                    title = stringResource(R.string.vibration_buttons_title),
                    subtitle = stringResource(R.string.vibration_buttons_subtitle),
                    icon = Icons.Default.RadioButtonChecked,
                    checked = vibrationButtons,
                    onCheckedChange = { viewModel.setVibrationButtons(it) }
                )
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = 0.5.dp)
            }

            item {
                SettingsSectionHeader(stringResource(R.string.backup_restore_header))
            }

            item {
                val sdfDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val defaultFileName = "candy_step_backup_${sdfDate.format(Date())}.json"
                SettingsClickableItem(
                    title = stringResource(R.string.export_title),
                    subtitle = stringResource(R.string.export_subtitle),
                    icon = Icons.Default.FileUpload,
                    onClick = {
                        exportLauncher.launch(defaultFileName)
                    }
                )
            }

            item {
                SettingsClickableItem(
                    title = stringResource(R.string.import_title),
                    subtitle = stringResource(R.string.import_subtitle),
                    icon = Icons.Default.FileDownload,
                    onClick = {
                        importLauncher.launch(arrayOf("application/json", "*/*"))
                    }
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 80.dp)
        )
    }

    if (showThemeDialog) {
        ThemeSelectionDialog(
            currentTheme = currentTheme,
            onThemeSelected = { viewModel.setTheme(it) },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showLanguageDialog) {
        LanguageSelectionDialog(
            currentLanguage = currentLanguage,
            onLanguageSelected = {
                viewModel.setLanguage(it)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false }
        )
    }
}

@Composable
fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
        fontWeight = FontWeight.Medium
    )
}

@Composable
fun SettingsClickableItem(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                HapticHelper.performButtonHaptic(context, haptic)
                onClick()
            }
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.width(16.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun SettingsSwitchItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                HapticHelper.performButtonHaptic(context, haptic)
                onCheckedChange(!checked)
            }
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.width(16.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = {
                HapticHelper.performButtonHaptic(context, haptic)
                onCheckedChange(it)
            }
        )
    }
}

@Composable
fun ThemeSelectionDialog(currentTheme: AppTheme, onThemeSelected: (AppTheme) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.theme_setting), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black) },
        text = {
            Column {
                AppTheme.entries.forEach { theme ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onThemeSelected(theme)
                                onDismiss()
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = theme == currentTheme,
                            onClick = {
                                onThemeSelected(theme)
                                onDismiss()
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when (theme) {
                                AppTheme.LIGHT -> stringResource(R.string.theme_light)
                                AppTheme.DARK -> stringResource(R.string.theme_dark)
                                AppTheme.SYSTEM -> stringResource(R.string.theme_system)
                            },
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun LanguageSelectionDialog(currentLanguage: AppLanguage, onLanguageSelected: (AppLanguage) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.language_setting), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black) },
        text = {
            Column {
                listOf(AppLanguage.SYSTEM, AppLanguage.ENGLISH, AppLanguage.RUSSIAN).forEach { lang ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                HapticHelper.performButtonHaptic(context, haptic)
                                onLanguageSelected(lang)
                                onDismiss()
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = lang == currentLanguage,
                            onClick = {
                                HapticHelper.performButtonHaptic(context, haptic)
                                onLanguageSelected(lang)
                                onDismiss()
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when (lang) {
                                AppLanguage.SYSTEM -> stringResource(R.string.language_system)
                                AppLanguage.ENGLISH -> stringResource(R.string.language_english)
                                AppLanguage.RUSSIAN -> stringResource(R.string.language_russian)
                            },
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                HapticHelper.performButtonHaptic(context, haptic)
                onDismiss()
            }) {
                Text(stringResource(R.string.cancel), fontWeight = FontWeight.Bold)
            }
        }
    )
}
