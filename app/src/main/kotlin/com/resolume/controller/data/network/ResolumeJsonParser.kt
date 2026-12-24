package com.resolume.controller.data.network

import com.resolume.controller.data.model.ClipPlayState
import com.resolume.controller.data.model.ResolumeBoolParameter
import com.resolume.controller.data.model.ResolumeClip
import com.resolume.controller.data.model.ResolumeColumn
import com.resolume.controller.data.model.ResolumeComposition
import com.resolume.controller.data.model.ResolumeLayer
import com.resolume.controller.data.model.ResolumeParameter
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

object ResolumeJsonParser {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun parseComposition(rawJson: String): ResolumeComposition {
        val root = json.parseToJsonElement(rawJson).jsonObject
        return parseCompositionObject(root)
    }

    fun parseCompositionObject(root: JsonObject): ResolumeComposition {
        val name = root["name"]?.let { extractStringParam(it) }?.ifBlank { null } ?: "Resolume Arena"

        val masterOpacityParam =
            root["video"]?.asObjectOrNull()?.get("opacity")?.let { extractNumberParam(it) }
                ?: root["master"]?.let { extractNumberParam(it) }

        val crossfaderParam =
            root["crossfader"]?.asObjectOrNull()?.get("phase")?.let { extractNumberParam(it) }

        val tempoParam =
            root["tempocontroller"]?.asObjectOrNull()?.get("tempo")?.let { extractNumberParam(it) }

        val columns = root["columns"]?.jsonArray?.mapIndexedNotNull { index, element ->
            val obj = element.asObjectOrNull() ?: return@mapIndexedNotNull null
            val colId = obj["id"]?.jsonPrimitive?.longOrNull ?: index.toLong()
            val rawColName = obj["name"]?.let { extractStringParam(it) }?.ifBlank { null } ?: "Column #"
            val colName = rawColName.replace("#", (index + 1).toString())
            val connectedVal = obj["connected"]?.asObjectOrNull()?.get("value")
            val isConnected = when {
                connectedVal is JsonPrimitive && connectedVal.booleanOrNull != null -> connectedVal.booleanOrNull == true
                connectedVal is JsonPrimitive -> connectedVal.content.equals("Connected", ignoreCase = true)
                else -> false
            }
            ResolumeColumn(
                id = colId,
                index = index,
                name = colName,
                isConnected = isConnected
            )
        } ?: emptyList()

        val layers = root["layers"]?.jsonArray?.mapIndexedNotNull { layerIndex, element ->
            val obj = element.asObjectOrNull() ?: return@mapIndexedNotNull null
            val layerId = obj["id"]?.jsonPrimitive?.longOrNull ?: return@mapIndexedNotNull null
            val rawLayerName = obj["name"]?.let { extractStringParam(it) }?.ifBlank { null } ?: "Layer #"
            val layerName = rawLayerName.replace("#", (layerIndex + 1).toString())

            val opacityParam =
                obj["video"]?.asObjectOrNull()?.get("opacity")?.let { extractNumberParam(it) }
                    ?: obj["master"]?.let { extractNumberParam(it) }

            val bypassedParam = obj["bypassed"]?.let { extractBoolParam(it) }
            val soloParam = obj["solo"]?.let { extractBoolParam(it) }

            val clips = obj["clips"]?.jsonArray?.mapIndexedNotNull { colIndex, clipEl ->
                val clipObj = clipEl.asObjectOrNull() ?: return@mapIndexedNotNull null
                val clipId = clipObj["id"]?.jsonPrimitive?.longOrNull ?: return@mapIndexedNotNull null
                val clipName = clipObj["name"]?.let { extractStringParam(it) }.orEmpty()
                val playState = parseClipPlayState(clipObj["connected"])
                val thumbObj = clipObj["thumbnail"]?.asObjectOrNull()
                val hasThumbnail = thumbObj != null && playState != ClipPlayState.EMPTY
                val thumbTag = thumbObj?.get("last_update")?.jsonPrimitive?.content

                ResolumeClip(
                    id = clipId,
                    layerIndex = layerIndex,
                    columnIndex = colIndex,
                    name = clipName,
                    playState = playState,
                    hasThumbnail = hasThumbnail,
                    thumbnailUpdateTag = thumbTag
                )
            } ?: emptyList()

            ResolumeLayer(
                id = layerId,
                index = layerIndex,
                name = layerName,
                opacityParam = opacityParam,
                bypassedParam = bypassedParam,
                soloParam = soloParam,
                clips = clips
            )
        } ?: emptyList()

        return ResolumeComposition(
            name = name,
            masterOpacityParam = masterOpacityParam,
            crossfaderParam = crossfaderParam,
            tempoParam = tempoParam,
            layers = layers,
            columns = columns
        )
    }

    sealed class WsEvent {
        data class CompositionSnapshot(val composition: ResolumeComposition) : WsEvent()
        data class ParameterUpdate(val paramId: Long, val value: JsonElement) : WsEvent()
        data object Unknown : WsEvent()
    }

    fun parseWebSocketMessage(raw: String): WsEvent {
        val root = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()
            ?: return WsEvent.Unknown

        val type = root["type"]?.jsonPrimitive?.content
        return when {
            type == "parameter_update" || type == "parameter_subscribed" -> {
                val id = root["id"]?.jsonPrimitive?.longOrNull ?: return WsEvent.Unknown
                val value = root["value"] ?: return WsEvent.Unknown
                WsEvent.ParameterUpdate(id, value)
            }
            root.containsKey("layers") && root.containsKey("columns") -> {
                WsEvent.CompositionSnapshot(parseCompositionObject(root))
            }
            else -> WsEvent.Unknown
        }
    }

    private fun parseClipPlayState(connectedElement: JsonElement?): ClipPlayState {
        val valueEl = connectedElement?.asObjectOrNull()?.get("value") ?: return ClipPlayState.EMPTY
        if (valueEl is JsonPrimitive) {
            valueEl.booleanOrNull?.let { isConn ->
                return if (isConn) ClipPlayState.CONNECTED else ClipPlayState.DISCONNECTED
            }
            return when (valueEl.content.lowercase()) {
                "connected" -> ClipPlayState.CONNECTED
                "previewing" -> ClipPlayState.PREVIEWING
                "disconnected" -> ClipPlayState.DISCONNECTED
                "empty" -> ClipPlayState.EMPTY
                else -> ClipPlayState.DISCONNECTED
            }
        }
        return ClipPlayState.EMPTY
    }

    private fun extractStringParam(element: JsonElement): String? {
        val obj = element.asObjectOrNull() ?: return (element as? JsonPrimitive)?.content
        return obj["value"]?.jsonPrimitive?.content
    }

    private fun extractNumberParam(element: JsonElement): ResolumeParameter? {
        val obj = element.asObjectOrNull() ?: return null
        val id = obj["id"]?.jsonPrimitive?.longOrNull ?: return null
        val value = obj["value"]?.jsonPrimitive?.doubleOrNull ?: return null
        return ResolumeParameter(id = id, value = value)
    }

    private fun extractBoolParam(element: JsonElement): ResolumeBoolParameter? {
        val obj = element.asObjectOrNull() ?: return null
        val id = obj["id"]?.jsonPrimitive?.longOrNull ?: return null
        val value = obj["value"]?.jsonPrimitive?.booleanOrNull ?: return null
        return ResolumeBoolParameter(id = id, value = value)
    }

    private fun JsonElement.asObjectOrNull(): JsonObject? = this as? JsonObject
}
