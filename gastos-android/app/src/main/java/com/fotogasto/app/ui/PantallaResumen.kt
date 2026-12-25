package com.fotogasto.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fotogasto.app.Datos
import com.fotogasto.app.R
import com.fotogasto.app.datos.Comparacion
import com.fotogasto.app.datos.ParteTag
import com.fotogasto.app.datos.Tag
import com.fotogasto.app.datos.resumir
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.roundToInt

/** [datos] trae solo los gastos de la hoja abierta. */
@Composable
fun PantallaResumen(datos: Datos, mes: YearMonth?, alCambiarMes: (YearMonth?) -> Unit, alVerTag: (Tag?) -> Unit) {
    if (datos.gastos.isEmpty()) return Text(stringResource(R.string.hoja_vacia), Modifier.padding(16.dp))
    val hoy = LocalDate.now()
    val resumen = remember(datos, mes, hoy) { resumir(datos.gastos, datos.tags, mes, hoy) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
        item { SelectorPeriodo(mes, alCambiarMes) }
        item {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(stringResource(R.string.gastaste), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(monto(resumen.total), style = MaterialTheme.typography.displayMedium.cifras(), maxLines = 1)
                resumen.comparacion?.let { Text(textoComparacion(it, resumen.total), Modifier.padding(top = 4.dp)) }
            }
        }
        if (resumen.partes.isEmpty()) {
            item { Text(stringResource(R.string.sin_gastos_mes), Modifier.padding(16.dp)) }
        } else {
            item {
                Text(
                    stringResource(R.string.en_que_se_fue),
                    Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            val mayor = resumen.partes.first().centavos
            items(resumen.partes, key = { it.tag?.id ?: SOLO_SIN_TAG }) { FilaTag(it, mayor) { alVerTag(it.tag) } }
        }
    }
}

@Composable
private fun textoComparacion(c: Comparacion, total: Long): String {
    val diferencia = total - c.centavos
    val mes = c.mesAnterior.soloMes()
    val texto = when {
        diferencia == 0L -> return stringResource(R.string.igual_que, mes)
        c.hastaElMismoDia -> if (diferencia > 0) R.string.mas_a_esta_altura else R.string.menos_a_esta_altura
        else -> if (diferencia > 0) R.string.mas_que_en else R.string.menos_que_en
    }
    return stringResource(texto, monto(abs(diferencia)), mes)
}

/** Una barra por tag, todas del mismo color y en la misma escala: el largo es lo que se compara. */
@Composable
private fun FilaTag(parte: ParteTag, mayor: Long, alTocar: () -> Unit) {
    val porcentaje = (parte.fraccion * 100).roundToInt()
    Column(
        Modifier.fillMaxWidth().clickable(onClickLabel = stringResource(R.string.ver_en_planilla), onClick = alTocar)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                parte.tag?.nombre ?: stringResource(R.string.sin_tag),
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(monto(parte.centavos), style = MaterialTheme.typography.bodyLarge.cifras(), fontWeight = FontWeight.SemiBold)
        }
        Box(
            Modifier.fillMaxWidth(((parte.centavos.toDouble() / mayor).toFloat()).coerceIn(0.01f, 1f)).height(10.dp)
                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp)),
        )
        Text(
            "${if (porcentaje == 0) "<1" else porcentaje}% · ${cuantosGastos(parte.cantidad)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun Bienvenida() {
    Column(Modifier.fillMaxSize().padding(32.dp), Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
        Text(stringResource(R.string.bienvenida_titulo), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.bienvenida_pasos))
        Text(stringResource(R.string.privacidad), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
