package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.GameEntity
import com.example.data.model.GameSource
import com.example.ui.components.ConsoleCard
import com.example.ui.components.GameCoverImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.sourceAccentColor
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldReady

@Composable
fun LibraryScreen(
    games: List<GameEntity>,
    onLaunchGame: (GameEntity) -> Unit,
    onEditContainer: (GameEntity) -> Unit,
    onAddGame: (GameEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSource by remember { mutableStateOf<String?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }

    val filteredGames = remember(games, selectedSource) {
        if (selectedSource == null) games else games.filter { it.source == selectedSource }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Biblioteca",
                subtitle = "${filteredGames.size} juegos · Filtra por fuente o importa portadas",
                trailing = {
                    Button(
                        onClick = { showImportDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanPulse,
                            contentColor = Color(0xFF001B22)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("library_import_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Importar juego", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Importar", style = MaterialTheme.typography.labelLarge)
                    }
                }
            )
        }

        // Source Filter Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedSource == null,
                        onClick = { selectedSource = null },
                        label = { Text("Todos") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanPulse.copy(alpha = 0.2f),
                            selectedLabelColor = CyanPulse
                        ),
                        modifier = Modifier.testTag("filter_all")
                    )
                }
                items(GameSource.entries) { source ->
                    FilterChip(
                        selected = selectedSource == source.name,
                        onClick = {
                            selectedSource = if (selectedSource == source.name) null else source.name
                        },
                        label = { Text(source.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = sourceAccentColor(source.name).copy(alpha = 0.2f),
                            selectedLabelColor = sourceAccentColor(source.name)
                        ),
                        modifier = Modifier.testTag("filter_${source.name.lowercase()}")
                    )
                }
            }
        }

        if (filteredGames.isEmpty()) {
            item {
                ConsoleCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Image,
                            contentDescription = "Sin juegos",
                            tint = CyanPulse,
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = "No hay juegos en esta fuente",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Pulsa Importar para registrar un juego y subir su portada.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredGames, key = { it.id }) { game ->
                LibraryGameRow(
                    game = game,
                    onLaunch = { onLaunchGame(game) },
                    onEdit = { onEditContainer(game) }
                )
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showImportDialog) {
        ImportGameDialog(
            onDismiss = { showImportDialog = false },
            onConfirm = { newGame ->
                onAddGame(newGame)
                showImportDialog = false
            }
        )
    }
}

@Composable
private fun LibraryGameRow(
    game: GameEntity,
    onLaunch: () -> Unit,
    onEdit: () -> Unit
) {
    ConsoleCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .testTag("library_game_${game.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GameCoverImage(
                coverKey = game.coverKey,
                isCustomCover = game.isCustomCover,
                contentDescription = "Carátula de ${game.title}",
                modifier = Modifier
                    .width(74.dp)
                    .height(98.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(text = game.source, accent = sourceAccentColor(game.source))
                    Text(
                        text = "${game.sizeGb} GB",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${game.containerName} · ${game.cpuTranslator}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CyanPulse,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${game.gpuDriver} · ${game.resolution} @ ${game.fpsLimit} FPS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onLaunch,
                    modifier = Modifier.testTag("launch_game_${game.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Lanzar ${game.title}",
                        tint = EmeraldReady,
                        modifier = Modifier.size(28.dp)
                    )
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_game_${game.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = "Configurar contenedor de ${game.title}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ImportGameDialog(
    onDismiss: () -> Unit,
    onConfirm: (GameEntity) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("Indie / Acción") }
    var exePath by remember { mutableStateOf("C:\\Games\\NuevoJuego\\game.exe") }
    var source by remember { mutableStateOf(GameSource.LOCAL) }
    var selectedCoverUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            selectedCoverUri = uri
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Importar juego", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Nombre del juego") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("import_title_input")
                )
                OutlinedTextField(
                    value = genre,
                    onValueChange = { genre = it },
                    label = { Text("Género") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = exePath,
                    onValueChange = { exePath = it },
                    label = { Text("Ruta virtual .exe / .bat") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Fuente", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(GameSource.entries) { src ->
                        FilterChip(
                            selected = source == src,
                            onClick = { source = src },
                            label = { Text(src.label) }
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("import_pick_cover_button")
                ) {
                    Icon(Icons.Filled.Image, contentDescription = "Subir portada", tint = CyanPulse, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (selectedCoverUri != null) "Portada seleccionada" else "Subir portada personalizada",
                        color = CyanPulse
                    )
                }
                if (selectedCoverUri != null) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        GameCoverImage(
                            coverKey = selectedCoverUri.toString(),
                            isCustomCover = true,
                            contentDescription = "Vista previa de portada",
                            modifier = Modifier
                                .width(84.dp)
                                .height(112.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim().ifEmpty { "Juego Importado" }
                    onConfirm(
                        GameEntity(
                            title = cleanTitle,
                            source = source.name,
                            genre = genre.ifBlank { "PC" },
                            sizeGb = 2.0f,
                            coverKey = selectedCoverUri?.toString() ?: "cyber",
                            isCustomCover = selectedCoverUri != null,
                            exePath = exePath.ifBlank { "C:\\Games\\app.exe" }
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = Color(0xFF001B22)),
                modifier = Modifier.testTag("import_confirm_button")
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
