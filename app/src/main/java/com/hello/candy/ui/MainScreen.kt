/**
 * MainScreen.kt
 *
 * The primary dashboard orchestrator for the Candy app.
 * Manages top app bar, bottom navigation, and period tabs switching.
 */
package com.hello.candy.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hello.candy.R
import com.hello.candy.ui.components.FloatingBottomBar
import com.hello.candy.ui.components.MorphIconButton
import com.hello.candy.ui.components.PeriodToggleGroup
import com.hello.candy.ui.components.TabItem
import com.hello.candy.ui.utils.HapticHelper
import com.hello.candy.ui.views.TodayScreen

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MainScreen(viewModel: MainViewModel, onNavigateToSettings: () -> Unit) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedPeriodIdx by remember { mutableIntStateOf(0) }
    var bottomBarVisible by remember { mutableStateOf(true) }

    LaunchedEffect(selectedTab, selectedPeriodIdx) {
        bottomBarVisible = true
    }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -12f) {
                    bottomBarVisible = false
                } else if (available.y > 12f) {
                    bottomBarVisible = true
                }
                return Offset.Zero
            }
        }
    }

    val floatingBottomBarEnabled by viewModel.floatingBottomBarEnabled.collectAsState()

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val tabDay = stringResource(R.string.tab_day_short)
    val tabWeek = stringResource(R.string.tab_week_short)
    val tabMonth = stringResource(R.string.tab_month_short)
    val tabsList = remember(tabDay, tabWeek, tabMonth) {
        listOf(tabDay, tabWeek, tabMonth)
    }

    val tabToday = stringResource(R.string.tab_today)
    val tabTrophies = stringResource(R.string.tab_trophies)
    val tabSettings = stringResource(R.string.tab_settings)
    val tabs = remember(tabToday, tabTrophies, tabSettings) {
        listOf(
            TabItem(tabToday, Icons.Default.Home),
            TabItem(tabTrophies, Icons.Default.EmojiEvents),
            TabItem(tabSettings, Icons.Default.Settings)
        )
    }

    Scaffold(
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(64.dp)
                        .padding(start = 28.dp, end = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val titleText = when (selectedTab) {
                        2 -> stringResource(R.string.tab_settings)
                        1 -> stringResource(R.string.tab_trophies)
                        else -> stringResource(R.string.app_name)
                    }

                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.CenterStart)
                    )

                    if (selectedTab == 0) {
                        PeriodToggleGroup(
                            selectedPeriodIdx = selectedPeriodIdx,
                            onPeriodSelected = { selectedPeriodIdx = it },
                            tabsList = tabsList,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    if (selectedTab != 2) {
                        MorphIconButton(
                            toggled = false,
                            onClick = {
                                HapticHelper.performTopBarHaptic(context, haptic)
                                selectedTab = 2
                            },
                            icon = Icons.Default.Settings,
                            restingPolygon = MaterialShapes.Clover4Leaf,
                            toggledPolygon = MaterialShapes.Cookie6Sided,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            size = 40.dp,
                            iconSize = 20.dp,
                            contentDescription = "Settings",
                            modifier = Modifier.align(Alignment.CenterEnd)
                        )
                    }
                }
            }
        },
        bottomBar = {
            if (!floatingBottomBarEnabled) {
                NavigationBar {
                    tabs.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = {
                                HapticHelper.performBottomBarHaptic(context, haptic)
                                selectedTab = index
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.title) },
                            label = { Text(tab.title, style = MaterialTheme.typography.labelLarge) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(nestedScrollConnection)
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(230, delayMillis = 40, easing = FastOutSlowInEasing)) +
                            scaleIn(initialScale = 0.97f, animationSpec = tween(230, delayMillis = 40, easing = FastOutSlowInEasing)))
                        .togetherWith(
                            fadeOut(animationSpec = tween(160, easing = FastOutSlowInEasing)) +
                                    scaleOut(targetScale = 0.97f, animationSpec = tween(160, easing = FastOutSlowInEasing))
                        )
                },
                label = "bottom_bar_tab_switch",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = padding.calculateTopPadding(),
                        bottom = if (floatingBottomBarEnabled) 0.dp else padding.calculateBottomPadding()
                    )
            ) { targetTab ->
                when (targetTab) {
                    0 -> TodayScreen(
                        viewModel = viewModel,
                        selectedPeriodIdx = selectedPeriodIdx,
                        onPeriodSelected = { selectedPeriodIdx = it }
                    )
                    1 -> AchievementsScreen(viewModel)
                    2 -> SettingsScreen(
                        viewModel = viewModel,
                        onNavigateBack = { selectedTab = 0 }
                    )
                }
            }

            if (floatingBottomBarEnabled) {
                FloatingBottomBar(
                    tabs = tabs,
                    selectedTab = selectedTab,
                    onTabSelected = { selectedTab = it },
                    visible = bottomBarVisible,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}
