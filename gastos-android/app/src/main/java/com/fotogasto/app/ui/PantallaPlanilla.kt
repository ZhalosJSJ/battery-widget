package com.fotogasto.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fotogasto.app.Datos
import com.fotogasto.app.R
import com.fotogasto.app.datos.Gasto
import com.fotogasto.app.datos.delMes
import java.io.File
import java.time.YearMonth

private val AnchoFoto = 60.dp
private val AnchoFecha = 84.dp
private val AnchoMonto = 112.dp
private val AnchoTag = 112.dp
private val AnchoNota = 200.dp

@Composable
fun PantallaPlanilla(
    datos: Datos,
    mes: YearMonth?,
    alCambiarMes: (YearMonth?) -> Unit,
    filtroTag: Long,
    alFiltrar: (Long) -> Unit,
    archivoFoto: (String) -> File,
    alAbrir: (Gasto) -> Unit,
) {
    val nombres = remember(datos.tags) { datos.tags.associate { it.id to it.nombre } }
    val visibles = remember(datos, mes, filtroTag) {
        datos.gastos.delMes(mes).filter {
            when (filtroTag) {
                TODOS_LOS_TAGS -> true
                SOLO_SIN_TAG -> it.tagId == null
                else -> it.tagId == filtroTag
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        SelectorPeriodo(mes, alCambiarMes)
        if (datos.tags.isNotEmpty()) {
            val opciones = listOf(TODOS_LOS_TAGS to stringResource(R.string.todos)) + datos.tags.map { it.id to it.nombre } +
                (SOLO_SIN_TAG to stringResource(R.string.sin_tag))
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(opciones, key = { it.first }) { (id, nombre) ->
                    FilterChip(filtroTag == id, { alFiltrar(id) }, { Text(nombre) })
                }
            }
        }
        if (visibles.isEmpty()) {
            Text(
                stringResource(if (datos.gastos.isEmpty()) R.string.planilla_vacia else R.string.filtro_vacio),
                Modifier.padding(16.dp),
            )
            return@Column
        }
        // Arriba y no al pie, donde lo taparía el botón flotante.
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(
                "${stringResource(R.string.total)} · ${cuantosGastos(visibles.size)}",
                Modifier.weight(1f),
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                monto(visibles.sumOf { it.centavos }),
                style = MaterialTheme.typography.bodyLarge.cifras(),
                fontWeight = FontWeight.SemiBold,
            )
        }
        Column(Modifier.weight(1f).horizontalScroll(rememberScrollState())) {
            Encabezado()
            LazyColumn(Modifier.weight(1f).width(AnchoFoto + AnchoFecha + AnchoMonto + AnchoTag + AnchoNota)) {
                items(visibles, key = { it.id }) { gasto ->
                    FilaGasto(gasto, nombres[gasto.tagId] ?: stringResource(R.string.sin_tag), archivoFoto) { alAbrir(gasto) }
                }
                // Espacio para que el botón flotante no tape la última fila.
                item { Box(Modifier.height(80.dp)) }
            }
        }
    }
}

@Composable
private fun Encabezado() {
    Row(Modifier.padding(top = 4.dp).background(MaterialTheme.colorScheme.primary)) {
        val columnas = listOf(
            R.string.foto to AnchoFoto, R.string.fecha to AnchoFecha, R.string.monto to AnchoMonto,
            R.string.tag to AnchoTag, R.string.nota to AnchoNota,
        )
        columnas.forEach { (titulo, ancho) ->
            Text(
                stringResource(titulo),
                Modifier.width(ancho).padding(horizontal = 8.dp, vertical = 8.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.labelLarge,
                textAlign = if (titulo == R.string.monto) TextAlign.End else TextAlign.Start,
            )
        }
    }
}

@Composable
private fun FilaGasto(gasto: Gasto, tag: String, archivoFoto: (String) -> File, alTocar: () -> Unit) {
    Column(Modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest).clickable(onClickLabel = stringResource(R.string.editar), onClick = alTocar)) {
        Row(Modifier.height(IntrinsicSize.Min).heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(AnchoFoto), Alignment.Center) {
                gasto.foto?.let {
                    FotoGuardada(archivoFoto(it), 160, stringResource(R.string.foto_del_gasto), Modifier.size(48.dp).clip(RoundedCornerShape(4.dp)))
                }
            }
            Celda(gasto.fecha.corto(), AnchoFecha)
            Celda(monto(gasto.centavos), AnchoMonto, TextAlign.End, FontWeight.SemiBold)
            Celda(tag, AnchoTag)
            Celda(gasto.nota, AnchoNota)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun Celda(texto: String, ancho: Dp, alinear: TextAlign = TextAlign.Start, peso: FontWeight? = null) {
    Row(Modifier.width(ancho).fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(
            texto,
            Modifier.weight(1f).padding(horizontal = 8.dp),
            style = MaterialTheme.typography.bodyMedium.cifras(),
            textAlign = alinear,
            fontWeight = peso,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
