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
data class AppSettings(
    val showThumbnails: Boolean = true,
    val hideEmptyLayers: Boolean = false,
    val tileSize: TileSize = TileSize.NORMAL,
    val keepScreenOn: Boolean = true,
    val confirmClearAll: Boolean = true,
    val hapticFeedback: Boolean = true
)
