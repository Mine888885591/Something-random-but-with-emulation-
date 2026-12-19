package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppPreferences
import com.example.data.model.GameEntity
import com.example.ui.components.ConsoleCard
import com.example.ui.components.GameCoverImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TransparencyBanner
import com.example.ui.components.sourceAccentColor
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.VioletLayer
import com.example.ui.viewmodel.AppTab
import com.example.util.HardwareUtils

@Composable
fun HomeScreen(
    games: List<GameEntity>,
    preferences: AppPreferences,
    storageInfo: HardwareUtils.StorageInfo,
    connectedGamepadCount: Int,
    onLaunchGame: (GameEntity) -> Unit,
    onEditContainer: (GameEntity) -> Unit,
    onNavigateTab: (AppTab) -> Unit,
    onOpenOnboarding: () -> Unit,
    modifier: Modifier = Modifier
) {
    val featured = games.firstOrNull()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Top Header Brand Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "WineDock",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Gestor de prefijos Wine/Proton · ${preferences.selectedGpuPreset.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanPulse,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onOpenOnboarding,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("home_onboarding_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = "Asistente GPU",
                        tint = CyanPulse,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("GPU", style = MaterialTheme.typography.labelLarge, color = CyanPulse)
                }
            }
        }

        // Featured Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(ObsidianBg)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_winedock_1797632150565),
                    contentDescription = "Banner destacado de WineDock",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to ObsidianBg.copy(alpha = 0.94f),
                                0.55f to ObsidianBg.copy(alpha = 0.72f),
                                1.0f to Color.Transparent
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(text = featured?.containerName ?: "GE-Proton", accent = CyanPulse)
                        StatusPill(
                            text = if (storageInfo.meetsRequirement) "${"%.1f".format(storageInfo.freeGb)} GB libres" else "Espacio bajo",
                            accent = if (storageInfo.meetsRequirement) EmeraldReady else Color(0xFFFF9100)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = featured?.title ?: "Configura tu biblioteca",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = featured?.let { "${it.cpuTranslator} · ${it.gpuDriver} · ${it.dxvkVersion}" }
                                ?: "Lanza perfiles, abre el escritorio virtual o consulta GitHub API.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { featured?.let(onLaunchGame) },
                                enabled = featured != null,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CyanPulse,
                                    contentColor = Color(0xFF001B22)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("hero_launch_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = "Lanzar contenedor",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Lanzar", style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = { featured?.let(onEditContainer) },
                                enabled = featured != null,
                                border = BorderStroke(1.dp, ConsoleBorder),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("hero_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = "Ajustar contenedor",
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Ajustes", color = MaterialTheme.colorScheme.onBackground)
                            }
                        }
                    }
                }
            }
        }

        // Telemetry Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TelemetryTile(
                    icon = Icons.Filled.Storage,
                    label = "Almacenamiento",
                    value = "${"%.1f".format(storageInfo.freeGb)} GB",
                    accent = if (storageInfo.meetsRequirement) EmeraldReady else Color(0xFFFF9100),
                    modifier = Modifier.weight(1f)
                )
                TelemetryTile(
                    icon = Icons.Filled.Gamepad,
                    label = "Mandos activos",
                    value = "$connectedGamepadCount USB/BT",
                    accent = CyanPulse,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Game Shelf
        item {
            SectionHeader(
                title = "Estantería de juegos",
                subtitle = "${games.size} perfiles guardados localmente",
                trailing = {
                    Surface(
                        onClick = { onNavigateTab(AppTab.LIBRARY) },
                        color = Color.Transparent,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("home_see_all_library")
                    ) {
                        Text(
                            text = "Ver todo",
                            style = MaterialTheme.typography.labelLarge,
                            color = CyanPulse,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
                        )
                    }
                }
            )
        }

        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(end = 8.dp)
            ) {
                items(games, key = { it.id }) { game ->
                    GameShelfCard(
                        game = game,
                        onClick = { onLaunchGame(game) },
                        onSettings = { onEditContainer(game) }
                    )
                }
            }
        }

        // Quick Console Actions
        item {
            SectionHeader(
                title = "Accesos rápidos",
                subtitle = "Herramientas estilo GameHub / DroidDeck"
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionCard(
                    title = "Escritorio",
                    subtitle = "winecfg · cmd",
                    icon = Icons.Filled.DesktopWindows,
                    accent = VioletLayer,
                    onClick = { onNavigateTab(AppTab.DESKTOP) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_desktop_card")
                )
                QuickActionCard(
                    title = "Catálogo",
                    subtitle = "GitHub API",
                    icon = Icons.Filled.Hub,
                    accent = CyanPulse,
                    onClick = { onNavigateTab(AppTab.CATALOG) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_catalog_card")
                )
                QuickActionCard(
                    title = "Steam/APK",
                    subtitle = "ADB · Mandos",
                    icon = Icons.Filled.Gamepad,
                    accent = EmeraldReady,
                    onClick = { onNavigateTab(AppTab.TOOLS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_tools_card")
                )
            }
        }

        // Mandatory Transparency Notice
        item {
            TransparencyBanner(
                text = "Transparencia técnica: WineDock gestiona perfiles, scripts y accesos directos de Wine/Proton. No ejecuta binarios nativos de Windows/Steam ni instala librerías .so dentro de este APK. Para juegos reales usa DroidDeck o Winlator; para clásicos DOS, la opción híbrida js-dos (WebAssembly)."
            )
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun TelemetryTile(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    ConsoleCard(
        modifier = modifier,
        borderColor = accent.copy(alpha = 0.35f)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun GameShelfCard(
    game: GameEntity,
    onClick: () -> Unit,
    onSettings: () -> Unit
) {
    ConsoleCard(
        modifier = Modifier
            .width(156.dp)
            .clickable(onClick = onClick)
            .testTag("shelf_game_${game.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
            ) {
                GameCoverImage(
                    coverKey = game.coverKey,
                    isCustomCover = game.isCustomCover,
                    contentDescription = "Portada de ${game.title}",
                    modifier = Modifier.fillMaxSize()
                )
                StatusPill(
                    text = game.source,
                    accent = sourceAccentColor(game.source),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                )
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${game.cpuTranslator} · ${game.fpsLimit} FPS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Spacer(Modifier.height(6.dp))
                Surface(
                    onClick = onSettings,
                    color = CyanPulse.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "Configurar ${game.title}",
                            tint = CyanPulse,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Contenedor",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanPulse
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
