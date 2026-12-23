package com.fotogasto.app.ui

import android.graphics.Bitmap
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fotogasto.app.R
import com.fotogasto.app.datos.Fotos
import com.fotogasto.app.datos.formatearMonto
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val Espanol = Locale.forLanguageTag("es")
private val FormatoMes = DateTimeFormatter.ofPattern("MMMM yyyy", Espanol)
private val FormatoDia = DateTimeFormatter.ofPattern("d MMM yyyy", Espanol)
private val FormatoCorto = DateTimeFormatter.ofPattern("dd/MM/yy")

fun YearMonth.texto(): String = format(FormatoMes).replaceFirstChar { it.uppercase() }
fun YearMonth.soloMes(): String = format(DateTimeFormatter.ofPattern("MMMM", Espanol))
fun LocalDate.texto(): String = if (this == LocalDate.now()) "Hoy" else format(FormatoDia)
fun LocalDate.corto(): String = format(FormatoCorto)

/** País del teléfono: define moneda y separadores. */
@Composable
fun paisActual(): Locale = LocalConfiguration.current.locales[0]

@Composable
fun monto(centavos: Long): String = formatearMonto(centavos, paisActual())

@Composable
fun Icono(@DrawableRes id: Int, descripcion: String?, modifier: Modifier = Modifier) =
    Icon(painterResource(id), descripcion, modifier)

@Composable
fun BotonIcono(@DrawableRes id: Int, descripcion: String, modifier: Modifier = Modifier, activo: Boolean = true, alTocar: () -> Unit) =
    IconButton(alTocar, modifier, enabled = activo) { Icono(id, descripcion) }

private val miniaturas = object : LruCache<String, Bitmap>(24 * 1024) {
    override fun sizeOf(key: String, value: Bitmap) = value.byteCount / 1024
}

@Composable
fun FotoGuardada(
    archivo: File,
    ladoMaximo: Int,
    descripcion: String?,
    modifier: Modifier = Modifier,
    escala: ContentScale = ContentScale.Crop,
) {
    val clave = "${archivo.path}@$ladoMaximo"
    val bitmap by produceState(miniaturas[clave], clave) {
        value = miniaturas[clave] ?: withContext(Dispatchers.IO) {
            runCatching { Fotos.decodificar(archivo, ladoMaximo) }.getOrNull()
        }?.also { miniaturas.put(clave, it) }
    }
    val fondo = if (escala == ContentScale.Crop) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent
    Box(modifier.background(fondo)) {
        bitmap?.let { Image(it.asImageBitmap(), descripcion, Modifier.matchParentSize(), contentScale = escala) }
    }
}

/** ‹ Diciembre 2026 ›, más un botón para ver todo el historial. [mes] nulo = todo. */
@Composable
fun SelectorPeriodo(mes: YearMonth?, alCambiar: (YearMonth?) -> Unit) {
    val actual = YearMonth.now()
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (mes == null) {
            Text(
                "Todo hasta hoy",
                Modifier.weight(1f).padding(start = 12.dp, top = 12.dp, bottom = 12.dp),
                style = MaterialTheme.typography.titleMedium,
            )
            TextButton({ alCambiar(actual) }) { Text("Ver por mes") }
        } else {
            BotonIcono(R.drawable.ic_anterior, "Mes anterior") { alCambiar(mes.minusMonths(1)) }
            Text(mes.texto(), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            BotonIcono(R.drawable.ic_siguiente, "Mes siguiente", activo = mes < actual) { alCambiar(mes.plusMonths(1)) }
            Box(Modifier.weight(1f))
            TextButton({ alCambiar(null) }) { Text("Ver todo") }
        }
    }
}

@Composable
fun Confirmar(titulo: String, detalle: String, accion: String, alCerrar: () -> Unit, alConfirmar: () -> Unit) {
    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text(titulo) },
        text = { Text(detalle) },
        confirmButton = { TextButton({ alCerrar(); alConfirmar() }) { Text(accion) } },
        dismissButton = { TextButton(alCerrar) { Text("Cancelar") } },
    )
}

@Composable
fun DialogoTag(titulo: String, inicial: String = "", accion: String, alCerrar: () -> Unit, alAceptar: (String) -> Unit) {
    var nombre by rememberSaveable { mutableStateOf(inicial) }
    val foco = remember { FocusRequester() }
    val aceptar = { if (nombre.isNotBlank()) { alCerrar(); alAceptar(nombre) } }
    LaunchedEffect(Unit) { foco.requestFocus() }
    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text(titulo) },
        text = {
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it.take(30) },
                modifier = Modifier.focusRequester(foco),
                label = { Text("Nombre") },
                placeholder = { Text("Comida, transporte…") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { aceptar() }),
            )
        },
        confirmButton = { TextButton(aceptar, enabled = nombre.isNotBlank()) { Text(accion) } },
        dismissButton = { TextButton(alCerrar) { Text("Cancelar") } },
    )
}
