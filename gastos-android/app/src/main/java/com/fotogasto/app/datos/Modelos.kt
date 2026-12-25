package com.fotogasto.app.datos

import java.time.LocalDate

data class Tag(val id: Long, val nombre: String)

/** Separa los gastos de una ocasión (un viaje, un fin de semana) de los de todos los días. */
data class Hoja(val id: Long, val nombre: String)

/**
 * El monto se guarda en centavos (entero) para que las sumas sean exactas.
 * [hojaId] nulo = la hoja mensual, que siempre existe.
 * [foto] es el nombre del archivo dentro del almacenamiento privado de la app.
 */
data class Gasto(
    val id: Long,
    val centavos: Long,
    val fecha: LocalDate,
    val tagId: Long?,
    val nota: String,
    val foto: String?,
    val hojaId: Long? = null,
)
