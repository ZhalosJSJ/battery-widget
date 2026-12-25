package com.fotogasto.app.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.fotogasto.app.Datos
import com.fotogasto.app.GastosViewModel
import com.fotogasto.app.R
import com.fotogasto.app.datos.Hoja
import com.fotogasto.app.datos.HojaXlsx
import com.fotogasto.app.datos.PlanillaXlsx
import com.fotogasto.app.datos.TextosPlanilla

/** Elige qué hojas van en el Excel y si se manda (WhatsApp, correo…) o se guarda en el teléfono. */
@Composable
fun DialogoExcel(
    datos: Datos,
    abierta: Hoja?,
    alEnviar: (List<HojaXlsx>, TextosPlanilla) -> Unit,
    alGuardar: (Uri, List<HojaXlsx>, TextosPlanilla) -> Unit,
    alCerrar: () -> Unit,
) {
    val mensual = stringResource(R.string.hoja_mensual)
    val textos = textosPlanilla()
    // Por defecto solo la hoja abierta, para no mandar de más sin querer.
    var todas by rememberSaveable { mutableStateOf(false) }
    val hojas = if (todas) {
        listOf(HojaXlsx(mensual, datos.gastos.filter { it.hojaId == null })) +
            datos.hojas.map { h -> HojaXlsx(h.nombre, datos.gastos.filter { it.hojaId == h.id }) }
    } else {
        listOf(HojaXlsx(abierta?.nombre ?: mensual, datos.gastos.filter { it.hojaId == abierta?.id }))
    }
    val guardar = rememberLauncherForActivityResult(CreateDocument(PlanillaXlsx.MIME)) { uri ->
        if (uri != null) alGuardar(uri, hojas, textos)
        alCerrar()
    }
    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text(stringResource(R.string.enviar_excel)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (datos.hojas.isNotEmpty()) {
                    Text(stringResource(R.string.que_incluir))
                    Opcion(stringResource(R.string.solo_hoja, abierta?.nombre ?: mensual), !todas) { todas = false }
                    Opcion(stringResource(R.string.todas_las_hojas), todas) { todas = true }
                }
                Text(stringResource(R.string.excel_detalle), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            Column(Modifier.fillMaxWidth()) {
                Button({ alEnviar(hojas, textos); alCerrar() }, Modifier.fillMaxWidth()) {
                    Icono(R.drawable.ic_enviar, null, Modifier.size(18.dp))
                    Text(stringResource(R.string.enviar), Modifier.padding(start = 8.dp))
                }
                OutlinedButton({ guardar.launch(GastosViewModel.nombreExcel()) }, Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.guardar_en_telefono))
                }
            }
        },
    )
}

@Composable
private fun Opcion(texto: String, elegida: Boolean, alElegir: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(elegida, role = Role.RadioButton, onClick = alElegir).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(elegida, null)
        Text(texto, Modifier.padding(start = 12.dp), style = MaterialTheme.typography.bodyLarge)
    }
}

/** Menú estándar de Android: muestra WhatsApp, correo, Drive y lo que haya instalado. */
fun abrirEnvio(context: Context, uri: Uri) {
    val envio = Intent(Intent.ACTION_SEND).apply {
        type = PlanillaXlsx.MIME
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newRawUri(null, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(envio, context.getString(R.string.enviar_excel)))
}

@Composable
private fun textosPlanilla() = TextosPlanilla(
    foto = stringResource(R.string.foto),
    fecha = stringResource(R.string.fecha),
    monto = stringResource(R.string.monto),
    tag = stringResource(R.string.tag),
    nota = stringResource(R.string.nota),
    total = stringResource(R.string.total),
    sinTag = stringResource(R.string.sin_tag),
    resumen = stringResource(R.string.resumen),
    hoja = stringResource(R.string.hoja),
    idioma = idiomaActual(),
)
