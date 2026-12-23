package com.fotogasto.app.datos

import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/**
 * Lo que la persona va tecleando. Se guarda "crudo": solo dígitos y como mucho una coma
 * decimal ("12500,5"), sin importar el idioma del teléfono.
 */
object EntradaMonto {
    private const val MAX_ENTEROS = 10
    const val COMA = ','

    fun agregar(crudo: String, tecla: String): String = tecla.fold(crudo) { actual, c -> agregar(actual, c) }

    private fun agregar(crudo: String, c: Char): String {
        val coma = crudo.indexOf(COMA)
        return when {
            c == COMA -> if (coma >= 0) crudo else crudo.ifEmpty { "0" } + COMA
            coma >= 0 -> if (crudo.length - coma <= 2) crudo + c else crudo
            crudo.isEmpty() || crudo == "0" -> if (c == '0') "" else c.toString()
            crudo.length >= MAX_ENTEROS -> crudo
            else -> crudo + c
        }
    }

    fun borrar(crudo: String): String = crudo.dropLast(1).let { if (it == "0") "" else it }

    fun aCentavos(crudo: String): Long {
        val enteros = crudo.substringBefore(COMA).ifEmpty { "0" }.toLong()
        val decimales = crudo.substringAfter(COMA, "").padEnd(2, '0').toLong()
        return enteros * 100 + decimales
    }

    fun desdeCentavos(centavos: Long): String {
        val enteros = (centavos / 100).toString()
        val decimales = centavos % 100
        return if (decimales == 0L) enteros else enteros + COMA + decimales.toString().padStart(2, '0')
    }

    /** Agrega separadores de miles mientras se escribe, respetando la coma aún sin decimales. */
    fun mostrar(crudo: String, locale: Locale): String {
        val simbolos = DecimalFormatSymbols.getInstance(locale)
        val enteros = crudo.substringBefore(COMA).ifEmpty { "0" }
            .reversed().chunked(3).joinToString(simbolos.groupingSeparator.toString()).reversed()
        return if (COMA in crudo) enteros + simbolos.decimalSeparator + crudo.substringAfter(COMA) else enteros
    }
}

/** Símbolo de la moneda del país configurado en el teléfono; "$" si no hay país. */
fun simboloMoneda(locale: Locale): String =
    runCatching { Currency.getInstance(locale).getSymbol(locale) }.getOrNull() ?: "$"

/** "$12.500" o "$12.500,50": los decimales aparecen solo cuando existen. */
fun formatearMonto(centavos: Long, locale: Locale): String {
    val tieneMoneda = runCatching { Currency.getInstance(locale) }.getOrNull() != null
    val formato = if (tieneMoneda) NumberFormat.getCurrencyInstance(locale) else NumberFormat.getInstance(locale)
    val decimales = if (centavos % 100 == 0L) 0 else 2
    formato.maximumFractionDigits = decimales
    formato.minimumFractionDigits = decimales
    val texto = formato.format(centavos.toBigDecimal().movePointLeft(2))
    return if (tieneMoneda) texto else "$$texto"
}
