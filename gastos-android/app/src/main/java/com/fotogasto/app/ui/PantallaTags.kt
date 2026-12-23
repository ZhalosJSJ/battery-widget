package com.fotogasto.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.unit.dp
import com.fotogasto.app.Datos
import com.fotogasto.app.R
import com.fotogasto.app.datos.Tag

@Composable
fun PantallaTags(datos: Datos, alCrear: (String) -> Unit, alRenombrar: (Tag, String) -> Unit, alBorrar: (Tag) -> Unit) {
    var creando by remember { mutableStateOf(false) }
    var renombrando by remember { mutableStateOf<Tag?>(null) }
    var borrando by remember { mutableStateOf<Tag?>(null) }
    val usos = remember(datos) { datos.gastos.groupingBy { it.tagId }.eachCount() }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Tags", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                TextButton({ creando = true }) {
                    Icono(R.drawable.ic_mas, null, Modifier.size(18.dp))
                    Text("Nuevo tag", Modifier.padding(start = 6.dp))
                }
            }
        }
        if (datos.tags.isEmpty()) {
            item { Text("Crea tags como Comida, Transporte o Salidas para separar tus gastos.", Modifier.padding(16.dp)) }
        }
        items(datos.tags, key = { it.id }) { tag ->
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tag.nombre, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        cuantos(usos[tag.id] ?: 0),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                BotonIcono(R.drawable.ic_editar, "Renombrar ${tag.nombre}") { renombrando = tag }
                BotonIcono(R.drawable.ic_borrar, "Borrar ${tag.nombre}") { borrando = tag }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }

    if (creando) DialogoTag("Nuevo tag", accion = "Crear", alCerrar = { creando = false }, alAceptar = alCrear)
    renombrando?.let { tag ->
        DialogoTag("Renombrar tag", tag.nombre, "Guardar", { renombrando = null }) { alRenombrar(tag, it) }
    }
    borrando?.let { tag ->
        val n = usos[tag.id] ?: 0
        val detalle = if (n == 0) "No tiene gastos." else "Sus gastos no se borran (${cuantos(n)}): pasan a “Sin tag”."
        Confirmar("¿Borrar “${tag.nombre}”?", detalle, "Borrar", { borrando = null }) { alBorrar(tag) }
    }
}

private fun cuantos(n: Int) = if (n == 1) "1 gasto" else "$n gastos"
