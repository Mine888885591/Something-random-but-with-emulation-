package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.GameEntity
import com.example.data.model.TargetEngine
import com.example.ui.components.ConsoleCard
import com.example.ui.components.GameCoverImage
import com.example.ui.components.StatusPill
import com.example.ui.components.TransparencyBanner
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.VioletLayer

@Composable
fun ContainerSettingsScreen(
    game: GameEntity,
    onBack: () -> Unit,
    onSave: (GameEntity) -> Unit,
    onLaunch: (GameEntity) -> Unit,
    onDelete: (GameEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var containerName by remember(game.id) { mutableStateOf(game.containerName) }
    var cpuTranslator by remember(game.id) { mutableStateOf(game.cpuTranslator) }
    var gpuDriver by remember(game.id) { mutableStateOf(game.gpuDriver) }
    var dxvkVersion by remember(game.id) { mutableStateOf(game.dxvkVersion) }
    var vkd3dVersion by remember(game.id) { mutableStateOf(game.vkd3dVersion) }
    var fsrEnabled by remember(game.id) { mutableStateOf(game.fsrEnabled) }
    var fsrMode by remember(game.id) { mutableStateOf(game.fsrMode) }
    var coreLimit by remember(game.id) { mutableFloatStateOf(game.coreLimit.toFloat()) }
    var fpsLimit by remember(game.id) { mutableIntStateOf(game.fpsLimit) }
    var resolution by remember(game.id) { mutableStateOf(game.resolution) }
    var launchArgs by remember(game.id) { mutableStateOf(game.launchArgs) }
    var targetEngine by remember(game.id) {
        mutableStateOf(
            TargetEngine.entries.find { it.name == game.targetEngine } ?: TargetEngine.DROIDDECK
        )
    }
    var steamAppId by remember(game.id) { mutableStateOf(game.steamAppId) }
    var esyncEnabled by remember(game.id) { mutableStateOf(game.esyncEnabled) }
    var fexMultiblock by remember(game.id) { mutableStateOf(game.fexMultiblock) }
    var dxvkHud by remember(game.id) { mutableStateOf(game.dxvkHud) }

    val updatedGame = game.copy(
        containerName = containerName,
        cpuTranslator = cpuTranslator,
        gpuDriver = gpuDriver,
        dxvkVersion = dxvkVersion,
        vkd3dVersion = vkd3dVersion,
        fsrEnabled = fsrEnabled,
        fsrMode = if (fsrEnabled) fsrMode else "Desactivado",
        coreLimit = coreLimit.toInt(),
        fpsLimit = fpsLimit,
        resolution = resolution,
        launchArgs = launchArgs,
        targetEngine = targetEngine.name,
        steamAppId = steamAppId.trim(),
        esyncEnabled = esyncEnabled,
        fexMultiblock = fexMultiblock,
        dxvkHud = dxvkHud
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("container_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = "Ajustes de contenedor",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                IconButton(
                    onClick = { onDelete(game) },
                    modifier = Modifier.testTag("container_delete_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Eliminar juego",
                        tint = CoralError
                    )
                }
            }
        }

        // Game header summary
        item {
            ConsoleCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GameCoverImage(
                        coverKey = game.coverKey,
                        isCustomCover = game.isCustomCover,
                        contentDescription = game.title,
                        modifier = Modifier
                            .width(64.dp)
                            .height(86.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(game.title, style = MaterialTheme.typography.titleMedium)
                        Text(game.genre, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(text = game.source, accent = CyanPulse)
                            StatusPill(text = "${game.coreLimit} cores", accent = VioletLayer)
                        }
                    }
                }
            }
        }

        item {
            ConsoleCard(modifier = Modifier.fillMaxWidth(), borderColor = EmeraldReady.copy(alpha = 0.45f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Motor de ejecución real", style = MaterialTheme.typography.titleMedium, color = EmeraldReady)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(TargetEngine.entries) { engine ->
                            FilterChip(
                                selected = targetEngine == engine,
                                onClick = { targetEngine = engine },
                                label = { Text(engine.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldReady.copy(alpha = 0.2f),
                                    selectedLabelColor = EmeraldReady
                                )
                            )
                        }
                    }
                    OutlinedTextField(
                        value = steamAppId,
                        onValueChange = { steamAppId = it },
                        label = { Text("Steam App ID (opcional, ej. 1091500)") },
                        placeholder = { Text("Genera steam://rungameid/<id>") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("container_steam_appid_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("PROTON_ENABLE_ESYNC", style = MaterialTheme.typography.bodyMedium)
                            Text("Sincronización de eventos integrada en DroidDeck-Proton", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = esyncEnabled, onCheckedChange = { esyncEnabled = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("FEX_MULTIBLOCK", style = MaterialTheme.typography.bodyMedium)
                            Text("Optimización JIT x86_64 para ARM64", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = fexMultiblock, onCheckedChange = { fexMultiblock = it })
                    }
                    Text("DXVK_HUD", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("fps", "fps,devinfo", "fps,devinfo,gpuload", "full", "0")) { hud ->
                            FilterChip(
                                selected = dxvkHud == hud,
                                onClick = { dxvkHud = hud },
                                label = { Text(hud) }
                            )
                        }
                    }
                }
            }
        }

        item {
            OptionChipSection(
                title = "Contenedor Wine / Proton",
                options = listOf("GE-Proton 9-20", "Valve Proton 9.0", "Wine 9.22 Staging", "DOSBox WASM (Híbrido)"),
                selected = containerName,
                onSelect = { containerName = it }
            )
        }

        item {
            OptionChipSection(
                title = "Traductor de CPU",
                options = listOf("FEXCore", "Box64", "Nativo (x86_64)", "Nativo (WASM)"),
                selected = cpuTranslator,
                onSelect = { cpuTranslator = it }
            )
        }

        item {
            OptionChipSection(
                title = "Controlador GPU",
                options = listOf("Turnip Adreno", "Mesa RADV", "Vortek / Mali", "Xclipse RDNA"),
                selected = gpuDriver,
                onSelect = { gpuDriver = it }
            )
        }

        item {
            OptionChipSection(
                title = "DXVK / VKD3D-Proton",
                options = listOf("DXVK 2.5.1", "DXVK 2.4.1", "DXVK 1.10.3 Async", "N/A (DOS)"),
                selected = dxvkVersion,
                onSelect = { dxvkVersion = it }
            )
            Spacer(Modifier.height(8.dp))
            OptionChipSection(
                title = "Versión VKD3D-Proton (DX12)",
                options = listOf("VKD3D-Proton 2.14", "VKD3D-Proton 2.13", "Desactivado"),
                selected = vkd3dVersion,
                onSelect = { vkd3dVersion = it }
            )
        }

        // FSR & Resolution
        item {
            ConsoleCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("AMD FSR (Escalado)", style = MaterialTheme.typography.titleMedium)
                            Text("Optimiza rendimiento en 720p/1080p", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = fsrEnabled,
                            onCheckedChange = { fsrEnabled = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF001B22), checkedTrackColor = CyanPulse)
                        )
                    }
                    if (fsrEnabled) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("Ultra Calidad", "Calidad", "Equilibrado", "Rendimiento")) { mode ->
                                FilterChip(
                                    selected = fsrMode == mode,
                                    onClick = { fsrMode = mode },
                                    label = { Text(mode) }
                                )
                            }
                        }
                    }
                    Text("Resolución gamescope", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("960x544", "1152x648", "1280x720", "1600x900", "1920x1080")) { res ->
                            FilterChip(
                                selected = resolution == res,
                                onClick = { resolution = res },
                                label = { Text(res) }
                            )
                        }
                    }
                }
            }
        }

        // CPU Cores & FPS limit
        item {
            ConsoleCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Límite de núcleos CPU", style = MaterialTheme.typography.titleMedium)
                        StatusPill(text = "${coreLimit.toInt()} núcleos", accent = CyanPulse)
                    }
                    Slider(
                        value = coreLimit,
                        onValueChange = { coreLimit = it },
                        valueRange = 1f..8f,
                        steps = 6,
                        colors = SliderDefaults.colors(thumbColor = CyanPulse, activeTrackColor = CyanPulse)
                    )
                    Text("Límite de FPS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(30, 45, 60, 90, 120)) { fps ->
                            FilterChip(
                                selected = fpsLimit == fps,
                                onClick = { fpsLimit = fps },
                                label = { Text("$fps FPS") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldReady.copy(alpha = 0.2f),
                                    selectedLabelColor = EmeraldReady
                                )
                            )
                        }
                    }
                    OutlinedTextField(
                        value = launchArgs,
                        onValueChange = { launchArgs = it },
                        label = { Text("Variables / Argumentos de lanzamiento") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            TransparencyBanner(
                text = "Estos parámetros generan tu perfil local y se exportan en setup_prefix.sh, dxvk.conf y config.vdf para usarlos en PC o motores nativos (DroidDeck / Winlator)."
            )
        }

        // Action buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onSave(updatedGame) },
                    border = BorderStroke(1.dp, CyanPulse),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("container_save_button")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = "Guardar", tint = CyanPulse, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Guardar", color = CyanPulse)
                }
                Button(
                    onClick = {
                        onSave(updatedGame)
                        onLaunch(updatedGame)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldReady, contentColor = Color(0xFF00210E)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("container_launch_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = "Lanzar", modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Guardar y lanzar")
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun OptionChipSection(
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    ConsoleCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(options) { option ->
                    FilterChip(
                        selected = selected == option,
                        onClick = { onSelect(option) },
                        label = { Text(option) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanPulse.copy(alpha = 0.2f),
                            selectedLabelColor = CyanPulse
                        )
                    )
                }
            }
        }
    }
}
