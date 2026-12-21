package com.example.melirutas.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun ProfileScreen(
    modo: PerfilModo,
    stats: PerfilEstadisticas,
    mesEtiqueta: String,
    esMesActual: Boolean,
    onModoChange: (PerfilModo) -> Unit,
    onMesAnterior: () -> Unit,
    onMesSiguiente: () -> Unit,
    onMesActual: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth()) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = modo == PerfilModo.ACTIVIDAD,
                    onClick = { onModoChange(PerfilModo.ACTIVIDAD) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    label = { Text("Actividad", maxLines = 1) }
                )
                SegmentedButton(
                    selected = modo == PerfilModo.RENDIMIENTO,
                    onClick = { onModoChange(PerfilModo.RENDIMIENTO) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    label = { Text("Rendimiento", maxLines = 1) }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onMesAnterior) {
                Icon(
                    imageVector = Icons.Filled.ChevronLeft,
                    contentDescription = "Mes anterior"
                )
            }
            Text(
                text = mesEtiqueta,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            IconButton(onClick = onMesSiguiente, enabled = !esMesActual) {
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = "Mes siguiente"
                )
            }
        }
        if (!esMesActual) {
            FilledTonalButton(
                onClick = onMesActual,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Ir al mes actual")
            }
            Spacer(Modifier.height(12.dp))
        } else {
            Spacer(Modifier.height(4.dp))
        }
        if (modo == PerfilModo.ACTIVIDAD) {
            ActividadSection(stats)
        } else {
            RendimientoSection(stats)
        }
        Spacer(Modifier.height(16.dp))
    }
}

private data class KpiDato(
    val etiqueta: String,
    val valor: String,
    val detalle: String? = null
)

@Composable
private fun ActividadSection(stats: PerfilEstadisticas) {
    val kpis = listOf(
        KpiDato("Viajes cerrados", stats.viajes, stats.estadoPagos),
        KpiDato("Km totales", stats.kmTotales),
        KpiDato("Cobrado", stats.cobrado, "Neto ${stats.neto}"),
        KpiDato("Mejor viaje", stats.mejorViaje)
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KpiGrid(kpis)
        PerfilCard(titulo = "Detalle") {
            Dato("Kilómetros por viaje", stats.kmPromedio)
            Dato("Nafta", stats.nafta)
            Dato("Peaje", stats.peaje)
            Dato("Neto por viaje", stats.netoPromedio)
        }
    }
}

@Composable
private fun RendimientoSection(stats: PerfilEstadisticas) {
    val kpis = listOf(
        KpiDato("Mejor día", stats.mejorDia, stats.mejorDiaRendimiento),
        KpiDato("Entregas", "${stats.paquetesEntregados}/${stats.paquetesTotales}", stats.tasaEntrega),
        KpiDato("Paradas promedio", stats.paradasPromedio),
        KpiDato("Puntos promedio", stats.puntosPromedio)
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KpiGrid(kpis)
        PerfilCard(titulo = "Detalle") {
            Dato("Entregados", stats.paquetesEntregados)
            Dato("Total paquetes", stats.paquetesTotales)
            Dato("Tasa de entrega", stats.tasaEntrega)
            Dato("Duración promedio", stats.duracionPromedio)
            Dato("Paradas", stats.paradas)
            Dato("Puntos", stats.puntos)
            Dato("Días con resumen", stats.diasConResumen)
            Dato("Paquetes por hora", stats.paquetesPorHora)
        }
    }
}

@Composable
private fun KpiGrid(kpis: List<KpiDato>) {
    val density = LocalDensity.current
    val spacing = with(density) { 12.dp.roundToPx() }

    SubcomposeLayout(Modifier.fillMaxWidth()) { constraints ->
        val cellWidth = ((constraints.maxWidth - spacing) / 2).coerceAtLeast(0)

        val cardsMeasurables = kpis.mapIndexed { index, kpi ->
            subcompose(index) { KpiCard(kpi) }.first()
        }
        val cardHeight = cardsMeasurables
            .map { it.maxIntrinsicHeight(cellWidth) }
            .maxOrNull() ?: 0

        val cardConstraints = constraints.copy(
            minWidth = cellWidth,
            maxWidth = cellWidth,
            minHeight = cardHeight,
            maxHeight = cardHeight
        )
        val cards = cardsMeasurables.map { it.measure(cardConstraints) }

        layout(constraints.maxWidth, cardHeight * 2 + spacing) {
            cards.forEachIndexed { index, card ->
                val x = (index % 2) * (cellWidth + spacing)
                val y = (index / 2) * (cardHeight + spacing)
                card.place(x, y)
            }
        }
    }
}

@Composable
private fun KpiCard(
    dato: KpiDato,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = dato.etiqueta,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = dato.valor,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (dato.detalle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = dato.detalle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PerfilCard(
    titulo: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun Dato(etiqueta: String, valor: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End
        )
    }
}
