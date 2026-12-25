package com.fotogasto.app.ui

import android.content.res.Resources
import android.graphics.Bitmap
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fotogasto.app.R
import com.fotogasto.app.datos.Fotos
import com.fotogasto.app.datos.Hoja
import com.fotogasto.app.datos.formatearMonto
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Idioma de la app: define textos y fechas. */
@Composable
fun idiomaActual(): Locale = LocalConfiguration.current.locales[0]

/** Idioma y país del teléfono: definen la moneda y sus separadores aunque la app esté en otro idioma. */
fun localeMoneda(): Locale = Resources.getSystem().configuration.locales[0]

@Composable
fun YearMonth.texto(): String = format(DateTimeFormatter.ofPattern("LLLL yyyy", idiomaActual())).replaceFirstChar { it.uppercase() }

@Composable
fun YearMonth.soloMes(): String = format(DateTimeFormatter.ofPattern("LLLL", idiomaActual()))

@Composable
fun LocalDate.texto(): String =
    if (this == LocalDate.now()) stringResource(R.string.hoy)
    else format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(idiomaActual()))

@Composable
fun LocalDate.corto(): String = format(DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT).withLocale(idiomaActual()))

@Composable
fun cuantosGastos(n: Int): String = pluralStringResource(R.plurals.n_gastos, n, n)

fun monto(centavos: Long): String = formatearMonto(centavos, localeMoneda())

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
                stringResource(R.string.todo_hasta_hoy),
                Modifier.weight(1f).padding(start = 12.dp, top = 12.dp, bottom = 12.dp),
                style = MaterialTheme.typography.titleMedium,
            )
            TextButton({ alCambiar(actual) }) { Text(stringResource(R.string.ver_por_mes)) }
        } else {
            BotonIcono(R.drawable.ic_anterior, stringResource(R.string.mes_anterior)) { alCambiar(mes.minusMonths(1)) }
            Text(mes.texto(), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            BotonIcono(R.drawable.ic_siguiente, stringResource(R.string.mes_siguiente), activo = mes < actual) { alCambiar(mes.plusMonths(1)) }
            Box(Modifier.weight(1f))
            TextButton({ alCambiar(null) }) { Text(stringResource(R.string.ver_todo)) }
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
        dismissButton = { TextButton(alCerrar) { Text(stringResource(R.string.cancelar)) } },
    )
}

@Composable
fun DialogoTexto(
    titulo: String,
    etiqueta: String,
    ejemplo: String,
    accion: String,
    inicial: String = "",
    maximo: Int = 30,
    permiteVacio: Boolean = false,
    alBorrar: (() -> Unit)? = null,
    alCerrar: () -> Unit,
    alAceptar: (String) -> Unit,
) {
    var texto by rememberSaveable { mutableStateOf(inicial) }
    val foco = remember { FocusRequester() }
    val valido = permiteVacio || texto.isNotBlank()
    val aceptar = { if (valido) { alCerrar(); alAceptar(texto.trim()) } }
    LaunchedEffect(Unit) { foco.requestFocus() }
    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text(titulo) },
        text = {
            Column {
                OutlinedTextField(
                    value = texto,
                    onValueChange = { texto = it.take(maximo) },
                    modifier = Modifier.focusRequester(foco),
                    label = { Text(etiqueta) },
                    placeholder = { Text(ejemplo) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { aceptar() }),
                )
                if (alBorrar != null) {
                    TextButton({ alCerrar(); alBorrar() }, Modifier.padding(top = 8.dp)) {
                        Text(stringResource(R.string.borrar_hoja), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = { TextButton(aceptar, enabled = valido) { Text(accion) } },
        dismissButton = { TextButton(alCerrar) { Text(stringResource(R.string.cancelar)) } },
    )
}

@Composable
fun DialogoNuevoTag(alCerrar: () -> Unit, alCrear: (String) -> Unit) = DialogoTexto(
    stringResource(R.string.nuevo_tag), stringResource(R.string.nombre), stringResource(R.string.ejemplo_tag),
    stringResource(R.string.crear), alCerrar = alCerrar, alAceptar = alCrear,
)

@Composable
fun DialogoNuevaHoja(alCerrar: () -> Unit, alCrear: (String) -> Unit) = DialogoTexto(
    stringResource(R.string.nueva_hoja), stringResource(R.string.nombre), stringResource(R.string.ejemplo_hoja),
    stringResource(R.string.crear), alCerrar = alCerrar, alAceptar = alCrear,
)

/** Pestañas de hojas, como las de Excel. Tocar la hoja abierta permite renombrarla o borrarla. */
@Composable
fun SelectorHoja(
    hojas: List<Hoja>,
    abierta: Hoja?,
    alAbrir: (Long?) -> Unit,
    alCrear: (String) -> Unit,
    alRenombrar: (Hoja, String) -> Unit,
    alBorrar: (Hoja) -> Unit,
) {
    var creando by rememberSaveable { mutableStateOf(false) }
    var editando by rememberSaveable { mutableStateOf(false) }
    var borrando by rememberSaveable { mutableStateOf(false) }
    LazyRow(
        Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { FilterChip(abierta == null, { alAbrir(null) }, { Text(stringResource(R.string.hoja_mensual)) }) }
        items(hojas, key = { it.id }) { hoja ->
            val activa = hoja.id == abierta?.id
            FilterChip(
                selected = activa,
                onClick = { if (activa) editando = true else alAbrir(hoja.id) },
                label = { Text(hoja.nombre) },
                trailingIcon = if (!activa) null else {
                    { Icono(R.drawable.ic_editar, stringResource(R.string.editar_hoja), Modifier.size(16.dp)) }
                },
            )
        }
        item {
            AssistChip(
                onClick = { creando = true },
                label = { Text(stringResource(R.string.nueva_hoja)) },
                leadingIcon = { Icono(R.drawable.ic_mas, null, Modifier.size(18.dp)) },
            )
        }
    }
    if (creando) DialogoNuevaHoja({ creando = false }, alCrear)
    if (abierta == null) return
    if (editando) {
        DialogoTexto(
            stringResource(R.string.editar_hoja), stringResource(R.string.nombre), stringResource(R.string.ejemplo_hoja),
            stringResource(R.string.guardar), inicial = abierta.nombre, alBorrar = { borrando = true },
            alCerrar = { editando = false },
        ) { alRenombrar(abierta, it) }
    }
    if (borrando) {
        Confirmar(
            stringResource(R.string.borrar_pregunta, abierta.nombre), stringResource(R.string.borrar_hoja_detalle),
            stringResource(R.string.borrar), { borrando = false },
        ) { alBorrar(abierta) }
    }
}
