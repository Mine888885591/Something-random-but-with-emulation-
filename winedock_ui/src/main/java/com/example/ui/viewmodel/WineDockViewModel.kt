package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesManager
import com.example.data.local.WineDockDatabase
import com.example.data.model.ActionsRunStatus
import com.example.data.model.AppPreferences
import com.example.data.model.ConnectedGamepad
import com.example.data.model.DesktopUtility
import com.example.data.model.DesktopWindowState
import com.example.data.model.GameEntity
import com.example.data.model.GamepadProfileEntity
import com.example.data.model.GitHubRepoEntity
import com.example.data.model.GpuPreset
import com.example.data.model.ShortcutEntity
import com.example.data.remote.GitHubApiService
import com.example.data.repository.ExportFileType
import com.example.data.repository.WineDockRepository
import com.example.util.HardwareUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    HOME("Inicio"),
    LIBRARY("Biblioteca"),
    DESKTOP("Escritorio"),
    CATALOG("Catálogo"),
    TOOLS("Steam/APK")
}

data class LaunchUiState(
    val game: GameEntity,
    val progress: Float = 0f,
    val stageLabel: String = "Inicializando contenedor Wine...",
    val logs: List<String> = emptyList(),
    val isReady: Boolean = false,
    val qamOpen: Boolean = false,
    val qamProfile: String = "Equilibrado",
    val qamResolution: String = "1280x720",
    val showVirtualKeyboard: Boolean = false,
    val inputMode: String = "Táctil"
)

data class LiveInputTelemetry(
    val connectedGamepads: List<ConnectedGamepad> = emptyList(),
    val lastKeyLabel: String = "Ninguna tecla/botón aún",
    val lastAxisLabel: String = "X: 0.00  Y: 0.00",
    val guideCapturedCount: Int = 0,
    val gyroAvailable: Boolean = false,
    val gyroRawX: Float = 0f,
    val gyroRawY: Float = 0f,
    val gyroRawZ: Float = 0f
)

class WineDockViewModel(application: Application) : AndroidViewModel(application), SensorEventListener {
    private val db = WineDockDatabase.getInstance(application)
    private val prefsManager = PreferencesManager(application)
    private val api = GitHubApiService.create()
    val repository = WineDockRepository(db, prefsManager, api)

