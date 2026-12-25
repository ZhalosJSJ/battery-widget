package com.fotogasto.app.datos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.util.Locale
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

class PlanillaXlsxTest {
    /** El contenido de la imagen da lo mismo: se copia tal cual. */
    private fun jpg(ancho: Int, alto: Int) = ImagenJpg(byteArrayOf(1, 2, 3), ancho, alto)

    private val textos = TextosPlanilla(
        "Foto", "Fecha", "Monto", "Tag", "Nota", "Total", "Sin tag", "Resumen", "Hoja", Locale.forLanguageTag("es-CL"),
    )

    private fun generar(hojas: List<HojaXlsx>, tags: List<Tag> = emptyList()): Map<String, ByteArray> {
        val salida = ByteArrayOutputStream()
        PlanillaXlsx(hojas, tags, textos) { if (it == "perdida.jpg") null else jpg(300, 400) }.escribir(salida)
        val zip = ZipInputStream(ByteArrayInputStream(salida.toByteArray()))
        return generateSequence { zip.nextEntry }.associate { it.name to zip.readBytes() }
    }

    @Test fun `genera xml valido con varias hojas, fotos y textos raros`() {
        val partes = generar(
            listOf(
                HojaXlsx(
                    "Mensual",
                    listOf(
                        Gasto(1, 1250000, LocalDate.of(2026, 3, 2), 1, "Pan & <queso> \u0001 \"ñ\" 🍞", "a.jpg"),
                        Gasto(2, 99050, LocalDate.of(2026, 2, 28), null, "=1+1", "perdida.jpg"),
                        Gasto(3, 300000, LocalDate.of(2026, 2, 1), 2, "", null),
                    ),
                ),
                HojaXlsx("Viaje \"A/B\" & más", listOf(Gasto(4, 1000, LocalDate.of(2026, 3, 5), 1, "", "b.jpg"))),
                HojaXlsx("Vacía", emptyList()),
            ),
            listOf(Tag(1, "Comida & más"), Tag(2, "Taxi")),
        )
        val lector = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        partes.filterKeys { !it.endsWith(".jpg") }.values.forEach { lector.parse(ByteArrayInputStream(it)) }
        assertEquals(2, partes.keys.count { it.endsWith(".jpg") })
        assertEquals(4, partes.keys.count { it.startsWith("xl/worksheets/sheet") })
        val hoja = partes.getValue("xl/worksheets/sheet1.xml").decodeToString()
        assertTrue("<f>SUM(C2:C4)</f><v>16490.50</v>" in hoja)
        assertTrue("Sin tag" in hoja)
        // El total del resumen incluye las dos hojas con gastos.
        assertTrue("<v>16500.50</v>" in partes.getValue("xl/worksheets/sheet4.xml").decodeToString())
    }

    @Test fun `sin gastos no referencia dibujos`() {
        assertFalse(generar(listOf(HojaXlsx("Mensual", emptyList()))).keys.any { "drawing" in it })
    }

    @Test fun `nombres de pestana validos para Excel`() {
        assertEquals(
            listOf("Viaje A B", "viaje a b (2)", "-", "x".repeat(31), "x".repeat(26) + " (2)", "Resumen", "resumen (2)"),
            PlanillaXlsx.nombresDePestana(listOf("Viaje A/B", "viaje a:b", "[]", "x".repeat(40), "x".repeat(35), "Resumen", "resumen")),
        )
    }

    @Test fun `letras de columna`() {
        assertEquals(listOf("A", "Z", "AA", "AZ", "BA"), listOf(0, 25, 26, 51, 52).map(PlanillaXlsx::letra))
    }
}
