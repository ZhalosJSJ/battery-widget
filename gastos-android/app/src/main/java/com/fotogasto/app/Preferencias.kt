package com.fotogasto.app

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import java.util.Locale

/** Ajustes chicos que no son gastos: idioma elegido y última hoja abierta. */
class Preferencias(context: Context) {
    private val prefs = context.getSharedPreferences("ajustes", Context.MODE_PRIVATE)

    /** Código de idioma ("es"), o nulo para seguir al teléfono. */
    var idioma: String?
        get() = prefs.getString("idioma", null)
        // commit: la pantalla se recrea enseguida y tiene que leer el valor nuevo.
        set(valor) { prefs.edit().putString("idioma", valor).commit() }

    /** Nulo = la hoja mensual. */
    var hoja: Long?
        get() = prefs.getLong("hoja", 0L).takeIf { it != 0L }
        set(valor) { prefs.edit().putLong("hoja", valor ?: 0L).apply() }
}

/** Idiomas con traducción en res/values-xx. */
enum class Idioma(val codigo: String, val nombre: String) {
    ESPANOL("es", "Español"),
    INGLES("en", "English"),
    PORTUGUES("pt", "Português"),
}

/** Cambia el idioma pero conserva el país del teléfono, que define la moneda. */
fun configuracionDeIdioma(codigo: String): Configuration {
    val pais = Resources.getSystem().configuration.locales[0].country
    return Configuration().apply {
        fontScale = 0f // 0 = no pisar el tamaño de letra elegido en el teléfono
        setLocale(Locale.Builder().setLanguage(codigo).setRegion(pais).build())
    }
}
