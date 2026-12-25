package com.fotogasto.app.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fotogasto.app.R
import com.fotogasto.app.datos.EntradaMonto
import com.fotogasto.app.datos.Gasto
import com.fotogasto.app.datos.Hoja
import com.fotogasto.app.datos.Tag
import com.fotogasto.app.datos.simboloMoneda
import java.io.File
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Todo en una sola pantalla: la foto arriba y, siempre a la vista debajo, monto, tag y guardar.
 * Sirve para un gasto nuevo ([gasto] nulo) y para editar uno existente.
 */
@Composable
fun PantallaFormulario(
    gasto: Gasto?,
    captura: File?,
    fotoGuardada: File?,
    tags: List<Tag>,
    hojas: List<Hoja>,
    hojaInicial: Long?,
    nuevoArchivo: () -> File,
    alTenerFoto: (File) -> Unit,
    alElegirDeGaleria: (Uri) -> Unit,
    alCrearTag: (String, (Long) -> Unit) -> Unit,
    alCrearHoja: (String, (Long) -> Unit) -> Unit,
    alGuardar: (Gasto) -> Unit,
    alBorrar: () -> Unit,
    alCerrar: () -> Unit,
) {
    var crudo by rememberSaveable { mutableStateOf(gasto?.let { EntradaMonto.desdeCentavos(it.centavos) }.orEmpty()) }
    var tagId by rememberSaveable { mutableStateOf(gasto?.tagId) }
    var hojaId by rememberSaveable { mutableStateOf(if (gasto != null) gasto.hojaId else hojaInicial) }
    var dia by rememberSaveable { mutableLongStateOf((gasto?.fecha ?: LocalDate.now()).toEpochDay()) }
    var nota by rememberSaveable { mutableStateOf(gasto?.nota.orEmpty()) }

    var creandoTag by rememberSaveable { mutableStateOf(false) }
    var creandoHoja by rememberSaveable { mutableStateOf(false) }
    var eligiendoFecha by rememberSaveable { mutableStateOf(false) }
    var escribiendoNota by rememberSaveable { mutableStateOf(false) }
    var viendoFoto by rememberSaveable { mutableStateOf(false) }
    var confirmandoSalida by rememberSaveable { mutableStateOf(false) }
    var confirmandoBorrado by rememberSaveable { mutableStateOf(false) }

    val foto = captura ?: fotoGuardada
    val centavos = EntradaMonto.aCentavos(crudo)
    val fecha = LocalDate.ofEpochDay(dia)
    val editado = Gasto(gasto?.id ?: 0L, centavos, fecha, tagId, nota, gasto?.foto, hojaId)
    val hayCambios = captura != null || if (gasto == null) crudo.isNotEmpty() || nota.isNotEmpty() else editado != gasto
    val salir = { if (hayCambios) confirmandoSalida = true else alCerrar() }
    BackHandler { salir() }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Box(Modifier.fillMaxWidth().weight(1f)) {
                ZonaFoto(
                    foto, empezarConCamara = gasto == null, nuevoArchivo, alTenerFoto, alElegirDeGaleria,
                    alAmpliar = { viendoFoto = true }, Modifier.fillMaxSize(),
                )
                CompositionLocalProvider(LocalContentColor provides Color.White) {
                    val fondo = Modifier.padding(8.dp).background(Color.Black.copy(alpha = 0.55f), CircleShape)
                    BotonIcono(R.drawable.ic_cerrar, stringResource(R.string.cerrar), fondo, alTocar = salir)
                    if (gasto != null) {
                        BotonIcono(R.drawable.ic_borrar, stringResource(R.string.borrar_gasto), fondo.align(Alignment.TopEnd)) {
                            confirmandoBorrado = true
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.cuanto_fue), color = MaterialTheme.colorScheme.onSurfaceVariant)
                val moneda = localeMoneda()
                BasicText(
                    simboloMoneda(moneda) + EntradaMonto.mostrar(crudo, moneda),
                    Modifier.weight(1f).padding(start = 12.dp),
                    style = MaterialTheme.typography.displayMedium.cifras().copy(
                        color = if (centavos > 0) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline,
                        textAlign = TextAlign.End,
                    ),
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 18.sp, maxFontSize = 40.sp),
                )
            }
            FilaChips {
                items(tags, key = { it.id }) { tag ->
                    FilterChip(
                        selected = tag.id == tagId,
                        onClick = { tagId = if (tag.id == tagId) null else tag.id },
                        label = { Text(tag.nombre) },
                    )
                }
                item {
                    AssistChip(
                        onClick = { creandoTag = true },
                        label = { Text(stringResource(if (tags.isEmpty()) R.string.crear_primer_tag else R.string.nuevo_tag)) },
                        leadingIcon = { Icono(R.drawable.ic_mas, null, Modifier.size(18.dp)) },
                    )
                }
            }
            FilaChips {
                item { ChipHoja(hojas, hojaId, { hojaId = it }) { creandoHoja = true } }
                item { AssistChip({ eligiendoFecha = true }, { Text(fecha.texto()) }) }
                item {
                    AssistChip(
                        onClick = { escribiendoNota = true },
                        label = {
                            Text(
                                nota.ifEmpty { stringResource(R.string.agregar_nota) },
                                Modifier.widthIn(max = 220.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingIcon = { Icono(R.drawable.ic_editar, null, Modifier.size(16.dp)) },
                    )
                }
            }
            Teclado { crudo = it(crudo) }
            Button(
                onClick = { alGuardar(editado) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp).height(52.dp),
                enabled = centavos > 0,
            ) { Text(stringResource(R.string.guardar), style = MaterialTheme.typography.titleMedium) }
        }
    }

    if (creandoTag) DialogoNuevoTag({ creandoTag = false }) { nombre -> alCrearTag(nombre) { tagId = it } }
    if (creandoHoja) DialogoNuevaHoja({ creandoHoja = false }) { nombre -> alCrearHoja(nombre) { hojaId = it } }
    if (eligiendoFecha) DialogoFecha(fecha, { eligiendoFecha = false }) { dia = it.toEpochDay() }
    if (escribiendoNota) {
        DialogoTexto(
            stringResource(R.string.nota), stringResource(R.string.nota), stringResource(R.string.ejemplo_nota),
            stringResource(R.string.aceptar), inicial = nota, maximo = 200, permiteVacio = true,
            alCerrar = { escribiendoNota = false },
        ) { nota = it }
    }
    if (viendoFoto && foto != null) FotoCompleta(foto) { viendoFoto = false }
    if (confirmandoSalida) {
        Confirmar(
            stringResource(R.string.salir_pregunta), stringResource(R.string.salir_detalle), stringResource(R.string.salir),
            { confirmandoSalida = false }, alCerrar,
        )
    }
    if (confirmandoBorrado) {
        Confirmar(
            stringResource(R.string.borrar_gasto_pregunta), stringResource(R.string.borrar_gasto_detalle), stringResource(R.string.borrar),
            { confirmandoBorrado = false }, alBorrar,
        )
    }
}

@Composable
private fun FilaChips(contenido: LazyListScope.() -> Unit) = LazyRow(
    Modifier.fillMaxWidth(),
    contentPadding = PaddingValues(horizontal = 16.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    content = contenido,
)

@Composable
private fun ChipHoja(hojas: List<Hoja>, elegida: Long?, alElegir: (Long?) -> Unit, alCrear: () -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    val mensual = stringResource(R.string.hoja_mensual)
    Box {
        AssistChip(
            onClick = { abierto = true },
            label = { Text(hojas.find { it.id == elegida }?.nombre ?: mensual) },
            leadingIcon = { Icono(R.drawable.ic_planilla, stringResource(R.string.hoja), Modifier.size(16.dp)) },
        )
        DropdownMenu(abierto, { abierto = false }) {
            DropdownMenuItem({ Text(mensual) }, { abierto = false; alElegir(null) })
            hojas.forEach { hoja -> DropdownMenuItem({ Text(hoja.nombre) }, { abierto = false; alElegir(hoja.id) }) }
            HorizontalDivider()
            DropdownMenuItem(
                { Text(stringResource(R.string.nueva_hoja)) },
                { abierto = false; alCrear() },
                leadingIcon = { Icono(R.drawable.ic_mas, null) },
            )
        }
    }
}

/** [alEditar] recibe la transformación que cada tecla aplica al monto. */
@Composable
private fun Teclado(alEditar: ((String) -> String) -> Unit) {
    val coma = DecimalFormatSymbols.getInstance(localeMoneda()).decimalSeparator.toString()
    // En teléfonos bajos las teclas se achican para dejarle lugar a la foto.
    val alto = if (LocalConfiguration.current.screenHeightDp < 640) 40 else 48
    val filas = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("000", "0", coma))
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), Arrangement.spacedBy(6.dp)) {
        Column(Modifier.weight(3f), Arrangement.spacedBy(6.dp)) {
            filas.forEach { fila ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    fila.forEach { tecla ->
                        val valor = if (tecla == coma) EntradaMonto.COMA.toString() else tecla
                        Tecla(Modifier.weight(1f).height(alto.dp), { alEditar { EntradaMonto.agregar(it, valor) } }) {
                            Text(tecla, style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
        }
        Tecla(Modifier.weight(0.8f).height((alto * 4 + 6 * 3).dp), { alEditar(EntradaMonto::borrar) }) {
            Icono(R.drawable.ic_retroceso, stringResource(R.string.borrar_digito))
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
            }) { Text(stringResource(R.string.aceptar)) }
        },
        dismissButton = { TextButton(alCerrar) { Text(stringResource(R.string.cancelar)) } },
    ) { DatePicker(estado) }
}

@Composable
private fun FotoCompleta(foto: File, alCerrar: () -> Unit) {
    Dialog(alCerrar, DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black).clickable(onClickLabel = stringResource(R.string.cerrar), onClick = alCerrar)) {
            FotoGuardada(foto, 1600, stringResource(R.string.foto_del_gasto), Modifier.fillMaxSize(), ContentScale.Fit)
        }
    }
}
