package com.resolume.controller

import com.resolume.controller.data.model.ClipPlayState
import com.resolume.controller.data.model.HostProfile
import com.resolume.controller.data.network.ResolumeJsonParser
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResolumeJsonParserTest {

    @Test
    fun `parseComposition extracts layers, clips, columns, and master parameters`() {
        val sampleJson = """
            {
              "name": { "id": 1, "value": "Club Set 2026" },
              "video": {
                "opacity": { "id": 100, "value": 0.85 }
              },
              "crossfader": {
                "phase": { "id": 101, "value": 0.5 }
              },
              "tempocontroller": {
                "tempo": { "id": 102, "value": 128.0 }
              },
              "columns": [
                { "id": 201, "name": { "id": 202, "value": "Intro" }, "connected": { "id": 203, "value": true } },
                { "id": 204, "name": { "id": 205, "value": "Drop" }, "connected": { "id": 206, "value": false } }
              ],
              "layers": [
                {
                  "id": 301,
                  "name": { "id": 302, "value": "Backgrounds" },
                  "bypassed": { "id": 303, "value": false },
                  "solo": { "id": 304, "value": true },
                  "video": { "opacity": { "id": 305, "value": 0.75 } },
                  "clips": [
                    {
                      "id": 401,
                      "name": { "id": 402, "value": "Neon Grid" },
                      "connected": { "id": 403, "value": "Connected" },
                      "thumbnail": { "id": 404, "last_update": "12345" }
                    },
                    {
                      "id": 405,
                      "name": { "id": 406, "value": "" },
                      "connected": { "id": 407, "value": "Empty" }
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val comp = ResolumeJsonParser.parseComposition(sampleJson)

        assertEquals("Club Set 2026", comp.name)
        assertEquals(100L, comp.masterOpacityParam?.id)
        assertEquals(0.85, comp.masterOpacityParam?.value ?: 0.0, 0.001)
        assertEquals(0.5, comp.crossfaderParam?.value ?: 0.0, 0.001)
        assertEquals(128.0, comp.tempoParam?.value ?: 0.0, 0.001)

        assertEquals(2, comp.columns.size)
        assertTrue(comp.columns[0].isConnected)
        assertFalse(comp.columns[1].isConnected)

        assertEquals(1, comp.layers.size)
        val layer = comp.layers[0]
        assertEquals("Backgrounds", layer.name)
        assertEquals(0.75, layer.opacityParam?.value ?: 0.0, 0.001)
        assertEquals(false, layer.bypassedParam?.value)
        assertEquals(true, layer.soloParam?.value)

        assertEquals(2, layer.clips.size)
        assertEquals(ClipPlayState.CONNECTED, layer.clips[0].playState)
        assertTrue(layer.clips[0].hasThumbnail)
        assertEquals(ClipPlayState.EMPTY, layer.clips[1].playState)
        assertFalse(layer.clips[1].hasThumbnail)
    }

    @Test
    fun `parseWebSocketMessage parses parameter_update events`() {
        val msg = """{"id": 305, "value": 0.42, "type": "parameter_update"}"""
        val event = ResolumeJsonParser.parseWebSocketMessage(msg)
        assertTrue(event is ResolumeJsonParser.WsEvent.ParameterUpdate)
        val update = event as ResolumeJsonParser.WsEvent.ParameterUpdate
        assertEquals(305L, update.paramId)
        assertEquals(0.42, (update.value as JsonPrimitive).doubleOrNull ?: 0.0, 0.001)

        val boolMsg = """{"id": 303, "value": true, "type": "parameter_update"}"""
        val boolEvent = ResolumeJsonParser.parseWebSocketMessage(boolMsg) as ResolumeJsonParser.WsEvent.ParameterUpdate
        assertEquals(true, (boolEvent.value as JsonPrimitive).booleanOrNull)
    }

    @Test
    fun `HostProfile generates clean http and ws urls`() {
        val local = HostProfile(id = "1", name = "Local", host = "http://192.168.1.50/", port = 8080, useHttps = false)
        assertEquals("http://192.168.1.50:8080/api/v1", local.baseHttpUrl())
        assertEquals("ws://192.168.1.50:8080/api/v1", local.webSocketUrl())
        assertEquals("http://192.168.1.50:8080/api/v1/composition/clips/by-id/401/thumbnail", local.clipThumbnailUrl(401))

        val remote = HostProfile(id = "2", name = "Remote", host = "https://arena.example.com", port = 443, useHttps = true)
        assertEquals("https://arena.example.com:443/api/v1", remote.baseHttpUrl())
        assertEquals("wss://arena.example.com:443/api/v1", remote.webSocketUrl())
    }

    @Test
    fun `parseComposition replaces # token in default layer and column names`() {
        val sampleJson = """
            {
              "name": { "id": 1, "value": "Christmas 2026" },
              "columns": [
                { "id": 10, "name": { "id": 11, "value": "Column #" }, "connected": { "id": 12, "value": false } },
                { "id": 13, "name": { "id": 14, "value": "Column #" }, "connected": { "id": 15, "value": false } }
              ],
              "layers": [
                { "id": 20, "name": { "id": 21, "value": "Layer #" }, "clips": [] },
                { "id": 22, "name": { "id": 23, "value": "Layer #" }, "clips": [] }
              ]
            }
        """.trimIndent()

        val comp = ResolumeJsonParser.parseComposition(sampleJson)
        assertEquals("Column 1", comp.columns[0].name)
        assertEquals("Column 2", comp.columns[1].name)
        assertEquals("Layer 1", comp.layers[0].name)
        assertEquals("Layer 2", comp.layers[1].name)
    }
}
