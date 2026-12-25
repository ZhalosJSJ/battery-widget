package com.fotogasto.app

import android.app.Application
import android.database.SQLException
import android.net.Uri
import androidx.annotation.StringRes
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fotogasto.app.datos.BaseDatos
import com.fotogasto.app.datos.Fotos
import com.fotogasto.app.datos.Gasto
import com.fotogasto.app.datos.Hoja
import com.fotogasto.app.datos.HojaXlsx
import com.fotogasto.app.datos.PlanillaXlsx
import com.fotogasto.app.datos.Tag
import com.fotogasto.app.datos.TextosPlanilla
import java.io.File
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Tags: del más usado al menos usado. Hojas: de la más nueva a la más antigua, sin contar la mensual. */
data class Datos(
    val gastos: List<Gasto> = emptyList(),
    val tags: List<Tag> = emptyList(),
    val hojas: List<Hoja> = emptyList(),
    val cargando: Boolean = true,
)

class GastosViewModel(app: Application) : AndroidViewModel(app) {
    private val base = BaseDatos(app)
    private val preferencias = Preferencias(app)
    val fotos = Fotos(app)

    /** Un solo hilo a la vez: cada operación ve el resultado completo de la anterior. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val disco = Dispatchers.IO.limitedParallelism(1)

    private val _datos = MutableStateFlow(Datos())
    val datos = _datos.asStateFlow()

    /** Hoja abierta; nulo = la mensual. Se recuerda para que durante un viaje no haya que elegirla cada vez. */
    private val _hoja = MutableStateFlow(preferencias.hoja)
    val hoja = _hoja.asStateFlow()

    /** Imagen que llegó desde el "Compartir" de otra app y espera que se abra el formulario. */
    private val _recibida = MutableStateFlow<File?>(null)
    val recibida = _recibida.asStateFlow()

    private val _mensajes = Channel<Int>(Channel.BUFFERED)

    /** Identificadores de texto, para mostrarlos en el idioma de la pantalla. */
    val mensajes = _mensajes.receiveAsFlow()

    init {
        enDisco(R.string.e_leer) {
            fotos.limpiar(enUso = base.gastos().mapNotNullTo(HashSet()) { it.foto })
        }
    }

    /** [captura] es la foto recién elegida; si es nula se conserva la que ya tenga el gasto. */
    fun guardar(gasto: Gasto, captura: File?) = enDisco(R.string.e_guardar) {
        val fotoNueva = captura?.let(fotos::guardar)
        base.guardar(if (fotoNueva == null) gasto else gasto.copy(foto = fotoNueva))
        if (fotoNueva != null) gasto.foto?.let(fotos::borrar)
        _mensajes.send(if (gasto.id == 0L) R.string.m_guardado else R.string.m_cambios)
    }

    fun borrar(gasto: Gasto) = enDisco(R.string.e_borrar) {
        base.borrarGasto(gasto.id)
        gasto.foto?.let(fotos::borrar)
        _mensajes.send(R.string.m_borrado)
    }

    fun abrirHoja(id: Long?) {
        _hoja.value = id
        preferencias.hoja = id
    }

    /** Si ya existe un tag con ese nombre lo reutiliza, sin distinguir mayúsculas. */
    fun crearTag(nombre: String, alCrear: (Long) -> Unit = {}) = enDisco(R.string.e_guardar) {
        val limpio = nombre.trim()
        val id = base.tags().find { it.nombre.equals(limpio, ignoreCase = true) }?.id ?: base.crearTag(limpio)
        withContext(Dispatchers.Main) { alCrear(id) }
    }

    fun crearHoja(nombre: String, alCrear: (Long) -> Unit = {}) = enDisco(R.string.e_guardar) {
        val limpio = nombre.trim()
        val id = base.hojas().find { it.nombre.equals(limpio, ignoreCase = true) }?.id ?: base.crearHoja(limpio)
        recargar() // la hoja tiene que existir en pantalla antes de abrirla
        withContext(Dispatchers.Main) { alCrear(id) }
    }

