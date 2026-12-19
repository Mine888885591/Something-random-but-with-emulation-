package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.data.model.GitHubRepoEntity
import com.example.data.repository.ExportFileType
import com.example.ui.components.ConsoleCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.VioletLayer
import com.example.util.HardwareUtils

@Composable
fun CatalogScreen(
    repos: List<GitHubRepoEntity>,
    isRefreshing: Boolean,
    onRefreshAll: () -> Unit,
    onRefreshSingle: (GitHubRepoEntity) -> Unit,
    onAddCustomRepo: (String, String, String, String) -> Unit,
    onDeleteCustomRepo: (String) -> Unit,
    onBuildExport: (ExportFileType) -> String,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var showAddRepoDialog by remember { mutableStateOf(false) }
    var previewExport by remember { mutableStateOf<Pair<ExportFileType, String>?>(null) }

    val categories = remember(repos) { repos.map { it.category }.distinct().sorted() }
    val filteredRepos = remember(repos, selectedCategory) {
        if (selectedCategory == null) repos else repos.filter { it.category == selectedCategory }
    }

    val primaryExports = listOf(
        ExportFileType.SETUP_PREFIX,
        ExportFileType.DXVK_CONF,
        ExportFileType.CONFIG_VDF,
        ExportFileType.INSTALL_STEAM_DROIDDECK,
        ExportFileType.BOOTSTRAP_DEVICE,
        ExportFileType.BACKUP_JSON
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Catálogo GitHub",
                subtitle = "Consulta real de releases vía api.github.com",
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { showAddRepoDialog = true },
                            modifier = Modifier.testTag("catalog_add_repo_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Añadir repositorio", tint = CyanPulse)
                        }
                        IconButton(
                            onClick = onRefreshAll,
                            enabled = !isRefreshing,
                            modifier = Modifier.testTag("catalog_refresh_all_button")
                        ) {
                            if (isRefreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = CyanPulse
                                )
                            } else {
                                Icon(Icons.Filled.Refresh, contentDescription = "Actualizar versiones", tint = EmeraldReady)
                            }
                        }
                    }
                }
            )
        }

        // Export Center
        item {
            ConsoleCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = CyanPulse.copy(alpha = 0.45f)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Download, contentDescription = "Exportar", tint = CyanPulse, modifier = Modifier.size(18.dp))
                        Text("Exportación de scripts y respaldo", style = MaterialTheme.typography.titleMedium)
                    }
                    primaryExports.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { exportType ->
                                OutlinedButton(
                                    onClick = {
                                        previewExport = exportType to onBuildExport(exportType)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.35f)),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("export_${exportType.name.lowercase()}")
                                ) {
                                    Text(
                                        text = exportType.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyanPulse,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Category Filter
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("Todos (${repos.size})") }
                    )
                }
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat) }
                    )
                }
            }
        }

        items(filteredRepos, key = { it.fullName }) { repo ->
            RepoCard(
                repo = repo,
                onRefresh = { onRefreshSingle(repo) },
                onOpen = { HardwareUtils.openUrl(context, repo.releaseUrl) },
                onDelete = if (repo.isCustom) { { onDeleteCustomRepo(repo.fullName) } } else null
            )
        }

        item { Spacer(Modifier.height(14.dp)) }
    }

    if (showAddRepoDialog) {
        AddRepoDialog(
            onDismiss = { showAddRepoDialog = false },
            onAdd = { full, display, cat, desc ->
                onAddCustomRepo(full, display, cat, desc)
                showAddRepoDialog = false
            }
        )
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

@Composable
private fun RepoCard(
    repo: GitHubRepoEntity,
    onRefresh: () -> Unit,
    onOpen: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val accent = when (repo.category) {
        "Wine" -> VioletLayer
        "DXVK" -> CyanPulse
        "Proton" -> EmeraldReady
        "Traductor" -> Color(0xFFFFB74D)
        "Drivers" -> Color(0xFF40C4FF)
        else -> CyanPulse
    }
    ConsoleCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(repo.displayName, style = MaterialTheme.typography.titleMedium)
                        StatusPill(text = repo.category, accent = accent)
                    }
                    Text(
                        repo.fullName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Consultar release de ${repo.displayName}", tint = EmeraldReady, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onOpen) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = "Abrir en GitHub", tint = CyanPulse, modifier = Modifier.size(18.dp))
                    }
                    if (onDelete != null) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Filled.Delete, contentDescription = "Eliminar repositorio", tint = CoralError, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Text(
                repo.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusPill(
                    text = repo.latestTag,
                    accent = if (repo.lastError == null && repo.latestTag != "Sin consultar") EmeraldReady else accent
                )
                if (repo.releaseDate.isNotBlank()) {
                    Text(repo.releaseDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (repo.lastError != null) {
                    Text(repo.lastError, style = MaterialTheme.typography.labelSmall, color = CoralError, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun AddRepoDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String, String) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Utilidad") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Añadir repositorio GitHub") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("propietario/repo (ej. brunodev85/winlator)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Nombre visible") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Categoría (Wine, DXVK, Drivers...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción breve") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(fullName, displayName, category, description) },
                colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = Color(0xFF001B22))
            ) {
                Text("Añadir")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun ExportPreviewDialog(
    fileName: String,
    content: String,
    onDismiss: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(fileName, style = MaterialTheme.typography.titleLarge) },
        text = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF050810))
                    .padding(10.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = content,
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldReady
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onShare,
                colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = Color(0xFF001B22))
            ) {
                Icon(Icons.Filled.Share, contentDescription = "Compartir", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Compartir / Guardar")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onCopy) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copiar", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copiar")
                }
                TextButton(onClick = onDismiss) { Text("Cerrar") }
            }
        }
    )
}