    private val sensorManager = application.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val gyroSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    val games: StateFlow<List<GameEntity>> = repository.games
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shortcuts: StateFlow<List<ShortcutEntity>> = repository.shortcuts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val repos: StateFlow<List<GitHubRepoEntity>> = repository.repos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val gamepadProfiles: StateFlow<List<GamepadProfileEntity>> = repository.gamepadProfiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val preferences: StateFlow<AppPreferences> = repository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())

    private val _currentTab = MutableStateFlow(AppTab.HOME)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _editingGame = MutableStateFlow<GameEntity?>(null)
    val editingGame: StateFlow<GameEntity?> = _editingGame.asStateFlow()

    private val _launchState = MutableStateFlow<LaunchUiState?>(null)
    val launchState: StateFlow<LaunchUiState?> = _launchState.asStateFlow()

    private val _showOnboarding = MutableStateFlow(false)
    val showOnboarding: StateFlow<Boolean> = _showOnboarding.asStateFlow()

    private val _refreshingRepos = MutableStateFlow(false)
    val refreshingRepos: StateFlow<Boolean> = _refreshingRepos.asStateFlow()

    private val _storageInfo = MutableStateFlow(HardwareUtils.getStorageInfo())
    val storageInfo: StateFlow<HardwareUtils.StorageInfo> = _storageInfo.asStateFlow()

    private val _terminalHistory = MutableStateFlow(
        listOf(
            "WineDock Virtual Shell v1.0 [Entorno simulado]",
            "C:\\users\\wine\\Desktop> Escribe 'help' para ver comandos."
        )
    )
    val terminalHistory: StateFlow<List<String>> = _terminalHistory.asStateFlow()

    private val _windows = MutableStateFlow(defaultWindows())
    val windows: StateFlow<List<DesktopWindowState>> = _windows.asStateFlow()

    private val _inputTelemetry = MutableStateFlow(
        LiveInputTelemetry(
            connectedGamepads = HardwareUtils.getConnectedGamepads(),
            gyroAvailable = gyroSensor != null
        )
    )
    val inputTelemetry: StateFlow<LiveInputTelemetry> = _inputTelemetry.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _actionsStatus = MutableStateFlow(ActionsRunStatus())
    val actionsStatus: StateFlow<ActionsRunStatus> = _actionsStatus.asStateFlow()

    private var launchJob: Job? = null
    private var onboardingChecked = false
    private var zCounter = 10

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        viewModelScope.launch {
            val (renderer, preset) = HardwareUtils.detectGpuRenderer()
            repository.setDetectedGpuRenderer(renderer)
            if (!preferences.value.onboardingDone) {
                repository.setSelectedGpuPreset(preset)
            }
        }
        viewModelScope.launch {
            repository.preferences.collect { prefs ->
                if (!onboardingChecked) {
                    onboardingChecked = true
                    if (!prefs.onboardingDone) {
                        _showOnboarding.value = true
                    }
                }
            }
        }
    }

    fun showToast(message: String) {
        _toastMessage.tryEmit(message)
    }

    fun saveForkConfig(repo: String, variant: String, customPackage: String) {
        val cleaned = repo.trim().removePrefix("https://github.com/").trim('/')
        viewModelScope.launch {
            repository.setForkRepo(cleaned.ifBlank { "Droid-Deck/DroidDeck" })
            repository.setEngineVariant(variant)
            repository.setCustomEnginePackage(customPackage.trim())
            _toastMessage.tryEmit("Configuración de fork guardada")
        }
    }

    fun toggleActionsChecklistStep(stepId: String) {
        viewModelScope.launch {
            repository.toggleActionsChecklistItem(stepId)
        }
    }

    fun toggleSingleApkChecklistStep(stepId: String) {
        viewModelScope.launch {
            repository.toggleSingleApkChecklistItem(stepId)
        }
    }

    fun checkLatestActionsRun(repoOverride: String? = null) {
        val target = repoOverride?.trim()?.ifBlank { null } ?: preferences.value.forkRepo
        viewModelScope.launch {
            _actionsStatus.value = ActionsRunStatus(isLoading = true, status = "Consultando...")
            val result = repository.fetchLatestActionsRun(target)
            _actionsStatus.value = result
            if (result.error != null) {
                _toastMessage.tryEmit("Actions: ${result.error}")
            } else {
                val label = result.conclusion.ifBlank { result.status }
                _toastMessage.tryEmit("Último build en Actions: $label")
            }
        }
    }

    fun buildEnvBlock(game: GameEntity): String = repository.buildEngineEnvBlock(game)

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun openContainerSettings(game: GameEntity) {
        _editingGame.value = game
    }

    fun closeContainerSettings() {
        _editingGame.value = null
    }

    fun saveGameSettings(game: GameEntity) {
        viewModelScope.launch {
            repository.updateGame(game)
            _editingGame.value = null
            _toastMessage.tryEmit("Perfil guardado para ${game.title}")
        }
    }

    fun addGame(game: GameEntity) {
        viewModelScope.launch {
            repository.addGame(game)
            _toastMessage.tryEmit("Juego añadido: ${game.title}")
        }
    }

    fun deleteGame(game: GameEntity) {
        viewModelScope.launch {
            repository.deleteGame(game)
            if (_editingGame.value?.id == game.id) _editingGame.value = null
            _toastMessage.tryEmit("Eliminado de la biblioteca")
        }
    }

    fun launchGame(game: GameEntity) {
        launchJob?.cancel()
        _editingGame.value = null
        val isDos = game.containerName.contains("DOS", ignoreCase = true)
        _launchState.value = LaunchUiState(
            game = game,
            qamResolution = game.resolution,
            logs = listOf("[WineDock] Preparando perfil: ${game.title}")
        )
        launchJob = viewModelScope.launch {
            val steps = if (isDos) {
                listOf(
                    0.22f to "Cargando módulo híbrido DOSBox/js-dos (WASM)..." to "[wasm] Inicializando sandbox clásico x86...",
                    0.50f to "Montando unidad virtual D:\\DOS..." to "[dos] Mount OK -> ${game.exePath}",
                    0.78f to "Configurando audio WebAudio/AdLib y escala..." to "[video] ${game.resolution} @ ${game.fpsLimit} FPS",
                    1.00f to "Entorno listo (ejecución real clásica via js-dos)" to "[ready] Mando virtual y QAM activos."
                )
            } else {
                listOf(
                    0.18f to "Verificando prefijo WINEPREFIX..." to "[wine] WINEARCH=win64 container=${game.containerName}",
                    0.38f to "Cargando traductor ${game.cpuTranslator}..." to "[cpu] ${game.cpuTranslator} dynarec cores=${game.coreLimit}",
                    0.58f to "Inicializando driver ${game.gpuDriver}..." to "[vulkan] ${game.gpuDriver} | ${game.dxvkVersion}",
                    0.78f to "Compilando shaders DXVK/VKD3D (simulado)..." to "[dxvk] FSR=${if (game.fsrEnabled) game.fsrMode else "OFF"} res=${game.resolution} fps_cap=${game.fpsLimit}",
                    1.00f to "Contenedor listo (vista simulada — sin binario nativo)" to "[info] Para ejecutar Windows/Steam real en Android usa DroidDeck o Winlator."
                )
            }
            for ((pair, logLine) in steps) {
                delay(520)
                _launchState.update { state ->
                    state?.copy(
                        progress = pair.first,
                        stageLabel = pair.second,
                        logs = state.logs + logLine,
                        isReady = pair.first >= 1.0f
                    )
                }
            }
        }
    }

    fun closeLaunchScreen() {
        launchJob?.cancel()
        _launchState.value = null
    }

    fun switchLaunchToDesktop() {
        launchJob?.cancel()
        _launchState.value = null
        _currentTab.value = AppTab.DESKTOP
        openWindow(DesktopUtility.LAYERS.id)
    }

    fun toggleQam(open: Boolean) {
        _launchState.update { it?.copy(qamOpen = open) }
    }

    fun updateQamProfile(profile: String) {
        _launchState.update { it?.copy(qamProfile = profile) }
    }

    fun updateQamResolution(resolution: String) {
        _launchState.update { it?.copy(qamResolution = resolution) }
    }

    fun toggleVirtualKeyboard() {
        _launchState.update { it?.copy(showVirtualKeyboard = !it.showVirtualKeyboard) }
    }

    fun setLaunchInputMode(mode: String) {
        _launchState.update { it?.copy(inputMode = mode) }
    }

    fun appendLaunchLog(line: String) {
        _launchState.update { state ->
            state?.copy(logs = (state.logs + line).takeLast(14))
        }
    }

    // Virtual Desktop Window management
    fun openWindow(id: String) {
        zCounter += 1
        _windows.update { list ->
            list.map { win ->
                if (win.id == id) win.copy(isOpen = true, isMinimized = false, zIndex = zCounter) else win
            }
        }
    }

    fun closeWindow(id: String) {
        _windows.update { list ->
            list.map { win -> if (win.id == id) win.copy(isOpen = false) else win }
        }
    }

    fun minimizeWindow(id: String) {
        _windows.update { list ->
            list.map { win -> if (win.id == id) win.copy(isMinimized = true) else win }
        }
    }

    fun focusWindow(id: String) {
        zCounter += 1
        _windows.update { list ->
            list.map { win -> if (win.id == id) win.copy(zIndex = zCounter) else win }
        }
    }

    fun moveWindow(id: String, dx: Float, dy: Float) {
        _windows.update { list ->
            list.map { win ->
                if (win.id == id) {
                    win.copy(
                        offsetX = (win.offsetX + dx).coerceIn(-60f, 320f),
                        offsetY = (win.offsetY + dy).coerceIn(0f, 460f)
                    )
                } else win
            }
        }
    }

    fun runTerminalCommand(rawCommand: String) {
        val cmd = rawCommand.trim()
        if (cmd.isEmpty()) return
        if (cmd.equals("clear", ignoreCase = true) || cmd.equals("cls", ignoreCase = true)) {
            _terminalHistory.value = listOf("C:\\users\\wine\\Desktop> Pantalla limpiada.")
            return
        }
        val prefs = preferences.value
        val activeGame = games.value.firstOrNull()
        val output = when {
            cmd.equals("help", ignoreCase = true) ->
                "Comandos: help, dir, ls, wine --version, dxvk --status, dxdiag, uname, clear, winecfg, regedit, notepad"
            cmd.startsWith("dir", ignoreCase = true) || cmd.startsWith("ls", ignoreCase = true) -> {
                val files = shortcuts.value.joinToString("\n") { "  ${it.name}${if (it.format == "DESKTOP") ".desktop" else ".lnk"} -> ${it.command}" }
                "Directorio de C:\\users\\wine\\Desktop\\\n$files"
            }
            cmd.contains("wine --version", ignoreCase = true) ->
                "wine-9.22-staging (perfil simulado WineDock)"
            cmd.contains("dxvk", ignoreCase = true) ->
                "DXVK activo: ${activeGame?.dxvkVersion ?: "2.5.1"} | VKD3D: ${activeGame?.vkd3dVersion ?: "2.14"} | Driver: ${prefs.selectedGpuPreset.recommendedDriver}"
            cmd.contains("dxdiag", ignoreCase = true) ->
                "GPU: ${prefs.detectedGpuRenderer}\nPerfil: ${prefs.selectedGpuPreset.label}\nTraductor: ${prefs.selectedGpuPreset.recommendedTranslator}"
            cmd.contains("uname", ignoreCase = true) ->
                "WineDock Android Manager (UI sin ejecución nativa Win64)"
            cmd.equals("winecfg", ignoreCase = true) -> {
                openWindow(DesktopUtility.WINECFG.id)
                "Abriendo utilidad interna winecfg..."
            }
            cmd.equals("regedit", ignoreCase = true) -> {
                openWindow(DesktopUtility.REGEDIT.id)
                "Abriendo editor de registro simulado..."
            }
            cmd.equals("notepad", ignoreCase = true) -> {
                openWindow(DesktopUtility.NOTEPAD.id)
                "Abriendo bloc de notas..."
            }
            else -> "[simulado] Ejecutado '$cmd' en prefijo virtual (no ejecuta binarios nativos)."
        }
        _terminalHistory.update { hist ->
            (hist + "C:\\users\\wine\\Desktop> $cmd" + output).takeLast(30)
        }
    }

    fun executeShortcut(shortcut: ShortcutEntity) {
        val utilId = shortcut.targetUtility
        if (utilId == DesktopUtility.TERMINAL.id || utilId == "cmd") {
            openWindow(DesktopUtility.TERMINAL.id)
            runTerminalCommand(shortcut.command)
        } else {
            openWindow(utilId)
        }
    }

    fun saveShortcut(shortcut: ShortcutEntity) {
        viewModelScope.launch {
            if (shortcut.id == 0L) repository.addShortcut(shortcut) else repository.updateShortcut(shortcut)
            _toastMessage.tryEmit("Acceso directo sincronizado en Desktop/")
        }
    }

    fun deleteShortcut(shortcut: ShortcutEntity) {
        viewModelScope.launch {
            repository.deleteShortcut(shortcut)
            _toastMessage.tryEmit("Acceso directo eliminado")
        }
    }

    fun updateNotepad(text: String) {
        viewModelScope.launch {
            repository.setNotepadText(text)
        }
    }

    // GitHub Catalog
    fun refreshAllRepos() {
        if (_refreshingRepos.value) return
        viewModelScope.launch {
            _refreshingRepos.value = true
            val current = repos.value
            current.forEach { repo ->
                repository.refreshRepo(repo)
            }
            _refreshingRepos.value = false
            _toastMessage.tryEmit("Catálogo actualizado desde GitHub API")
        }
    }

    fun refreshSingleRepo(repo: GitHubRepoEntity) {
        viewModelScope.launch {
            val updated = repository.refreshRepo(repo)
            if (updated.lastError == null) {
                _toastMessage.tryEmit("${updated.displayName}: ${updated.latestTag}")
            } else {
                _toastMessage.tryEmit("${updated.displayName}: ${updated.lastError}")
            }
        }
    }

    fun addCustomRepo(fullName: String, displayName: String, category: String, description: String) {
        viewModelScope.launch {
            val result = repository.addCustomRepo(fullName, displayName, category, description)
            result.onSuccess {
                _toastMessage.tryEmit("Añadido ${it.fullName} (${it.latestTag})")
            }.onFailure {
                _toastMessage.tryEmit(it.message ?: "Error al añadir repositorio")
            }
        }
    }

    fun deleteCustomRepo(fullName: String) {
        viewModelScope.launch {
            repository.deleteCustomRepo(fullName)
            _toastMessage.tryEmit("Repositorio personalizado eliminado")
        }
    }

    fun buildExport(type: ExportFileType, game: GameEntity? = null): String {
        return repository.buildExportContent(
            exportType = type,
            games = games.value,
            shortcuts = shortcuts.value,
            repos = repos.value,
            prefs = preferences.value,
            activeGame = game ?: games.value.firstOrNull()
        )
    }

    // Hardware, Gamepad & Gyroscope
    fun refreshHardwareStatus() {
        _storageInfo.value = HardwareUtils.getStorageInfo()
        _inputTelemetry.update {
            it.copy(connectedGamepads = HardwareUtils.getConnectedGamepads())
        }
    }

    fun onHardwareKeyEvent(keyName: String, isGuide: Boolean) {
        _inputTelemetry.update {
            it.copy(
                lastKeyLabel = keyName,
                guideCapturedCount = if (isGuide) it.guideCapturedCount + 1 else it.guideCapturedCount
            )
        }
    }

    fun onHardwareMotionEvent(axisX: Float, axisY: Float) {
        _inputTelemetry.update {
            it.copy(lastAxisLabel = "X: ${"%.2f".format(axisX)}  Y: ${"%.2f".format(axisY)}")
        }
    }

    fun setCaptureGuideButton(capture: Boolean) {
        viewModelScope.launch {
            repository.setCaptureGuideButton(capture)
        }
    }

    fun selectGamepadProfile(profileId: String) {
        viewModelScope.launch {
            repository.setActiveGamepadProfile(profileId)
            _toastMessage.tryEmit("Perfil de mando activado")
        }
    }

    fun saveCustomGamepadProfile(profile: GamepadProfileEntity) {
        viewModelScope.launch {
            repository.saveGamepadProfile(profile)
            repository.setActiveGamepadProfile(profile.id)
            _toastMessage.tryEmit("Perfil ${profile.name} guardado")
        }
    }

    fun startGyroMonitoring() {
        gyroSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    fun stopGyroMonitoring() {
        sensorManager.unregisterListener(this)
    }

    fun calibrateGyro() {
        val state = _inputTelemetry.value
        viewModelScope.launch {
            repository.setGyroOffsets(state.gyroRawX, state.gyroRawY, state.gyroRawZ)
            _toastMessage.tryEmit("Giroscopio calibrado (punto cero guardado)")
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_GYROSCOPE) {
            _inputTelemetry.update {
                it.copy(
                    gyroRawX = event.values[0],
                    gyroRawY = event.values[1],
                    gyroRawZ = event.values[2]
                )
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    // Onboarding
    fun openOnboarding() {
        _showOnboarding.value = true
    }

    fun selectGpuPreset(preset: GpuPreset) {
        viewModelScope.launch {
            repository.setSelectedGpuPreset(preset)
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            repository.setOnboardingDone(true)
            _showOnboarding.value = false
            _toastMessage.tryEmit("Asistente GPU guardado: ${preferences.value.selectedGpuPreset.label}")
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopGyroMonitoring()
    }

    private fun defaultWindows(): List<DesktopWindowState> = listOf(
        DesktopWindowState(DesktopUtility.DRIVE_C.id, "drive_c", isOpen = true, offsetX = 12f, offsetY = 16f, zIndex = 1),
        DesktopWindowState(DesktopUtility.WINECFG.id, "winecfg", isOpen = false, offsetX = 36f, offsetY = 54f, zIndex = 2),
        DesktopWindowState(DesktopUtility.REGEDIT.id, "regedit", isOpen = false, offsetX = 52f, offsetY = 92f, zIndex = 3),
        DesktopWindowState(DesktopUtility.TERMINAL.id, "Terminal cmd", isOpen = true, offsetX = 24f, offsetY = 230f, zIndex = 4),
        DesktopWindowState(DesktopUtility.NOTEPAD.id, "Bloc de notas", isOpen = false, offsetX = 64f, offsetY = 130f, zIndex = 5),
        DesktopWindowState(DesktopUtility.LAYERS.id, "Capas activas", isOpen = false, offsetX = 44f, offsetY = 165f, zIndex = 6)
    )
}
