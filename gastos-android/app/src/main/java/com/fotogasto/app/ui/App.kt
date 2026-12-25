package com.fotogasto.app.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fotogasto.app.GastosViewModel
import com.fotogasto.app.Preferencias
import com.fotogasto.app.R
import java.io.File
import java.time.YearMonth
import kotlinx.coroutines.flow.collectLatest

private enum class Seccion(val titulo: Int, val icono: Int) {
    RESUMEN(R.string.resumen, R.drawable.ic_resumen),
    PLANILLA(R.string.planilla, R.drawable.ic_planilla),
    AJUSTES(R.string.ajustes, R.drawable.ic_ajustes),
}

/** Filtro de la planilla: además de un id de tag, estos dos valores especiales. */
const val TODOS_LOS_TAGS = -1L
const val SOLO_SIN_TAG = -2L

@Composable
fun App(vm: GastosViewModel) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val datos by vm.datos.collectAsStateWithLifecycle()
    val hojaId by vm.hoja.collectAsStateWithLifecycle()
    val recibida by vm.recibida.collectAsStateWithLifecycle()
    val hoja = datos.hojas.find { it.id == hojaId }
    val avisos = remember { SnackbarHostState() }
    LaunchedEffect(context) { vm.mensajes.collectLatest { avisos.showSnackbar(context.getString(it)) } }

    var formulario by rememberSaveable { mutableStateOf(false) }
    var editandoId by rememberSaveable { mutableLongStateOf(0L) }
    var captura by rememberSaveable { mutableStateOf<File?>(null) }
    var seccion by rememberSaveable { mutableIntStateOf(0) }
    // Un viaje puede cruzar dos meses: esas hojas se abren mostrando todo.
    var mes by rememberSaveable { mutableStateOf(if (hojaId == null) YearMonth.now() else null) }
    var filtroTag by rememberSaveable { mutableLongStateOf(TODOS_LOS_TAGS) }
    var enviando by rememberSaveable { mutableStateOf(false) }

    fun usarFoto(nueva: File?) {
        captura?.delete()
        captura = nueva
    }

    fun abrirHoja(id: Long?) {
        vm.abrirHoja(id)
        mes = if (id == null) YearMonth.now() else null
        filtroTag = TODOS_LOS_TAGS
    }

    // Una imagen compartida va al gasto que se esté escribiendo o, si no hay, abre uno nuevo.
    LaunchedEffect(recibida) {
        recibida?.let {
            if (!formulario) editandoId = 0L
            usarFoto(it)
            formulario = true
            vm.recibidaAtendida()
        }
    }

    if (datos.cargando) return
    if (formulario) {
        val gasto = datos.gastos.find { it.id == editandoId }
        val cerrar = { usarFoto(null); formulario = false }
        PantallaFormulario(
            gasto = gasto,
            captura = captura,
            fotoGuardada = gasto?.foto?.let(vm.fotos::archivo),
            tags = datos.tags,
            hojas = datos.hojas,
            hojaInicial = hoja?.id,
            nuevoArchivo = vm.fotos::nuevaCaptura,
            alTenerFoto = ::usarFoto,
            alElegirDeGaleria = { uri -> vm.importar(uri) { if (formulario) usarFoto(it) else it.delete() } },
            alCrearTag = vm::crearTag,
            alCrearHoja = vm::crearHoja,
            alGuardar = {
                vm.guardar(it, captura)
                captura = null // desde aquí el archivo es del ViewModel
                if (it.hojaId != hoja?.id) abrirHoja(it.hojaId)
                formulario = false
            },
            alBorrar = { gasto?.let(vm::borrar); cerrar() },
            alCerrar = cerrar,
        )
        return
    }

    BackHandler(enabled = seccion != 0) { seccion = 0 }
    Scaffold(
        snackbarHost = { SnackbarHost(avisos) },
        bottomBar = {
            NavigationBar {
                Seccion.entries.forEachIndexed { i, s ->
                    NavigationBarItem(
                        selected = seccion == i,
                        onClick = {
                            if (seccion != i) filtroTag = TODOS_LOS_TAGS
                            seccion = i
                        },
                        icon = { Icono(s.icono, null) },
                        label = { Text(stringResource(s.titulo)) },
                    )
                }
            }
        },
        floatingActionButton = {
            if (seccion != Seccion.AJUSTES.ordinal) {
                ExtendedFloatingActionButton(
                    text = { Text(stringResource(R.string.registrar_gasto)) },
                    // Material oculta el texto a los lectores de pantalla: el nombre va en el ícono.
                    icon = { Icono(R.drawable.ic_camara, stringResource(R.string.registrar_gasto)) },
                    onClick = { editandoId = 0L; formulario = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
    ) { margen ->
        Column(Modifier.padding(margen)) {
            if (seccion == Seccion.AJUSTES.ordinal) {
                PantallaAjustes(
                    datos = datos,
                    idioma = remember { Preferencias(context).idioma },
                    alCambiarIdioma = { Preferencias(context).idioma = it; activity?.recreate() },
                    alCrear = { vm.crearTag(it) },
                    alRenombrar = { tag, nombre -> vm.renombrarTag(tag, nombre) },
                    alBorrar = { vm.borrarTag(it) },
                )
                return@Column
            }
            if (datos.gastos.isEmpty() && datos.hojas.isEmpty() && seccion == Seccion.RESUMEN.ordinal) {
                Bienvenida()
                return@Column
            }
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Seccion.entries[seccion].titulo), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                TextButton({ enviando = true }, enabled = datos.gastos.isNotEmpty()) {
                    Icono(R.drawable.ic_enviar, null, Modifier.size(18.dp))
                    Text(stringResource(R.string.enviar_excel), Modifier.padding(start = 6.dp))
                }
            }
            SelectorHoja(
                datos.hojas, hoja, ::abrirHoja,
                alCrear = { vm.crearHoja(it, ::abrirHoja) },
                alRenombrar = { h, nombre -> vm.renombrarHoja(h, nombre) },
                alBorrar = { vm.borrarHoja(it); abrirHoja(null) },
            )
            val deLaHoja = remember(datos, hoja) { datos.copy(gastos = datos.gastos.filter { it.hojaId == hoja?.id }) }
            if (seccion == Seccion.RESUMEN.ordinal) {
                PantallaResumen(deLaHoja, mes, { mes = it }) { tag ->
                    filtroTag = tag?.id ?: SOLO_SIN_TAG
                    seccion = Seccion.PLANILLA.ordinal
                }
            } else {
                PantallaPlanilla(
                    datos = deLaHoja,
                    mes = mes,
                    alCambiarMes = { mes = it },
                    filtroTag = filtroTag,
                    alFiltrar = { filtroTag = it },
                    archivoFoto = vm.fotos::archivo,
                    alAbrir = { editandoId = it.id; formulario = true },
                )
            }
        }
    }
    if (enviando) {
        DialogoExcel(
            datos, hoja,
            alEnviar = { hojas, textos -> vm.prepararEnvio(hojas, textos) { abrirEnvio(context, it) } },
            alGuardar = { uri, hojas, textos -> vm.guardarExcel(uri, hojas, textos) },
            alCerrar = { enviando = false },
        )
    }
}
