package com.fotogasto.app

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Looper
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fotogasto.app.datos.Gasto
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate
import org.junit.After
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "es-rCL-w411dp-h891dp-xxhdpi")
abstract class BaseAppTest {
    @get:Rule val pantalla = createAndroidComposeRule<MainActivity>()

    protected val app: Application = ApplicationProvider.getApplicationContext()
    protected val vm by lazy { ViewModelProvider(pantalla.activity)[GastosViewModel::class.java] }

    protected fun tocar(texto: String) = pantalla.onNode((hasText(texto) or hasContentDescription(texto)) and hasClickAction()).performClick()
    protected fun foto(nombre: String) = pantalla.onRoot().captureRoboImage("build/capturas/$nombre.png")
    /** Robolectric conserva la base de datos entre pruebas de una misma clase. */
    @After fun limpiar() {
        vm.datos.value.gastos.forEach(vm::borrar)
        vm.datos.value.tags.forEach(vm::borrarTag)
        esperar { vm.datos.value.run { gastos.isEmpty() && tags.isEmpty() } }
    }

    /** Deja correr el hilo principal hasta que se cumpla la condición. */
    protected fun esperar(condicion: () -> Boolean) {
        val limite = System.nanoTime() + 8_000_000_000
        while (true) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condicion()) break
            check(System.nanoTime() < limite) { "La condición no se cumplió: ${vm.datos.value}" }
            Thread.sleep(20)
        }
        pantalla.waitForIdle()
    }

    /** Una boleta de mentira con datos EXIF, como los que deja una cámara. */
    protected fun boleta(color: Int): File {
        val bitmap = Bitmap.createBitmap(900, 1200, Bitmap.Config.ARGB_8888)
        val lienzo = Canvas(bitmap)
        lienzo.drawColor(color)
        val p = Paint().apply { this.color = Color.WHITE }
        lienzo.drawRect(200f, 120f, 700f, 1080f, p)
        p.color = Color.DKGRAY
        for (y in 220..950 step 90) lienzo.drawRect(260f, y.toFloat(), 640f - (y % 200), y + 26f, p)
        val jpg = ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }.toByteArray()
        val exif = "Exif\u0000\u0000GPS-SECRETO".toByteArray()
        val largo = exif.size + 2
        val archivo = vm.fotos.nuevaCaptura()
        archivo.writeBytes(
            jpg.copyOfRange(0, 2) + byteArrayOf(0xFF.toByte(), 0xE1.toByte(), (largo shr 8).toByte(), largo.toByte()) +
                exif + jpg.copyOfRange(2, jpg.size),
        )
        return archivo
    }

    protected fun cargarDemo() {
        val nombres = listOf("Comida", "Transporte", "Salidas", "Casa")
        nombres.forEach { vm.crearTag(it) }
        esperar { vm.datos.value.tags.size == 4 }
        val id = vm.datos.value.tags.associate { it.nombre to it.id }
        val hoy = LocalDate.now()
        val primero = hoy.withDayOfMonth(1)
        fun g(monto: Long, fecha: LocalDate, tag: String?, nota: String, color: Int?) =
            vm.guardar(Gasto(0, monto * 100, fecha, tag?.let(id::get), nota, null), color?.let(::boleta))
        g(28_500, primero.minusDays(3), "Salidas", "Cine", null)
        g(61_200, primero.minusMonths(1), "Comida", "Feria", null)
        g(18_990, primero, "Transporte", "Bencina", 0xFF8A6D4B.toInt())
        g(54_300, primero, "Comida", "Almuerzos", 0xFF4B6D8A.toInt())
        g(24_000, hoy, "Salidas", "", 0xFF6B4B8A.toInt())
        g(3_500, hoy, null, "", 0xFF5B7A4B.toInt())
        g(42_750, hoy, "Comida", "Supermercado de la semana", 0xFF8A4B4B.toInt())
        esperar { vm.datos.value.gastos.size == 7 }
    }
}
