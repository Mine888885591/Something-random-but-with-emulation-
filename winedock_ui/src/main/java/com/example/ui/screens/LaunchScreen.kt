package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppPreferences
import com.example.data.model.GameEntity
import com.example.data.model.TargetEngine
import com.example.data.repository.ExportFileType
import com.example.ui.components.ConsoleCard
import com.example.ui.components.StatusPill
import com.example.ui.components.TransparencyBanner
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleSurface
import com.example.ui.theme.ConsoleSurfaceHigh
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.VioletLayer
import com.example.ui.viewmodel.LaunchUiState
import com.example.util.EngineRuntimeMode
import com.example.util.HardwareUtils
import com.example.util.LaunchResult
import com.example.util.WineDockBridge

@Composable
fun LaunchScreen(
    state: LaunchUiState,
    preferences: AppPreferences,
    onClose: () -> Unit,
    onSwitchToDesktop: () -> Unit,
    onToggleQam: (Boolean) -> Unit,
    onSelectQamProfile: (String) -> Unit,
    onSelectQamResolution: (String) -> Unit,
    onToggleKeyboard: () -> Unit,
    onSelectInputMode: (String) -> Unit,
    onVirtualInput: (String) -> Unit,
    onBuildExport: (ExportFileType, GameEntity) -> String,
    onBuildEnvBlock: (GameEntity) -> String,
    onNotify: (String) -> Unit
) {
    BackHandler {
        if (state.qamOpen) onToggleQam(false) else onClose()
    }
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    var previewExport by remember { mutableStateOf<Pair<ExportFileType, String>?>(null) }
    val targetEngine = remember(state.game.targetEngine) {
        TargetEngine.entries.find { it.name == state.game.targetEngine } ?: TargetEngine.DROIDDECK
    }
    val runtimeMode = remember { WineDockBridge.detectRuntimeMode() }
    val isEmbedded = runtimeMode == EngineRuntimeMode.EMBEDDED_DROIDDECK && targetEngine == TargetEngine.DROIDDECK

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF05080F), ObsidianBg, Color(0xFF0D1526))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("launch_close_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar lanzamiento", tint = MaterialTheme.colorScheme.onBackground)
                    }
                    Column {
                        Text(
                            text = state.game.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${state.game.containerName} · ${state.qamResolution} · ${state.qamProfile}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanPulse,
                            maxLines = 1
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onSwitchToDesktop,
                        border = BorderStroke(1.dp, VioletLayer),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("launch_to_desktop_button")
                    ) {
                        Icon(Icons.Filled.DesktopWindows, contentDescription = "Modo escritorio", tint = VioletLayer, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Escritorio", color = VioletLayer, style = MaterialTheme.typography.labelSmall)
                    }
                    Button(
                        onClick = { onToggleQam(!state.qamOpen) },
                        colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = Color(0xFF001B22)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("launch_qam_button")
                    ) {
                        Icon(Icons.Filled.Menu, contentDescription = "Abrir menú rápido QAM", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("QAM", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            // Progress + Log viewport
            ConsoleCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                borderColor = if (state.isReady) EmeraldReady.copy(alpha = 0.6f) else CyanPulse.copy(alpha = 0.4f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.stageLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (state.isReady) EmeraldReady else CyanPulse,
                            modifier = Modifier.weight(1f),
                            maxLines = 2
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = if (isEmbedded) "Motor integrado" else "Motor externo",
                                accent = if (isEmbedded) EmeraldReady else CyanPulse
                            )
                            StatusPill(
                                text = "${(state.progress * 100).toInt()}%",
                                accent = if (state.isReady) EmeraldReady else CyanPulse
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { state.progress },
                        color = if (state.isReady) EmeraldReady else CyanPulse,
                        trackColor = ConsoleSurfaceHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    // Real Engine Handoff Action Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val env = onBuildEnvBlock(state.game)
                                val result = WineDockBridge.launchDroidDeckOrFallback(
                                    context = context,
                                    game = state.game,
                                    preferences = preferences,
                                    envBlock = env,
                                    resolutionOverride = state.qamResolution,
                                    profileOverride = state.qamProfile
                                )
                                when (result) {
                                    is LaunchResult.Embedded -> {
                                        onVirtualInput("[ready] Motor integrado activo -> ${result.activityClassName}")
                                        onNotify("Iniciando DroidDeck dentro de este mismo APK")
                                    }
                                    is LaunchResult.External -> {
                                        onVirtualInput("[real] Variables copiadas · Abriendo ${result.target}")
                                        onNotify("Variables copiadas · Abriendo ${targetEngine.label}")
                                    }
                                    LaunchResult.PcScriptRequired -> {
                                        val exportType = if (targetEngine == TargetEngine.PC_LINUX) {
                                            ExportFileType.LAUNCH_PC_LINUX_SH
                                        } else {
                                            ExportFileType.LAUNCH_PC_WINDOWS_PS1
                                        }
                                        previewExport = exportType to onBuildExport(exportType, state.game)
                                        onVirtualInput("[real] Variables copiadas · Exportando ${exportType.fileName}")
                                        onNotify("Script de PC listo para copiar o compartir")
                                    }
                                    LaunchResult.NotInstalled -> {
                                        onVirtualInput("[info] ${targetEngine.label} no está instalado. Abriendo GitHub...")
                                        onNotify("${targetEngine.label} no encontrado; variables copiadas al portapapeles")
                                        val url = if (targetEngine == TargetEngine.DROIDDECK && preferences.forkRepo.contains("/")) {
                                            "https://github.com/${preferences.forkRepo}/actions"
                                        } else {
                                            targetEngine.fallbackUrl
                                        }
                                        HardwareUtils.openUrl(context, url)
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldReady, contentColor = Color(0xFF00210E)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1.25f)
                                .testTag("launch_real_engine_button")
                        ) {
                            Icon(Icons.Filled.RocketLaunch, contentDescription = "Abrir en motor real", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (isEmbedded) "Iniciar DroidDeck" else "Abrir en ${targetEngine.label.substringBefore(" ")}",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val exp = if (targetEngine == TargetEngine.PC_WINDOWS) {
                                    ExportFileType.LAUNCH_PC_WINDOWS_PS1
                                } else {
                                    ExportFileType.LAUNCH_PC_LINUX_SH
                                }
                                previewExport = exp to onBuildExport(exp, state.game)
                            },
                            border = BorderStroke(1.dp, CyanPulse),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("launch_export_pc_button")
                        ) {
                            Icon(Icons.Filled.Terminal, contentDescription = "Exportar script PC", tint = CyanPulse, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Script PC", style = MaterialTheme.typography.labelSmall, color = CyanPulse, maxLines = 1)
                        }
                    }
                    TransparencyBanner(
                        text = when {
                            isEmbedded -> "Motor nativo DroidDeck integrado en este APK. Pulsa 'Iniciar DroidDeck' para abrir Gamescope/Proton sin salir de WineDock."
                            state.game.containerName.contains("DOS", ignoreCase = true) -> "Modo híbrido clásico: compatible con WebAssembly (js-dos / DOSBox) para juegos retro DOS."
                            else -> "Vista previa simulada. Usa 'Abrir en DroidDeck/Winlator' o 'Script PC' para ejecutar el juego real."
                        }
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF050810))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(state.logs) { line ->
                            Text(
                                text = line,
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    line.contains("[ready]") -> EmeraldReady
                                    line.contains("[info]") -> Color(0xFFFFB74D)
                                    line.contains("[input]") -> VioletLayer
                                    else -> Color(0xFFA9C1E8)
                                }
                            )
                        }
                    }
                }
            }

            // Input mode switcher (Ratón / Táctil / Teclado)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val modes = listOf(
                    "Táctil" to Icons.Filled.TouchApp,
                    "Ratón" to Icons.Filled.Mouse,
                    "Teclado" to Icons.Filled.Keyboard
                )
                modes.forEach { (label, icon) ->
                    val selected = state.inputMode == label
                    Surface(
                        onClick = {
                            onSelectInputMode(label)
                            if (label == "Teclado") onToggleKeyboard()
                            onVirtualInput("[input] Modo de control -> $label")
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) CyanPulse.copy(alpha = 0.2f) else ConsoleSurface,
                        border = BorderStroke(1.dp, if (selected) CyanPulse else ConsoleBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(icon, contentDescription = label, tint = if (selected) CyanPulse else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) CyanPulse else MaterialTheme.colorScheme.onBackground)
                        }
                    }
                }
            }

            // Interactive Virtual Gamepad
            ConsoleCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Shoulders
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            GamepadShoulder("LT") { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onVirtualInput("[input] Trigger LT") }
                            GamepadShoulder("LB") { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onVirtualInput("[input] Bumper LB") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            GamepadShoulder("RB") { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onVirtualInput("[input] Bumper RB") }
                            GamepadShoulder("RT") { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onVirtualInput("[input] Trigger RT") }
                        }
                    }
                    // D-Pad + ABXY
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            PadRoundButton("▲") { onVirtualInput("[input] D-Pad Arriba") }
                            Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                                PadRoundButton("◀") { onVirtualInput("[input] D-Pad Izquierda") }
                                PadRoundButton("▶") { onVirtualInput("[input] D-Pad Derecha") }
                            }
                            PadRoundButton("▼") { onVirtualInput("[input] D-Pad Abajo") }
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = { onVirtualInput("[input] Botón Guide / Home") },
                                shape = CircleShape,
                                color = VioletLayer.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, VioletLayer),
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("WD", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = VioletLayer)
                                }
                            }
                            Text("Mando virtual", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            PadActionButton("Y", Color(0xFFFFD54F)) { onVirtualInput("[input] Botón Y") }
                            Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                                PadActionButton("X", CyanPulse) { onVirtualInput("[input] Botón X") }
                                PadActionButton("B", Color(0xFFFF5252)) { onVirtualInput("[input] Botón B") }
                            }
                            PadActionButton("A", EmeraldReady) { onVirtualInput("[input] Botón A") }
                        }
                    }
                }
            }

            // Optional Touch Keyboard Strip
            AnimatedVisibility(visible = state.showVirtualKeyboard) {
                ConsoleCard(modifier = Modifier.fillMaxWidth()) {
                    LazyRow(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(listOf("ESC", "TAB", "W", "A", "S", "D", "SPACE", "ENTER", "SHIFT", "CTRL", "F11")) { key ->
                            Surface(
                                onClick = { onVirtualInput("[key] Tecla $key") },
                                shape = RoundedCornerShape(8.dp),
                                color = ConsoleSurfaceHigh,
                                border = BorderStroke(1.dp, ConsoleBorder)
                            ) {
                                Text(
                                    text = key,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Slide-over QAM Quick Access Menu
        AnimatedVisibility(
            visible = state.qamOpen,
            enter = slideInHorizontally { it },
            exit = slideOutHorizontally { it },
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(280.dp)
                    .testTag("qam_panel"),
                color = ConsoleSurface,
                border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Menú rápido QAM", style = MaterialTheme.typography.titleLarge, color = CyanPulse)
                        IconButton(onClick = { onToggleQam(false) }) {
                            Icon(Icons.Filled.Close, contentDescription = "Cerrar QAM")
                        }
                    }
                    Text("Perfil de rendimiento", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Ahorro (30 FPS)", "Equilibrado", "Rendimiento Máx").forEach { prof ->
                            FilterChip(
                                selected = state.qamProfile == prof,
                                onClick = {
                                    onSelectQamProfile(prof)
                                    onVirtualInput("[qam] Perfil -> $prof")
                                },
                                label = { Text(prof) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Text("Resolución gamescope", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("960x544", "1280x720", "1600x900", "1920x1080")) { res ->
                            FilterChip(
                                selected = state.qamResolution == res,
                                onClick = {
                                    onSelectQamResolution(res)
                                    onVirtualInput("[gamescope] Resolución -> $res")
                                },
                                label = { Text(res) }
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onToggleKeyboard,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Keyboard, contentDescription = "Teclado virtual", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (state.showVirtualKeyboard) "Ocultar teclado" else "Mostrar teclado táctil")
                    }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = onSwitchToDesktop,
                        colors = ButtonDefaults.buttonColors(containerColor = VioletLayer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.DesktopWindows, contentDescription = "Ir a escritorio", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Ir a Modo Escritorio")
                    }
                }
            }
        }

        previewExport?.let { (type, content) ->
            ExportPreviewDialog(
                fileName = type.fileName,
                content = content,
                onDismiss = { previewExport = null },
                onCopy = {
                    HardwareUtils.copyToClipboard(context, type.fileName, content)
                    onNotify("Copiado ${type.fileName} al portapapeles")
                },
                onShare = {
                    HardwareUtils.shareTextFile(context, "Exportar ${type.fileName}", content, type.fileName)
                }
            )
        }
    }
}

@Composable
private fun GamepadShoulder(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = ConsoleSurfaceHigh,
        border = BorderStroke(1.dp, ConsoleBorder),
        modifier = Modifier.width(62.dp).height(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun PadRoundButton(symbol: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = ConsoleSurfaceHigh,
        border = BorderStroke(1.dp, ConsoleBorder),
        modifier = Modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(symbol, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun PadActionButton(letter: String, color: Color, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = color.copy(alpha = 0.2f),
        border = BorderStroke(1.5.dp, color),
        modifier = Modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(letter, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = color)
        }
    }
}
