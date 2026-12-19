package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class GameSource(val label: String) {
    STEAM("Steam"),
    GOG("GOG"),
    EPIC("Epic"),
    XBOX("Xbox"),
    LOCAL("Local")
}

enum class ShortcutFormat(val ext: String, val label: String) {
    DESKTOP(".desktop", "Linux (.desktop)"),
    LNK(".lnk", "Windows (.lnk)")
}

enum class DesktopUtility(val id: String, val title: String, val defaultCmd: String) {
    DRIVE_C("drive_c", "drive_c", "dir C:\\users\\wine\\Desktop"),
    WINECFG("winecfg", "winecfg", "winecfg"),
    REGEDIT("regedit", "regedit", "regedit"),
    TERMINAL("cmd", "Terminal cmd", "help"),
    NOTEPAD("notepad", "Bloc de notas", "notepad"),
    LAYERS("layers", "Capas activas", "dxvk --status")
}

enum class GpuPreset(
    val id: String,
    val label: String,
    val recommendedDriver: String,
    val recommendedTranslator: String,
    val recommendedDxvk: String,
    val notes: String,
    val driverLink: String
) {
    ADRENO_730_PLUS(
        id = "adreno_730_plus",
        label = "Adreno 730+ / 8xx",
        recommendedDriver = "Turnip Adreno (Mesa Vulkan)",
        recommendedTranslator = "FEXCore",
        recommendedDxvk = "DXVK 2.5.x + VKD3D-Proton 2.14",
        notes = "Máxima compatibilidad con Vulkan 1.3 y drivers Turnip AdrenoTools.",
        driverLink = "https://github.com/K11MCH1/AdrenoToolsDrivers/releases"
    ),
    ADRENO_6XX(
        id = "adreno_6xx",
        label = "Adreno 6xx",
        recommendedDriver = "Turnip Legacy (Adreno 6xx)",
        recommendedTranslator = "Box64",
        recommendedDxvk = "DXVK 1.10.3 / 2.3.x Async",
        notes = "Recomendado limitar resolución a 720p y usar FSR en modo Rendimiento.",
        driverLink = "https://github.com/K11MCH1/AdrenoToolsDrivers/releases"
    ),
    MALI_IMMORTALIS(
        id = "mali_immortalis",
        label = "Mali / Immortalis",
        recommendedDriver = "Vortek / VirGL / Vulkan nativo",
        recommendedTranslator = "Box64",
        recommendedDxvk = "DXVK 1.10.3 (fallback WineD3D)",
        notes = "No soporta drivers Turnip. Prioriza DX9/DX11 con WineD3D o Vortek en motores nativos.",
        driverLink = "https://github.com/ptitSeb/box64/releases"
    ),
    XCLIPSE(
        id = "xclipse",
        label = "Samsung Xclipse (RDNA)",
        recommendedDriver = "Vulkan Samsung / RDNA",
        recommendedTranslator = "FEXCore",
        recommendedDxvk = "DXVK 2.4.x + VKD3D-Proton",
        notes = "Arquitectura basada en AMD RDNA; excelente soporte de shaders modernos.",
        driverLink = "https://github.com/doitsujin/dxvk/releases"
    ),
    PC_DESKTOP(
        id = "pc_desktop",
        label = "PC (Linux / Windows)",
        recommendedDriver = "Mesa RADV / Vulkan oficial",
        recommendedTranslator = "Nativo (x86_64)",
        recommendedDxvk = "DXVK 2.5.x + VKD3D-Proton 2.14",
        notes = "En PC con Linux usa GE-Proton o Valve Proton directamente en Steam/Bottles.",
        driverLink = "https://github.com/GloriousEggroll/proton-ge-custom/releases"
    )
}

enum class TargetEngine(val label: String, val defaultPackage: String, val fallbackUrl: String) {
    DROIDDECK("DroidDeck (SteamOS)", "com.droiddeck.launcher", "https://github.com/Mine888885591/Something-random-but-with-emulation-/actions"),
    WINLATOR("Winlator", "com.winlator", "https://github.com/brunodev85/winlator/releases"),
    PC_LINUX("PC Linux (Proton)", "", "https://github.com/GloriousEggroll/proton-ge-custom/releases"),
    PC_WINDOWS("PC Windows", "", "https://store.steampowered.com/about/")
}

