package com.fotogasto.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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

/**
 * Cámara propia (en vez de abrir la del teléfono) para que la foto nunca pase por la galería,
 * desde donde otras apps podrían subirla a la nube.
 */
@Composable
fun PantallaCamara(
    nuevoArchivo: () -> File,
    alSacarFoto: (File) -> Unit,
    alElegirDeGaleria: (Uri) -> Unit,
    alSeguirSinFoto: () -> Unit,
    alCerrar: () -> Unit,
) {
    val context = LocalContext.current
    fun hayPermiso() =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    var permitida by remember { mutableStateOf(hayPermiso()) }
    val pedirPermiso = rememberLauncherForActivityResult(RequestPermission()) { permitida = it }
    val galeria = rememberLauncherForActivityResult(PickVisualMedia()) { uri -> uri?.let(alElegirDeGaleria) }
    LaunchedEffect(Unit) { if (!permitida) pedirPermiso.launch(Manifest.permission.CAMERA) }
    // Por si el permiso se concedió desde los ajustes del teléfono.
    LifecycleResumeEffect(Unit) {
        permitida = hayPermiso()
        onPauseOrDispose { }
    }

    val dueno = LocalLifecycleOwner.current
    val camara = remember {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(CameraController.IMAGE_CAPTURE)
            imageCaptureFlashMode = ImageCapture.FLASH_MODE_AUTO
        }
    }
    var ocupada by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }

    // El callback llega después; si la pantalla ya se cerró hay que ignorarlo.
    val vigente = remember { booleanArrayOf(true) }
    DisposableEffect(Unit) { onDispose { vigente[0] = false } }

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

    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            if (permitida) {
                DisposableEffect(dueno) {
                    camara.bindToLifecycle(dueno)
                    onDispose { camara.unbind() }
                }
                AndroidView(
                    factory = { PreviewView(it).apply { controller = camara } },
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                SinPermiso(Modifier.align(Alignment.Center)) {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                    )
                }
            }
            Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                BotonIcono(
                    R.drawable.ic_cerrar, "Cerrar",
                    Modifier.padding(8.dp).background(Color.Black.copy(alpha = 0.4f), CircleShape),
                    alTocar = alCerrar,
                )
                Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp)) {
                    if (error) {
                        Text(
                            "No se pudo sacar la foto. Intenta de nuevo.",
                            Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.6f)).padding(12.dp),
                            textAlign = TextAlign.Center,
                        )
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f), Alignment.Center) {
                            BotonIcono(
                                R.drawable.ic_galeria, "Elegir una foto del teléfono",
                                Modifier.background(Color.Black.copy(alpha = 0.4f), CircleShape),
                            ) { galeria.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }
                        }
                        if (permitida) Obturador(activo = !ocupada, alTocar = ::disparar)
                        Box(Modifier.weight(1f), Alignment.Center) {
                            TextButton(
                                alSeguirSinFoto,
                                Modifier.background(Color.Black.copy(alpha = 0.4f), CircleShape),
                            ) { Text("Sin foto", color = Color.White) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Obturador(activo: Boolean, alTocar: () -> Unit) {
    Box(
        Modifier
            .size(80.dp)
            .border(4.dp, Color.White, CircleShape)
            .padding(8.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = if (activo) 1f else 0.4f))
            .clickable(enabled = activo, role = Role.Button, onClick = alTocar)
            .semantics { contentDescription = "Sacar foto" },
    )
}

@Composable
private fun SinPermiso(modifier: Modifier, alAbrirAjustes: () -> Unit) {
    Column(modifier.padding(32.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
        Text("Falta el permiso de cámara", style = MaterialTheme.typography.titleLarge)
        Text(
            "Actívalo para fotografiar tus gastos. Las fotos se guardan solo en este teléfono.",
            textAlign = TextAlign.Center,
        )
        Button(alAbrirAjustes) { Text("Abrir ajustes") }
    }
}
