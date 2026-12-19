package com.example.util

import android.content.Context
import android.content.Intent
import com.example.data.model.AppPreferences
import com.example.data.model.GameEntity
import com.example.data.model.TargetEngine

enum class EngineRuntimeMode(val label: String) {
    EMBEDDED_DROIDDECK("APK Único integrado"),
    EXTERNAL_STANDALONE("Modo standalone")
}

sealed class LaunchResult {
    data class Embedded(val activityClassName: String) : LaunchResult()
    data class External(val target: String) : LaunchResult()
    data object PcScriptRequired : LaunchResult()
    data object NotInstalled : LaunchResult()
}

/**
 * Dual-mode bridge between WineDock UI and the native DroidDeck engine (GPL-3.0).
 *
 * When bundled inside the unified DroidDeck fork APK, launches
 * `com.droiddeck.launcher.MainActivity` in-process with container extras.
 * When running standalone, safely falls back to external intents declared via `<queries>`.
 */
object WineDockBridge {
    const val DROIDDECK_MAIN_ACTIVITY = "com.droiddeck.launcher.FrontEndActivity"
    const val DROIDDECK_STANDARD_PKG = "com.droiddeck.launcher"
    const val DROIDDECK_PUBG_PKG = "com.tencent.ig"
    const val DROIDDECK_ANTUTU_PKG = "com.antutu.benchmark.full"
    const val DROIDDECK_LUDASHI_PKG = "com.ludashi.benchmark"

    const val EXTRA_WINEDOCK_TITLE = "winedock.game.title"
    const val EXTRA_WINEDOCK_STEAM_APP_ID = "winedock.steam.app_id"
    const val EXTRA_WINEDOCK_PROFILE = "winedock.profile"
    const val EXTRA_WINEDOCK_RESOLUTION = "winedock.resolution"
    const val EXTRA_WINEDOCK_ENV = "winedock.env"
    const val EXTRA_WINEDOCK_VARIANT = "winedock.variant"
    const val EXTRA_WINEDOCK_ARGS = "winedock.launch_args"

    fun isEmbeddedDroidDeckPresent(): Boolean {
        return runCatching {
            Class.forName(DROIDDECK_MAIN_ACTIVITY)
        }.isSuccess
    }

    fun detectRuntimeMode(): EngineRuntimeMode {
        return if (isEmbeddedDroidDeckPresent()) {
            EngineRuntimeMode.EMBEDDED_DROIDDECK
        } else {
            EngineRuntimeMode.EXTERNAL_STANDALONE
        }
    }

    fun variantToPackage(variant: String): String {
        return when (variant) {
            "pubg-perf" -> DROIDDECK_PUBG_PKG
            "antutu-perf" -> DROIDDECK_ANTUTU_PKG
            "ludashi" -> DROIDDECK_LUDASHI_PKG
            else -> DROIDDECK_STANDARD_PKG
        }
    }

    fun openEmbeddedDroidDeckHome(context: Context): Boolean {
        return try {
            val activityClass = Class.forName(DROIDDECK_MAIN_ACTIVITY)
            val intent = Intent(context, activityClass).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            context.startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun launchDroidDeckOrFallback(
        context: Context,
        game: GameEntity,
        preferences: AppPreferences,
        envBlock: String,
        resolutionOverride: String = game.resolution,
        profileOverride: String = game.containerName
    ): LaunchResult {
        HardwareUtils.copyToClipboard(context, "winedock_env", envBlock)

        val targetEngine = TargetEngine.entries.find { it.name == game.targetEngine }
            ?: TargetEngine.DROIDDECK

        if (targetEngine == TargetEngine.PC_LINUX || targetEngine == TargetEngine.PC_WINDOWS) {
            return LaunchResult.PcScriptRequired
        }

        // 1) Priority: in-process native DroidDeck activity inside the unified APK
        if (targetEngine == TargetEngine.DROIDDECK && isEmbeddedDroidDeckPresent()) {
            val launchedEmbedded = try {
                val activityClass = Class.forName(DROIDDECK_MAIN_ACTIVITY)
                val intent = Intent(context, activityClass).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra(EXTRA_WINEDOCK_TITLE, game.title)
                    putExtra(EXTRA_WINEDOCK_STEAM_APP_ID, game.steamAppId.filter { it.isDigit() })
                    putExtra(EXTRA_WINEDOCK_PROFILE, profileOverride)
                    putExtra(EXTRA_WINEDOCK_RESOLUTION, resolutionOverride)
                    putExtra(EXTRA_WINEDOCK_ENV, envBlock)
                    putExtra(EXTRA_WINEDOCK_VARIANT, preferences.engineVariant)
                    putExtra(EXTRA_WINEDOCK_ARGS, game.launchArgs)
                }
                context.startActivity(intent)
                true
            } catch (_: Throwable) {
                false
            }
            if (launchedEmbedded) {
                return LaunchResult.Embedded(DROIDDECK_MAIN_ACTIVITY)
            }
        }

        // 2) Steam deep link if App ID is provided
        if (game.steamAppId.isNotBlank() && HardwareUtils.launchSteamUri(context, game.steamAppId)) {
            return LaunchResult.External("steam://rungameid/${game.steamAppId.filter { it.isDigit() }}")
        }

        // 3) External engine package fallback (explicitly listed in <queries>)
        val variantPkg = variantToPackage(preferences.engineVariant)
        val candidates = if (targetEngine == TargetEngine.DROIDDECK) {
            listOf(
                preferences.customEnginePackage,
                variantPkg,
                DROIDDECK_STANDARD_PKG,
                DROIDDECK_PUBG_PKG,
                DROIDDECK_ANTUTU_PKG,
                DROIDDECK_LUDASHI_PKG
            )
        } else {
            listOf(preferences.customEnginePackage, targetEngine.defaultPackage)
        }

        val launchedPkg = HardwareUtils.launchFirstAvailableEngine(context, candidates)
        return if (launchedPkg != null) {
            LaunchResult.External(launchedPkg)
        } else {
            LaunchResult.NotInstalled
        }
    }
}
