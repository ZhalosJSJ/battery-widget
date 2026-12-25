package com.fotogasto.app

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import com.fotogasto.app.datos.BaseDatos
import com.fotogasto.app.datos.Fotos
import com.fotogasto.app.datos.Gasto
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

class AppTest : BaseAppTest() {
    private fun hay(texto: String) = pantalla.onAllNodesWithText(texto).fetchSemanticsNodes().isNotEmpty()

    private fun abrirFila(monto: String) =
        pantalla.onNode(hasText(monto) and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)

    @Test fun `la app no puede usar internet`() {
        val permisos = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty()
        assertTrue("android.permission.CAMERA" in permisos)
        assertFalse(permisos.toString(), permisos.any { "INTERNET" in it || "NETWORK" in it })
        assertEquals(0, app.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }

    /** Pantalla por defecto: con una más grande, Robolectric nunca queda en reposo si un diálogo tiene un campo de texto. */
    @Test
    @Config(qualifiers = "es-rCL")
    fun `registrar en una hoja nueva, editar y borrar`() {
        esperar { !vm.datos.value.cargando }
        tocar("Registrar gasto")
        pantalla.onNode(hasText("Guardar")).assertIsNotEnabled()
        listOf("1", "2", "000").forEach(::tocar)
        pantalla.onNodeWithText("$12.000").assertIsDisplayed()
        tocar("Crear tu primer tag")
        pantalla.onNodeWithText("Nombre").performTextInput("Comida")
        tocar("Crear")
        esperar { vm.datos.value.tags.isNotEmpty() }
        tocar("Mensual")
        tocar("Nueva hoja")
        pantalla.onNodeWithText("Nombre").performTextInput("Viaje")
        tocar("Crear")
        esperar { vm.datos.value.hojas.isNotEmpty() }
        tocar("Guardar")
        esperar { vm.datos.value.gastos.size == 1 }
        val guardado = vm.datos.value.gastos.single()
        assertEquals(1_200_000L, guardado.centavos)
        assertEquals(vm.datos.value.tags.single().id, guardado.tagId)
        assertEquals(hojaLlamada("Viaje").id, guardado.hojaId)
        // Queda abierta la hoja donde se guardó.
        assertEquals(guardado.hojaId, vm.hoja.value)
        pantalla.onNodeWithText("100% · 1 gasto").assertExists()

        tocar("Planilla")
        // Por semántica: en esta pantalla tan baja la fila queda detrás del botón flotante.
        abrirFila("$12.000")
        tocar("5")
        tocar("Guardar")
        esperar { vm.datos.value.gastos.single().centavos == 12_000_500L }

        abrirFila("$120.005")
        pantalla.onNodeWithContentDescription("Borrar gasto").performClick()
        tocar("Borrar")
        esperar { vm.datos.value.gastos.isEmpty() }
    }

    @Test fun `la foto se guarda sin metadatos y se borra con el gasto`() {
        val jpg = bytes(boleta("Local", Color.GRAY, "TOTAL" to "5"), Bitmap.CompressFormat.JPEG)
        val exif = "Exif\u0000\u0000GPS-SECRETO".toByteArray()
        val captura = vm.fotos.nuevaCaptura()
        captura.writeBytes(
            jpg.copyOfRange(0, 2) + byteArrayOf(0xFF.toByte(), 0xE1.toByte(), 0, (exif.size + 2).toByte()) + exif + jpg.copyOfRange(2, jpg.size),
        )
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

    @Test fun `una captura compartida desde otra app abre el gasto con el monto debajo`() {
        esperar { !vm.datos.value.cargando }
        // PNG transparente: el fondo debe quedar blanco, no negro.
        val png = bytes(Bitmap.createBitmap(300, 200, Bitmap.Config.ARGB_8888), Bitmap.CompressFormat.PNG)
        val uri = Uri.parse("content://otra.app/captura.png")
        shadowOf(app.contentResolver).registerInputStream(uri, png.inputStream())
        val intent = Intent(app, MainActivity::class.java).setAction(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri)
        pantalla.activityRule.scenario.onActivity { InstrumentationRegistry.getInstrumentation().callActivityOnNewIntent(it, intent) }
        esperar { hay("¿Cuánto fue?") }
        pantalla.onNodeWithContentDescription("Foto del gasto").assertIsDisplayed()
        tocar("9")
        tocar("Guardar")
        esperar { vm.datos.value.gastos.size == 1 }
        val foto = Fotos.decodificar(vm.fotos.archivo(vm.datos.value.gastos.single().foto!!), 300)
        assertEquals(Color.WHITE, foto.getPixel(10, 10))
    }

    @Test fun `una imagen ilegible avisa y no pierde nada`() {
        esperar { !vm.datos.value.cargando }
        val uri = Uri.parse("content://otra.app/rota.jpg")
        shadowOf(app.contentResolver).registerInputStream(uri, "no soy una imagen".byteInputStream())
        vm.recibir(uri)
        esperar { hay("No se pudo abrir esa imagen") }
    }

    @Test fun `borrar un tag o una hoja conserva sus gastos`() {
        vm.crearTag("Taxi")
        vm.crearTag("taxi ")
        vm.crearHoja("Viaje")
        esperar { vm.datos.value.run { tags.size == 1 && hojas.size == 1 } }
        val tag = vm.datos.value.tags.single()
        val hoja = hojaLlamada("Viaje")
        vm.guardar(Gasto(0, 500, LocalDate.now(), tag.id, "", null, hoja.id), null)
        vm.borrarTag(tag)
        vm.borrarHoja(hoja)
        esperar { vm.datos.value.run { gastos.size == 1 && tags.isEmpty() && hojas.isEmpty() } }
        assertEquals(null, vm.datos.value.gastos.single().tagId)
        assertEquals(null, vm.datos.value.gastos.single().hojaId)
    }

    @Test fun `actualizar desde la version anterior conserva los gastos`() {
        val archivo = app.getDatabasePath("gastos.db")
        val vieja = File(archivo.parentFile, "vieja.db").apply { parentFile!!.mkdirs(); delete() }
        SQLiteDatabase.openOrCreateDatabase(vieja, null).use {
            it.execSQL("CREATE TABLE tags (id INTEGER PRIMARY KEY, nombre TEXT NOT NULL)")
            it.execSQL(
                "CREATE TABLE gastos (id INTEGER PRIMARY KEY, centavos INTEGER NOT NULL, dia INTEGER NOT NULL, " +
                    "tag_id INTEGER REFERENCES tags(id) ON DELETE SET NULL, nota TEXT NOT NULL, foto TEXT)",
            )
            it.execSQL("INSERT INTO gastos VALUES (1, 990, 20000, NULL, 'antiguo', NULL)")
            it.version = 1
        }
        SQLiteDatabase.openDatabase(vieja.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            BaseDatos(app).onUpgrade(db, 1, 2)
            db.rawQuery("SELECT nota, hoja_id FROM gastos", null).use {
                assertTrue(it.moveToFirst())
                assertEquals("antiguo", it.getString(0))
                assertTrue(it.isNull(1))
            }
            db.execSQL("INSERT INTO hojas VALUES (1, 'Viaje')")
        }
    }

    @Test fun `cambiar el idioma traduce la app y mantiene la moneda`() {
        cargarDemo()
        tocar("Ajustes")
        tocar("English")
        esperar { hay("Settings") }
        tocar("Summary")
        pantalla.onNodeWithText("Where it went").assertExists()
        // Chile sigue siendo Chile: 129.230 pesos, sin decimales.
        pantalla.onNodeWithText("129.230", substring = true).assertExists()
    }
}
