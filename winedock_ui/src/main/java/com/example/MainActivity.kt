package com.example

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.ContainerSettingsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LaunchScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.OnboardingDialog
import com.example.ui.screens.SteamApkScreen
import com.example.ui.screens.VirtualDesktopScreen
import com.example.ui.theme.ConsoleSurface
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WineDockTheme
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.WineDockViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: WineDockViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WineDockTheme {
                WineDockApp(viewModel = viewModel)
            }
        }
    }

    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val isGamepadKey = (event.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
            (event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
            event.keyCode == KeyEvent.KEYCODE_BUTTON_MODE
        if (event.action == KeyEvent.ACTION_DOWN && isGamepadKey) {
            val isGuide = event.keyCode == KeyEvent.KEYCODE_BUTTON_MODE
            viewModel.onHardwareKeyEvent(KeyEvent.keyCodeToString(event.keyCode), isGuide)
            if (isGuide && viewModel.preferences.value.captureGuideButton) {
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        if ((event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK &&
            event.action == MotionEvent.ACTION_MOVE
        ) {
            val x = event.getAxisValue(MotionEvent.AXIS_X)
            val y = event.getAxisValue(MotionEvent.AXIS_Y)
            viewModel.onHardwareMotionEvent(x, y)
        }
        return super.dispatchGenericMotionEvent(event)
    }
}

private data class NavItem(
    val tab: AppTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navItems = listOf(
    NavItem(AppTab.HOME, Icons.Filled.Home, Icons.Outlined.Home),
    NavItem(AppTab.LIBRARY, Icons.Filled.VideoLibrary, Icons.Outlined.VideoLibrary),
    NavItem(AppTab.DESKTOP, Icons.Filled.DesktopWindows, Icons.Outlined.DesktopWindows),
    NavItem(AppTab.CATALOG, Icons.Filled.Hub, Icons.Outlined.Hub),
    NavItem(AppTab.TOOLS, Icons.Filled.Build, Icons.Outlined.Build)
)

@Composable
private fun WineDockApp(viewModel: WineDockViewModel) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val games by viewModel.games.collectAsStateWithLifecycle()
    val shortcuts by viewModel.shortcuts.collectAsStateWithLifecycle()
    val repos by viewModel.repos.collectAsStateWithLifecycle()
    val profiles by viewModel.gamepadProfiles.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val editingGame by viewModel.editingGame.collectAsStateWithLifecycle()
    val launchState by viewModel.launchState.collectAsStateWithLifecycle()
    val showOnboarding by viewModel.showOnboarding.collectAsStateWithLifecycle()
    val refreshingRepos by viewModel.refreshingRepos.collectAsStateWithLifecycle()
    val storageInfo by viewModel.storageInfo.collectAsStateWithLifecycle()
    val windows by viewModel.windows.collectAsStateWithLifecycle()
    val terminalHistory by viewModel.terminalHistory.collectAsStateWithLifecycle()
    val telemetry by viewModel.inputTelemetry.collectAsStateWithLifecycle()
    val actionsStatus by viewModel.actionsStatus.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = ObsidianBg,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail && editingGame == null) {
                        NavigationBar(
                            containerColor = ConsoleSurface,
                            tonalElevation = 4.dp
                        ) {
                            navItems.forEach { item ->
                                val selected = currentTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.tab.label
                                        )
                                    },
                                    label = { Text(item.tab.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = CyanPulse,
                                        selectedTextColor = CyanPulse,
                                        indicatorColor = CyanPulse.copy(alpha = 0.16f),
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    ),
                                    modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail && editingGame == null) {
                        NavigationRail(
                            containerColor = ConsoleSurface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            navItems.forEach { item ->
                                val selected = currentTab == item.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.tab.label
                                        )
                                    },
                                    label = { Text(item.tab.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = CyanPulse,
                                        selectedTextColor = CyanPulse,
                                        indicatorColor = CyanPulse.copy(alpha = 0.16f),
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    )
                                )
                            }
                        }
                    }

                    val activeEditing = editingGame
                    if (activeEditing != null) {
                        ContainerSettingsScreen(
                            game = activeEditing,
                            onBack = viewModel::closeContainerSettings,
                            onSave = viewModel::saveGameSettings,
                            onLaunch = viewModel::launchGame,
                            onDelete = viewModel::deleteGame
                        )
                    } else {
                        Crossfade(targetState = currentTab, label = "tab_crossfade") { tab ->
                            when (tab) {
                                AppTab.HOME -> HomeScreen(
                                    games = games,
                                    preferences = preferences,
                                    storageInfo = storageInfo,
                                    connectedGamepadCount = telemetry.connectedGamepads.size,
                                    onLaunchGame = viewModel::launchGame,
                                    onEditContainer = viewModel::openContainerSettings,
                                    onNavigateTab = viewModel::selectTab,
                                    onOpenOnboarding = viewModel::openOnboarding
                                )
                                AppTab.LIBRARY -> LibraryScreen(
                                    games = games,
                                    onLaunchGame = viewModel::launchGame,
                                    onEditContainer = viewModel::openContainerSettings,
                                    onAddGame = viewModel::addGame
                                )
                                AppTab.DESKTOP -> VirtualDesktopScreen(
                                    windows = windows,
                                    shortcuts = shortcuts,
                                    terminalHistory = terminalHistory,
                                    preferences = preferences,
                                    activeGame = games.firstOrNull(),
                                    onOpenWindow = viewModel::openWindow,
                                    onCloseWindow = viewModel::closeWindow,
                                    onFocusWindow = viewModel::focusWindow,
                                    onMoveWindow = viewModel::moveWindow,
                                    onRunCommand = viewModel::runTerminalCommand,
                                    onExecuteShortcut = viewModel::executeShortcut,
                                    onSaveShortcut = viewModel::saveShortcut,
                                    onDeleteShortcut = viewModel::deleteShortcut,
                                    onUpdateNotepad = viewModel::updateNotepad
                                )
                                AppTab.CATALOG -> CatalogScreen(
                                    repos = repos,
                                    isRefreshing = refreshingRepos,
                                    onRefreshAll = viewModel::refreshAllRepos,
                                    onRefreshSingle = viewModel::refreshSingleRepo,
                                    onAddCustomRepo = viewModel::addCustomRepo,
                                    onDeleteCustomRepo = viewModel::deleteCustomRepo,
                                    onBuildExport = { viewModel.buildExport(it) },
                                    onNotify = viewModel::showToast
                                )
                                AppTab.TOOLS -> SteamApkScreen(
                                    preferences = preferences,
                                    profiles = profiles,
                                    telemetry = telemetry,
                                    storageInfo = storageInfo,
                                    actionsStatus = actionsStatus,
                                    onRefreshHardware = viewModel::refreshHardwareStatus,
                                    onToggleCaptureGuide = viewModel::setCaptureGuideButton,
                                    onSelectProfile = viewModel::selectGamepadProfile,
                                    onCalibrateGyro = viewModel::calibrateGyro,
                                    onStartGyro = viewModel::startGyroMonitoring,
                                    onStopGyro = viewModel::stopGyroMonitoring,
                                    onSaveForkConfig = viewModel::saveForkConfig,
                                    onCheckActionsStatus = viewModel::checkLatestActionsRun,
                                    onToggleChecklistStep = viewModel::toggleActionsChecklistStep,
                                    onToggleSingleApkChecklistStep = viewModel::toggleSingleApkChecklistStep,
                                    onBuildExport = { viewModel.buildExport(it) },
                                    onNotify = viewModel::showToast
                                )
                            }
                        }
                    }
                }
            }
        }

        // Full-screen Launch overlay
        launchState?.let { state ->
            LaunchScreen(
                state = state,
                preferences = preferences,
                onClose = viewModel::closeLaunchScreen,
                onSwitchToDesktop = viewModel::switchLaunchToDesktop,
                onToggleQam = viewModel::toggleQam,
                onSelectQamProfile = viewModel::updateQamProfile,
                onSelectQamResolution = viewModel::updateQamResolution,
                onToggleKeyboard = viewModel::toggleVirtualKeyboard,
                onSelectInputMode = viewModel::setLaunchInputMode,
                onVirtualInput = viewModel::appendLaunchLog,
                onBuildExport = { type, game -> viewModel.buildExport(type, game) },
                onBuildEnvBlock = viewModel::buildEnvBlock,
                onNotify = viewModel::showToast
            )
        }

        if (showOnboarding) {
            OnboardingDialog(
                preferences = preferences,
                onSelectPreset = viewModel::selectGpuPreset,
                onBuildBootstrap = { viewModel.buildExport(it) },
                onFinish = viewModel::completeOnboarding
            )
        }
    }
}
