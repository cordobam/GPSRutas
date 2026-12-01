package com.example.melirutas.ui

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun ProfileScreen(
    modo: PerfilModo,
    stats: PerfilEstadisticas,
    onModoChange: (PerfilModo) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = modo == PerfilModo.ACTIVIDAD,
                onClick = { onModoChange(PerfilModo.ACTIVIDAD) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                label = { Text("Actividad y costos") }
            )
            SegmentedButton(
                selected = modo == PerfilModo.RENDIMIENTO,
                onClick = { onModoChange(PerfilModo.RENDIMIENTO) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                label = { Text("Rendimiento de ruta") }
            )
        }
        Spacer(Modifier.height(12.dp))
        if (modo == PerfilModo.ACTIVIDAD) {
            ActividadSection(stats)
        } else {
            RendimientoSection(stats)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun ActividadSection(stats: PerfilEstadisticas) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KpiCard(
            etiqueta = "Viajes cerrados",
            valor = stats.viajes,
            detalle = stats.pagados
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KpiCard(
                etiqueta = "Km totales",
                valor = stats.kmTotales,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                etiqueta = "Neto total",
                valor = stats.neto,
                detalle = "Cobrado ${stats.cobrado}",
                modifier = Modifier.weight(1f)
            )
        }
        PerfilCard(titulo = "Detalle") {
            Dato("Kilómetros por viaje", stats.kmPromedio)
            Dato("Cobrado", stats.cobrado)
            Dato("Nafta", stats.nafta)
            Dato("Peaje", stats.peaje)
            Dato("Neto por viaje", stats.netoPromedio)
            Dato("Mejor viaje", stats.mejorViaje)
        }
    }
}

@Composable
private fun RendimientoSection(stats: PerfilEstadisticas) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KpiCard(
            etiqueta = "Mejor día",
            valor = stats.mejorDia,
            detalle = stats.mejorDiaRendimiento
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KpiCard(
                etiqueta = "Paquetes entregados",
                valor = stats.paquetes,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                etiqueta = "Duración promedio",
                valor = stats.duracionPromedio,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KpiCard(
                etiqueta = "Paradas promedio",
                valor = stats.paradasPromedio,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                etiqueta = "Puntos promedio",
                valor = stats.puntosPromedio,
                modifier = Modifier.weight(1f)
            )
        }
        PerfilCard(titulo = "Detalle") {
            Dato("Paradas", stats.paradas)
            Dato("Puntos", stats.puntos)
            Dato("Días con resumen", stats.diasConResumen)
            Dato("Paquetes por hora", stats.paquetesPorHora)
        }
    }
}

@Composable
private fun KpiCard(
    etiqueta: String,
    valor: String,
    modifier: Modifier = Modifier,
    detalle: String? = null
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
                text = etiqueta,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = valor,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (detalle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = detalle,
                    style = MaterialTheme.typography.bodyMedium,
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
