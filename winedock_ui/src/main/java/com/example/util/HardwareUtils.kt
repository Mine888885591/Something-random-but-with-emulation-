package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.GLES20
import android.os.Environment
import android.os.StatFs
import android.view.InputDevice
import com.example.data.model.ConnectedGamepad
import com.example.data.model.GpuPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object HardwareUtils {
    const val REQUIRED_STORAGE_GB = 4.5f

    data class StorageInfo(
        val freeGb: Float,
        val totalGb: Float,
        val meetsRequirement: Boolean
    )

    fun getStorageInfo(): StorageInfo {
        return try {
            val path: File = Environment.getDataDirectory()
            val stat = StatFs(path.path)
            val blockSize = stat.blockSizeLong
            val freeBytes = stat.availableBlocksLong * blockSize
            val totalBytes = stat.blockCountLong * blockSize
            val freeGb = freeBytes / (1024f * 1024f * 1024f)
            val totalGb = totalBytes / (1024f * 1024f * 1024f)
            StorageInfo(
                freeGb = freeGb,
                totalGb = totalGb,
                meetsRequirement = freeGb >= REQUIRED_STORAGE_GB
            )
        } catch (_: Exception) {
            StorageInfo(freeGb = 0f, totalGb = 0f, meetsRequirement = false)
        }
    }

    fun getConnectedGamepads(): List<ConnectedGamepad> {
        val result = mutableListOf<ConnectedGamepad>()
        val ids = InputDevice.getDeviceIds()
        for (id in ids) {
            val dev = InputDevice.getDevice(id) ?: continue
            val sources = dev.sources
            val isGamepad = (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
            if (isGamepad) {
                result.add(
                    ConnectedGamepad(
                        id = dev.id,
                        name = dev.name ?: "Mando genérico",
                        descriptor = dev.descriptor ?: "",
                        isExternal = dev.isExternal
                    )
                )
            }
        }
        return result
    }

    suspend fun detectGpuRenderer(): Pair<String, GpuPreset> = withContext(Dispatchers.Default) {
        val renderer = try {
            val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            val version = IntArray(2)
            if (display == EGL14.EGL_NO_DISPLAY || !EGL14.eglInitialize(display, version, 0, version, 1)) {
                "OpenGL ES no disponible"
            } else {
                val attribList = intArrayOf(
                    EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                    EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                    EGL14.EGL_NONE
                )
                val configs = arrayOfNulls<EGLConfig>(1)
                val numConfigs = IntArray(1)
                EGL14.eglChooseConfig(display, attribList, 0, configs, 0, 1, numConfigs, 0)
                val config = configs[0]
                if (config == null) {
                    "GPU genérica"
                } else {
                    val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
                    val context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
                    val surfAttribs = intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE)
                    val surface = EGL14.eglCreatePbufferSurface(display, config, surfAttribs, 0)
                    EGL14.eglMakeCurrent(display, surface, surface, context)
                    val name = GLES20.glGetString(GLES20.GL_RENDERER) ?: "GPU desconocida"
                    EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                    EGL14.eglDestroySurface(display, surface)
                    EGL14.eglDestroyContext(display, context)
                    name
                }
            }
        } catch (_: Throwable) {
            "Entorno emulado / Desconocido"
        }
        renderer to mapRendererToPreset(renderer)
    }

    private fun mapRendererToPreset(renderer: String): GpuPreset {
        val lower = renderer.lowercase()
        return when {
            lower.contains("adreno") && (lower.contains("73") || lower.contains("74") || lower.contains("75") || lower.contains("8")) ->
                GpuPreset.ADRENO_730_PLUS
            lower.contains("adreno") -> GpuPreset.ADRENO_6XX
            lower.contains("mali") || lower.contains("immortalis") -> GpuPreset.MALI_IMMORTALIS
            lower.contains("xclipse") -> GpuPreset.XCLIPSE
            else -> GpuPreset.PC_DESKTOP
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun shareTextFile(context: Context, title: String, content: String, fileName: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            putExtra(Intent.EXTRA_TEXT, content)
        }
        context.startActivity(Intent.createChooser(sendIntent, title))
    }

    fun openUrl(context: Context, url: String) {
        if (!url.startsWith("https://") && !url.startsWith("http://")) return
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    fun launchExternalEngine(context: Context, packageName: String): Boolean {
        if (packageName.isBlank()) return false
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    fun launchFirstAvailableEngine(context: Context, candidates: List<String>): String? {
        for (pkg in candidates.filter { it.isNotBlank() }.distinct()) {
            if (launchExternalEngine(context, pkg)) {
                return pkg
            }
        }
        return null
    }

    fun launchSteamUri(context: Context, steamAppId: String): Boolean {
        val clean = steamAppId.filter { it.isDigit() }
        if (clean.isEmpty()) return false
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("steam://rungameid/$clean")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun getUriFileSizeBytes(context: Context, uri: Uri): Long {
        return try {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: 0L
        } catch (_: Exception) {
            0L
        }
    }
}
