package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.DesktopUtility
import com.example.data.model.ShortcutEntity
import com.example.data.model.ShortcutFormat
import com.example.ui.components.shortcutIconVector
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanPulse

private val iconChoices = listOf("folder", "settings", "memory", "terminal", "note", "layers", "rocket", "build")
private val colorChoices = listOf(0xFF00E5FFL, 0xFF00E676L, 0xFF7C4DFFL, 0xFFFF9100L, 0xFFFF5252L, 0xFF40C4FFL)

@Composable
fun ShortcutEditorDialog(
    initial: ShortcutEntity?,
    onDismiss: () -> Unit,
    onSave: (ShortcutEntity) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var format by remember {
        mutableStateOf(
            ShortcutFormat.entries.find { it.name == initial?.format } ?: ShortcutFormat.DESKTOP
        )
    }
    var targetUtility by remember { mutableStateOf(initial?.targetUtility ?: DesktopUtility.TERMINAL.id) }
    var command by remember { mutableStateOf(initial?.command ?: "dxvk --status") }
    var iconKey by remember { mutableStateOf(initial?.iconKey ?: "rocket") }
    var isCustomImage by remember { mutableStateOf(initial?.isCustomImage ?: false) }
    var colorHex by remember { mutableLongStateOf(initial?.colorHex ?: 0xFF00E5FFL) }
    var sizeError by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val sizeBytes = com.example.util.HardwareUtils.getUriFileSizeBytes(context, uri)
            if (sizeBytes > 256L * 1024L) {
                sizeError = "La imagen supera 256 KB (${sizeBytes / 1024} KB). Elige un icono más ligero."
            } else {
                sizeError = null
                runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                iconKey = uri.toString()
                isCustomImage = true
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial == null) "Nuevo acceso directo" else "Editar acceso directo",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre (sin extensión)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shortcut_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShortcutFormat.entries.forEach { fmt ->
                        FilterChip(
                            selected = format == fmt,
                            onClick = { format = fmt },
                            label = { Text(fmt.label) }
                        )
                    }
                }
                Text("Utilidad destino", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(DesktopUtility.entries) { util ->
                        FilterChip(
                            selected = targetUtility == util.id,
                            onClick = {
                                targetUtility = util.id
                                if (command.isBlank()) command = util.defaultCmd
                            },
                            label = { Text(util.title) }
                        )
                    }
                }
                OutlinedTextField(
                    value = command,
                    onValueChange = { command = it },
                    label = { Text("Comando a ejecutar") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Icono y color", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(iconChoices) { key ->
                        val selected = !isCustomImage && iconKey == key
                        Surface(
                            onClick = {
                                iconKey = key
                                isCustomImage = false
                                sizeError = null
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) Color(colorHex).copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (selected) Color(colorHex) else Color.Transparent),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(shortcutIconVector(key), contentDescription = key, tint = Color(colorHex), modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    colorChoices.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .clickable { colorHex = hex }
                        ) {
                            if (colorHex == hex) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .align(Alignment.Center)
                                )
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Image, contentDescription = "Subir icono", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Subir PNG/JPG/WebP (máx 256 KB)")
                }
                if (isCustomImage) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AsyncImage(
                            model = iconKey,
                            contentDescription = "Icono personalizado",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Text("Imagen personalizada lista", style = MaterialTheme.typography.labelSmall, color = CyanPulse)
                    }
                }
                if (sizeError != null) {
                    Text(sizeError!!, style = MaterialTheme.typography.labelSmall, color = CoralError)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = name.trim().ifEmpty { "Acceso" }
                    val fileSlug = clean.lowercase().replace(" ", "_")
                    onSave(
                        ShortcutEntity(
                            id = initial?.id ?: 0L,
                            name = clean,
                            format = format.name,
                            targetUtility = targetUtility,
                            command = command.ifBlank { "help" },
                            iconKey = iconKey,
                            isCustomImage = isCustomImage,
                            colorHex = colorHex,
                            virtualPath = "drive_c/users/wine/Desktop/$fileSlug${format.ext}",
                            notes = "Sincronizado con el escritorio virtual"
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = Color(0xFF001B22)),
                modifier = Modifier.testTag("shortcut_save_button")
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