    fun renombrarTag(tag: Tag, nombre: String) = enDisco(R.string.e_guardar) {
        val limpio = nombre.trim()
        if (base.tags().any { it.id != tag.id && it.nombre.equals(limpio, ignoreCase = true) }) {
            _mensajes.send(R.string.m_nombre_repetido)
        } else {
            base.renombrarTag(tag.id, limpio)
        }
    }

    fun renombrarHoja(hoja: Hoja, nombre: String) = enDisco(R.string.e_guardar) {
        val limpio = nombre.trim()
        if (base.hojas().any { it.id != hoja.id && it.nombre.equals(limpio, ignoreCase = true) }) {
            _mensajes.send(R.string.m_nombre_repetido)
        } else {
            base.renombrarHoja(hoja.id, limpio)
        }
    }

    fun borrarTag(tag: Tag) = enDisco(R.string.e_borrar) { base.borrarTag(tag.id) }

    fun borrarHoja(hoja: Hoja) {
        if (_hoja.value == hoja.id) abrirHoja(null)
        enDisco(R.string.e_borrar) { base.borrarHoja(hoja.id) }
    }

    fun importar(uri: Uri, alImportar: (File) -> Unit) = enDisco(R.string.e_imagen) {
        val archivo = fotos.importar(uri)
        withContext(Dispatchers.Main) { alImportar(archivo) }
    }

    fun recibir(uri: Uri) = importar(uri) { nueva ->
        _recibida.value?.delete()
        _recibida.value = nueva
    }

    fun recibidaAtendida() {
        _recibida.value = null
    }

    fun guardarExcel(destino: Uri, hojas: List<HojaXlsx>, textos: TextosPlanilla) = enDisco(R.string.e_exportar) {
        val salida = getApplication<Application>().contentResolver.openOutputStream(destino, "wt")
            ?: throw IOException("Destino no disponible")
        salida.use { PlanillaXlsx(hojas, base.tags(), textos, fotos::paraPlanilla).escribir(it) }
        _mensajes.send(R.string.m_exportada)
    }

    /** Deja el Excel en la carpeta temporal y entrega un permiso de lectura solo para ese archivo. */
    fun prepararEnvio(hojas: List<HojaXlsx>, textos: TextosPlanilla, alTerminar: (Uri) -> Unit) = enDisco(R.string.e_exportar) {
        val app = getApplication<Application>()
        val carpeta = File(app.cacheDir, "planillas").apply { deleteRecursively(); mkdirs() }
        val archivo = File(carpeta, nombreExcel())
        archivo.outputStream().use { PlanillaXlsx(hojas, base.tags(), textos, fotos::paraPlanilla).escribir(it) }
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.archivos", archivo)
        withContext(Dispatchers.Main) { alTerminar(uri) }
    }

    /** Ejecuta en segundo plano, recarga los datos y, si algo falla, avisa en vez de cerrarse. */
    private fun enDisco(@StringRes siFalla: Int, accion: suspend () -> Unit) = viewModelScope.launch {
        withContext(disco) {
            try {
                accion()
            } catch (_: IOException) {
                _mensajes.send(siFalla)
            } catch (_: SQLException) {
                _mensajes.send(siFalla)
            } catch (_: SecurityException) {
                // Otra app compartió una imagen sin dar permiso para leerla.
                _mensajes.send(siFalla)
            }
            recargar()
        }
    }

    private fun recargar() {
        val gastos = base.gastos()
        val usos = gastos.groupingBy { it.tagId }.eachCount()
        val tags = base.tags().sortedWith(compareByDescending<Tag> { usos[it.id] ?: 0 }.thenBy { it.nombre.lowercase() })
        _datos.value = Datos(gastos, tags, base.hojas(), cargando = false)
    }

    override fun onCleared() = base.close()

    companion object {
        fun nombreExcel() = "fotogasto-${LocalDate.now()}.xlsx"
    }
}
