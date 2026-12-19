package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AppPreferences
import com.example.data.model.GpuPreset
import com.example.data.repository.ExportFileType
import com.example.ui.components.StatusPill
import com.example.ui.components.TransparencyBanner
import com.example.ui.theme.ConsoleSurfaceHigh
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldReady
import com.example.util.HardwareUtils

@Composable
fun OnboardingDialog(
    preferences: AppPreferences,
    onSelectPreset: (GpuPreset) -> Unit,
    onBuildBootstrap: (ExportFileType) -> String,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(0) }
    val preset = preferences.selectedGpuPreset

    AlertDialog(
        onDismissRequest = onFinish,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Memory, contentDescription = "Asistente GPU", tint = CyanPulse)
                Text(
                    text = when (step) {
                        0 -> "Paso 1/3 · Detección GPU"
                        1 -> "Paso 2/3 · Drivers y capas"
                        else -> "Paso 3/3 · Bootstrap"
                    },
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (step) {
                    0 -> {
                        Text(
                            text = "GPU detectada vía OpenGL ES:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        StatusPill(text = preferences.detectedGpuRenderer, accent = CyanPulse)
                        Text(
                            text = "Selecciona manualmente tu GPU para ajustar las recomendaciones:",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            GpuPreset.entries.forEach { option ->
                                FilterChip(
                                    selected = preset == option,
                                    onClick = { onSelectPreset(option) },
                                    label = { Text(option.label) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    1 -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ConsoleSurfaceHigh,
                            border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(preset.label, style = MaterialTheme.typography.titleMedium, color = CyanPulse)
                                Text("Driver: ${preset.recommendedDriver}", style = MaterialTheme.typography.bodySmall)
                                Text("Traductor: ${preset.recommendedTranslator}", style = MaterialTheme.typography.bodySmall)
                                Text("Capas: ${preset.recommendedDxvk}", style = MaterialTheme.typography.bodySmall, color = EmeraldReady)
                                Text(preset.notes, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        OutlinedButton(
                            onClick = { HardwareUtils.openUrl(context, preset.driverLink) },
                            border = BorderStroke(1.dp, CyanPulse),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.OpenInNew, contentDescription = "Ver releases", tint = CyanPulse, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Abrir releases recomendadas", color = CyanPulse)
                        }
                    }
                    else -> {
                        TransparencyBanner(
                            text = "WineDock genera el script bootstrap_dispositivo.sh para usar en tu motor nativo (DroidDeck / Winlator / PC). No instala drivers .so dentro del APK."
                        )
                        OutlinedButton(
                            onClick = {
                                val script = onBuildBootstrap(ExportFileType.BOOTSTRAP_DEVICE)
                                HardwareUtils.shareTextFile(
                                    context,
                                    "Descargar bootstrap_dispositivo.sh",
                                    script,
                                    ExportFileType.BOOTSTRAP_DEVICE.fileName
                                )
                            },
                            border = BorderStroke(1.dp, EmeraldReady),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_download_bootstrap")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = "Descargar script", tint = EmeraldReady, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Exportar bootstrap_dispositivo.sh", color = EmeraldReady)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (step < 2) step += 1 else onFinish()
                },
                colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = Color(0xFF001B22)),
                modifier = Modifier.testTag("onboarding_next_button")
            ) {
                Text(if (step < 2) "Siguiente" else "Empezar")
            }
        },
        dismissButton = {
            TextButton(onClick = { if (step > 0) step -= 1 else onFinish() }) {
                Text(if (step > 0) "Atrás" else "Omitir")
            }
        }
    )
}
