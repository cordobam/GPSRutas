package com.example.melirutas.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.melirutas.cost.CostCalculator
import com.example.melirutas.data.db.FuelLoadEntity
import com.example.melirutas.ui.theme.FieldShape
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val FECHA_FORMAT = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuelLoadScreen(
    mesEtiqueta: String,
    esMesActual: Boolean,
    precioNaftaActualText: String,
    precioNaftaActual: Double,
    fechaCarga: Long,
    montoCargaText: String,
    resumen: CargaNaftaResumen,
    cargas: List<FuelLoadEntity>,
    onMesAnterior: () -> Unit,
    onMesSiguiente: () -> Unit,
    onMesActual: () -> Unit,
    onFechaChange: (Long) -> Unit,
    onMontoChange: (String) -> Unit,
    onGuardar: () -> String?,
    onEliminar: (FuelLoadEntity) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var notice by remember { mutableStateOf<String?>(null) }
    var mostrarDatePicker by remember { mutableStateOf(false) }
    var confirmarBorrarId by rememberSaveable { mutableStateOf(0L) }

    val cargaPorBorrar = cargas.firstOrNull { it.id == confirmarBorrarId }

    LaunchedEffect(notice) {
        val message = notice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        notice = null
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(Modifier.height(4.dp)) }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onMesAnterior) {
                        Icon(Icons.Filled.ChevronLeft, contentDescription = "Mes anterior")
                    }
                    Text(
                        text = mesEtiqueta,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = onMesSiguiente, enabled = !esMesActual) {
                        Icon(Icons.Filled.ChevronRight, contentDescription = "Mes siguiente")
                    }
                }
                if (!esMesActual) {
                    FilledTonalButton(
                        onClick = onMesActual,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Ir al mes actual")
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            text = "Conteo del mes",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(12.dp))
                        DatoResumen("Cargas", resumen.cantidad)
                        DatoResumen("Total cargado", resumen.totalMonto)
                        DatoResumen("Litros estimados", resumen.totalLitros)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Precio actual: $precioNaftaActualText por litro",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (precioNaftaActual <= 0.0) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Configurá el precio de la nafta en Configuración para poder registrar cargas.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            text = "Nueva carga",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { mostrarDatePicker = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                        ) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                            Spacer(Modifier.size(10.dp))
                            Text(
                                text = "Fecha: " + FECHA_FORMAT.format(Date(fechaCarga)),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            shape = FieldShape,
                            value = montoCargaText,
                            onValueChange = onMontoChange,
                            label = { Text("Monto cargado") },
                            prefix = { Text("$ ") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        val litrosEstimados = litrosEstimadosTexto(montoCargaText, precioNaftaActual)
                        Text(
                            text = "Litros estimados: $litrosEstimados",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        FilledTonalButton(
                            onClick = {
                                val error = onGuardar()
                                if (error != null) notice = error else notice = "Carga guardada."
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = precioNaftaActual > 0.0 && montoCargaText.isNotBlank()
                        ) {
                            Text("Guardar carga")
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Historial del mes",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (cargas.isEmpty()) {
                item {
                    Text(
                        text = "No hay cargas en este mes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(cargas, key = { it.id }) { carga ->
                    CargaNaftaCard(
                        carga = carga,
                        onDelete = { confirmarBorrarId = carga.id }
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (cargaPorBorrar != null) {
        AlertDialog(
            onDismissRequest = { confirmarBorrarId = 0L },
            title = { Text("Borrar carga") },
            text = {
                Text(
                    "Se va a borrar la carga del " +
                        FECHA_FORMAT.format(Date(cargaPorBorrar.fechaCarga)) +
                        ". Esta acción no se puede deshacer."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEliminar(cargaPorBorrar)
                        confirmarBorrarId = 0L
                        notice = "Carga borrada."
                    }
                ) { Text("Borrar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarBorrarId = 0L }) { Text("Cancelar") }
            }
        )
    }

    if (mostrarDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = utcDesdeLocal(fechaCarga)
        )
        DatePickerDialog(
            onDismissRequest = { mostrarDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        onFechaChange(localDesdeUtc(datePickerState.selectedDateMillis))
                        mostrarDatePicker = false
                    }
                ) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun CargaNaftaCard(carga: FuelLoadEntity, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = FECHA_FORMAT.format(Date(carga.fechaCarga)),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Monto: ${CostCalculator.formatCurrency(carga.monto, 0)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Litros: ${CostCalculator.formatNumber(carga.litros, 2)} l",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Precio: ${CostCalculator.formatCurrency(carga.precioPorLitro)} / l",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Borrar carga",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DatoResumen(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

private fun litrosEstimadosTexto(montoText: String, precioPorLitro: Double): String {
    val monto = CostCalculator.parseDecimal(montoText)
    if (monto == null || monto <= 0.0 || precioPorLitro <= 0.0) return "—"
    return "${CostCalculator.formatNumber(monto / precioPorLitro, 2)} l"
}

private fun localDesdeUtc(utcMillis: Long?): Long {
    val safeUtc = utcMillis ?: System.currentTimeMillis()
    val tz = TimeZone.getDefault()
    return safeUtc + tz.getOffset(safeUtc)
}

private fun utcDesdeLocal(localMillis: Long): Long {
    val tz = TimeZone.getDefault()
    return localMillis - tz.getOffset(localMillis)
}
