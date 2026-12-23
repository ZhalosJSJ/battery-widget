package com.fotogasto.app.datos

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class MontoTest {
    private val chile = Locale.forLanguageTag("es-CL")

    private fun teclear(vararg teclas: String) = teclas.fold("") { a, t -> EntradaMonto.agregar(a, t) }

    @Test fun `teclear arma el monto`() {
        assertEquals("12000", teclear("1", "2", "000"))
        assertEquals("", teclear("0", "000"))
        assertEquals("0,5", teclear(",", "5"))
        assertEquals("1,23", teclear("1", ",", "2", ",", "3", "4"))
        assertEquals("1234567890", teclear("1", "2", "3", "4", "5", "6", "7", "8", "9", "0", "000"))
    }

    @Test fun `borrar vuelve a vacio`() {
        assertEquals("12", EntradaMonto.borrar("12,"))
        assertEquals("", EntradaMonto.borrar("0,"))
        assertEquals("", EntradaMonto.borrar(""))
    }

    @Test fun `ida y vuelta en centavos`() {
        assertEquals(0L, EntradaMonto.aCentavos(""))
        assertEquals(50L, EntradaMonto.aCentavos("0,5"))
        assertEquals(1200L, EntradaMonto.aCentavos("12,"))
        for (c in listOf(5L, 50L, 1205L, 1250000L)) {
            assertEquals(c, EntradaMonto.aCentavos(EntradaMonto.desdeCentavos(c)))
        }
    }

    @Test fun `se muestra segun el pais`() {
        assertEquals("1.234.567", EntradaMonto.mostrar("1234567", chile))
        assertEquals("1,234.5", EntradaMonto.mostrar("1234,5", Locale.US))
        assertEquals("12,", EntradaMonto.mostrar("12,", chile))
        assertEquals("$1,234", formatearMonto(123400, Locale.US))
        assertEquals("$1,234.50", formatearMonto(123450, Locale.US))
        // Teléfono en "español" sin país: no debe fallar.
        assertEquals("$123", formatearMonto(12300, Locale.forLanguageTag("es")))
        assertEquals("$", simboloMoneda(Locale.forLanguageTag("es-419")))
    }
}
