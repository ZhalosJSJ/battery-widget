package com.fotogasto.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fotogasto.app.GastosViewModel
import com.fotogasto.app.R
import java.io.File
import java.time.YearMonth
import kotlinx.coroutines.flow.collectLatest

/** Pantallas que tapan las secciones de abajo. */
private enum class Flujo { NINGUNO, CAMARA, FORMULARIO }

private enum class Seccion(val titulo: String, val icono: Int) {
    RESUMEN("Resumen", R.drawable.ic_resumen),
    PLANILLA("Planilla", R.drawable.ic_planilla),
    TAGS("Tags", R.drawable.ic_tag),
}

/** Filtro de la planilla: además de un id de tag, estos dos valores especiales. */
const val TODOS_LOS_TAGS = -1L
const val SOLO_SIN_TAG = -2L

@Composable
fun App(vm: GastosViewModel = viewModel()) {
    val datos by vm.datos.collectAsStateWithLifecycle()
    val avisos = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { vm.mensajes.collectLatest { avisos.showSnackbar(it) } }

    var flujo by rememberSaveable { mutableStateOf(Flujo.NINGUNO) }
    var seccion by rememberSaveable { mutableIntStateOf(0) }
    var mes by rememberSaveable { mutableStateOf<YearMonth?>(YearMonth.now()) }
    var filtroTag by rememberSaveable { mutableLongStateOf(TODOS_LOS_TAGS) }
    var editandoId by rememberSaveable { mutableLongStateOf(0L) }
    var captura by rememberSaveable { mutableStateOf<File?>(null) }

    fun cerrarFlujo() {
        captura?.delete()
        captura = null
        flujo = Flujo.NINGUNO
    }

    when (flujo) {
        Flujo.CAMARA -> {
            val alTenerFoto = { foto: File? -> captura = foto; editandoId = 0L; flujo = Flujo.FORMULARIO }
            BackHandler { cerrarFlujo() }
            PantallaCamara(
                nuevoArchivo = vm.fotos::nuevaCaptura,
                alSacarFoto = alTenerFoto,
                alElegirDeGaleria = { vm.copiarDeGaleria(it, alTenerFoto) },
                alSeguirSinFoto = { alTenerFoto(null) },
                alCerrar = ::cerrarFlujo,
            )
        }

        Flujo.FORMULARIO -> {
            val gasto = datos.gastos.find { it.id == editandoId }
            // Tras recrear el proceso los datos tardan un instante en volver a cargar.
            if (editandoId != 0L && gasto == null) return
            PantallaFormulario(
                gasto = gasto,
                foto = captura ?: gasto?.foto?.let(vm.fotos::archivo),
                tags = datos.tags,
                alCrearTag = vm::crearTag,
                alGuardar = {
                    vm.guardar(it, captura)
                    captura = null // desde aquí el archivo es del ViewModel
                    cerrarFlujo()
                },
                alBorrar = { gasto?.let(vm::borrar); cerrarFlujo() },
                alCerrar = ::cerrarFlujo,
            )
        }

        Flujo.NINGUNO -> {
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
                                label = { Text(s.titulo) },
                            )
                        }
                    }
                },
                floatingActionButton = {
                    ExtendedFloatingActionButton(
                        text = { Text("Registrar gasto") },
                        // Material oculta el texto a los lectores de pantalla: el nombre va en el ícono.
                        icon = { Icono(R.drawable.ic_camara, "Registrar gasto") },
                        onClick = { flujo = Flujo.CAMARA },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    )
                },
            ) { margen ->
                if (datos.cargando) return@Scaffold
                Box(Modifier.padding(margen)) {
                    when (Seccion.entries[seccion]) {
                        Seccion.RESUMEN -> PantallaResumen(datos, mes, { mes = it }) { tag ->
                            filtroTag = tag?.id ?: SOLO_SIN_TAG
                            seccion = Seccion.PLANILLA.ordinal
                        }

                        Seccion.PLANILLA -> PantallaPlanilla(
                            datos = datos,
                            mes = mes,
                            alCambiarMes = { mes = it },
                            filtroTag = filtroTag,
                            alFiltrar = { filtroTag = it },
                            archivoFoto = vm.fotos::archivo,
                            alExportar = vm::exportar,
                            alAbrir = { editandoId = it.id; flujo = Flujo.FORMULARIO },
                        )

                        Seccion.TAGS -> PantallaTags(datos, vm::crearTag, vm::renombrarTag, vm::borrarTag)
                    }
                }
            }
        }
    }
}