data class ActionsRunStatus(
    val isLoading: Boolean = false,
    val status: String = "Sin consultar", // queued, in_progress, completed, error
    val conclusion: String = "", // success, failure, cancelled
    val branch: String = "",
    val updatedAt: String = "",
    val htmlUrl: String = "",
    val error: String? = null
)

@Entity(tableName = "games")
data class GameEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val source: String, // GameSource.name
    val genre: String,
    val sizeGb: Float,
    val coverKey: String, // bundled drawable key or content:// URI
    val isCustomCover: Boolean = false,
    val containerName: String = "GE-Proton 9-20",
    val cpuTranslator: String = "FEXCore",
    val gpuDriver: String = "Turnip Adreno",
    val dxvkVersion: String = "DXVK 2.5.1",
    val vkd3dVersion: String = "VKD3D-Proton 2.14",
    val fsrEnabled: Boolean = true,
    val fsrMode: String = "Calidad",
    val coreLimit: Int = 6,
    val fpsLimit: Int = 60,
    val resolution: String = "1280x720",
    val exePath: String = "C:\\Games\\App\\launcher.exe",
    val launchArgs: String = "",
    val lastPlayed: String = "Configurado",
    val targetEngine: String = TargetEngine.DROIDDECK.name,
    val steamAppId: String = "",
    val esyncEnabled: Boolean = true,
    val dxvkHud: String = "fps,devinfo",
    val fexMultiblock: Boolean = true
)

@Entity(tableName = "shortcuts")
data class ShortcutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val format: String, // ShortcutFormat.name
    val targetUtility: String, // DesktopUtility.id or "cmd"
    val command: String,
    val iconKey: String, // gallery key or content:// URI
    val isCustomImage: Boolean = false,
    val colorHex: Long = 0xFF00E5FFL,
    val virtualPath: String = "drive_c/users/wine/Desktop/",
    val notes: String = ""
)

@Entity(tableName = "github_repos")
data class GitHubRepoEntity(
    @PrimaryKey val fullName: String, // e.g. "doitsujin/dxvk"
    val displayName: String,
    val category: String, // Wine, DXVK, Proton, Traductor, Drivers, Utilidad
    val description: String,
    val latestTag: String = "Sin consultar",
    val releaseDate: String = "",
    val releaseUrl: String = "",
    val lastCheckedMs: Long = 0L,
    val isCustom: Boolean = false,
    val lastError: String? = null
)

@Entity(tableName = "gamepad_profiles")
data class GamepadProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val layoutType: String, // "Xbox" or "Nintendo"
    val buttonA: String,
    val buttonB: String,
    val buttonX: String,
    val buttonY: String,
    val captureGuide: Boolean = true,
    val gyroEnabled: Boolean = false,
    val gyroSensitivity: Float = 1.0f
)

data class AppPreferences(
    val onboardingDone: Boolean = false,
    val selectedGpuPreset: GpuPreset = GpuPreset.ADRENO_730_PLUS,
    val detectedGpuRenderer: String = "Detectando...",
    val captureGuideButton: Boolean = true,
    val activeGamepadProfileId: String = "xbox_default",
    val gyroOffsetX: Float = 0f,
    val gyroOffsetY: Float = 0f,
    val gyroOffsetZ: Float = 0f,
    val notepadText: String = "Notas de prefijo WineDock:\n- DXVK_HUD=fps,devinfo\n- WINEDEBUG=-all\n- Verificar espacio >= 4.5 GB\n- Desactivar Phantom Killer en Android 12+ via ADB.",
    val forkRepo: String = "Mine888885591/Something-random-but-with-emulation-",
    val engineVariant: String = "standard",
    val customEnginePackage: String = "",
    val actionsChecklistDone: Set<String> = emptySet(),
    val singleApkChecklistDone: Set<String> = emptySet()
)

data class DesktopWindowState(
    val id: String,
    val title: String,
    val isOpen: Boolean,
    val isMinimized: Boolean = false,
    val offsetX: Float = 24f,
    val offsetY: Float = 24f,
    val zIndex: Int = 0
)

data class ConnectedGamepad(
    val id: Int,
    val name: String,
    val descriptor: String,
    val isExternal: Boolean
)
