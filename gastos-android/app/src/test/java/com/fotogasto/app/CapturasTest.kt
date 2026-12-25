package com.fotogasto.app

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Recorre las pantallas y deja imágenes en app/build/capturas para revisarlas a ojo. */
class CapturasTest : BaseAppTest() {
    @Test fun `capturas`() {
        esperar { !vm.datos.value.cargando }
        foto("claro-0-bienvenida")
        recorrer("claro")
    }

    @Test
    @Config(qualifiers = "+night")
    fun `capturas en modo oscuro`() = recorrer("oscuro")

    @Test
    @Config(qualifiers = "es-rCL-w320dp-h568dp-xhdpi")
    fun `capturas en telefono chico`() = recorrer("chico")

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
    fun `capturas en ingles`() {
        cargarDemo()
        foto("ingles-1-resumen")
        tocar("Add expense")
        foto("ingles-2-formulario")
    }

    @Test
    @Config(qualifiers = "pt-rBR-w411dp-h891dp-xxhdpi")
    fun `capturas en portugues`() {
        cargarDemo()
        foto("portugues-1-resumen")
    }

    private fun recorrer(modo: String) {
        cargarDemo()
        Thread.sleep(300)
        foto("$modo-1-resumen")

        tocar("Registrar gasto")
        foto("$modo-2-sin-foto")
        val uri = Uri.parse("content://galeria/compra.png")
        shadowOf(app.contentResolver).registerInputStream(uri, bytes(compraEnLinea(), Bitmap.CompressFormat.PNG).inputStream())
        vm.recibir(uri)
        esperar { vm.recibida.value == null }
        listOf("3", "9", "9", "9", "0", "Casa").forEach(::tocar)
        Thread.sleep(500)
        foto("$modo-3-gasto-desde-galeria")
        pantalla.onNodeWithContentDescription("Cerrar").performClick()
        tocar("Salir")

        tocar("Planilla")
        Thread.sleep(900) // miniaturas
        foto("$modo-4-planilla")
        tocar("Viaje a la playa")
        Thread.sleep(700)
        foto("$modo-5-hoja-viaje")
        tocar("Enviar Excel")
        foto("$modo-6-enviar")
        tocar("Todas las hojas")
        androidx.test.espresso.Espresso.pressBack()
        tocar("Ajustes")
        foto("$modo-7-ajustes")
    }
}
