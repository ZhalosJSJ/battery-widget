package com.fotogasto.app.datos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class ResumenTest {
    private val comida = Tag(1, "Comida")
    private val taxi = Tag(2, "Taxi")
    private val hoy = LocalDate.of(2026, 3, 10)
    private fun g(monto: Long, fecha: String, tag: Long?) = Gasto(0, monto, LocalDate.parse(fecha), tag, "", null)

    private val gastos = listOf(
        g(100, "2026-03-01", 1), g(200, "2026-03-02", 2), g(500, "2026-03-03", 1), g(200, "2026-03-04", null),
        g(300, "2026-02-10", 1), g(900, "2026-02-11", 1), g(50, "2025-03-05", 1),
    )

    @Test fun `ordena los tags de mayor a menor`() {
        val r = resumir(gastos, listOf(comida, taxi), YearMonth.of(2026, 3), hoy)
        assertEquals(1000L, r.total)
        assertEquals(4, r.cantidad)
        assertEquals(comida, r.partes.first().tag)
        assertEquals(0.6f, r.partes.first().fraccion, 0.001f)
        assertEquals(r.total, r.partes.sumOf { it.centavos })
    }

    @Test fun `mes en curso se compara hasta el mismo dia`() {
        val r = resumir(gastos, listOf(comida), YearMonth.of(2026, 3), hoy)
        assertEquals(Comparacion(YearMonth.of(2026, 2), 300, true), r.comparacion)
    }

    @Test fun `mes cerrado se compara completo`() {
        val r = resumir(gastos, listOf(comida), YearMonth.of(2026, 3), LocalDate.of(2026, 5, 1))
        assertEquals(Comparacion(YearMonth.of(2026, 2), 1200, false), r.comparacion)
        assertNull(resumir(gastos, listOf(comida), YearMonth.of(2026, 2), hoy).comparacion)
    }

    @Test fun `todo el historial y lista vacia`() {
        assertEquals(2250L, resumir(gastos, listOf(comida, taxi), null, hoy).total)
        assertEquals(emptyList<ParteTag>(), resumir(emptyList(), emptyList(), null, hoy).partes)
    }
}
