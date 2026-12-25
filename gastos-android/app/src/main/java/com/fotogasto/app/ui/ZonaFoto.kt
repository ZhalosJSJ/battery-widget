package com.fotogasto.app.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.annotation.DrawableRes
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.fotogasto.app.R
import java.io.File

private val Velo = Color.Black.copy(alpha = 0.55f)

private fun Context.hayPermisoCamara() =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

/**
 * Parte de arriba del formulario: cámara en vivo o la foto elegida, con el monto siempre a la vista debajo.
 * La cámara es propia (en vez de abrir la del teléfono) para que la foto nunca pase por la galería,
 * desde donde otras apps podrían subirla a la nube.
 */
@Composable
fun ZonaFoto(
    foto: File?,
    empezarConCamara: Boolean,
    nuevoArchivo: () -> File,
    alSacarFoto: (File) -> Unit,
    alElegirDeGaleria: (Uri) -> Unit,
    alAmpliar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    // Al llegar una foto distinta la cámara se cierra sola.
    var conCamara by rememberSaveable(foto?.path) { mutableStateOf(foto == null && empezarConCamara) }
    var permitida by remember { mutableStateOf(context.hayPermisoCamara()) }
    var yaPedido by rememberSaveable { mutableStateOf(false) }
    val pedirPermiso = rememberLauncherForActivityResult(RequestPermission()) { permitida = it }
    val galeria = rememberLauncherForActivityResult(PickVisualMedia()) { uri -> uri?.let(alElegirDeGaleria) }
    val abrirGaleria = { galeria.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }

    LaunchedEffect(conCamara) {
        if (conCamara && !permitida && !yaPedido) {
            yaPedido = true
            pedirPermiso.launch(Manifest.permission.CAMERA)
        }
    }
    // Por si el permiso se concedió desde los ajustes del teléfono.
    LifecycleResumeEffect(Unit) {
        permitida = context.hayPermisoCamara()
        onPauseOrDispose { }
    }

    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Box(modifier.background(Color(0xFF101614))) {
            when {
                conCamara && permitida -> Camara(nuevoArchivo, alSacarFoto) {
                    Boton(R.drawable.ic_galeria, stringResource(R.string.galeria), abrirGaleria)
                }

                foto != null && !conCamara -> {
                    FotoGuardada(
                        foto, 1600, stringResource(R.string.foto_del_gasto),
                        Modifier.fillMaxSize().clickable(onClickLabel = stringResource(R.string.ampliar), onClick = alAmpliar),
                        ContentScale.Fit,
                    )
                    // En las esquinas, para no tapar la foto.
                    BotonIcono(
                        R.drawable.ic_galeria, stringResource(R.string.galeria),
                        Modifier.align(Alignment.BottomStart).padding(8.dp).background(Velo, CircleShape), alTocar = abrirGaleria,
                    )
                    BotonIcono(
                        R.drawable.ic_camara, stringResource(R.string.cambiar_foto),
                        Modifier.align(Alignment.BottomEnd).padding(8.dp).background(Velo, CircleShape),
                    ) { conCamara = true }
                }

                else -> Column(
                    Modifier.align(Alignment.Center).padding(horizontal = 16.dp),
                    Arrangement.spacedBy(12.dp),
                    Alignment.CenterHorizontally,
                ) {
                    Text(
                        stringResource(if (conCamara) R.string.sin_permiso else R.string.foto_opcional),
                        Modifier.padding(horizontal = 48.dp),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Boton(R.drawable.ic_galeria, stringResource(R.string.galeria), abrirGaleria)
                        if (conCamara) {
                            Boton(R.drawable.ic_camara, stringResource(R.string.activar_camara)) {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                                )
                            }
                        } else {
                            Boton(R.drawable.ic_camara, stringResource(R.string.camara)) { conCamara = true }
                        }
                    }
                }
            }
            if (conCamara && foto != null) {
                Box(Modifier.align(Alignment.TopCenter).padding(top = 8.dp)) {
                    Boton(R.drawable.ic_cerrar, stringResource(R.string.volver_a_foto)) { conCamara = false }
                }
            }
        }
    }
}

@Composable
private fun Camara(nuevoArchivo: () -> File, alSacarFoto: (File) -> Unit, aUnCostado: @Composable () -> Unit) {
    val context = LocalContext.current
    val dueno = LocalLifecycleOwner.current
    val camara = remember {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(CameraController.IMAGE_CAPTURE)
            imageCaptureFlashMode = ImageCapture.FLASH_MODE_AUTO
        }
    }
    var ocupada by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    // El resultado llega después; si la cámara ya se cerró hay que ignorarlo.
    val vigente = remember { booleanArrayOf(true) }
    DisposableEffect(dueno) {
        camara.bindToLifecycle(dueno)
        onDispose { camara.unbind(); vigente[0] = false }
    }

    fun disparar() {
        ocupada = true
        error = false
        val archivo = nuevoArchivo()
        camara.takePicture(
            ImageCapture.OutputFileOptions.Builder(archivo).build(),
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(resultado: ImageCapture.OutputFileResults) {
                    if (vigente[0]) alSacarFoto(archivo) else archivo.delete()
                }

                override fun onError(e: ImageCaptureException) {
                    archivo.delete()
                    ocupada = false
                    error = true
                }
            },
        )
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView({ PreviewView(it).apply { controller = camara } }, Modifier.fillMaxSize())
        if (error) {
            Text(
                stringResource(R.string.error_foto),
                Modifier.align(Alignment.Center).background(Velo).padding(12.dp),
                color = Color.White,
                textAlign = TextAlign.Center,
            )
        }
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f), Alignment.Center) { aUnCostado() }
            val descripcion = stringResource(R.string.sacar_foto)
            Box(
                Modifier
                    .size(68.dp)
                    .border(4.dp, Color.White, CircleShape)
                    .padding(8.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (ocupada) 0.4f else 1f))
                    .clickable(enabled = !ocupada, role = Role.Button, onClick = ::disparar)
                    .semantics { contentDescription = descripcion },
            )
            Box(Modifier.weight(1f))
        }
    }
}

/** Botón legible encima de cualquier imagen. */
@Composable
private fun Boton(@DrawableRes icono: Int, texto: String, alTocar: () -> Unit) {
    Surface(alTocar, shape = CircleShape, color = Velo, contentColor = Color.White) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Icono(icono, null, Modifier.size(20.dp))
            Text(texto)
        }
    }
}
