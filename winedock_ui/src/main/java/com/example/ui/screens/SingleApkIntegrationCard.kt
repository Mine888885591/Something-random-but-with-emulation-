package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppPreferences
import com.example.data.repository.ExportFileType
import com.example.ui.components.ConsoleCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.ConsoleSurfaceHigh
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.VioletLayer
import com.example.util.EngineRuntimeMode
import com.example.util.HardwareUtils
import com.example.util.WineDockBridge

private val singleApkChecklistSteps = listOf(
    "sync_fork" to "1. Confirmar fork sincronizado y rama main limpia",
    "copy_module" to "2. Copiar módulo WineDock junto a app/ en el fork",
    "apply_manifest_gradle" to "3. Aplicar snippets de Manifest y Gradle (sin tocar variants.txt)",
    "run_official_build" to "4. Ejecutar el workflow oficial Build APK en GitHub Actions",
    "install_unified" to "5. Instalar el APK único y probar WineDock → DroidDeck"
)

@Composable
fun SingleApkIntegrationCard(
    preferences: AppPreferences,
    onToggleChecklistStep: (String) -> Unit,
    onPreviewExport: (ExportFileType) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val runtimeMode = remember { WineDockBridge.detectRuntimeMode() }
    val isEmbedded = runtimeMode == EngineRuntimeMode.EMBEDDED_DROIDDECK
    val variantPkg = remember(preferences.engineVariant) {
        WineDockBridge.variantToPackage(preferences.engineVariant)
    }
    val completedCount = singleApkChecklistSteps.count {
        preferences.singleApkChecklistDone.contains(it.first)
    }
    val checklistProgress = completedCount.toFloat() / singleApkChecklistSteps.size.toFloat()

    ConsoleCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("single_apk_integration_card"),
        borderColor = if (isEmbedded) EmeraldReady.copy(alpha = 0.65f) else CyanPulse.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Layers,
                        contentDescription = "APK único WineDock sobre DroidDeck",
                        tint = if (isEmbedded) EmeraldReady else CyanPulse,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "APK Único: WineDock × DroidDeck",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isEmbedded) EmeraldReady else CyanPulse,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(
                    text = runtimeMode.label,
                    accent = if (isEmbedded) EmeraldReady else CyanPulse
                )
            }

            Text(
                text = if (isEmbedded) {
                    "Modo integrado detectado: el motor nativo de DroidDeck vive en este mismo APK. WineDock funciona como pantalla principal y abre Gamescope/Proton sin salir de la app."
                } else {
                    "Ejecutándose en modo standalone. Usa este kit para montar WineDock como pantalla principal sobre tu fork de DroidDeck en un solo APK, manteniendo intactas las variantes de rendimiento."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Active target summary
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ConsoleSurfaceHigh,
                border = BorderStroke(1.dp, VioletLayer.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Fork: ${preferences.forkRepo}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanPulse,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Variante: ${preferences.engineVariant} → $variantPkg",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isEmbedded) {
                Button(
                    onClick = {
                        val opened = WineDockBridge.openEmbeddedDroidDeckHome(context)
                        if (opened) {
                            onNotify("Abriendo motor nativo DroidDeck integrado")
                        } else {
                            onNotify("No se pudo abrir la actividad nativa de DroidDeck")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldReady,
                        contentColor = Color(0xFF00210E)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_embedded_droiddeck_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.RocketLaunch,
                        contentDescription = "Abrir DroidDeck integrado",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Abrir motor DroidDeck integrado")
                }
            }

            // Export Kit 2x2 Grid
            Text(
                text = "Exportar kit de fusión (conserva GPL-3.0 y variants.txt)",
                style = MaterialTheme.typography.labelSmall,
                color = AmberWarn
            )
            val kitFiles = listOf(
                ExportFileType.INTEGRATE_DROIDDECK_SH,
                ExportFileType.MANIFEST_LAUNCHER_SNIPPET,
                ExportFileType.GRADLE_MODULE_SNIPPET,
                ExportFileType.WINEDOCK_BRIDGE_KT
            )
            kitFiles.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { fileType ->
                        OutlinedButton(
                            onClick = { onPreviewExport(fileType) },
                            border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_${fileType.name.lowercase()}")
                        ) {
                            Text(
                                text = fileType.fileName,
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanPulse,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Persistent Merge Checklist
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Checklist de fusión APK Único", style = MaterialTheme.typography.labelMedium)
                StatusPill(
                    text = "$completedCount / ${singleApkChecklistSteps.size}",
                    accent = if (completedCount == singleApkChecklistSteps.size) EmeraldReady else CyanPulse
                )
            }
            LinearProgressIndicator(
                progress = { checklistProgress },
                color = EmeraldReady,
                trackColor = ConsoleSurfaceHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(6.dp))
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                singleApkChecklistSteps.forEach { (id, label) ->
                    val done = preferences.singleApkChecklistDone.contains(id)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onToggleChecklistStep(id) }
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                            .testTag("single_apk_step_$id"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                            contentDescription = label,
                            tint = if (done) EmeraldReady else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (done) EmeraldReady else MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val repo = preferences.forkRepo.trim().removePrefix("https://github.com/").trim('/')
                        val url = if (repo.contains("/")) {
                            "https://github.com/$repo/actions"
                        } else {
                            "https://github.com/Droid-Deck/DroidDeck/actions"
                        }
                        HardwareUtils.openUrl(context, url)
                    },
                    border = BorderStroke(1.dp, EmeraldReady),
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("open_single_apk_actions_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.OpenInNew,
                        contentDescription = "Abrir Actions del fork",
                        tint = EmeraldReady,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Actions del fork",
                        color = EmeraldReady,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = {
                        HardwareUtils.openUrl(
                            context,
                            "https://github.com/Droid-Deck/DroidDeck/blob/main/LICENSE"
                        )
                    },
                    border = BorderStroke(1.dp, AmberWarn),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_gpl_license_button")
                ) {
                    Text(
                        text = "GPL-3.0",
                        color = AmberWarn,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
