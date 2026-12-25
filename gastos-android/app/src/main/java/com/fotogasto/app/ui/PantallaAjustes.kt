package com.fotogasto.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fotogasto.app.Datos
import com.fotogasto.app.Idioma
import com.fotogasto.app.R
import com.fotogasto.app.datos.Tag

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PantallaAjustes(
    datos: Datos,
    idioma: String?,
    alCambiarIdioma: (String?) -> Unit,
    alCrear: (String) -> Unit,
    alRenombrar: (Tag, String) -> Unit,
    alBorrar: (Tag) -> Unit,
) {
    var creando by remember { mutableStateOf(false) }
    var renombrando by remember { mutableStateOf<Tag?>(null) }
    var borrando by remember { mutableStateOf<Tag?>(null) }
    val usos = remember(datos) { datos.gastos.groupingBy { it.tagId }.eachCount() }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
        item {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(stringResource(R.string.idioma), style = MaterialTheme.typography.titleLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(idioma == null, { alCambiarIdioma(null) }, { Text(stringResource(R.string.idioma_telefono)) })
                    Idioma.entries.forEach {
                        FilterChip(idioma == it.codigo, { alCambiarIdioma(it.codigo) }, { Text(it.nombre) })
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.tags), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                TextButton({ creando = true }) {
                    Icono(R.drawable.ic_mas, null, Modifier.size(18.dp))
                    Text(stringResource(R.string.nuevo_tag), Modifier.padding(start = 6.dp))
                }
            }
        }
        if (datos.tags.isEmpty()) {
            item { Text(stringResource(R.string.tags_vacio), Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) }
        }
        items(datos.tags, key = { it.id }) { tag ->
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tag.nombre, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        cuantosGastos(usos[tag.id] ?: 0),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                BotonIcono(R.drawable.ic_editar, stringResource(R.string.renombrar_x, tag.nombre)) { renombrando = tag }
                BotonIcono(R.drawable.ic_borrar, stringResource(R.string.borrar_x, tag.nombre)) { borrando = tag }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        item {
            Text(
                stringResource(R.string.privacidad),
                Modifier.padding(horizontal = 16.dp, vertical = 24.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (creando) DialogoNuevoTag({ creando = false }, alCrear)
    renombrando?.let { tag ->
        DialogoTexto(
            stringResource(R.string.renombrar_tag), stringResource(R.string.nombre), stringResource(R.string.ejemplo_tag),
            stringResource(R.string.guardar), inicial = tag.nombre, alCerrar = { renombrando = null },
        ) { alRenombrar(tag, it) }
    }
    borrando?.let { tag ->
        Confirmar(
            stringResource(R.string.borrar_pregunta, tag.nombre), stringResource(R.string.borrar_tag_detalle),
            stringResource(R.string.borrar), { borrando = null },
        ) { alBorrar(tag) }
    }
}
