package com.idepstudio.ziocamstamp.domain

import com.idepstudio.ziocamstamp.domain.model.AppPreferences
import com.idepstudio.ziocamstamp.domain.model.CanvasLayer
import com.idepstudio.ziocamstamp.domain.model.LayerType
import com.idepstudio.ziocamstamp.domain.model.MapStyleId
import com.idepstudio.ziocamstamp.domain.model.RenderDocument
import com.idepstudio.ziocamstamp.domain.model.ThemeMode
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RenderDocumentContractTest {

    private val json = Json { encodeDefaults = true }

    @Test
    fun canvasLayer_clamped_enforcesNormalizedBounds() {
        val raw = CanvasLayer(
            id = "logo-1",
            type = LayerType.LOGO,
            normalizedX = 1.5f,
            normalizedY = -0.3f,
            normalizedWidth = 0.001f,
            normalizedHeight = 2.0f,
            opacity = 1.8f
        )

        val clamped = raw.clamped()

        assertEquals(1.0f, clamped.normalizedX, 0.0001f)
        assertEquals(0.0f, clamped.normalizedY, 0.0001f)
        assertEquals(0.02f, clamped.normalizedWidth, 0.0001f)
        assertEquals(1.0f, clamped.normalizedHeight, 0.0001f)
        assertEquals(1.0f, clamped.opacity, 0.0001f)
    }

    @Test
    fun renderDocument_serializesAndDeserializesDeterministically() {
        val doc = RenderDocument(
            schemaVersion = 1,
            canvasWidth = 4000,
            canvasHeight = 3000,
            layers = listOf(
                CanvasLayer(
                    id = "layer-logo",
                    type = LayerType.LOGO,
                    normalizedX = 0.78f,
                    normalizedY = 0.82f,
                    normalizedWidth = 0.14f,
                    normalizedHeight = 0.10f,
                    rotationDegrees = 15f,
                    opacity = 0.92f,
                    zIndex = 30,
                    visible = true,
                    locked = false,
                    payloadJson = """{"assetId":"logo-uuid"}"""
                )
            )
        )

        val encoded = json.encodeToString(doc)
        val decoded = json.decodeFromString<RenderDocument>(encoded)

        assertEquals(doc, decoded)
    }

    @Test
    fun allSevenMapStyles_haveNonEmptyAttribution() {
        assertEquals(7, MapStyleId.entries.size)
        MapStyleId.entries.forEach { style ->
            assertTrue("Attribution missing for ${style.id}", style.providerAttribution.isNotBlank())
        }
    }

    @Test
    fun defaultPreferences_singleStampedAndDarkTheme() {
        val defaults = AppPreferences()
        assertEquals(false, defaults.saveOriginalPhoto)
        assertEquals(ThemeMode.DARK, defaults.themeMode)
        assertEquals(MapStyleId.DARK_MAP, defaults.activeMapStyle)
    }
}
