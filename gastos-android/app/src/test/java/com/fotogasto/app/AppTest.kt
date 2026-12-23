package com.fotogasto.app

import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.fotogasto.app.datos.Gasto
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

class AppTest : BaseAppTest() {
    @Test fun `la app no puede usar internet`() {
        val permisos = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty()
        assertTrue("android.permission.CAMERA" in permisos)
        assertFalse(permisos.toString(), permisos.any { "INTERNET" in it || "NETWORK" in it })
        assertEquals(0, app.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_ALLOW_BACKUP)
    }

    /** Pantalla por defecto: con una más grande, Robolectric nunca queda en reposo si un diálogo tiene un campo de texto. */
    @Test
    @Config(qualifiers = "es-rCL")
    fun `registrar, editar y borrar un gasto`() {
        esperar { !vm.datos.value.cargando }
        foto("0-bienvenida")
        tocar("Registrar gasto")
        tocar("Sin foto")
        pantalla.onNode(hasText("Guardar")).assertIsNotEnabled()
        listOf("1", "2", "000").forEach(::tocar)
        pantalla.onNodeWithText("$12.000").assertIsDisplayed()
        pantalla.onNodeWithText("Crear tu primer tag").performScrollTo().performClick()
        pantalla.onNodeWithText("Nombre").performTextInput("Comida")
        tocar("Crear")
        esperar { vm.datos.value.tags.isNotEmpty() }
        tocar("Guardar")
        esperar { vm.datos.value.gastos.size == 1 }
        val guardado = vm.datos.value.gastos.single()
        assertEquals(1_200_000L, guardado.centavos)
        assertEquals(vm.datos.value.tags.single().id, guardado.tagId)
        pantalla.onNodeWithText("100% · 1 gasto").assertIsDisplayed()

        tocar("Planilla")
        tocar("$12.000")
        tocar("5")
        tocar("Guardar")
        esperar { vm.datos.value.gastos.single().centavos == 12_000_500L }

        tocar("$120.005")
        pantalla.onNodeWithContentDescription("Borrar gasto").performClick()
        tocar("Borrar")
        esperar { vm.datos.value.gastos.isEmpty() }
    }

    @Test fun `la foto se guarda sin metadatos y se borra con el gasto`() {
        val captura = boleta(Color.GRAY)
        assertTrue("GPS-SECRETO" in captura.readBytes().toString(Charsets.ISO_8859_1))
        vm.guardar(Gasto(0, 500, LocalDate.now(), null, "", null), captura)
        esperar { vm.datos.value.gastos.size == 1 }
        val gasto = vm.datos.value.gastos.single()
        val archivo = vm.fotos.archivo(gasto.foto!!)
        assertTrue(archivo.length() > 0)
        assertFalse("Exif" in archivo.readBytes().toString(Charsets.ISO_8859_1))
        assertFalse(captura.exists())
        vm.borrar(gasto)
        esperar { vm.datos.value.gastos.isEmpty() }
        assertFalse(archivo.exists())
    }

    @Test fun `borrar un tag conserva sus gastos`() {
        vm.crearTag("Taxi")
        vm.crearTag("taxi ")
        esperar { vm.datos.value.tags.size == 1 }
        val tag = vm.datos.value.tags.single()
        vm.guardar(Gasto(0, 500, LocalDate.now(), tag.id, "", null), null)
        vm.borrarTag(tag)
        esperar { vm.datos.value.run { gastos.size == 1 && tags.isEmpty() } }
        assertEquals(null, vm.datos.value.gastos.single().tagId)
    }

    @Test fun `exportar escribe la planilla con fotos`() {
        cargarDemo()
        val salida = ByteArrayOutputStream()
        val uri = Uri.parse("content://prueba/gastos.xlsx")
        shadowOf(app.contentResolver).registerOutputStream(uri, salida)
        vm.exportar(uri)
        esperar { salida.size() > 10_000 }
        esperar { pantalla.onAllNodesWithText("Planilla exportada").fetchSemanticsNodes().isNotEmpty() }
        File("build/capturas").mkdirs()
        File("build/capturas/export.xlsx").writeBytes(salida.toByteArray())
    }
}
