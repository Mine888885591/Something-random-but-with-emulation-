package com.example.data.repository

import com.example.data.local.PreferencesManager
import com.example.data.local.WineDockDatabase
import com.example.data.model.ActionsRunStatus
import com.example.data.model.AppPreferences
import com.example.data.model.GameEntity
import com.example.data.model.GamepadProfileEntity
import com.example.data.model.GitHubRepoEntity
import com.example.data.model.GpuPreset
import com.example.data.model.ShortcutEntity
import com.example.data.remote.GitHubApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.HttpException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class WineDockRepository(
    private val database: WineDockDatabase,
    private val preferencesManager: PreferencesManager,
    private val gitHubApi: GitHubApiService
) {
    val games: Flow<List<GameEntity>> = database.gameDao().getAllGames()
    val shortcuts: Flow<List<ShortcutEntity>> = database.shortcutDao().getAllShortcuts()
    val repos: Flow<List<GitHubRepoEntity>> = database.gitHubRepoDao().getAllRepos()
    val gamepadProfiles: Flow<List<GamepadProfileEntity>> = database.gamepadProfileDao().getAllProfiles()
    val preferences: Flow<AppPreferences> = preferencesManager.preferencesFlow

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (database.gameDao().count() == 0) {
            database.gameDao().insertAll(WineDockDatabase.seedGames)
        }
        if (database.shortcutDao().count() == 0) {
            database.shortcutDao().insertAll(WineDockDatabase.seedShortcuts)
        }
        if (database.gitHubRepoDao().count() == 0) {
            database.gitHubRepoDao().insertAll(WineDockDatabase.seedRepos)
        }
        if (database.gamepadProfileDao().count() == 0) {
            database.gamepadProfileDao().insertAll(WineDockDatabase.seedGamepadProfiles)
        }
    }

    suspend fun addGame(game: GameEntity) = database.gameDao().insertGame(game)
    suspend fun updateGame(game: GameEntity) = database.gameDao().updateGame(game)
    suspend fun deleteGame(game: GameEntity) = database.gameDao().deleteGame(game)

    suspend fun addShortcut(shortcut: ShortcutEntity) = database.shortcutDao().insertShortcut(shortcut)
    suspend fun updateShortcut(shortcut: ShortcutEntity) = database.shortcutDao().updateShortcut(shortcut)
    suspend fun deleteShortcut(shortcut: ShortcutEntity) = database.shortcutDao().deleteShortcut(shortcut)

    suspend fun addCustomRepo(fullName: String, displayName: String, category: String, description: String): Result<GitHubRepoEntity> {
        val cleaned = fullName.trim().removePrefix("https://github.com/").trim('/')
        val parts = cleaned.split('/')
        if (parts.size != 2 || parts[0].isBlank() || parts[1].isBlank()) {
            return Result.failure(IllegalArgumentException("Usa el formato propietario/repositorio (ej. doitsujin/dxvk)."))
        }
        val entity = GitHubRepoEntity(
            fullName = "${parts[0]}/${parts[1]}",
            displayName = displayName.ifBlank { parts[1] },
            category = category.ifBlank { "Utilidad" },
            description = description.ifBlank { "Repositorio público añadido manualmente." },
            releaseUrl = "https://github.com/${parts[0]}/${parts[1]}/releases",
            isCustom = true
        )
        database.gitHubRepoDao().insertRepo(entity)
        return Result.success(refreshRepo(entity))
    }

    suspend fun deleteCustomRepo(fullName: String) = database.gitHubRepoDao().deleteCustomRepo(fullName)

    suspend fun refreshRepo(repo: GitHubRepoEntity): GitHubRepoEntity = withContext(Dispatchers.IO) {
        val parts = repo.fullName.split('/')
        if (parts.size != 2) return@withContext repo
        val now = System.currentTimeMillis()
        val updated = try {
            val dto = gitHubApi.getLatestRelease(parts[0], parts[1])
            val tag = dto.tagName?.takeIf { it.isNotBlank() } ?: dto.name ?: "Sin tag"
            val date = dto.publishedAt?.take(10) ?: ""
            repo.copy(
                latestTag = tag,
                releaseDate = date,
                releaseUrl = dto.htmlUrl ?: repo.releaseUrl,
                lastCheckedMs = now,
                lastError = null
            )
        } catch (e: HttpException) {
            val msg = when (e.code()) {
                404 -> "Sin releases publicadas"
                403 -> "Límite API GitHub (rate limit)"
                else -> "HTTP ${e.code()}"
            }
            repo.copy(lastCheckedMs = now, lastError = msg)
        } catch (e: Exception) {
            repo.copy(lastCheckedMs = now, lastError = e.localizedMessage ?: "Sin conexión")
        }
        database.gitHubRepoDao().insertRepo(updated)
        updated
    }

    suspend fun saveGamepadProfile(profile: GamepadProfileEntity) =
        database.gamepadProfileDao().insertProfile(profile)

    suspend fun setOnboardingDone(done: Boolean) = preferencesManager.setOnboardingDone(done)
    suspend fun setSelectedGpuPreset(preset: GpuPreset) = preferencesManager.setSelectedGpuPreset(preset)
    suspend fun setDetectedGpuRenderer(renderer: String) = preferencesManager.setDetectedGpuRenderer(renderer)
    suspend fun setCaptureGuideButton(capture: Boolean) = preferencesManager.setCaptureGuideButton(capture)
    suspend fun setActiveGamepadProfile(profileId: String) = preferencesManager.setActiveGamepadProfile(profileId)
    suspend fun setGyroOffsets(x: Float, y: Float, z: Float) = preferencesManager.setGyroOffsets(x, y, z)
    suspend fun setNotepadText(text: String) = preferencesManager.setNotepadText(text)
    suspend fun setForkRepo(repo: String) = preferencesManager.setForkRepo(repo)
    suspend fun setEngineVariant(variant: String) = preferencesManager.setEngineVariant(variant)
    suspend fun setCustomEnginePackage(pkg: String) = preferencesManager.setCustomEnginePackage(pkg)
    suspend fun toggleActionsChecklistItem(stepId: String) = preferencesManager.toggleActionsChecklistItem(stepId)
    suspend fun toggleSingleApkChecklistItem(stepId: String) = preferencesManager.toggleSingleApkChecklistItem(stepId)

    suspend fun fetchLatestActionsRun(fullName: String): ActionsRunStatus = withContext(Dispatchers.IO) {
        val cleaned = fullName.trim().removePrefix("https://github.com/").trim('/')
        val parts = cleaned.split('/')
        if (parts.size != 2 || parts[0].isBlank() || parts[1].isBlank()) {
            return@withContext ActionsRunStatus(
                status = "error",
                error = "Formato inválido. Usa propietario/repositorio (ej. tuusuario/DroidDeck)."
            )
        }
        try {
            val res = gitHubApi.getLatestWorkflowRun(parts[0], parts[1])
            val run = res.workflowRuns?.firstOrNull()
            if (run == null) {
                ActionsRunStatus(
                    status = "sin_runs",
                    htmlUrl = "https://github.com/${parts[0]}/${parts[1]}/actions",
                    error = "No hay ejecuciones públicas recientes en Actions."
                )
            } else {
                ActionsRunStatus(
                    status = run.status ?: "desconocido",
                    conclusion = run.conclusion ?: "",
                    branch = run.headBranch ?: "",
                    updatedAt = run.updatedAt?.take(10) ?: "",
                    htmlUrl = run.htmlUrl ?: "https://github.com/${parts[0]}/${parts[1]}/actions"
                )
            }
        } catch (e: HttpException) {
            ActionsRunStatus(
                status = "error",
                htmlUrl = "https://github.com/${parts[0]}/${parts[1]}/actions",
                error = when (e.code()) {
                    404 -> "Repositorio no encontrado o privado"
                    403 -> "Límite API GitHub (rate limit)"
                    else -> "HTTP ${e.code()}"
                }
            )
        } catch (e: Exception) {
            ActionsRunStatus(
                status = "error",
                error = e.localizedMessage ?: "Sin conexión a GitHub API"
            )
        }
    }

    fun buildEngineEnvBlock(game: GameEntity): String {
        val lines = mutableListOf(
            "# WineDock -> Variables reales para ${game.title}",
            "PROTON_ENABLE_ESYNC=${if (game.esyncEnabled) "1" else "0"}",
            "DXVK_HUD=${game.dxvkHud.ifBlank { "fps,devinfo" }}",
            "FEX_MULTIBLOCK=${if (game.fexMultiblock) "1" else "0"}",
            "WINE_FSR=${if (game.fsrEnabled) "1" else "0"}",
            "GAMESCOPE_RES=${game.resolution}",
            "DXVK_FRAME_RATE=${game.fpsLimit}"
        )
        if (game.steamAppId.isNotBlank()) {
            lines.add("STEAM_URI=steam://rungameid/${game.steamAppId.filter { it.isDigit() }}")
        }
        if (game.launchArgs.isNotBlank()) {
            lines.add("LAUNCH_ARGS=${game.launchArgs}")
        }
        return lines.joinToString("\n")
    }

    fun buildExportContent(
        exportType: ExportFileType,
        games: List<GameEntity>,
        shortcuts: List<ShortcutEntity>,
        repos: List<GitHubRepoEntity>,
        prefs: AppPreferences,
        activeGame: GameEntity?
    ): String {
        val game = activeGame ?: games.firstOrNull()
        val preset = prefs.selectedGpuPreset
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())

        return when (exportType) {
            ExportFileType.SETUP_PREFIX -> """
                #!/usr/bin/env bash
                # WineDock - Script de configuración de prefijo Wine/Proton
                # Generado: $stamp | GPU objetivo: ${preset.label}
                set -euo pipefail

                export WINEPREFIX="${'$'}{HOME}/.local/share/winedock/prefix"
                export WINEARCH="win64"
                export WINEDEBUG="-all"
                export DXVK_HUD="fps,devinfo,gpuload"
                export DXVK_ASYNC="1"
                export VKD3D_CONFIG="dxr11"
                export MESA_VK_WSI_PRESENT_MODE="mailbox"
                export BOX64_DYNAREC_STRONGMEM="1"
                export FEX_MULTIBLOCK="1"

                echo "[WineDock] Creando prefijo en ${'$'}WINEPREFIX..."
                mkdir -p "${'$'}WINEPREFIX/drive_c/users/wine/Desktop"
                wineboot -u || echo "Instala Wine o usa GE-Proton en tu equipo host."

                # Capas recomendadas: ${preset.recommendedDriver} | ${preset.recommendedTranslator}
                # Juego base: ${game?.title ?: "Sin seleccionar"} (${game?.containerName ?: "GE-Proton 9-20"})
                echo "[WineDock] Prefijo inicializado. Copia dxvk.conf junto al ejecutable."
            """.trimIndent()

            ExportFileType.DXVK_CONF -> """
                # WineDock - dxvk.conf optimizado ($stamp)
                # Perfil GPU: ${preset.label}
                dxvk.enableAsync = True
                dxvk.numCompilerThreads = ${game?.coreLimit ?: 4}
                dxgi.maxFrameRate = ${game?.fpsLimit ?: 60}
                d3d9.maxFrameRate = ${game?.fpsLimit ?: 60}
                dxgi.syncInterval = 0
                d3d11.constantBufferRangeCheck = False
                d3d11.relaxedBarriers = True
            """.trimIndent()

            ExportFileType.CONFIG_VDF -> """
                "InstallConfigStore"
                {
                    "Software"
                    {
                        "Valve"
                        {
                            "Steam"
                            {
                                "CompatToolMapping"
                                {
                                    "0"
                                    {
                                        "name"      "${game?.containerName ?: "GE-Proton 9-20"}"
                                        "config"    ""
                                        "priority"  "250"
                                    }
                                }
                                "ShaderCacheManager"
                                {
                                    "EnableShaderCache" "1"
                                }
                            }
                        }
                    }
                }
            """.trimIndent()

            ExportFileType.INSTALL_STEAM_DROIDDECK -> """
                #!/usr/bin/env bash
                # WineDock - Guía/bootstrap Steam para entorno nativo (DroidDeck / Linux ARM64)
                # NOTA: Este script debe ejecutarse dentro de un entorno Linux/DroidDeck nativo, NO dentro del navegador ni del APK envoltorio.
                set -euo pipefail

                echo "[WineDock] Verificando arquitectura..."
                uname -m
                echo "[WineDock] Espacio libre recomendado: >= 4.5 GB"
                df -h "${'$'}HOME"

                echo "[WineDock] Instalando dependencias básicas (ejemplo Debian/Ubuntu)..."
                # sudo apt update && sudo apt install -y curl cabextract p7zip-full libvulkan1
                echo "[WineDock] Consulta las releases oficiales de DroidDeck / Winlator / Box64 / FEX-Emu:"
                echo " - https://github.com/Droid-Deck/DroidDeck"
                echo " - https://github.com/Droid-Deck/DroidDeck-Proton"
                echo " - https://github.com/ptitSeb/box64/releases"
                echo " - https://github.com/FEX-Emu/FEX/releases"
            """.trimIndent()

            ExportFileType.BOOTSTRAP_DEVICE -> """
                #!/usr/bin/env bash
                # WineDock - bootstrap_dispositivo.sh ($stamp)
                # GPU detectada: ${prefs.detectedGpuRenderer}
                # Perfil seleccionado: ${preset.label}
                # Driver recomendado: ${preset.recommendedDriver}
                # Traductor recomendado: ${preset.recommendedTranslator}
                # Capas: ${preset.recommendedDxvk}
                set -euo pipefail

                echo "=== WineDock Bootstrap ==="
                echo "Perfil GPU: ${preset.label}"
                echo "Driver sugerido: ${preset.driverLink}"
                echo "Traductor CPU: ${preset.recommendedTranslator}"

                echo "1) Si usas Android 12+, desactiva Phantom Process Killer por ADB desde PC:"
                echo '   adb shell "/system/bin/device_config put activity_manager max_phantom_processes 2147483647"'
                echo '   adb shell "settings put global settings_enable_monitor_phantom_procs false"'

                echo "2) Crea directorios de trabajo en tu motor nativo (DroidDeck / Winlator / PC):"
                mkdir -p winedock_export/{drivers,dxvk,prefixes,shortcuts}
                echo "Listo. Nota: los archivos .so solo los gestiona tu motor nativo compatible."
            """.trimIndent()

            ExportFileType.BACKUP_JSON -> {
                val root = JSONObject()
                root.put("app", "WineDock")
                root.put("exportedAt", stamp)
                root.put("gpuPreset", preset.id)
                root.put("detectedGpu", prefs.detectedGpuRenderer)
                val gamesArr = JSONArray()
                games.forEach { g ->
                    gamesArr.put(
                        JSONObject()
                            .put("title", g.title)
                            .put("source", g.source)
                            .put("container", g.containerName)
                            .put("translator", g.cpuTranslator)
                            .put("gpuDriver", g.gpuDriver)
                            .put("dxvk", g.dxvkVersion)
                            .put("fpsLimit", g.fpsLimit)
                            .put("resolution", g.resolution)
                    )
                }
                val shortcutsArr = JSONArray()
                shortcuts.forEach { s ->
                    shortcutsArr.put(
                        JSONObject()
                            .put("name", s.name)
                            .put("format", s.format)
                            .put("path", s.virtualPath)
                            .put("command", s.command)
                    )
                }
                val reposArr = JSONArray()
                repos.forEach { r ->
                    reposArr.put(
                        JSONObject()
                            .put("fullName", r.fullName)
                            .put("category", r.category)
                            .put("latestTag", r.latestTag)
                            .put("isCustom", r.isCustom)
                    )
                }
                root.put("games", gamesArr)
                root.put("shortcuts", shortcutsArr)
                root.put("repos", reposArr)
                root.toString(2)
            }

            ExportFileType.CAPACITOR_CONFIG -> """
                import type { CapacitorConfig } from '@capacitor/cli';

                // NOTA: Capacitor solo empaqueta la interfaz/gestor WineDock como APK envoltorio.
                // NO ejecuta binarios nativos de Windows/Steam ni instala librerías .so en Android.
                const config: CapacitorConfig = {
                  appId: 'app.winedock.manager',
                  appName: 'WineDock',
                  webDir: 'dist',
                  backgroundColor: '#090D16',
                  android: {
                    allowMixedContent: false,
                    backgroundColor: '#090D16'
                  },
                  server: {
                    androidScheme: 'https'
                  }
                };

                export default config;
            """.trimIndent()

            ExportFileType.GITHUB_WORKFLOW_APK -> """
                name: Build WineDock Wrapper APK
                on:
                  workflow_dispatch:
                  push:
                    branches: [ main ]

                jobs:
                  build-apk:
                    runs-on: ubuntu-latest
                    steps:
                      - uses: actions/checkout@v4
                      - uses: actions/setup-node@v4
                        with:
                          node-version: 20
                      - uses: actions/setup-java@v4
                        with:
                          distribution: temurin
                          java-version: 17
                      - name: Install & Build Web Assets
                        run: |
                          npm ci
                          npm run build
                      - name: Sync Capacitor Android
                        run: npx cap sync android
                      - name: Build Debug APK
                        working-directory: android
                        run: ./gradlew assembleDebug
                      - name: Upload APK Artifact
                        uses: actions/upload-artifact@v4
                        with:
                          name: winedock-wrapper-debug
                          path: android/app/build/outputs/apk/debug/app-debug.apk
            """.trimIndent()

            ExportFileType.PWA_MANIFEST -> """
                {
                  "name": "WineDock",
                  "short_name": "WineDock",
                  "description": "Lanzador, gestor de prefijos Wine/Proton y panel de configuración (UI).",
                  "start_url": "/",
                  "display": "standalone",
                  "background_color": "#090D16",
                  "theme_color": "#00E5FF",
                  "orientation": "any",
                  "icons": [
                    { "src": "/icons/icon-192.png", "sizes": "192x192", "type": "image/png" },
                    { "src": "/icons/icon-512.png", "sizes": "512x512", "type": "image/png", "purpose": "any maskable" }
                  ]
                }
            """.trimIndent()

            ExportFileType.PWA_SW -> """
                const CACHE_NAME = 'winedock-shell-v1';
                const ASSETS = ['/', '/index.html', '/manifest.webmanifest', '/icons/icon-192.png', '/icons/icon-512.png'];

                self.addEventListener('install', (event) => {
                  event.waitUntil(caches.open(CACHE_NAME).then((cache) => cache.addAll(ASSETS)));
                  self.skipWaiting();
                });

                self.addEventListener('activate', (event) => {
                  event.waitUntil(
                    caches.keys().then((keys) =>
                      Promise.all(keys.filter((k) => k !== CACHE_NAME).map((k) => caches.delete(k)))
                    )
                  );
                  self.clients.claim();
                });

                self.addEventListener('fetch', (event) => {
                  if (event.request.method !== 'GET') return;
                  event.respondWith(
                    caches.match(event.request).then((cached) => cached || fetch(event.request))
                  );
                });
            """.trimIndent()

            ExportFileType.BUILD_ENGINE_YML -> """
                # WineDock x DroidDeck — Pipeline GitHub Actions (GPL-3.0)
                # Repositorio base oficial: https://github.com/Droid-Deck/DroidDeck
                # Copia este archivo a .github/workflows/build-winedock-engine.yml en TU fork de Droid-Deck/DroidDeck.
                name: Build WineDock Engine (DroidDeck Fork)

                on:
                  workflow_dispatch:
                    inputs:
                      variant:
                        description: "Variante de paquete (según tools/release/variants.txt)"
                        required: false
                        default: "${prefs.engineVariant}"
                  push:
                    branches: [ main ]

                permissions:
                  contents: read

                jobs:
                  build-engine-apk:
                    runs-on: ubuntu-24.04
                    steps:
                      - name: Checkout DroidDeck Fork (GPL-3.0)
                        uses: actions/checkout@v4
                        with:
                          submodules: recursive

                      - name: Check official DroidDeck workflows
                        run: |
                          echo "Fork configurado: ${prefs.forkRepo}"
                          echo "Variante objetivo: ${'$'}{{ inputs.variant || '${prefs.engineVariant}' }}"
                          ls -la .github/workflows/ || true

                      - name: Setup Java 17
                        uses: actions/setup-java@v4
                        with:
                          distribution: temurin
                          java-version: 17

                      - name: Setup Android SDK & Build
                        run: |
                          echo "NOTA: Usa el workflow oficial .github/workflows/build.yml de Droid-Deck/DroidDeck"
                          echo "para compilar Gamescope, Wayland, proot, FEX, Proton ARM64 y Turnip."
                          if [ -f ".github/workflows/build.yml" ]; then
                            echo "Workflow oficial detectado. Ejecuta 'Build' desde la pestaña Actions de tu fork."
                          fi
                          if [ -f "gradlew" ]; then
                            chmod +x gradlew
                            ./gradlew assembleRelease || ./gradlew assembleDebug
                          fi

                      - name: Upload Engine APK Artifact
                        if: always()
                        uses: actions/upload-artifact@v4
                        with:
                          name: droiddeck-apk
                          path: "**/build/outputs/apk/**/*.apk"
                          if-no-files-found: warn
            """.trimIndent()

            ExportFileType.SIGN_ENGINE_YML -> """
                # WineDock x DroidDeck — Firma APK en GitHub Actions (GPL-3.0)
                # Configura en Settings -> Secrets and variables -> Actions:
                #   RELEASE_KEYSTORE_B64, RELEASE_STORE_PASSWORD, RELEASE_KEY_ALIAS, RELEASE_KEY_PASSWORD
                name: Sign WineDock Engine APK

                on:
                  workflow_dispatch:

                jobs:
                  sign-apk:
                    runs-on: ubuntu-latest
                    steps:
                      - uses: actions/checkout@v4
                      - name: Download unsigned artifact
                        uses: actions/download-artifact@v4
                        with:
                          name: droiddeck-apk
                          path: unsigned_apk
                      - name: Sign with apksigner
                        env:
                          KEYSTORE_B64: ${'$'}{{ secrets.RELEASE_KEYSTORE_B64 }}
                          STORE_PASS: ${'$'}{{ secrets.RELEASE_STORE_PASSWORD }}
                          KEY_ALIAS: ${'$'}{{ secrets.RELEASE_KEY_ALIAS }}
                          KEY_PASS: ${'$'}{{ secrets.RELEASE_KEY_PASSWORD }}
                        run: |
                          echo "${'$'}KEYSTORE_B64" | base64 --decode > release.jks
                          APK_IN=$(find unsigned_apk -name "*.apk" | head -n 1)
                          APKSIGNER=$(find "${'$'}ANDROID_SDK_ROOT/build-tools" -name apksigner | sort -V | tail -n 1)
                          "${'$'}APKSIGNER" sign --ks release.jks --ks-pass env:STORE_PASS \
                            --ks-key-alias "${'$'}KEY_ALIAS" --key-pass env:KEY_PASS \
                            --out winedock-droiddeck-signed.apk "${'$'}APK_IN"
                          rm -f release.jks
                      - uses: actions/upload-artifact@v4
                        with:
                          name: winedock-droiddeck-signed
                          path: winedock-droiddeck-signed.apk
            """.trimIndent()

            ExportFileType.LAUNCH_PC_LINUX_SH -> {
                val g = game
                val appId = g?.steamAppId?.filter { it.isDigit() }.orEmpty()
                val resParts = (g?.resolution ?: "1280x720").split("x")
                val w = resParts.getOrNull(0) ?: "1280"
                val h = resParts.getOrNull(1) ?: "720"
                """
                    #!/usr/bin/env bash
                    # WineDock — Lanzador real para PC Linux (Steam / GE-Proton / Gamescope)
                    # Juego: ${g?.title ?: "Juego"} | Generado: $stamp
                    set -euo pipefail

                    export PROTON_ENABLE_ESYNC=${if (g?.esyncEnabled != false) "1" else "0"}
                    export DXVK_HUD="${g?.dxvkHud ?: "fps,devinfo"}"
                    export DXVK_FRAME_RATE=${g?.fpsLimit ?: 60}
                    export WINE_FULLSCREEN_FSR=${if (g?.fsrEnabled != false) "1" else "0"}
                    export FEX_MULTIBLOCK=${if (g?.fexMultiblock != false) "1" else "0"}
                    export DXVK_CONFIG_FILE="${'$'}{PWD}/dxvk.conf"

                    ${if (appId.isNotEmpty()) {
                    """echo "[WineDock] Lanzando Steam AppID $appId con Gamescope (${w}x${h})..."
                    if command -v gamescope >/dev/null 2>&1; then
                      gamescope -W $w -H $h -r ${g?.fpsLimit ?: 60} -f -- steam -applaunch $appId ${g?.launchArgs ?: ""}
                    else
                      steam steam://rungameid/$appId
                    fi"""
                } else {
                    """echo "[WineDock] Lanzando ejecutable Windows con Wine/Proton..."
                    wine "${g?.exePath ?: "C:\\Games\\game.exe"}" ${g?.launchArgs ?: ""}"""
                }}
                """.trimIndent()
            }

            ExportFileType.LAUNCH_PC_WINDOWS_PS1 -> {
                val g = game
                val appId = g?.steamAppId?.filter { it.isDigit() }.orEmpty()
                """
                    # WineDock — Lanzador real para PC Windows (PowerShell)
                    # Juego: ${g?.title ?: "Juego"} | Generado: $stamp
                    ${'$'}env:DXVK_HUD = "${g?.dxvkHud ?: "fps,devinfo"}"
                    ${'$'}env:DXVK_FRAME_RATE = "${g?.fpsLimit ?: 60}"
                    ${if (appId.isNotEmpty()) {
                    """Start-Process "steam://rungameid/$appId""""
                } else {
                    """Start-Process -FilePath "${g?.exePath ?: "C:\\Games\\game.exe"}" -ArgumentList "${g?.launchArgs ?: ""}""""
                }}
                """.trimIndent()
            }

            ExportFileType.BUILD_DROIDDECK_LOCAL_SH -> """
                #!/usr/bin/env bash
                # WineDock x DroidDeck — Alternativa LOCAL con Docker (solo Linux x86_64/ARM64)
                # Recomendado: usa GitHub Actions (.github/workflows/build.yml) en lugar de compilar localmente.
                # Licencia del motor base: GPL-3.0 (https://github.com/Droid-Deck/DroidDeck)
                set -euo pipefail

                echo "[1/3] Habilitando emulación ARM64 en Docker..."
                docker run --privileged --rm tonistiigi/binfmt --install arm64

                echo "[2/3] Clonando tu fork (${prefs.forkRepo})..."
                git clone --recursive "https://github.com/${prefs.forkRepo}.git" droiddeck-fork
                cd droiddeck-fork

                echo "[3/3] Ejecutando compilación local oficial..."
                echo "Requiere: Docker, Java 17, Android SDK/NDK, Rust, Go, MinGW-w64 (DWARF-2 i686), gh, Python 3 y zstd."
                bash tools/build_local.sh
            """.trimIndent()

            ExportFileType.INTEGRATE_DROIDDECK_SH -> """
                #!/usr/bin/env bash
                # WineDock x DroidDeck — Script de integración en APK único (GPL-3.0)
                # Repositorio base oficial: https://github.com/Droid-Deck/DroidDeck (GPL-3.0)
                # Fork configurado: ${prefs.forkRepo}
                # Variante objetivo: ${prefs.engineVariant} (se conserva tools/release/variants.txt intacto)
                # Generado: $stamp
                set -euo pipefail

                FORK_DIR="${'$'}{1:-droiddeck-fork}"
                WINEDOCK_SRC="${'$'}{2:-winedock-export}"

                if [ ! -d "${'$'}FORK_DIR/app" ]; then
                  echo "[ERROR] No se encontró '${'$'}FORK_DIR/app'. Clona primero tu fork:"
                  echo "  git clone --recursive https://github.com/${prefs.forkRepo}.git ${'$'}FORK_DIR"
                  exit 1
                fi

                echo "[1/5] Verificando variantes oficiales de rendimiento..."
                if [ -f "${'$'}FORK_DIR/tools/release/variants.txt" ]; then
                  cat "${'$'}FORK_DIR/tools/release/variants.txt"
                else
                  echo "AVISO: tools/release/variants.txt no encontrado; se mantiene la configuración del fork."
                fi

                echo "[2/5] Copiando módulo Kotlin/Compose WineDock sin tocar el motor nativo..."
                mkdir -p "${'$'}FORK_DIR/winedock_ui"
                cp -r "${'$'}WINEDOCK_SRC/app/src" "${'$'}FORK_DIR/winedock_ui/"
                cp -f "${'$'}WINEDOCK_SRC/WineDockBridge.kt" "${'$'}FORK_DIR/winedock_ui/src/main/java/com/example/util/WineDockBridge.kt" 2>/dev/null || true

                echo "[3/5] Preserva la licencia GPL-3.0 y atribución a Droid-Deck/DroidDeck."
                echo "[4/5] Revisa e integra los snippets:"
                echo "  - gradle_module_snippet.kts (añade include(':winedock_ui') en settings.gradle y dependencias)"
                echo "  - manifest_launcher_snippet.xml (deja WineDock como MAIN/LAUNCHER y com.droiddeck.launcher.MainActivity invocable)"
                echo "  NOTA: NO fijes un applicationId rígido; hereda la variante desde tools/release/variants.txt."

                echo "[5/5] Haz commit/push a tu fork y ejecuta el workflow oficial 'Build APK' en GitHub Actions:"
                echo "  https://github.com/${prefs.forkRepo}/actions"
                echo "Listo. El artifact droiddeck-apk contendrá WineDock como pantalla principal sobre DroidDeck."
            """.trimIndent()

            ExportFileType.MANIFEST_LAUNCHER_SNIPPET -> """
                <!--
                  WineDock x DroidDeck — Snippet de AndroidManifest.xml (APK Único, GPL-3.0)
                  Objetivo: WineDock es la pantalla principal (MAIN/LAUNCHER) y el motor nativo
                  com.droiddeck.launcher.MainActivity queda invocable internamente en el mismo proceso.
                  No añadir QUERY_ALL_PACKAGES ni REQUEST_INSTALL_PACKAGES.
                -->
                <manifest xmlns:android="http://schemas.android.com/apk/res/android">

                    <queries>
                        <package android:name="com.droiddeck.launcher" />
                        <package android:name="com.tencent.ig" />
                        <package android:name="com.antutu.benchmark.full" />
                        <package android:name="com.ludashi.benchmark" />
                        <package android:name="com.winlator" />
                        <intent>
                            <action android:name="android.intent.action.VIEW" />
                            <data android:scheme="steam" />
                        </intent>
                    </queries>

                    <application>
                        <!-- 1) Pantalla principal: WineDock -->
                        <activity
                            android:name="com.example.MainActivity"
                            android:configChanges="orientation|screenSize|keyboardHidden|keyboard|navigation"
                            android:exported="true"
                            android:label="@string/app_name"
                            android:theme="@style/Theme.WineDock"
                            android:windowSoftInputMode="adjustResize">
                            <intent-filter>
                                <action android:name="android.intent.action.MAIN" />
                                <category android:name="android.intent.category.LAUNCHER" />
                            </intent-filter>
                        </activity>

                        <!-- 2) Motor nativo DroidDeck: quita su intent-filter LAUNCHER para no duplicar iconos -->
                        <activity
                            android:name="com.droiddeck.launcher.MainActivity"
                            android:exported="true"
                            android:launchMode="singleTask" />
                    </application>

                </manifest>
            """.trimIndent()

            ExportFileType.GRADLE_MODULE_SNIPPET -> """
                // WineDock x DroidDeck — Snippet Gradle (APK Único, GPL-3.0)
                // Fork objetivo: ${prefs.forkRepo}
                // Variante activa: ${prefs.engineVariant}
                // IMPORTANTE: NO fijes applicationId en este módulo para respetar tools/release/variants.txt:
                //   standard -> com.droiddeck.launcher
                //   pubg-perf -> com.tencent.ig
                //   antutu-perf -> com.antutu.benchmark.full
                //   ludashi -> com.ludashi.benchmark

                // 1) En settings.gradle(.kts) del fork DroidDeck:
                // include(":winedock_ui")

                // 2) En winedock_ui/build.gradle.kts (módulo library, SIN applicationId):
                plugins {
                    id("com.android.library")
                    id("org.jetbrains.kotlin.android")
                    id("org.jetbrains.kotlin.plugin.compose")
                }

                android {
                    namespace = "com.example"
                    compileSdk = 35
                    defaultConfig {
                        minSdk = 26
                    }
                    buildFeatures {
                        compose = true
                    }
                }

                dependencies {
                    // Enlaza tus versiones existentes de Compose BOM / Material 3 / Room / DataStore / Retrofit / Coil
                    implementation(platform("androidx.compose:compose-bom:2025.02.00"))
                    implementation("androidx.compose.material3:material3")
                    implementation("androidx.activity:activity-compose:1.10.1")
                    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
                    implementation("androidx.datastore:datastore-preferences:1.1.3")
                    implementation("io.coil-kt:coil-compose:2.7.0")
                    implementation("com.squareup.retrofit2:retrofit:2.11.0")
                    implementation("com.squareup.retrofit2:converter-moshi:2.11.0")
                }

                // 3) En app/build.gradle(.kts) del fork DroidDeck (dentro de dependencies {}):
                // implementation(project(":winedock_ui"))
            """.trimIndent()

            ExportFileType.WINEDOCK_BRIDGE_KT -> """
                package com.example.util

                import android.content.Context
                import android.content.Intent

                // WineDock x DroidDeck — Puente de lanzamiento dual (in-process / fallback externo)
                // Licencia del motor nativo: GPL-3.0 (https://github.com/Droid-Deck/DroidDeck)
                // Fork: ${prefs.forkRepo} | Variante: ${prefs.engineVariant}
                object WineDockBridge {
                    const val DROIDDECK_MAIN_ACTIVITY = "com.droiddeck.launcher.MainActivity"
                    const val EXTRA_WINEDOCK_TITLE = "winedock.game.title"
                    const val EXTRA_WINEDOCK_STEAM_APP_ID = "winedock.steam.app_id"
                    const val EXTRA_WINEDOCK_PROFILE = "winedock.profile"
                    const val EXTRA_WINEDOCK_RESOLUTION = "winedock.resolution"
                    const val EXTRA_WINEDOCK_ENV = "winedock.env"
                    const val EXTRA_WINEDOCK_VARIANT = "winedock.variant"
                    const val EXTRA_WINEDOCK_ARGS = "winedock.launch_args"

                    fun isEmbeddedDroidDeckPresent(): Boolean =
                        runCatching { Class.forName(DROIDDECK_MAIN_ACTIVITY) }.isSuccess

                    fun openEmbedded(
                        context: Context,
                        title: String,
                        steamAppId: String,
                        profile: String,
                        resolution: String,
                        envBlock: String,
                        variant: String,
                        args: String
                    ): Boolean {
                        return try {
                            val cls = Class.forName(DROIDDECK_MAIN_ACTIVITY)
                            val intent = Intent(context, cls).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                putExtra(EXTRA_WINEDOCK_TITLE, title)
                                putExtra(EXTRA_WINEDOCK_STEAM_APP_ID, steamAppId.filter { it.isDigit() })
                                putExtra(EXTRA_WINEDOCK_PROFILE, profile)
                                putExtra(EXTRA_WINEDOCK_RESOLUTION, resolution)
                                putExtra(EXTRA_WINEDOCK_ENV, envBlock)
                                putExtra(EXTRA_WINEDOCK_VARIANT, variant)
                                putExtra(EXTRA_WINEDOCK_ARGS, args)
                            }
                            context.startActivity(intent)
                            true
                        } catch (_: Throwable) {
                            false
                        }
                    }
                }
            """.trimIndent()
        }
    }
}

