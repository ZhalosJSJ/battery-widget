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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fotogasto.app.Datos
import com.fotogasto.app.datos.Comparacion
import com.fotogasto.app.datos.ParteTag
import com.fotogasto.app.datos.PlanillaXlsx
import com.fotogasto.app.datos.Tag
import com.fotogasto.app.datos.resumir
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

@Composable
fun PantallaResumen(datos: Datos, mes: YearMonth?, alCambiarMes: (YearMonth?) -> Unit, alVerTag: (Tag?) -> Unit) {
    if (datos.gastos.isEmpty()) return Bienvenida()
    val hoy = LocalDate.now()
    val resumen = remember(datos, mes, hoy) { resumir(datos.gastos, datos.tags, mes, hoy) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
        item { SelectorPeriodo(mes, alCambiarMes) }
        item {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("Gastaste", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(monto(resumen.total), style = MaterialTheme.typography.displayMedium.cifras(), maxLines = 1)
                resumen.comparacion?.let { Text(textoComparacion(it, resumen.total), Modifier.padding(top = 4.dp)) }
            }
        }
        if (resumen.partes.isEmpty()) {
            item { Text("No hay gastos en este mes.", Modifier.padding(16.dp)) }
        } else {
            item {
                Text(
                    "En qué se te fue",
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
    val referencia = if (c.hastaElMismoDia) "a esta altura de ${c.mesAnterior.soloMes()}" else "en ${c.mesAnterior.soloMes()}"
    return when {
        diferencia > 0 -> "${monto(diferencia)} más que $referencia"
        diferencia < 0 -> "${monto(-diferencia)} menos que $referencia"
        else -> "Lo mismo que $referencia"
    }
}

/** Una barra por tag, todas del mismo color y en la misma escala: el largo es lo que se compara. */
@Composable
private fun FilaTag(parte: ParteTag, mayor: Long, alTocar: () -> Unit) {
    val porcentaje = (parte.fraccion * 100).roundToInt()
    Column(
        Modifier.fillMaxWidth().clickable(onClickLabel = "Ver en la planilla", onClick = alTocar)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                parte.tag?.nombre ?: PlanillaXlsx.SIN_TAG,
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
            "${if (porcentaje == 0) "<1" else porcentaje}% · ${parte.cantidad} ${if (parte.cantidad == 1) "gasto" else "gastos"}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Bienvenida() {
    Column(Modifier.fillMaxSize().padding(32.dp), Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
        Text("Descubre en qué se te va la plata", style = MaterialTheme.typography.headlineMedium)
        Text("Saca una foto, escribe cuánto fue y ponle un tag. El resumen se arma solo.")
        Text(
            "Todo queda en este teléfono: la app no usa internet. Si la desinstalas, los gastos se borran; " +
                "exporta tu planilla de vez en cuando para tener una copia.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
