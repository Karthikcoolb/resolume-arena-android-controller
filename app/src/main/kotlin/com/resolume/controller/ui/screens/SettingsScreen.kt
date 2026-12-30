package com.resolume.controller.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resolume.controller.data.model.AccentTheme
import com.resolume.controller.data.model.AppSettings
import com.resolume.controller.data.model.ClipTapBehavior
import com.resolume.controller.data.model.StartupTab
import com.resolume.controller.data.model.TileSize

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Appearance
        item {
            SettingsCard(title = "Appearance", icon = Icons.Default.Palette) {
                Text(
                    text = "Accent Color",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AccentTheme.entries.forEach { accent ->
                        val selected = settings.accentTheme == accent
                        val swatchColor = Color(accent.primaryHex)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onUpdateSettings { it.copy(accentTheme = accent) } }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) Color.White else Color.Transparent,
                                        shape = CircleShape
                                    )
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = accent.label,
                                        tint = Color(accent.onPrimaryHex),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = accent.label,
                                fontSize = 11.sp,
                                color = if (selected) swatchColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                Spacer(Modifier.height(10.dp))

                Text(
                    text = "Clip Tile Size",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TileSize.entries.forEach { size ->
                        FilterChip(
                            selected = settings.tileSize == size,
                            onClick = { onUpdateSettings { it.copy(tileSize = size) } },
                            label = { Text(size.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                SettingsSwitchRow(
                    title = "Show Clip Thumbnails",
                    subtitle = "Load live previews from Resolume Webserver",
                    checked = settings.showThumbnails,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showThumbnails = v) } }
                )
            }
        }

        // Grid Layout
        item {
            SettingsCard(title = "Grid Layout", icon = Icons.Default.GridView) {
                SettingsSwitchRow(
                    title = "Hide Empty Layers",
                    subtitle = "Hide layers with no loaded clips",
                    checked = settings.hideEmptyLayers,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(hideEmptyLayers = v) } }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                SettingsSwitchRow(
                    title = "Show Layer Controls",
                    subtitle = "Display X / B / S & opacity strip in Clips",
                    checked = settings.showLayerControls,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showLayerControls = v) } }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                SettingsSwitchRow(
                    title = "Show Column Headers",
                    subtitle = "Display column trigger bar above clips",
                    checked = settings.showColumnHeaders,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showColumnHeaders = v) } }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                SettingsSwitchRow(
                    title = "Show Master Bar in Clips",
                    subtitle = "Hide for extra vertical clip space",
                    checked = settings.showMasterBarInGrid,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showMasterBarInGrid = v) } }
                )
            }
        }

        // Behavior & Safety
        item {
            SettingsCard(title = "Behavior & Safety", icon = Icons.Default.Shield) {
                Text(
                    text = "Clip Tap Mode",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Toggle mode clears the layer when tapping an active clip",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ClipTapBehavior.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.clipTapBehavior == mode,
                            onClick = { onUpdateSettings { it.copy(clipTapBehavior = mode) } },
                            label = { Text(mode.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                SettingsSwitchRow(
                    title = "Lock Master Fader",
                    subtitle = "Prevent accidental Master Opacity changes",
                    checked = settings.lockMasterFader,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(lockMasterFader = v) } }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                SettingsSwitchRow(
                    title = "Confirm Before Clear All",
                    subtitle = "Prompt before disconnecting all layers",
                    checked = settings.confirmClearAll,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(confirmClearAll = v) } }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                SettingsSwitchRow(
                    title = "Keep Screen On",
                    subtitle = "Disable display sleep while app is open",
                    checked = settings.keepScreenOn,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(keepScreenOn = v) } }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                SettingsSwitchRow(
                    title = "Haptic Feedback",
                    subtitle = "Vibrate on clip and column triggers",
                    checked = settings.hapticFeedback,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(hapticFeedback = v) } }
                )
            }
        }

        // Connection & Startup
        item {
            SettingsCard(title = "Startup", icon = Icons.Default.Router) {
                SettingsSwitchRow(
                    title = "Auto-Connect on Launch",
                    subtitle = "Connect to the last active host automatically",
                    checked = settings.autoConnectOnLaunch,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(autoConnectOnLaunch = v) } }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Startup Tab",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StartupTab.entries.forEach { tab ->
                        FilterChip(
                            selected = settings.startupTab == tab,
                            onClick = { onUpdateSettings { it.copy(startupTab = tab) } },
                            label = { Text(tab.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // About
        item {
            SettingsCard(title = "About", icon = Icons.Default.Info) {
                AboutRow("App", "Resolume Controller v1.0")
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                AboutRow("Protocol", "Resolume Arena 7.10+ REST / WebSocket")
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                AboutRow("Author", "Karthik (Karthikcoolb)")
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                AboutRow("License", "MIT License")
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun AboutRow(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
