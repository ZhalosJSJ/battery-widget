package com.fotogasto.app.datos

import java.time.LocalDate
import java.time.YearMonth

/** Lo gastado en un tag. [tag] nulo = gastos sin clasificar. */
data class ParteTag(val tag: Tag?, val centavos: Long, val cantidad: Int, val fraccion: Float)

/** [hastaElMismoDia]: el mes en curso se compara solo con los mismos días del mes anterior. */
data class Comparacion(val mesAnterior: YearMonth, val centavos: Long, val hastaElMismoDia: Boolean)

data class Resumen(
    val total: Long,
    val cantidad: Int,
    val partes: List<ParteTag>,
    val comparacion: Comparacion?,
)

fun List<Gasto>.delMes(mes: YearMonth?): List<Gasto> =
    if (mes == null) this else filter { YearMonth.from(it.fecha) == mes }

/** Resume un mes, o todo lo registrado si [mes] es nulo. Los tags van de mayor a menor gasto. */
fun resumir(gastos: List<Gasto>, tags: List<Tag>, mes: YearMonth?, hoy: LocalDate): Resumen {
    val delPeriodo = gastos.delMes(mes)
    val total = delPeriodo.sumOf { it.centavos }
    val porId = tags.associateBy { it.id }
    val partes = delPeriodo.groupBy { porId[it.tagId] }
        .map { (tag, lista) ->
            val suma = lista.sumOf { it.centavos }
            ParteTag(tag, suma, lista.size, if (total == 0L) 0f else (suma.toDouble() / total).toFloat())
        }
        .sortedByDescending { it.centavos }
    return Resumen(total, delPeriodo.size, partes, mes?.let { comparar(gastos, it, hoy) })
}

private fun comparar(gastos: List<Gasto>, mes: YearMonth, hoy: LocalDate): Comparacion? {
    val anterior = mes.minusMonths(1)
    val previos = gastos.delMes(anterior)
    if (previos.isEmpty()) return null
    val enCurso = mes == YearMonth.from(hoy)
    val comparables = if (enCurso) previos.filter { it.fecha.dayOfMonth <= hoy.dayOfMonth } else previos
    return Comparacion(anterior, comparables.sumOf { it.centavos }, enCurso)
}
