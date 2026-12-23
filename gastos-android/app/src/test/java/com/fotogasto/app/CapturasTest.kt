package com.fotogasto.app

import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import org.junit.Test
import org.robolectric.annotation.Config

/** Recorre las pantallas y deja imágenes en app/build/capturas para revisarlas a ojo. */
class CapturasTest : BaseAppTest() {
    @Test fun `capturas`() {
        cargarDemo()
        recorrer("claro")
    }

    @Test
    @Config(qualifiers = "+night")
    fun `capturas en modo oscuro`() {
        cargarDemo()
        recorrer("oscuro")
    }

    @Test
    @Config(qualifiers = "es-rCL-w320dp-h568dp-xhdpi")
    fun `capturas en telefono chico`() {
        cargarDemo()
        recorrer("chico")
    }

    private fun recorrer(modo: String) {
        esperar { pantalla.onAllNodesWithText("En qué se te fue").fetchSemanticsNodes().isNotEmpty() }
        foto("$modo-1-resumen")
        tocar("Planilla")
        Thread.sleep(800) // miniaturas
        foto("$modo-2-planilla")
        pantalla.onAllNodesWithText("Supermercado de la semana").onFirst().performClick()
        Thread.sleep(400)
        foto("$modo-3-formulario")
        pantalla.onNodeWithContentDescription("Cerrar").performClick()
        tocar("Tags")
        foto("$modo-4-tags")
        tocar("Registrar gasto")
        foto("$modo-5-sin-permiso")
    }
}
