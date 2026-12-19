package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.DesktopUtility
import com.example.data.model.GameEntity
import com.example.data.model.GameSource
import com.example.data.model.GamepadProfileEntity
import com.example.data.model.GitHubRepoEntity
import com.example.data.model.ShortcutEntity
import com.example.data.model.ShortcutFormat

@Database(
    entities = [
        GameEntity::class,
        ShortcutEntity::class,
        GitHubRepoEntity::class,
        GamepadProfileEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class WineDockDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao
    abstract fun shortcutDao(): ShortcutDao
    abstract fun gitHubRepoDao(): GitHubRepoDao
    abstract fun gamepadProfileDao(): GamepadProfileDao

    companion object {
        @Volatile
        private var INSTANCE: WineDockDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE games ADD COLUMN targetEngine TEXT NOT NULL DEFAULT 'DROIDDECK'")
                db.execSQL("ALTER TABLE games ADD COLUMN steamAppId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE games ADD COLUMN esyncEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE games ADD COLUMN dxvkHud TEXT NOT NULL DEFAULT 'fps,devinfo'")
                db.execSQL("ALTER TABLE games ADD COLUMN fexMultiblock INTEGER NOT NULL DEFAULT 1")
                db.execSQL("DELETE FROM github_repos WHERE fullName = 'DroidDeck/DroidDeck'")
                db.execSQL(
                    "INSERT OR IGNORE INTO github_repos (fullName, displayName, category, description, latestTag, releaseDate, releaseUrl, lastCheckedMs, isCustom, lastError) VALUES " +
                        "('Droid-Deck/DroidDeck', 'DroidDeck (GPL-3.0)', 'Android', 'Cliente SteamOS/Gamescope/proot nativo en Android ARM64.', 'Sin consultar', '', 'https://github.com/Droid-Deck/DroidDeck/releases', 0, 0, NULL)"
                )
                db.execSQL(
                    "INSERT OR IGNORE INTO github_repos (fullName, displayName, category, description, latestTag, releaseDate, releaseUrl, lastCheckedMs, isCustom, lastError) VALUES " +
                        "('Droid-Deck/DroidDeck-Proton', 'DroidDeck-Proton', 'Proton', 'Build Proton ARM64 con Wine reciente y esync integrado.', 'Sin consultar', '', 'https://github.com/Droid-Deck/DroidDeck-Proton/releases', 0, 0, NULL)"
                )
                db.execSQL(
                    "INSERT OR IGNORE INTO github_repos (fullName, displayName, category, description, latestTag, releaseDate, releaseUrl, lastCheckedMs, isCustom, lastError) VALUES " +
                        "('brunodev85/winlator', 'Winlator', 'Android', 'Contenedor Windows ARM64 con Wine, Box64 y Turnip.', 'Sin consultar', '', 'https://github.com/brunodev85/winlator/releases', 0, 0, NULL)"
                )
            }
        }

        fun getInstance(context: Context): WineDockDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    WineDockDatabase::class.java,
                    "winedock.db"
                ).addMigrations(MIGRATION_1_2)
                    .build().also { INSTANCE = it }
            }
        }

        val seedGames: List<GameEntity> = listOf(
            GameEntity(
                title = "Neon Drift Protocol",
                source = GameSource.STEAM.name,
                genre = "Acción · Cyberpunk",
                sizeGb = 4.2f,
                coverKey = "cyber",
                containerName = "GE-Proton 9-20",
                cpuTranslator = "FEXCore",
                gpuDriver = "Turnip Adreno",
                dxvkVersion = "DXVK 2.5.1",
                vkd3dVersion = "VKD3D-Proton 2.14",
                fsrEnabled = true,
                fsrMode = "Calidad",
                coreLimit = 6,
                fpsLimit = 60,
                resolution = "1280x720",
                exePath = "C:\\Program Files (x86)\\Steam\\steamapps\\common\\NeonDrift\\NeonDrift.exe",
                launchArgs = "DXVK_HUD=fps,devinfo %command%",
                lastPlayed = "Hoy · Perfil listo"
            ),
            GameEntity(
                title = "Aegis Vanguard",
                source = GameSource.EPIC.name,
                genre = "Mecha · Combate",
                sizeGb = 8.6f,
                coverKey = "mecha",
                containerName = "Wine 9.22 Staging",
                cpuTranslator = "Box64",
                gpuDriver = "Turnip Adreno",
                dxvkVersion = "DXVK 2.4.1",
                vkd3dVersion = "VKD3D-Proton 2.13",
                fsrEnabled = true,
                fsrMode = "Rendimiento",
                coreLimit = 6,
                fpsLimit = 45,
                resolution = "1152x648",
                exePath = "C:\\Games\\AegisVanguard\\Binaries\\Win64\\Aegis.exe",
                launchArgs = "-dx11 -novid",
                lastPlayed = "Ayer · Prefijo optimizado"
            ),
            GameEntity(
                title = "Ecos de Kaelis",
                source = GameSource.GOG.name,
                genre = "Aventura · Exploración",
                sizeGb = 2.9f,
                coverKey = "expedition",
                containerName = "GE-Proton 9-20",
                cpuTranslator = "FEXCore",
                gpuDriver = "Mesa RADV",
                dxvkVersion = "DXVK 2.5.1",
                vkd3dVersion = "VKD3D-Proton 2.14",
                fsrEnabled = false,
                fsrMode = "Desactivado",
                coreLimit = 4,
                fpsLimit = 60,
                resolution = "1280x720",
                exePath = "C:\\GOG Games\\EcosKaelis\\Ecos.exe",
                launchArgs = "",
                lastPlayed = "Hace 3 días"
            ),
            GameEntity(
                title = "Classic DOS Pack (js-dos)",
                source = GameSource.LOCAL.name,
                genre = "Retro · WebAssembly",
                sizeGb = 0.3f,
                coverKey = "expedition",
                containerName = "DOSBox WASM (Híbrido)",
                cpuTranslator = "Nativo (WASM)",
                gpuDriver = "WebGL / Canvas",
                dxvkVersion = "N/A (DOS)",
                vkd3dVersion = "N/A",
                fsrEnabled = false,
                fsrMode = "Nativo",
                coreLimit = 2,
                fpsLimit = 60,
                resolution = "640x480",
                exePath = "D:\\DOS\\MENU.BAT",
                launchArgs = "jsdos-bundle",
                lastPlayed = "Ejecución híbrida real"
            ),
            GameEntity(
                title = "Horizon Telemetry",
                source = GameSource.XBOX.name,
                genre = "Simulación · Sci-Fi",
                sizeGb = 5.4f,
                coverKey = "cyber",
                containerName = "Valve Proton 9.0",
                cpuTranslator = "Nativo (x86_64)",
                gpuDriver = "Mesa RADV",
                dxvkVersion = "DXVK 2.5.1",
                vkd3dVersion = "VKD3D-Proton 2.14",
                fsrEnabled = true,
                fsrMode = "Equilibrado",
                coreLimit = 8,
                fpsLimit = 90,
                resolution = "1920x1080",
                exePath = "C:\\XboxGames\\HorizonTelemetry\\telemetry.exe",
                launchArgs = "-windowed",
                lastPlayed = "Perfil PC"
            )
        )

        val seedShortcuts: List<ShortcutEntity> = listOf(
            ShortcutEntity(
                name = "drive_c",
                format = ShortcutFormat.DESKTOP.name,
                targetUtility = DesktopUtility.DRIVE_C.id,
                command = "explorer C:\\",
                iconKey = "folder",
                colorHex = 0xFF00E5FFL,
                virtualPath = "drive_c/users/wine/Desktop/drive_c.desktop",
                notes = "Explorador del prefijo virtual C:\\"
            ),
            ShortcutEntity(
                name = "winecfg",
                format = ShortcutFormat.LNK.name,
                targetUtility = DesktopUtility.WINECFG.id,
                command = "winecfg",
                iconKey = "settings",
                colorHex = 0xFF7C4DFFL,
                virtualPath = "drive_c/users/wine/Desktop/winecfg.lnk",
                notes = "Configuración de versión Windows, librerías DLL y audio."
            ),
            ShortcutEntity(
                name = "regedit",
                format = ShortcutFormat.LNK.name,
                targetUtility = DesktopUtility.REGEDIT.id,
                command = "regedit",
                iconKey = "memory",
                colorHex = 0xFFFF9100L,
                virtualPath = "drive_c/users/wine/Desktop/regedit.lnk",
                notes = "Editor del registro simulado (HKCU / HKLM)."
            ),
            ShortcutEntity(
                name = "cmd.exe",
                format = ShortcutFormat.LNK.name,
                targetUtility = DesktopUtility.TERMINAL.id,
                command = "help",
                iconKey = "terminal",
                colorHex = 0xFF00E676L,
                virtualPath = "drive_c/users/wine/Desktop/cmd.lnk",
                notes = "Terminal integrada con comandos Wine/DXVK simulados."
            ),
            ShortcutEntity(
                name = "Notas",
                format = ShortcutFormat.DESKTOP.name,
                targetUtility = DesktopUtility.NOTEPAD.id,
                command = "notepad",
                iconKey = "note",
                colorHex = 0xFF40C4FFL,
                virtualPath = "drive_c/users/wine/Desktop/notas.desktop",
                notes = "Bloc de notas persistente del contenedor."
            ),
            ShortcutEntity(
                name = "Capas activas",
                format = ShortcutFormat.DESKTOP.name,
                targetUtility = DesktopUtility.LAYERS.id,
                command = "dxvk --status",
                iconKey = "layers",
                colorHex = 0xFF69F0AEL,
                virtualPath = "drive_c/users/wine/Desktop/capas_activas.desktop",
                notes = "Visor de capas FEXCore, Box64, DXVK y Turnip."
            )
        )

        val seedRepos: List<GitHubRepoEntity> = listOf(
            GitHubRepoEntity("wine-mirror/wine", "Wine", "Wine", "Implementación de compatibilidad Win32/Win64.", releaseUrl = "https://github.com/wine-mirror/wine/releases"),
            GitHubRepoEntity("Kron4ek/Wine-Builds", "Wine-Builds", "Wine", "Compilaciones listas de Wine Vanilla, Staging y TKG.", releaseUrl = "https://github.com/Kron4ek/Wine-Builds/releases"),
            GitHubRepoEntity("doitsujin/dxvk", "DXVK", "DXVK", "Traductor Direct3D 8/9/10/11 sobre Vulkan.", releaseUrl = "https://github.com/doitsujin/dxvk/releases"),
            GitHubRepoEntity("HansKristian-Work/vkd3d-proton", "VKD3D-Proton", "DXVK", "Traductor Direct3D 12 sobre Vulkan para Proton.", releaseUrl = "https://github.com/HansKristian-Work/vkd3d-proton/releases"),
            GitHubRepoEntity("jp7677/dxvk-nvapi", "DXVK-NVAPI", "DXVK", "Implementación alternativa de NVAPI sobre Vulkan/DXVK.", releaseUrl = "https://github.com/jp7677/dxvk-nvapi/releases"),
            GitHubRepoEntity("ValveSoftware/Proton", "Valve Proton", "Proton", "Capa oficial de compatibilidad Steam Play.", releaseUrl = "https://github.com/ValveSoftware/Proton/releases"),
            GitHubRepoEntity("GloriousEggroll/proton-ge-custom", "GE-Proton", "Proton", "Fork comunitario de Proton con parches multimedia.", releaseUrl = "https://github.com/GloriousEggroll/proton-ge-custom/releases"),
            GitHubRepoEntity("Winetricks/winetricks", "Winetricks", "Utilidad", "Script auxiliar para instalar runtimes DLL en prefijos.", releaseUrl = "https://github.com/Winetricks/winetricks/releases"),
            GitHubRepoEntity("bottlesdevs/Bottles", "Bottles", "Utilidad", "Gestor gráfico de prefijos Wine en escritorio Linux.", releaseUrl = "https://github.com/bottlesdevs/Bottles/releases"),
            GitHubRepoEntity("ptitSeb/box64", "Box64", "Traductor", "Emulador x86_64 para dispositivos ARM64.", releaseUrl = "https://github.com/ptitSeb/box64/releases"),
            GitHubRepoEntity("FEX-Emu/FEX", "FEX-Emu", "Traductor", "Traductor rápido x86/x86_64 para Linux ARM64.", releaseUrl = "https://github.com/FEX-Emu/FEX/releases"),
            GitHubRepoEntity("Droid-Deck/DroidDeck", "DroidDeck (GPL-3.0)", "Android", "Cliente SteamOS/Gamescope/proot nativo en Android ARM64.", releaseUrl = "https://github.com/Droid-Deck/DroidDeck/releases"),
            GitHubRepoEntity("Droid-Deck/DroidDeck-Proton", "DroidDeck-Proton", "Proton", "Build Proton ARM64 con Wine reciente y esync integrado.", releaseUrl = "https://github.com/Droid-Deck/DroidDeck-Proton/releases"),
            GitHubRepoEntity("brunodev85/winlator", "Winlator", "Android", "Contenedor Windows ARM64 con Wine, Box64 y Turnip.", releaseUrl = "https://github.com/brunodev85/winlator/releases"),
            GitHubRepoEntity("K11MCH1/AdrenoToolsDrivers", "AdrenoTools Drivers", "Drivers", "Drivers Vulkan Turnip empaquetados para Adreno.", releaseUrl = "https://github.com/K11MCH1/AdrenoToolsDrivers/releases")
        )

        val seedGamepadProfiles: List<GamepadProfileEntity> = listOf(
            GamepadProfileEntity(
                id = "xbox_default",
                name = "Xbox / XInput",
                layoutType = "Xbox",
                buttonA = "Confirmar / A",
                buttonB = "Volver / B",
                buttonX = "Acción / X",
                buttonY = "Menú / Y",
                captureGuide = true,
                gyroEnabled = false,
                gyroSensitivity = 1.0f
            ),
            GamepadProfileEntity(
                id = "nintendo_default",
                name = "Nintendo Switch Pro",
                layoutType = "Nintendo",
                buttonA = "Volver / B (Swap)",
                buttonB = "Confirmar / A (Swap)",
                buttonX = "Menú / Y (Swap)",
                buttonY = "Acción / X (Swap)",
                captureGuide = true,
                gyroEnabled = true,
                gyroSensitivity = 1.25f
            )
        )
    }
}
