package com.resolume.controller.data.model

import kotlinx.serialization.Serializable

@Serializable
data class HostProfile(
    val id: String,
    val name: String,
    val host: String,
    val port: Int = 8080,
    val useHttps: Boolean = false,
    val authToken: String = ""
) {
    fun baseHttpUrl(): String {
        val scheme = if (useHttps) "https" else "http"
        val cleanHost = host.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .trimEnd('/')
        return "$scheme://$cleanHost:$port/api/v1"
    }

    fun webSocketUrl(): String {
        val scheme = if (useHttps) "wss" else "ws"
        val cleanHost = host.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .trimEnd('/')
        return "$scheme://$cleanHost:$port/api/v1"
    }

    fun clipThumbnailUrl(clipId: Long): String {
        return "${baseHttpUrl()}/composition/clips/by-id/$clipId/thumbnail"
    }
}

enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR
}

enum class ClipPlayState {
    EMPTY,
    DISCONNECTED,
    PREVIEWING,
    CONNECTED
}

data class ResolumeParameter(
    val id: Long,
    val value: Double
)

data class ResolumeBoolParameter(
    val id: Long,
    val value: Boolean
)

data class ResolumeClip(
    val id: Long,
    val layerIndex: Int,
    val columnIndex: Int,
    val name: String,
    val playState: ClipPlayState,
    val hasThumbnail: Boolean,
    val thumbnailUpdateTag: String? = null
)

data class ResolumeLayer(
    val id: Long,
    val index: Int,
    val name: String,
    val opacityParam: ResolumeParameter?,
    val bypassedParam: ResolumeBoolParameter?,
    val soloParam: ResolumeBoolParameter?,
    val clips: List<ResolumeClip>
)

data class ResolumeColumn(
    val id: Long,
    val index: Int,
    val name: String,
    val isConnected: Boolean
)

data class ResolumeComposition(
    val name: String = "Resolume Arena",
    val masterOpacityParam: ResolumeParameter? = null,
    val crossfaderParam: ResolumeParameter? = null,
    val tempoParam: ResolumeParameter? = null,
    val layers: List<ResolumeLayer> = emptyList(),
    val columns: List<ResolumeColumn> = emptyList()
)

@Serializable
enum class TileSize(val label: String, val widthDp: Int, val heightDp: Int) {
    COMPACT("Compact", 96, 64),
    NORMAL("Normal", 124, 80),
    LARGE("Large", 152, 96)
}

@Serializable
enum class AccentTheme(val label: String, val primaryHex: Long, val onPrimaryHex: Long) {
    EMERALD("Emerald", 0xFF00E5A3, 0xFF003826),
    CYAN("Cyan", 0xFF4CC9F0, 0xFF003546),
    AMBER("Amber", 0xFFFFAB2E, 0xFF442B00),
    MAGENTA("Magenta", 0xFFFF4D8D, 0xFF4A001E),
    MONO("Mono", 0xFFE6EBF2, 0xFF0E1116)
}

@Serializable
enum class ClipTapBehavior(val label: String) {
    TRIGGER("Trigger"),
    TOGGLE("Toggle")
}

@Serializable
enum class StartupTab(val label: String, val index: Int) {
    CLIPS("Clips", 0),
    FADERS("Faders", 1),
    HOSTS("Hosts", 2)
}

@Serializable
data class AppSettings(
    val showThumbnails: Boolean = true,
    val hideEmptyLayers: Boolean = false,
    val showLayerControls: Boolean = true,
    val showColumnHeaders: Boolean = true,
    val showMasterBarInGrid: Boolean = true,
    val tileSize: TileSize = TileSize.NORMAL,
    val accentTheme: AccentTheme = AccentTheme.EMERALD,
    val clipTapBehavior: ClipTapBehavior = ClipTapBehavior.TRIGGER,
    val lockMasterFader: Boolean = false,
    val keepScreenOn: Boolean = true,
    val confirmClearAll: Boolean = true,
    val hapticFeedback: Boolean = true,
    val autoConnectOnLaunch: Boolean = false,
    val startupTab: StartupTab = StartupTab.HOSTS
)
