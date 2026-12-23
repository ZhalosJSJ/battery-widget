package com.fotogasto.app

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fotogasto.app.datos.BaseDatos
import com.fotogasto.app.datos.Fotos
import com.fotogasto.app.datos.Gasto
import com.fotogasto.app.datos.PlanillaXlsx
import com.fotogasto.app.datos.Tag
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Los tags vienen ordenados del más usado al menos usado. */
data class Datos(val gastos: List<Gasto> = emptyList(), val tags: List<Tag> = emptyList(), val cargando: Boolean = true)

class GastosViewModel(app: Application) : AndroidViewModel(app) {
    private val base = BaseDatos(app)
    val fotos = Fotos(app)

    /** Un solo hilo a la vez: cada operación ve el resultado completo de la anterior. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val disco = Dispatchers.IO.limitedParallelism(1)

    private val _datos = MutableStateFlow(Datos())
    val datos = _datos.asStateFlow()

    private val _mensajes = Channel<String>(Channel.BUFFERED)
    val mensajes = _mensajes.receiveAsFlow()

    init {
        enDisco("No se pudieron leer los gastos") {
            fotos.limpiar(enUso = base.gastos().mapNotNullTo(HashSet()) { it.foto })
        }
    }

    /** [captura] es la foto recién tomada; si es nula se conserva la que ya tenga el gasto. */
    fun guardar(gasto: Gasto, captura: File?) = enDisco("No se pudo guardar el gasto") {
        val fotoNueva = captura?.let(fotos::guardar)
        base.guardar(if (fotoNueva == null) gasto else gasto.copy(foto = fotoNueva))
        if (fotoNueva != null) gasto.foto?.let(fotos::borrar)
        _mensajes.send(if (gasto.id == 0L) "Gasto guardado" else "Cambios guardados")
    }

    fun borrar(gasto: Gasto) = enDisco("No se pudo borrar el gasto") {
        base.borrarGasto(gasto.id)
        gasto.foto?.let(fotos::borrar)
        _mensajes.send("Gasto borrado")
    }

    /** Si ya existe un tag con ese nombre lo reutiliza, sin distinguir mayúsculas. */
    fun crearTag(nombre: String, alCrear: (Long) -> Unit = {}) = enDisco("No se pudo crear el tag") {
        val limpio = nombre.trim()
        val id = base.tags().find { it.nombre.equals(limpio, ignoreCase = true) }?.id ?: base.crearTag(limpio)
        withContext(Dispatchers.Main) { alCrear(id) }
    }

    fun renombrarTag(tag: Tag, nombre: String) = enDisco("No se pudo cambiar el tag") {
        val limpio = nombre.trim()
        if (base.tags().any { it.id != tag.id && it.nombre.equals(limpio, ignoreCase = true) }) {
            _mensajes.send("Ya existe un tag llamado $limpio")
        } else {
            base.renombrarTag(tag.id, limpio)
        }
    }

    fun borrarTag(tag: Tag) = enDisco("No se pudo borrar el tag") { base.borrarTag(tag.id) }

    fun exportar(destino: Uri) = enDisco("No se pudo exportar la planilla") {
        val resolver = getApplication<Application>().contentResolver
        val salida = resolver.openOutputStream(destino, "wt") ?: throw IOException("Destino no disponible")
        salida.use { PlanillaXlsx(base.gastos(), base.tags(), fotos::paraPlanilla).escribir(it) }
        _mensajes.send("Planilla exportada")
    }

    fun copiarDeGaleria(uri: Uri, alCopiar: (File) -> Unit) = enDisco("No se pudo abrir esa foto") {
        val archivo = fotos.copiarDeGaleria(uri)
        withContext(Dispatchers.Main) { alCopiar(archivo) }
    }

    /** Ejecuta en segundo plano, recarga los datos y, si algo falla, avisa en vez de cerrarse. */
    private fun enDisco(siFalla: String, accion: suspend () -> Unit) = viewModelScope.launch {
        withContext(disco) {
            try {
                accion()
            } catch (e: IOException) {
                _mensajes.send(siFalla)
            } catch (e: android.database.SQLException) {
                _mensajes.send(siFalla)
            }
            recargar()
        }
    }

    private fun recargar() {
        val gastos = base.gastos()
        val usos = gastos.groupingBy { it.tagId }.eachCount()
        val tags = base.tags().sortedWith(compareByDescending<Tag> { usos[it.id] ?: 0 }.thenBy { it.nombre.lowercase() })
        _datos.value = Datos(gastos, tags, cargando = false)
    }

    override fun onCleared() = base.close()
}
