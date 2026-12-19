package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ActionsRunStatus
import com.example.data.model.AppPreferences
import com.example.data.model.GamepadProfileEntity
import com.example.data.repository.ExportFileType
import com.example.ui.components.ConsoleCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TransparencyBanner
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.ConsoleSurfaceHigh
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.VioletLayer
import com.example.ui.viewmodel.LiveInputTelemetry
import com.example.util.HardwareUtils

@Composable
fun SteamApkScreen(
    preferences: AppPreferences,
    profiles: List<GamepadProfileEntity>,
    telemetry: LiveInputTelemetry,
    storageInfo: HardwareUtils.StorageInfo,
    actionsStatus: ActionsRunStatus,
    onRefreshHardware: () -> Unit,
    onToggleCaptureGuide: (Boolean) -> Unit,
    onSelectProfile: (String) -> Unit,
    onCalibrateGyro: () -> Unit,
    onStartGyro: () -> Unit,
    onStopGyro: () -> Unit,
    onSaveForkConfig: (String, String, String) -> Unit,
    onCheckActionsStatus: (String) -> Unit,
    onToggleChecklistStep: (String) -> Unit,
    onToggleSingleApkChecklistStep: (String) -> Unit,
    onBuildExport: (ExportFileType) -> String,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var previewExport by remember { mutableStateOf<Pair<ExportFileType, String>?>(null) }

    DisposableEffect(Unit) {
        onStartGyro()
        onDispose { onStopGyro() }
    }

    val adbPhantomCmd = """adb shell "/system/bin/device_config put activity_manager max_phantom_processes 2147483647" && adb shell "settings put global settings_enable_monitor_phantom_procs false""""

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Steam / APK y DroidDeck",
                subtitle = "Mandos, giroscopio, ADB, empaquetado PWA/APK y guías oficiales",
                trailing = {
                    IconButton(onClick = onRefreshHardware, modifier = Modifier.testTag("tools_refresh_hw_button")) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Actualizar sensores y espacio", tint = CyanPulse)
                    }
                }
            )
        }

        // Mandatory Transparency Callout
        item {
            TransparencyBanner(
                text = "Aviso importante: el APK envoltorio de WineDock no ejecuta juegos modernos ni instala .so en runtime. Para ejecutar juegos reales en Android, compila tu fork de Droid-Deck/DroidDeck mediante GitHub Actions aquí abajo o enlaza a DroidDeck/Winlator ya instalados."
            )
        }

        // 0. Integración en APK Único (WineDock como pantalla principal sobre DroidDeck)
        item {
            SingleApkIntegrationCard(
                preferences = preferences,
                onToggleChecklistStep = onToggleSingleApkChecklistStep,
                onPreviewExport = { fileType ->
                    previewExport = fileType to onBuildExport(fileType)
                },
                onNotify = onNotify
            )
        }

        // 0.5 Compilación real del motor con GitHub Actions (Droid-Deck/DroidDeck GPL-3.0)
        item {
            GitHubActionsEngineCard(
                preferences = preferences,
                actionsStatus = actionsStatus,
                onSaveForkConfig = onSaveForkConfig,
                onCheckActionsStatus = onCheckActionsStatus,
                onToggleChecklistStep = onToggleChecklistStep,
                onPreviewExport = { fileType ->
                    previewExport = fileType to onBuildExport(fileType)
                }
            )
        }

        // 1. Mandos USB / Bluetooth
        item {
            ConsoleCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Gamepad, contentDescription = "Mandos", tint = CyanPulse, modifier = Modifier.size(20.dp))
                        Text("Mandos USB / Bluetooth", style = MaterialTheme.typography.titleMedium)
                    }
                    if (telemetry.connectedGamepads.isEmpty()) {
                        Text(
                            text = "No se detectaron mandos físicos conectados ahora mismo. Conecta un mando USB/BT y pulsa actualizar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        telemetry.connectedGamepads.forEach { pad ->
                            StatusPill(text = "${pad.name} ${if (pad.isExternal) "(Externo)" else "(Integrado)"}", accent = EmeraldReady)
                        }
                    }
                    Text(
                        text = "Última tecla: ${telemetry.lastKeyLabel} · Ejes: ${telemetry.lastAxisLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanPulse
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Capturar botón Guide / Home", style = MaterialTheme.typography.bodyMedium)
                            Text("Capturas detectadas: ${telemetry.guideCapturedCount}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = preferences.captureGuideButton, onCheckedChange = onToggleCaptureGuide)
                    }
                    Text("Perfiles guardados localmente", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        profiles.forEach { profile ->
                            FilterChip(
                                selected = preferences.activeGamepadProfileId == profile.id,
                                onClick = { onSelectProfile(profile.id) },
                                label = { Text(profile.layoutType) }
                            )
                        }
                    }
                }
            }
        }

        // 2. Giroscopio
        item {
            ConsoleCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.ScreenRotation, contentDescription = "Giroscopio", tint = VioletLayer, modifier = Modifier.size(20.dp))
                        Text("Calibración de giroscopio", style = MaterialTheme.typography.titleMedium)
                    }
                    if (telemetry.gyroAvailable) {
                        val cx = telemetry.gyroRawX - preferences.gyroOffsetX
                        val cy = telemetry.gyroRawY - preferences.gyroOffsetY
                        val cz = telemetry.gyroRawZ - preferences.gyroOffsetZ
                        Text(
                            text = "rad/s (calibrado)  X: ${"%.3f".format(cx)}   Y: ${"%.3f".format(cy)}   Z: ${"%.3f".format(cz)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldReady
                        )
                        Button(
                            onClick = onCalibrateGyro,
                            colors = ButtonDefaults.buttonColors(containerColor = VioletLayer),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("calibrate_gyro_button")
                        ) {
                            Text("Calibrar punto cero ahora")
                        }
                    } else {
                        Text(
                            text = "Este dispositivo o emulador no expone sensor de giroscopio físico.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 3. Espacio (~4.5 GB) y ADB Phantom Killer
        item {
            ConsoleCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Storage, contentDescription = "Espacio", tint = if (storageInfo.meetsRequirement) EmeraldReady else AmberWarn, modifier = Modifier.size(20.dp))
                        Text("Comprobador de espacio (~4.5 GB)", style = MaterialTheme.typography.titleMedium)
                    }
                    val ratio = if (storageInfo.totalGb > 0f) (storageInfo.freeGb / storageInfo.totalGb).coerceIn(0f, 1f) else 0f
                    LinearProgressIndicator(
                        progress = { ratio },
                        color = if (storageInfo.meetsRequirement) EmeraldReady else AmberWarn,
                        trackColor = ConsoleSurfaceHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Text(
                        text = "${"%.2f".format(storageInfo.freeGb)} GB libres de ${"%.1f".format(storageInfo.totalGb)} GB — " +
                            if (storageInfo.meetsRequirement) "Cumple el mínimo estimado (~4.5 GB)." else "Espacio insuficiente para un prefijo completo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (storageInfo.meetsRequirement) EmeraldReady else AmberWarn
                    )

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Terminal, contentDescription = "ADB", tint = CyanPulse, modifier = Modifier.size(18.dp))
                        Text("ADB Phantom Process Killer (Android 12+)", style = MaterialTheme.typography.titleSmall)
                    }
                    Surface(
                        color = Color(0xFF050810),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = adbPhantomCmd,
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldReady,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            HardwareUtils.copyToClipboard(context, "adb_phantom_killer", adbPhantomCmd)
                            onNotify("Comando ADB copiado al portapapeles")
                        },
                        border = BorderStroke(1.dp, CyanPulse),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("copy_adb_command_button")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copiar comando ADB", tint = CyanPulse, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copiar comando ADB", color = CyanPulse)
                    }
                }
            }
        }

        // 4. Empaquetado PWA / Capacitor APK
        item {
            ConsoleCard(modifier = Modifier.fillMaxWidth(), borderColor = VioletLayer.copy(alpha = 0.45f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Android, contentDescription = "Empaquetado APK", tint = VioletLayer, modifier = Modifier.size(20.dp))
                        Text("Empaquetado PWA y APK (Capacitor)", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Exporta las plantillas listas para instalar WineDock como PWA offline o compilar un APK envoltorio con GitHub Actions / Android Studio.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val files = listOf(
                        ExportFileType.CAPACITOR_CONFIG,
                        ExportFileType.GITHUB_WORKFLOW_APK,
                        ExportFileType.PWA_MANIFEST,
                        ExportFileType.PWA_SW
                    )
                    files.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { fileType ->
                                OutlinedButton(
                                    onClick = { previewExport = fileType to onBuildExport(fileType) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(fileType.fileName, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Ejecución clásica híbrida (js-dos) y enlaces oficiales
        item {
            ConsoleCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ejecución real y enlaces oficiales", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "• Juegos clásicos/DOS en navegador: opción híbrida real mediante WebAssembly (js-dos / DOSBox).\n• Juegos modernos de Steam/PC en Android: usa motores nativos oficiales como DroidDeck o Winlator.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val links = listOf(
                        "Droid-Deck/DroidDeck (Motor real GPL-3.0)" to "https://github.com/Droid-Deck/DroidDeck",
                        "DroidDeck-Proton (Proton ARM64 + esync)" to "https://github.com/Droid-Deck/DroidDeck-Proton",
                        "Winlator (Contenedor Windows Android)" to "https://github.com/brunodev85/winlator",
                        "js-dos / DOSBox WASM (Clásicos DOS)" to "https://js-dos.com/",
                        "Node.js LTS (Compilación PWA/Capacitor)" to "https://nodejs.org/",
                        "Android Studio (APK envoltorio)" to "https://developer.android.com/studio",
                        "SDK Platform-Tools / ADB oficial" to "https://developer.android.com/tools/releases/platform-tools"
                    )
                    links.forEach { (label, url) ->
                        Surface(
                            onClick = { HardwareUtils.openUrl(context, url) },
                            shape = RoundedCornerShape(10.dp),
                            color = ConsoleSurfaceHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                Icon(Icons.Filled.OpenInNew, contentDescription = "Abrir $label", tint = CyanPulse, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }

    previewExport?.let { (type, content) ->
        ExportPreviewDialog(
            fileName = type.fileName,
            content = content,
            onDismiss = { previewExport = null },
            onCopy = {
                HardwareUtils.copyToClipboard(context, type.fileName, content)
                onNotify("Copiado ${type.fileName}")
            },
            onShare = {
                HardwareUtils.shareTextFile(context, "Exportar ${type.fileName}", content, type.fileName)
            }
        )
    }
}
