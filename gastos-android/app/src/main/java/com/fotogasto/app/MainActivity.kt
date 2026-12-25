package com.fotogasto.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.content.IntentCompat
import com.fotogasto.app.ui.App
import com.fotogasto.app.ui.TemaFotogasto

class MainActivity : ComponentActivity() {
    private val vm: GastosViewModel by viewModels()

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        Preferencias(base).idioma?.let { applyOverrideConfiguration(configuracionDeIdioma(it)) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) recibirImagen(intent)
        setContent { TemaFotogasto { App(vm) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        recibirImagen(intent)
    }

    private fun recibirImagen(intent: Intent) {
        if (intent.action != Intent.ACTION_SEND) return
        // Solo "content": una ruta "file" podría apuntar a los archivos privados de la propia app.
        IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
            ?.takeIf { it.scheme == "content" }
            ?.let(vm::recibir)
    }
}
