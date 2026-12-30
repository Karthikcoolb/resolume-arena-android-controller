package com.resolume.controller.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.resolume.controller.data.model.ClipPlayState
import com.resolume.controller.data.model.ResolumeLayer
import com.resolume.controller.ui.ResolumeUiState
import kotlin.math.roundToInt

@Composable
fun FadersScreen(
    uiState: ResolumeUiState,
    onMasterOpacityChange: (Double) -> Unit,
    onCrossfaderChange: (Double) -> Unit,
    onLayerOpacityChange: (Long, Double) -> Unit,
    onToggleBypass: (Long) -> Unit,
    onToggleSolo: (Long) -> Unit,
    onClearLayer: (Long, Int) -> Unit,
    onDisconnectAll: () -> Unit
) {
    val comp = uiState.composition
    var showClearConfirm by remember { mutableStateOf(false) }

    val visibleLayers = remember(comp.layers, uiState.settings.hideEmptyLayers) {
        if (uiState.settings.hideEmptyLayers) {
            comp.layers.filter { layer ->
                layer.clips.any { it.playState != ClipPlayState.EMPTY }
            }
        } else {
            comp.layers
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Master Controls Card
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text(
                                text = "Master Output",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            comp.tempoParam?.let { tempo ->
                                Text(
                                    text = "${tempo.value.roundToInt()} BPM",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (uiState.settings.confirmClearAll) {
                                    showClearConfirm = true
                                } else {
                                    onDisconnectAll()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.2f),
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Icon(Icons.Default.ClearAll, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Clear All")
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    val masterVal = comp.masterOpacityParam?.value?.toFloat() ?: 1f
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (uiState.settings.lockMasterFader) "Master Opacity (Locked)" else "Master Opacity",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            "${(masterVal * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = masterVal,
                        onValueChange = { onMasterOpacityChange(it.toDouble()) },
                        enabled = comp.masterOpacityParam != null && !uiState.settings.lockMasterFader,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        )
                    )

                    comp.crossfaderParam?.let { xf ->
                        Spacer(Modifier.height(8.dp))
                        val xfVal = xf.value.toFloat()
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Crossfader (A ↔ B)", style = MaterialTheme.typography.labelLarge)
                            Text(
                                "${(xfVal * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = xfVal,
                            onValueChange = { onCrossfaderChange(it.toDouble()) },
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.secondary,
                                activeTrackColor = MaterialTheme.colorScheme.secondary
                            )
                        )
                    }
                }
            }
        }

        if (visibleLayers.isEmpty()) {
            item {
                Text(
                    text = "Connect to Resolume Arena to control layer faders.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
        } else {
            items(visibleLayers, key = { it.id }) { layer ->
                LayerFaderCard(
                    layer = layer,
                    onOpacityChange = { onLayerOpacityChange(layer.id, it) },
                    onToggleBypass = { onToggleBypass(layer.id) },
                    onToggleSolo = { onToggleSolo(layer.id) },
                    onClear = { onClearLayer(layer.id, layer.index) }
                )
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear All Layers?") },
            text = { Text("This will disconnect all currently playing clips across every layer.") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onDisconnectAll()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun LayerFaderCard(
    layer: ResolumeLayer,
    onOpacityChange: (Double) -> Unit,
    onToggleBypass: () -> Unit,
    onToggleSolo: () -> Unit,
    onClear: () -> Unit
) {
    val opacity = layer.opacityParam?.value?.toFloat() ?: 1f
    val bypassed = layer.bypassedParam?.value == true
    val solo = layer.soloParam?.value == true
    val playingClip = layer.clips.firstOrNull { it.playState == ClipPlayState.CONNECTED }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (playingClip != null) 1.5.dp else 1.dp,
            color = if (playingClip != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = layer.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (playingClip != null) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            Spacer(Modifier.width(5.dp))
                        }
                        Text(
                            text = playingClip?.let { "Playing: ${it.name.ifBlank { "Clip" }}" } ?: "Idle",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (playingClip != null) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${(opacity * 100).roundToInt()}%",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            Slider(
                value = opacity,
                onValueChange = { onOpacityChange(it.toDouble()) },
                enabled = layer.opacityParam != null,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary
                )
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = bypassed,
                    onClick = onToggleBypass,
                    label = { Text("Bypass (B)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.25f),
                        selectedLabelColor = MaterialTheme.colorScheme.error
                    )
                )
                FilterChip(
                    selected = solo,
                    onClick = onToggleSolo,
                    label = { Text("Solo (S)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f),
                        selectedLabelColor = MaterialTheme.colorScheme.tertiary
                    )
                )
                Spacer(Modifier.weight(1f))
                OutlinedButton(
                    onClick = onClear,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text("Clear")
                }
            }
        }
    }
}
