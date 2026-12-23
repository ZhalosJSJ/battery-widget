package com.fotogasto.app.datos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

class PlanillaXlsxTest {
    /** El contenido de la imagen da lo mismo: se copia tal cual. */
    private fun jpg(ancho: Int, alto: Int) = ImagenJpg(byteArrayOf(1, 2, 3), ancho, alto)

    private fun generar(gastos: List<Gasto>, tags: List<Tag>): Map<String, ByteArray> {
        val salida = ByteArrayOutputStream()
        PlanillaXlsx(gastos, tags) { if (it == "perdida.jpg") null else jpg(300, 400) }.escribir(salida)
        val zip = ZipInputStream(ByteArrayInputStream(salida.toByteArray()))
        return generateSequence { zip.nextEntry }.associate { it.name to zip.readBytes() }
    }

    @Test fun `genera xml valido con fotos y textos raros`() {
        val partes = generar(
            listOf(
                Gasto(1, 1250000, LocalDate.of(2026, 3, 2), 1, "Pan & <queso> \u0001 \"ñ\" 🍞", "a.jpg"),
                Gasto(2, 99050, LocalDate.of(2026, 2, 28), null, "=1+1", "perdida.jpg"),
                Gasto(3, 300000, LocalDate.of(2026, 2, 1), 2, "", null),
            ),
            listOf(Tag(1, "Comida & más"), Tag(2, "Taxi")),
        )
        val lector = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        partes.filterKeys { !it.endsWith(".jpg") }.values.forEach { lector.parse(ByteArrayInputStream(it)) }
        assertEquals(1, partes.keys.count { it.endsWith(".jpg") })
        val hoja = partes.getValue("xl/worksheets/sheet1.xml").decodeToString()
        assertTrue("<f>SUM(C2:C4)</f><v>16490.50</v>" in hoja)
        assertTrue("Sin tag" in hoja)
    }

    @Test fun `sin gastos no referencia dibujos`() {
        val partes = generar(emptyList(), emptyList())
        assertFalse(partes.keys.any { "drawing" in it })
    }

    @Test fun `letras de columna`() {
        assertEquals(listOf("A", "Z", "AA", "AZ", "BA"), listOf(0, 25, 26, 51, 52).map(PlanillaXlsx::letra))
    }
}