enum class ExportFileType(val fileName: String, val label: String, val mimeType: String) {
    SETUP_PREFIX("setup_prefix.sh", "setup_prefix.sh", "text/x-shellscript"),
    DXVK_CONF("dxvk.conf", "dxvk.conf", "text/plain"),
    CONFIG_VDF("config.vdf", "config.vdf", "text/plain"),
    INSTALL_STEAM_DROIDDECK("install_steam_droiddeck.sh", "install_steam_droiddeck.sh", "text/x-shellscript"),
    BOOTSTRAP_DEVICE("bootstrap_dispositivo.sh", "bootstrap_dispositivo.sh", "text/x-shellscript"),
    BACKUP_JSON("winedock_backup.json", "Respaldo JSON", "application/json"),
    CAPACITOR_CONFIG("capacitor.config.ts", "capacitor.config.ts", "text/plain"),
    GITHUB_WORKFLOW_APK("build-apk.yml", ".github/workflows/build-apk.yml", "text/yaml"),
    PWA_MANIFEST("manifest.webmanifest", "manifest.webmanifest", "application/manifest+json"),
    PWA_SW("sw.js", "sw.js (Service Worker)", "application/javascript"),
    BUILD_ENGINE_YML("build-winedock-engine.yml", "build-winedock-engine.yml", "text/yaml"),
    SIGN_ENGINE_YML("sign-winedock-apk.yml", "sign-winedock-apk.yml", "text/yaml"),
    LAUNCH_PC_LINUX_SH("launch_pc_linux.sh", "Lanzador Linux (.sh)", "text/x-shellscript"),
    LAUNCH_PC_WINDOWS_PS1("launch_pc_windows.ps1", "Lanzador Windows (.ps1)", "text/plain"),
    BUILD_DROIDDECK_LOCAL_SH("build_droiddeck_local.sh", "build_droiddeck_local.sh", "text/x-shellscript"),
    INTEGRATE_DROIDDECK_SH("integrate_winedock_into_droiddeck.sh", "integrate_winedock_into_droiddeck.sh", "text/x-shellscript"),
    MANIFEST_LAUNCHER_SNIPPET("manifest_launcher_snippet.xml", "manifest_launcher_snippet.xml", "application/xml"),
    GRADLE_MODULE_SNIPPET("gradle_module_snippet.kts", "gradle_module_snippet.kts", "text/plain"),
    WINEDOCK_BRIDGE_KT("WineDockBridge.kt", "WineDockBridge.kt", "text/x-kotlin")
}
