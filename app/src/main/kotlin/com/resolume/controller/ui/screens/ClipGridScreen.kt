package com.resolume.controller.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.ImageNotSupported
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.resolume.controller.data.model.ClipPlayState
import com.resolume.controller.data.model.ConnectionState
import com.resolume.controller.data.model.HostProfile
import com.resolume.controller.data.model.ResolumeClip
import com.resolume.controller.data.model.ResolumeLayer
import com.resolume.controller.ui.ResolumeUiState
import kotlin.math.roundToInt

@Composable
fun ClipGridScreen(
    uiState: ResolumeUiState,
    onTriggerClip: (clipId: Long, layerIndex: Int) -> Unit,
    onTriggerColumn: (columnId: Long, columnIndex: Int) -> Unit,
    onClearLayer: (layerId: Long, layerIndex: Int) -> Unit,
    onToggleBypass: (layerId: Long) -> Unit,
    onToggleSolo: (layerId: Long) -> Unit,
    onMasterOpacityChange: (Double) -> Unit,
    onDisconnectAll: () -> Unit,
    onRefresh: () -> Unit,
    onToggleThumbnails: () -> Unit,
    onOpenConnections: () -> Unit
) {
    val composition = uiState.composition
    val profile = uiState.activeProfile
    val settings = uiState.settings
    val haptic = LocalHapticFeedback.current
    var showClearConfirm by remember { mutableStateOf(false) }

    if (uiState.connectionState != ConnectionState.CONNECTED && composition.layers.isEmpty()) {
        DisconnectedPlaceholder(
            connectionState = uiState.connectionState,
            errorMessage = uiState.errorMessage,
            profileName = profile?.name ?: "No host selected",
            onOpenConnections = onOpenConnections
        )
        return
    }

    val horizontalScrollState = rememberScrollState()
    val clipWidth = settings.tileSize.widthDp.dp
    val clipHeight = settings.tileSize.heightDp.dp
    val layerHeaderWidth = 128.dp

    val visibleLayers = remember(composition.layers, settings.hideEmptyLayers) {
        if (settings.hideEmptyLayers) {
            composition.layers.filter { layer ->
                layer.clips.any { it.playState != ClipPlayState.EMPTY }
            }
        } else {
            composition.layers
        }
    }

    val liveClipsCount = remember(composition.layers) {
        composition.layers.sumOf { layer ->
            layer.clips.count { it.playState == ClipPlayState.CONNECTED }
        }
    }

    fun triggerHaptic() {
        if (settings.hapticFeedback) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Intuitive 2-Row Master & Quick Action Bar
        if (settings.showMasterBarInGrid) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                val masterVal = composition.masterOpacityParam?.value?.toFloat() ?: 1f
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (settings.lockMasterFader) "MASTER (LOCKED)" else "MASTER",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(8.dp))
                    Slider(
                        value = masterVal,
                        onValueChange = { onMasterOpacityChange(it.toDouble()) },
                        enabled = composition.masterOpacityParam != null && !settings.lockMasterFader,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(28.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${(masterVal * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.width(44.dp),
                        textAlign = TextAlign.End
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp)
                ) {
                    // Live clip status pill
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (liveClipsCount > 0) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (liveClipsCount > 0) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (liveClipsCount > 0) "$liveClipsCount Playing" else "Idle",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (liveClipsCount > 0) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleThumbnails,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = if (uiState.showThumbnails) Icons.Default.Image else Icons.Default.ImageNotSupported,
                                contentDescription = "Toggle Thumbnails",
                                tint = if (uiState.showThumbnails) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh Composition",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Button(
                            onClick = {
                                if (settings.confirmClearAll) {
                                    showClearConfirm = true
                                } else {
                                    triggerHaptic()
                                    onDisconnectAll()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.2f),
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ClearAll,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("CLEAR ALL", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        }

        // Column Headers Row
        if (settings.showColumnHeaders && composition.columns.isNotEmpty()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                    .padding(vertical = 6.dp)
            ) {
                if (settings.showLayerControls) {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .width(layerHeaderWidth)
                            .padding(horizontal = 10.dp)
                    ) {
                        Text(
                            text = "LAYERS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .horizontalScroll(horizontalScrollState)
                        .padding(start = if (settings.showLayerControls) 0.dp else 12.dp, end = 12.dp)
                ) {
                    composition.columns.forEach { col ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (col.isConnected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                1.dp,
                                if (col.isConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .width(clipWidth)
                                .height(32.dp)
                                .clickable {
                                    triggerHaptic()
                                    onTriggerColumn(col.id, col.index)
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                Text(
                                    text = col.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (col.isConnected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (col.isConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Layers & Clips Grid (clipToBounds prevents rows from bleeding over headers)
        LazyColumn(
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
        ) {
            items(visibleLayers, key = { it.id }) { layer ->
                LayerClipRow(
                    layer = layer,
                    profile = profile,
                    showThumbnails = uiState.showThumbnails,
                    showLayerControls = settings.showLayerControls,
                    horizontalScrollState = horizontalScrollState,
                    layerHeaderWidth = layerHeaderWidth,
                    clipWidth = clipWidth,
                    clipHeight = clipHeight,
                    onTriggerClip = { clipId ->
                        triggerHaptic()
                        onTriggerClip(clipId, layer.index)
                    },
                    onClearLayer = {
                        triggerHaptic()
                        onClearLayer(layer.id, layer.index)
                    },
                    onToggleBypass = {
                        triggerHaptic()
                        onToggleBypass(layer.id)
                    },
                    onToggleSolo = {
                        triggerHaptic()
                        onToggleSolo(layer.id)
                    }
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
                        triggerHaptic()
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
private fun LayerClipRow(
    layer: ResolumeLayer,
    profile: HostProfile?,
    showThumbnails: Boolean,
    showLayerControls: Boolean,
    horizontalScrollState: androidx.compose.foundation.ScrollState,
    layerHeaderWidth: androidx.compose.ui.unit.Dp,
    clipWidth: androidx.compose.ui.unit.Dp,
    clipHeight: androidx.compose.ui.unit.Dp,
    onTriggerClip: (Long) -> Unit,
    onClearLayer: () -> Unit,
    onToggleBypass: () -> Unit,
    onToggleSolo: () -> Unit
) {
    val hasPlayingClip = layer.clips.any { it.playState == ClipPlayState.CONNECTED }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        if (showLayerControls) {
            // Sticky Layer Header
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp),
                border = BorderStroke(
                    width = if (hasPlayingClip) 1.5.dp else 1.dp,
                    color = if (hasPlayingClip) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                ),
                modifier = Modifier
                    .width(layerHeaderWidth)
                    .height(clipHeight)
                    .padding(end = 6.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(7.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (hasPlayingClip) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            Spacer(Modifier.width(5.dp))
                        }
                        Text(
                            text = layer.name,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (hasPlayingClip) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    val bypassed = layer.bypassedParam?.value == true
                    val solo = layer.soloParam?.value == true
                    val opacityPct = ((layer.opacityParam?.value ?: 1.0) * 100).roundToInt()

                    Text(
                        text = "Opacity $opacityPct%",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MiniToggleChip(
                            label = "X",
                            active = false,
                            activeColor = MaterialTheme.colorScheme.error,
                            onClick = onClearLayer,
                            modifier = Modifier.weight(1f)
                        )
                        MiniToggleChip(
                            label = "B",
                            active = bypassed,
                            activeColor = MaterialTheme.colorScheme.error,
                            onClick = onToggleBypass,
                            modifier = Modifier.weight(1f)
                        )
                        MiniToggleChip(
                            label = "S",
                            active = solo,
                            activeColor = MaterialTheme.colorScheme.tertiary,
                            onClick = onToggleSolo,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Horizontally scrollable clips
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .horizontalScroll(horizontalScrollState)
                .padding(start = if (showLayerControls) 0.dp else 12.dp, end = 12.dp)
        ) {
            layer.clips.forEach { clip ->
                ClipTile(
                    clip = clip,
                    profile = profile,
                    showThumbnails = showThumbnails,
                    width = clipWidth,
                    height = clipHeight,
                    onClick = {
                        if (clip.playState != ClipPlayState.EMPTY) {
                            onTriggerClip(clip.id)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun MiniToggleChip(
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = if (active) activeColor.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            1.dp,
            if (active) activeColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        ),
        modifier = modifier
            .height(22.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (active) activeColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ClipTile(
    clip: ResolumeClip,
    profile: HostProfile?,
    showThumbnails: Boolean,
    width: androidx.compose.ui.unit.Dp,
    height: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    val isConnected = clip.playState == ClipPlayState.CONNECTED
    val isPreview = clip.playState == ClipPlayState.PREVIEWING
    val isEmpty = clip.playState == ClipPlayState.EMPTY

    val borderColor = when {
        isConnected -> MaterialTheme.colorScheme.primary
        isPreview -> MaterialTheme.colorScheme.tertiary
        isEmpty -> MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
    }

    val bgColor = when {
        isConnected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
        isEmpty -> MaterialTheme.colorScheme.surface.copy(alpha = 0.3f)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }

    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(
                width = if (isConnected || isPreview) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(enabled = !isEmpty, onClick = onClick)
    ) {
        if (isEmpty) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Text(
                    text = "—",
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                    fontSize = 14.sp
                )
            }
        } else if (showThumbnails && clip.hasThumbnail && profile != null) {
            val thumbUrl = profile.clipThumbnailUrl(clip.id)
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(thumbUrl)
                    .apply {
                        if (profile.authToken.isNotBlank()) {
                            addHeader("Authorization", "Bearer ${profile.authToken.trim()}")
                        }
                    }
                    .crossfade(true)
                    .build(),
                contentDescription = clip.name,
                contentScale = ContentScale.Crop,
                loading = {
                    ClipFallbackContent(clipName = clip.name, isConnected = isConnected)
                },
                error = {
                    ClipFallbackContent(clipName = clip.name, isConnected = isConnected)
                },
                success = { state ->
                    androidx.compose.foundation.Image(
                        painter = state.painter,
                        contentDescription = clip.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .background(Color.Black.copy(alpha = 0.7f))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = clip.name.ifBlank { "Clip" },
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = if (isConnected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isConnected) MaterialTheme.colorScheme.primary else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            ClipFallbackContent(clipName = clip.name, isConnected = isConnected)
        }

        if (isConnected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(18.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Playing",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
private fun ClipFallbackContent(
    clipName: String,
    isConnected: Boolean
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Movie,
            contentDescription = null,
            tint = if (isConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = clipName.ifBlank { "Clip" },
            style = MaterialTheme.typography.labelSmall,
            fontSize = 11.sp,
            fontWeight = if (isConnected) FontWeight.Bold else FontWeight.Medium,
            color = if (isConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DisconnectedPlaceholder(
    connectionState: ConnectionState,
    errorMessage: String?,
    profileName: String,
    onOpenConnections: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Icon(
            imageVector = Icons.Default.WifiOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(56.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = when (connectionState) {
                ConnectionState.CONNECTING -> "Connecting to $profileName..."
                ConnectionState.ERROR -> "Could not connect to $profileName"
                else -> "Not connected to Resolume Arena"
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = errorMessage
                ?: "Make sure Resolume Arena Webserver is enabled on your Windows PC, then connect from the Hosts tab.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        Button(onClick = onOpenConnections) {
            Text("Open Host Connections")
        }
    }
}
