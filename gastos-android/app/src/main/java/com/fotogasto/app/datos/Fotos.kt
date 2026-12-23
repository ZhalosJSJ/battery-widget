package com.fotogasto.app.datos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.util.UUID

/** Fotos en el almacenamiento privado: no aparecen en la galería ni en Google Fotos. */
class Fotos(private val context: Context) {
    private val carpeta = File(context.filesDir, "fotos").apply { mkdirs() }
    private val capturas = File(context.cacheDir, "capturas").apply { mkdirs() }

    /** Archivo temporal para una foto que todavía no pertenece a un gasto guardado. */
    fun nuevaCaptura(): File {
        capturas.mkdirs()
        return File(capturas, "${UUID.randomUUID()}.jpg")
    }

    fun copiarDeGaleria(uri: Uri): File {
        val destino = nuevaCaptura()
        val entrada = context.contentResolver.openInputStream(uri) ?: throw IOException("No se pudo abrir la foto")
        entrada.use { origen -> destino.outputStream().use { origen.copyTo(it) } }
        return destino
    }

    /**
     * Achica la foto y la vuelve a codificar. Al hacerlo se pierden los metadatos
     * (ubicación GPS, modelo del teléfono, hora). Devuelve el nombre del archivo.
     */
    fun guardar(captura: File): String {
        val nombre = "${UUID.randomUUID()}.jpg"
        val bitmap = decodificar(captura, LADO_GUARDADO)
        archivo(nombre).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        captura.delete()
        return nombre
    }

    fun archivo(nombre: String) = File(carpeta, nombre)

    fun borrar(nombre: String) {
        archivo(nombre).delete()
    }

    /** Elimina fotos que quedaron sin gasto (por ejemplo, si la app se cerró a mitad de un guardado). */
    fun limpiar(enUso: Set<String>) {
        carpeta.listFiles()?.filter { it.name !in enUso }?.forEach { it.delete() }
        val ayer = System.currentTimeMillis() - 24 * 60 * 60 * 1000
        capturas.listFiles()?.filter { it.lastModified() < ayer }?.forEach { it.delete() }
    }

    fun paraPlanilla(nombre: String): ImagenJpg? = runCatching {
        val bitmap = decodificar(archivo(nombre), LADO_PLANILLA)
        val bytes = ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, 80, it) }.toByteArray()
        ImagenJpg(bytes, bitmap.width, bitmap.height)
    }.getOrNull()

    companion object {
        private const val LADO_GUARDADO = 1600
        private const val LADO_PLANILLA = 800

        /** Decodifica respetando la rotación, con el lado mayor limitado a [ladoMaximo]. */
        fun decodificar(archivo: File, ladoMaximo: Int): Bitmap =
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(ByteBuffer.wrap(archivo.readBytes()))) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val mayor = maxOf(info.size.width, info.size.height)
                if (mayor > ladoMaximo) {
                    val escala = ladoMaximo.toDouble() / mayor
                    decoder.setTargetSize(
                        (info.size.width * escala).toInt().coerceAtLeast(1),
                        (info.size.height * escala).toInt().coerceAtLeast(1),
                    )
                }
            }
    }
}
