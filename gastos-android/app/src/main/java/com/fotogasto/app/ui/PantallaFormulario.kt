package com.fotogasto.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fotogasto.app.R
import com.fotogasto.app.datos.EntradaMonto
import com.fotogasto.app.datos.Gasto
import com.fotogasto.app.datos.Tag
import com.fotogasto.app.datos.simboloMoneda
import java.io.File
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Monto, tag y listo. Sirve para un gasto nuevo ([gasto] nulo) y para editar uno existente. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PantallaFormulario(
    gasto: Gasto?,
    foto: File?,
    tags: List<Tag>,
    alCrearTag: (String, (Long) -> Unit) -> Unit,
    alGuardar: (Gasto) -> Unit,
    alBorrar: () -> Unit,
    alCerrar: () -> Unit,
) {
    var crudo by rememberSaveable { mutableStateOf(gasto?.let { EntradaMonto.desdeCentavos(it.centavos) }.orEmpty()) }
    var tagId by rememberSaveable { mutableStateOf(gasto?.tagId) }
    var dia by rememberSaveable { mutableLongStateOf((gasto?.fecha ?: LocalDate.now()).toEpochDay()) }
    var nota by rememberSaveable { mutableStateOf(gasto?.nota.orEmpty()) }

    var creandoTag by rememberSaveable { mutableStateOf(false) }
    var eligiendoFecha by rememberSaveable { mutableStateOf(false) }
    var viendoFoto by rememberSaveable { mutableStateOf(false) }
    var confirmandoSalida by rememberSaveable { mutableStateOf(false) }
    var confirmandoBorrado by rememberSaveable { mutableStateOf(false) }

    val centavos = EntradaMonto.aCentavos(crudo)
    val fecha = LocalDate.ofEpochDay(dia)
    val editado = Gasto(gasto?.id ?: 0L, centavos, fecha, tagId, nota.trim(), gasto?.foto)
    val hayCambios = if (gasto == null) foto != null || crudo.isNotEmpty() || nota.isNotBlank() else editado != gasto
    val salir = { if (hayCambios) confirmandoSalida = true else alCerrar() }
    val foco = LocalFocusManager.current
    BackHandler { salir() }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                BotonIcono(R.drawable.ic_cerrar, "Cerrar", alTocar = salir)
                Text(
                    if (gasto == null) "Nuevo gasto" else "Editar gasto",
                    Modifier.weight(1f).padding(start = 4.dp),
                    style = MaterialTheme.typography.titleLarge,
                )
                if (gasto != null) BotonIcono(R.drawable.ic_borrar, "Borrar gasto") { confirmandoBorrado = true }
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                Arrangement.spacedBy(12.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (foto != null) {
                        FotoGuardada(
                            foto, 400, "Foto del gasto, tocar para ampliar",
                            Modifier.size(width = 84.dp, height = 104.dp).clip(RoundedCornerShape(8.dp)).clickable { viendoFoto = true },
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text("¿Cuánto fue?", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val pais = paisActual()
                        BasicText(
                            simboloMoneda(pais) + EntradaMonto.mostrar(crudo, pais),
                            style = MaterialTheme.typography.displayMedium.cifras().copy(
                                color = if (centavos > 0) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline,
                            ),
                            maxLines = 1,
                            autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = 44.sp),
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    tags.forEach { tag ->
                        FilterChip(
                            selected = tag.id == tagId,
                            onClick = { tagId = if (tag.id == tagId) null else tag.id },
                            label = { Text(tag.nombre) },
                        )
                    }
                    AssistChip(
                        onClick = { creandoTag = true },
                        label = { Text(if (tags.isEmpty()) "Crear tu primer tag" else "Nuevo tag") },
                        leadingIcon = { Icono(R.drawable.ic_mas, null, Modifier.size(18.dp)) },
                    )
                }
                OutlinedTextField(
                    value = nota,
                    onValueChange = { nota = it.take(200) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Nota (opcional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { foco.clearFocus() }),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Fecha", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton({ eligiendoFecha = true }) { Text(fecha.texto()) }
                }
            }
            // Mientras se escribe la nota, el teclado del sistema ocupa el lugar del numérico.
            if (!WindowInsets.isImeVisible) Teclado { crudo = it(crudo) }
            Button(
                onClick = { alGuardar(editado) },
                modifier = Modifier.fillMaxWidth().padding(16.dp).height(56.dp),
                enabled = centavos > 0,
            ) { Text("Guardar", style = MaterialTheme.typography.titleMedium) }
        }
    }

    if (creandoTag) DialogoTag("Nuevo tag", accion = "Crear", alCerrar = { creandoTag = false }) { nombre -> alCrearTag(nombre) { tagId = it } }
    if (eligiendoFecha) DialogoFecha(fecha, { eligiendoFecha = false }) { dia = it.toEpochDay() }
    if (viendoFoto && foto != null) FotoCompleta(foto) { viendoFoto = false }
    if (confirmandoSalida) {
        Confirmar("¿Salir sin guardar?", "Se perderá lo que ingresaste.", "Salir", { confirmandoSalida = false }, alCerrar)
    }
    if (confirmandoBorrado) {
        Confirmar("¿Borrar este gasto?", "También se borra su foto. No se puede deshacer.", "Borrar", { confirmandoBorrado = false }, alBorrar)
    }
}

/** [alEditar] recibe la transformación que cada tecla aplica al monto. */
@Composable
private fun Teclado(alEditar: ((String) -> String) -> Unit) {
    val coma = DecimalFormatSymbols.getInstance(paisActual()).decimalSeparator.toString()
    val filas = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("000", "0", coma))
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), Arrangement.spacedBy(6.dp)) {
        Column(Modifier.weight(3f), Arrangement.spacedBy(6.dp)) {
            filas.forEach { fila ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    fila.forEach { tecla ->
                        val valor = if (tecla == coma) EntradaMonto.COMA.toString() else tecla
                        Tecla(Modifier.weight(1f).height(50.dp), { alEditar { EntradaMonto.agregar(it, valor) } }) {
                            Text(tecla, style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
        }
        Tecla(Modifier.weight(0.8f).height((50 * 4 + 6 * 3).dp), { alEditar(EntradaMonto::borrar) }) {
            Icono(R.drawable.ic_retroceso, "Borrar dígito")
        }
    }
}

@Composable
private fun Tecla(modifier: Modifier, alTocar: () -> Unit, contenido: @Composable () -> Unit) {
    Surface(alTocar, modifier, shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Box(contentAlignment = Alignment.Center) { contenido() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DialogoFecha(fecha: LocalDate, alCerrar: () -> Unit, alElegir: (LocalDate) -> Unit) {
    // El selector de Material trabaja con medianoche UTC.
    val estado = rememberDatePickerState(fecha.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
    DatePickerDialog(
        onDismissRequest = alCerrar,
        confirmButton = {
            TextButton({
                estado.selectedDateMillis?.let { alElegir(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                alCerrar()
            }) { Text("Aceptar") }
        },
        dismissButton = { TextButton(alCerrar) { Text("Cancelar") } },
    ) { DatePicker(estado) }
}

@Composable
private fun FotoCompleta(foto: File, alCerrar: () -> Unit) {
    Dialog(alCerrar, DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black).clickable(onClickLabel = "Cerrar", onClick = alCerrar)) {
            FotoGuardada(foto, 1600, "Foto del gasto", Modifier.fillMaxSize(), ContentScale.Fit)
        }
    }
}
