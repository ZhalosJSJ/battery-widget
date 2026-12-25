package com.fotogasto.app

import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat
import com.fotogasto.app.datos.PlanillaXlsx
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf

/** En su propia clase: Robolectric recicla las carpetas de la app entre pruebas de una misma clase y el FileProvider no se entera. */
class EnvioTest : BaseAppTest() {
    @Test fun `enviar abre el menu de compartir con el Excel`() {
        cargarDemo()
        tocar("Enviar Excel")
        tocar("Todas las hojas")
        tocar("Enviar")
        var elegido: Intent? = null
        esperar { shadowOf(app).nextStartedActivity?.also { elegido = it } != null }
        assertEquals(Intent.ACTION_CHOOSER, elegido!!.action)
        val envio = IntentCompat.getParcelableExtra(elegido!!, Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals(Intent.ACTION_SEND, envio.action)
        assertEquals(PlanillaXlsx.MIME, envio.type)
        assertTrue(envio.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        val uri = IntentCompat.getParcelableExtra(envio, Intent.EXTRA_STREAM, Uri::class.java)!!
        val excel = app.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
        assertTrue(excel.size > 10_000)
        File("build/capturas").mkdirs()
        File("build/capturas/export.xlsx").writeBytes(excel)
    }
}
