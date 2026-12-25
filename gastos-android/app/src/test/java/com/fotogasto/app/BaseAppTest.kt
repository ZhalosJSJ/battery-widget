@file:OptIn(ExperimentalRoborazziApi::class)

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
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fotogasto.app.datos.Gasto
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.Duration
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
    protected fun foto(nombre: String) {
        // Deja terminar animaciones y avisos antes de capturar.
        pantalla.mainClock.advanceTimeBy(6_000)
        pantalla.waitForIdle()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500))
        captureScreenRoboImage("build/capturas/$nombre.png")
    }
    /** Robolectric conserva la base de datos entre pruebas de una misma clase. */
    @After fun limpiar() {
        vm.datos.value.gastos.forEach(vm::borrar)
        vm.datos.value.tags.forEach(vm::borrarTag)
        vm.datos.value.hojas.forEach(vm::borrarHoja)
        esperar { vm.datos.value.run { gastos.isEmpty() && tags.isEmpty() && hojas.isEmpty() } }
        Preferencias(app).idioma = null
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

    private val pincel = Paint(Paint.ANTI_ALIAS_FLAG)

    private fun Canvas.texto(t: String, x: Float, y: Float, tamano: Float, color: Int = Color.DKGRAY, negrita: Boolean = false, derecha: Boolean = false) {
        pincel.color = color
        pincel.textSize = tamano
        pincel.isFakeBoldText = negrita
        pincel.textAlign = if (derecha) Paint.Align.RIGHT else Paint.Align.LEFT
        drawText(t, x, y, pincel)
    }

    /** Una boleta de mentira sobre una mesa. */
    protected fun boleta(local: String, fondo: Int, vararg lineas: Pair<String, String>): Bitmap =
        Bitmap.createBitmap(900, 1200, Bitmap.Config.ARGB_8888).also { bitmap ->
            Canvas(bitmap).apply {
                drawColor(fondo)
                rotate(-3f, 450f, 600f)
                pincel.color = 0x40000000
                drawRect(178f, 98f, 738f, 1118f, pincel)
                pincel.color = 0xFFFBFAF5.toInt()
                drawRect(165f, 85f, 725f, 1105f, pincel)
                texto(local, 210f, 180f, 50f, Color.BLACK, negrita = true)
                texto("Boleta electrónica", 210f, 230f, 28f)
                lineas.forEachIndexed { i, (nombre, precio) ->
                    val total = i == lineas.lastIndex
                    val y = 330f + i * 70f + if (total) 50f else 0f
                    texto(nombre, 210f, y, if (total) 42f else 32f, negrita = total)
                    texto(precio, 680f, y, if (total) 42f else 32f, negrita = total, derecha = true)
                }
            }
        }

    /** Una captura de pantalla de una tienda en línea inventada. */
    protected fun compraEnLinea(): Bitmap =
        Bitmap.createBitmap(900, 1300, Bitmap.Config.ARGB_8888).also { bitmap ->
            Canvas(bitmap).apply {
                drawColor(Color.WHITE)
                pincel.color = 0xFF2F5BD7.toInt()
                drawRect(0f, 0f, 900f, 130f, pincel)
                texto("Tienda en línea", 50f, 85f, 46f, Color.WHITE, negrita = true)
                pincel.color = 0xFFEDF0F5.toInt()
                drawRoundRect(50f, 180f, 850f, 780f, 30f, 30f, pincel)
                pincel.color = 0xFF343A46.toInt() // audífonos
                pincel.style = Paint.Style.STROKE
                pincel.strokeWidth = 34f
                drawArc(290f, 290f, 610f, 640f, 180f, 180f, false, pincel)
                pincel.style = Paint.Style.FILL
                drawRoundRect(250f, 450f, 350f, 640f, 40f, 40f, pincel)
                drawRoundRect(550f, 450f, 650f, 640f, 40f, 40f, pincel)
                texto("Audífonos inalámbricos", 50f, 870f, 46f, Color.BLACK)
                texto("$ 39.990", 50f, 960f, 74f, Color.BLACK, negrita = true)
                texto("Llega el lunes", 50f, 1030f, 36f, 0xFF1D7F4E.toInt())
                pincel.color = 0xFF2F5BD7.toInt()
                drawRoundRect(50f, 1100f, 850f, 1210f, 20f, 20f, pincel)
                texto("Comprar ahora", 300f, 1170f, 42f, Color.WHITE, negrita = true)
            }
        }

    protected fun bytes(bitmap: Bitmap, formato: Bitmap.CompressFormat) =
        ByteArrayOutputStream().also { bitmap.compress(formato, 90, it) }.toByteArray()

    protected fun captura(bitmap: Bitmap): File =
        vm.fotos.nuevaCaptura().apply { writeBytes(bytes(bitmap, Bitmap.CompressFormat.JPEG)) }

    protected fun hojaLlamada(nombre: String) = vm.datos.value.hojas.single { it.nombre == nombre }

    protected fun cargarDemo() {
        listOf("Comida", "Transporte", "Salidas", "Casa").forEach { vm.crearTag(it) }
        vm.crearHoja("Viaje a la playa")
        esperar { vm.datos.value.run { tags.size == 4 && hojas.size == 1 } }
        val id = vm.datos.value.tags.associate { it.nombre to it.id }
        val playa = hojaLlamada("Viaje a la playa").id
        val hoy = LocalDate.now()
        val primero = hoy.withDayOfMonth(1)
        fun g(monto: Long, fecha: LocalDate, tag: String?, nota: String, foto: Bitmap? = null, hoja: Long? = null) =
            vm.guardar(Gasto(0, monto * 100, fecha, tag?.let(id::get), nota, null, hoja), foto?.let(::captura))
        g(28_500, primero.minusDays(3), "Salidas", "Cine")
        g(61_200, primero.minusMonths(1), "Comida", "Feria")
        g(18_990, primero, "Transporte", "Bencina", boleta("Servicentro", 0xFF6F5B45.toInt(), "Bencina 95" to "18.990", "TOTAL" to "18.990"))
        g(39_990, primero, "Casa", "Audífonos", compraEnLinea())
        g(24_000, hoy, "Salidas", "Pizza con amigos", boleta("Pizzería", 0xFF5A4A72.toInt(), "Pizza grande" to "16.000", "Bebidas" to "8.000", "TOTAL" to "24.000"))
        g(3_500, hoy, null, "")
        g(42_750, hoy, "Comida", "Supermercado", boleta("Supermercado", 0xFF7A4438.toInt(), "Pan" to "2.150", "Queso" to "6.900", "Verduras" to "9.700", "Carne" to "24.000", "TOTAL" to "42.750"))
        g(85_000, primero.minusDays(2), "Casa", "Cabaña", null, playa)
        g(22_400, primero.minusDays(1), "Transporte", "Bus ida y vuelta", boleta("Terminal de buses", 0xFF3F6170.toInt(), "Ida" to "11.200", "Vuelta" to "11.200", "TOTAL" to "22.400"), playa)
        g(31_800, primero, "Comida", "Mariscos", boleta("La Caleta", 0xFF4D6B4A.toInt(), "Ceviche" to "12.900", "Pescado" to "18.900", "TOTAL" to "31.800"), playa)
        esperar { vm.datos.value.gastos.size == 10 }
    }
}
