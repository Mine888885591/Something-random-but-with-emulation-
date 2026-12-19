package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.example.data.model.AppPreferences
import com.example.data.model.DesktopUtility
import com.example.data.model.DesktopWindowState
import com.example.data.model.GameEntity
import com.example.data.model.ShortcutEntity
import com.example.data.model.ShortcutFormat
import com.example.ui.components.StatusPill
import com.example.ui.components.shortcutIconVector
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleSurface
import com.example.ui.theme.ConsoleSurfaceHigh
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.VioletLayer
import kotlin.math.roundToInt

@Composable
fun VirtualDesktopScreen(
    windows: List<DesktopWindowState>,
    shortcuts: List<ShortcutEntity>,
    terminalHistory: List<String>,
    preferences: AppPreferences,
    activeGame: GameEntity?,
    onOpenWindow: (String) -> Unit,
    onCloseWindow: (String) -> Unit,
    onFocusWindow: (String) -> Unit,
    onMoveWindow: (String, Float, Float) -> Unit,
    onRunCommand: (String) -> Unit,
    onExecuteShortcut: (ShortcutEntity) -> Unit,
    onSaveShortcut: (ShortcutEntity) -> Unit,
    onDeleteShortcut: (ShortcutEntity) -> Unit,
    onUpdateNotepad: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingShortcut by remember { mutableStateOf<ShortcutEntity?>(null) }
    var showCreateShortcut by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF070B14), Color(0xFF0C172B), Color(0xFF101326))
                )
            )
    ) {
        // Desktop header bar with shortcut manager action
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ConsoleSurface.copy(alpha = 0.92f))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Escritorio virtual Wine", style = MaterialTheme.typography.titleMedium)
                Text(
                    "drive_c/users/wine/Desktop/ · ${shortcuts.size} accesos",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanPulse,
                    maxLines = 1
                )
            }
            Button(
                onClick = { showCreateShortcut = true },
                colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = Color(0xFF001B22)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("desktop_new_shortcut_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Nuevo acceso directo", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Acceso", style = MaterialTheme.typography.labelLarge)
            }
        }

        // Main interactive canvas (desktop icons + draggable floating windows)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(8.dp)
        ) {
            // Desktop synced icons row
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(shortcuts, key = { it.id }) { sc ->
                    DesktopIconTile(
                        shortcut = sc,
                        onOpen = { onExecuteShortcut(sc) },
                        onEdit = { editingShortcut = sc }
                    )
                }
            }

            // Draggable Floating Windows
            windows.filter { it.isOpen && !it.isMinimized }
                .sortedBy { it.zIndex }
                .forEach { win ->
                    FloatingWindow(
                        window = win,
                        onFocus = { onFocusWindow(win.id) },
                        onClose = { onCloseWindow(win.id) },
                        onDrag = { dx, dy -> onMoveWindow(win.id, dx, dy) },
                        modifier = Modifier.zIndex(win.zIndex.toFloat())
                    ) {
                        when (win.id) {
                            DesktopUtility.DRIVE_C.id -> DriveCContent(
                                shortcuts = shortcuts,
                                onRunShortcut = onExecuteShortcut,
                                onEditShortcut = { editingShortcut = it },
                                onDeleteShortcut = onDeleteShortcut
                            )
                            DesktopUtility.WINECFG.id -> WineCfgContent(preferences, activeGame)
                            DesktopUtility.REGEDIT.id -> RegeditContent(preferences)
                            DesktopUtility.TERMINAL.id -> TerminalContent(terminalHistory, onRunCommand)
                            DesktopUtility.NOTEPAD.id -> NotepadContent(preferences.notepadText, onUpdateNotepad)
                            DesktopUtility.LAYERS.id -> LayersContent(preferences, activeGame)
                        }
                    }
                }
        }

        // Bottom Wine Taskbar
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianBg.copy(alpha = 0.96f))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(windows, key = { it.id }) { win ->
                val accent = if (win.isOpen) CyanPulse else ConsoleBorder
                Surface(
                    onClick = { onOpenWindow(win.id) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (win.isOpen) CyanPulse.copy(alpha = 0.16f) else ConsoleSurface,
                    border = BorderStroke(1.dp, accent),
                    modifier = Modifier.testTag("taskbar_${win.id}")
                ) {
                    Text(
                        text = win.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (win.isOpen) CyanPulse else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }

    if (showCreateShortcut || editingShortcut != null) {
        ShortcutEditorDialog(
            initial = editingShortcut,
            onDismiss = {
                showCreateShortcut = false
                editingShortcut = null
            },
            onSave = { sc ->
                onSaveShortcut(sc)
                showCreateShortcut = false
                editingShortcut = null
            }
        )
    }
}

@Composable
private fun DesktopIconTile(
    shortcut: ShortcutEntity,
    onOpen: () -> Unit,
    onEdit: () -> Unit
) {
    val accent = Color(shortcut.colorHex)
    val ext = if (shortcut.format == ShortcutFormat.DESKTOP.name) ".desktop" else ".lnk"
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(14.dp),
        color = ConsoleSurface.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier
            .width(86.dp)
            .testTag("desktop_icon_${shortcut.id}")
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                if (shortcut.isCustomImage) {
                    AsyncImage(
                        model = shortcut.iconKey,
                        contentDescription = shortcut.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = shortcutIconVector(shortcut.iconKey),
                        contentDescription = shortcut.name,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Text(
                text = shortcut.name,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = ext,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                modifier = Modifier.clickable(onClick = onEdit)
            )
        }
    }
}

@Composable
private fun FloatingWindow(
    window: DesktopWindowState,
    onFocus: () -> Unit,
    onClose: () -> Unit,
    onDrag: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier
            .offset { IntOffset(window.offsetX.roundToInt(), window.offsetY.roundToInt()) }
            .width(310.dp)
            .clickable(onClick = onFocus),
        shape = RoundedCornerShape(14.dp),
        color = ConsoleSurface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.55f)),
        shadowElevation = 10.dp
    ) {
        Column {
            // Draggable Title Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ConsoleSurfaceHigh)
                    .pointerInput(window.id) {
                        detectDragGestures(
                            onDragStart = { onFocus() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                onDrag(dragAmount.x, dragAmount.y)
                            }
                        )
                    }
                    .padding(start = 12.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${window.title}  ·  arrastrable",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanPulse,
                    maxLines = 1
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar ${window.title}", modifier = Modifier.size(18.dp))
                }
            }
            Box(modifier = Modifier.padding(10.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun DriveCContent(
    shortcuts: List<ShortcutEntity>,
    onRunShortcut: (ShortcutEntity) -> Unit,
    onEditShortcut: (ShortcutEntity) -> Unit,
    onDeleteShortcut: (ShortcutEntity) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("C:\\users\\wine\\Desktop\\", style = MaterialTheme.typography.labelSmall, color = EmeraldReady)
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(155.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(shortcuts, key = { it.id }) { sc ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(ConsoleSurfaceHigh)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${sc.name}${if (sc.format == "DESKTOP") ".desktop" else ".lnk"}",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(sc.command, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    Row {
                        IconButton(onClick = { onRunShortcut(sc) }) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Ejecutar", tint = EmeraldReady, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onEditShortcut(sc) }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Editar", tint = CyanPulse, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { onDeleteShortcut(sc) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Eliminar", tint = CoralError, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WineCfgContent(preferences: AppPreferences, activeGame: GameEntity?) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        StatusPill(text = "Versión Windows: Windows 10 (64-bit)", accent = CyanPulse)
        Text("Prefijo: ~/.local/share/winedock/prefix", style = MaterialTheme.typography.labelSmall)
        Text("Contenedor: ${activeGame?.containerName ?: "GE-Proton 9-20"}", style = MaterialTheme.typography.labelSmall, color = EmeraldReady)
        Text("Driver audio: PulseAudio / PipeWire (simulado)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("GPU perfil: ${preferences.selectedGpuPreset.label}", style = MaterialTheme.typography.labelSmall, color = VioletLayer)
    }
}

@Composable
private fun RegeditContent(preferences: AppPreferences) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("HKEY_CURRENT_USER\\Software\\Wine", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFFB74D))
        Text("  Direct3D\\renderer = vulkan", style = MaterialTheme.typography.labelSmall)
        Text("  Direct3D\\csmt = enabled", style = MaterialTheme.typography.labelSmall)
        Text("  X11 Driver\\Decorated = Y", style = MaterialTheme.typography.labelSmall)
        Text("  WineDock\\GpuPreset = ${preferences.selectedGpuPreset.id}", style = MaterialTheme.typography.labelSmall, color = CyanPulse)
    }
}

@Composable
private fun TerminalContent(history: List<String>, onRunCommand: (String) -> Unit) {
    var input by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF04070D))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            items(history) { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (line.startsWith("C:\\")) CyanPulse else EmeraldReady
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("help, dir, dxvk...", style = MaterialTheme.typography.labelSmall) },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("terminal_input")
            )
            IconButton(
                onClick = {
                    onRunCommand(input)
                    input = ""
                },
                modifier = Modifier.testTag("terminal_send_button")
            ) {
                Icon(Icons.Filled.Send, contentDescription = "Ejecutar comando", tint = CyanPulse)
            }
        }
    }
}

@Composable
private fun NotepadContent(text: String, onUpdate: (String) -> Unit) {
    OutlinedTextField(
        value = text,
        onValueChange = onUpdate,
        label = { Text("notas_prefijo.txt") },
        minLines = 4,
        maxLines = 6,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun LayersContent(preferences: AppPreferences, activeGame: GameEntity?) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        StatusPill(text = "CPU: ${activeGame?.cpuTranslator ?: preferences.selectedGpuPreset.recommendedTranslator}", accent = CyanPulse)
        StatusPill(text = "GPU: ${activeGame?.gpuDriver ?: preferences.selectedGpuPreset.recommendedDriver}", accent = EmeraldReady)
        StatusPill(text = "DXVK: ${activeGame?.dxvkVersion ?: "DXVK 2.5.1"}", accent = VioletLayer)
        StatusPill(text = "VKD3D: ${activeGame?.vkd3dVersion ?: "VKD3D-Proton 2.14"}", accent = Color(0xFFFFB74D))
    }
}
