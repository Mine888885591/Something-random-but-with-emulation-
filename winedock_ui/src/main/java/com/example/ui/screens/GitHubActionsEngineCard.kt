package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ActionsRunStatus
import com.example.data.model.AppPreferences
import com.example.data.repository.ExportFileType
import com.example.ui.components.ConsoleCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.ConsoleSurfaceHigh
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.VioletLayer
import com.example.util.HardwareUtils

private val actionsChecklistSteps = listOf(
    "fork" to "1. Hacer Fork de Droid-Deck/DroidDeck (GPL-3.0) en GitHub",
    "enable_actions" to "2. Activar GitHub Actions en la pestaña Actions de tu fork",
    "secrets" to "3. Añadir Secrets de firma (RELEASE_KEYSTORE_B64, passwords)",
    "run_build" to "4. Ejecutar el workflow oficial build.yml o build-winedock-engine.yml",
    "download_apk" to "5. Descargar el artifact droiddeck-apk e instalarlo en tu Android"
)

@Composable
fun GitHubActionsEngineCard(
    preferences: AppPreferences,
    actionsStatus: ActionsRunStatus,
    onSaveForkConfig: (String, String, String) -> Unit,
    onCheckActionsStatus: (String) -> Unit,
    onToggleChecklistStep: (String) -> Unit,
    onPreviewExport: (ExportFileType) -> Unit
) {
    val context = LocalContext.current
    var forkRepo by remember(preferences.forkRepo) { mutableStateOf(preferences.forkRepo) }
    var variant by remember(preferences.engineVariant) { mutableStateOf(preferences.engineVariant) }
    var customPkg by remember(preferences.customEnginePackage) { mutableStateOf(preferences.customEnginePackage) }
    var showLocalFallback by remember { mutableStateOf(false) }

    val completedCount = actionsChecklistSteps.count { preferences.actionsChecklistDone.contains(it.first) }
    val checklistProgress = completedCount.toFloat() / actionsChecklistSteps.size.toFloat()

    ConsoleCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = EmeraldReady.copy(alpha = 0.55f)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Build, contentDescription = "GitHub Actions", tint = EmeraldReady, modifier = Modifier.size(20.dp))
                    Text("Compilar motor real (GitHub Actions)", style = MaterialTheme.typography.titleMedium, color = EmeraldReady)
                }
                StatusPill(text = "GPL-3.0", accent = AmberWarn)
            }

            Text(
                text = "Droid-Deck/DroidDeck ya compila sus APKs reales (Gamescope, Wayland, proot, FEX, Proton ARM64 y Turnip) con GitHub Actions en la nube — sin instalar Docker, NDK ni Rust en tu PC.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedButton(
                onClick = { HardwareUtils.openUrl(context, "https://github.com/Droid-Deck/DroidDeck/fork") },
                border = BorderStroke(1.dp, CyanPulse),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_droiddeck_fork_button")
            ) {
                Icon(Icons.Filled.OpenInNew, contentDescription = "Hacer fork", tint = CyanPulse, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("1. Abrir Droid-Deck/DroidDeck para Fork", color = CyanPulse, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            OutlinedTextField(
                value = forkRepo,
                onValueChange = { forkRepo = it },
                label = { Text("Tu fork en GitHub (usuario/DroidDeck)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fork_repo_input")
            )

            Text("Variante de paquete (tools/release/variants.txt)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("standard", "pubg-perf", "antutu-perf", "ludashi")) { v ->
                    FilterChip(
                        selected = variant == v,
                        onClick = { variant = v },
                        label = { Text(v) }
                    )
                }
            }

            OutlinedTextField(
                value = customPkg,
                onValueChange = { customPkg = it },
                label = { Text("Paquete Android (default: com.droiddeck.launcher)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onSaveForkConfig(forkRepo, variant, customPkg) },
                    border = BorderStroke(1.dp, CyanPulse),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_fork_config_button")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = "Guardar fork", tint = CyanPulse, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Guardar", color = CyanPulse)
                }
                Button(
                    onClick = {
                        onSaveForkConfig(forkRepo, variant, customPkg)
                        onCheckActionsStatus(forkRepo)
                    },
                    enabled = !actionsStatus.isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldReady, contentColor = Color(0xFF00210E)),
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("check_actions_status_button")
                ) {
                    if (actionsStatus.isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF00210E))
                    } else {
                        Icon(Icons.Filled.Refresh, contentDescription = "Consultar estado", modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("Consultar Actions", maxLines = 1)
                }
            }

            // Live Actions Run Status readout
            val statusColor = when {
                actionsStatus.conclusion == "success" -> EmeraldReady
                actionsStatus.conclusion == "failure" || actionsStatus.error != null -> CoralError
                actionsStatus.status == "in_progress" -> AmberWarn
                else -> CyanPulse
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ConsoleSurfaceHigh,
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = actionsStatus.error
                                ?: "Estado: ${actionsStatus.conclusion.ifBlank { actionsStatus.status }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor
                        )
                        if (actionsStatus.branch.isNotBlank() || actionsStatus.updatedAt.isNotBlank()) {
                            Text(
                                text = "Rama: ${actionsStatus.branch} · ${actionsStatus.updatedAt}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (actionsStatus.htmlUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = { HardwareUtils.openUrl(context, actionsStatus.htmlUrl) },
                            border = BorderStroke(1.dp, statusColor)
                        ) {
                            Text("Abrir", style = MaterialTheme.typography.labelSmall, color = statusColor)
                        }
                    }
                }
            }

            // Export Workflows YAML
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onPreviewExport(ExportFileType.BUILD_ENGINE_YML) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_build_engine_yml")
                ) {
                    Text("build-engine.yml", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = { onPreviewExport(ExportFileType.SIGN_ENGINE_YML) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_sign_engine_yml")
                ) {
                    Text("sign-apk.yml", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall)
                }
            }

            // Checklist Progress
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Checklist GitHub Actions", style = MaterialTheme.typography.labelMedium)
                StatusPill(text = "$completedCount / ${actionsChecklistSteps.size}", accent = if (completedCount == actionsChecklistSteps.size) EmeraldReady else CyanPulse)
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
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                actionsChecklistSteps.forEach { (id, label) ->
                    val done = preferences.actionsChecklistDone.contains(id)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onToggleChecklistStep(id) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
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

            // Collapsible local Docker fallback (secondary option)
            Surface(
                onClick = { showLocalFallback = !showLocalFallback },
                shape = RoundedCornerShape(10.dp),
                color = ConsoleSurfaceHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Alternativa local con Docker (PC Linux)",
                        style = MaterialTheme.typography.labelSmall,
                        color = VioletLayer
                    )
                    Icon(
                        if (showLocalFallback) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = "Alternar opción local",
                        tint = VioletLayer
                    )
                }
            }
            AnimatedVisibility(visible = showLocalFallback) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Solo si prefieres compilar fuera de GitHub Actions: requiere Docker + binfmt ARM64, Java 17, Android SDK/NDK, Rust, Go, MinGW-w64 (DWARF-2 i686), gh, Python 3 y zstd.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { onPreviewExport(ExportFileType.BUILD_DROIDDECK_LOCAL_SH) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Ver/Exportar build_droiddeck_local.sh", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
