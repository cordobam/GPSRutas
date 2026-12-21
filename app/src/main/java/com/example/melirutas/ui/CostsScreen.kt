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
import androidx.compose.foundation.lazy.LazyListScope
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.example.melirutas.ui.theme.FieldShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import com.example.melirutas.cost.PeajeDireccion
import com.example.melirutas.cost.Semana
import com.example.melirutas.data.db.TripEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val FECHA_FORMAT = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
private val SEMANA_FORMAT = SimpleDateFormat("dd/MM", Locale.getDefault())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CostsScreen(
    modo: CostosModo,
    fechaViaje: Long,
    kmInicialText: String,
    kmFinalText: String,
    pagoViajeText: String,
    peajeUsado: Boolean,
    peajeDireccion: PeajeDireccion,
    kmRecorridosText: String,
    litrosText: String,
    costoTotalText: String,
    tarifaPeajeText: String,
    pagoText: String,
    peajeTotalText: String,
    netoText: String,
    netoNegativo: Boolean,
    historial: List<TripEntity>,
    todosCerrados: List<TripEntity>,
    semanaInicio: Long,
    viajesSeleccionados: Set<Long>,
    onModoChange: (CostosModo) -> Unit,
    onFechaChange: (Long) -> Unit,
    onKmInicialChange: (String) -> Unit,
    onKmFinalChange: (String) -> Unit,
    onPagoViajeChange: (String) -> Unit,
    onPeajeUsadoChange: (Boolean) -> Unit,
    onPeajeDireccionChange: (PeajeDireccion) -> Unit,
    onNuevoViaje: () -> Unit,
    onEliminarViaje: (TripEntity) -> Unit,
    onSemanaAnterior: () -> Unit,
    onSemanaSiguiente: () -> Unit,
    onSemanaActual: () -> Unit,
    onToggleViaje: (Long) -> Unit,
    onMarcarPagados: (Boolean) -> Unit,
    onMarcarCobroMl: (Boolean) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var notice by remember { mutableStateOf<String?>(null) }
    var confirmarBorrarId by rememberSaveable { mutableStateOf(0L) }
    var mostrarDatePicker by remember { mutableStateOf(false) }

    val viajePorBorrar = historial.firstOrNull { it.id == confirmarBorrarId }

    val viajesSemana = todosCerrados.filter { Semana.contiene(semanaInicio, it.fechaInicio) }
    val semanaActual = Semana.inicioDe(System.currentTimeMillis())
    val etiquetaSemana =
        SEMANA_FORMAT.format(Date(semanaInicio)) + " al " +
            SEMANA_FORMAT.format(Date(Semana.masDias(semanaInicio, 6)))

    LaunchedEffect(notice) {
        val message = notice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        notice = null
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(Modifier.height(4.dp)) }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = modo == CostosModo.VIAJE,
                        onClick = { onModoChange(CostosModo.VIAJE) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        label = { Text("Viaje") }
                    )
                    SegmentedButton(
                        selected = modo == CostosModo.CONSOLIDADO,
                        onClick = { onModoChange(CostosModo.CONSOLIDADO) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        label = { Text("Consolidado") }
                    )
                }
            }

            if (modo == CostosModo.VIAJE) {
                viajeFormulario(
                    fechaViaje = fechaViaje,
                    kmInicialText = kmInicialText,
                    kmFinalText = kmFinalText,
                    pagoViajeText = pagoViajeText,
                    peajeUsado = peajeUsado,
                    peajeDireccion = peajeDireccion,
                    kmRecorridosText = kmRecorridosText,
                    litrosText = litrosText,
                    costoTotalText = costoTotalText,
                    tarifaPeajeText = tarifaPeajeText,
                    pagoText = pagoText,
                    peajeTotalText = peajeTotalText,
                    netoText = netoText,
                    netoNegativo = netoNegativo,
                    historial = historial,
                    onPedirFecha = { mostrarDatePicker = true },
                    onKmInicialChange = onKmInicialChange,
                    onKmFinalChange = onKmFinalChange,
                    onPagoViajeChange = onPagoViajeChange,
                    onPeajeUsadoChange = onPeajeUsadoChange,
                    onPeajeDireccionChange = onPeajeDireccionChange,
                    onNuevoViaje = onNuevoViaje,
                    onEliminarViaje = { viaje ->
                        confirmarBorrarId = viaje.id
                    }
                )
            } else {
                consolidado(
                    etiquetaSemana = etiquetaSemana,
                    semanaActual = semanaActual,
                    semanaInicio = semanaInicio,
                    viajesSemana = viajesSemana,
                    viajesSeleccionados = viajesSeleccionados,
                    onSemanaAnterior = onSemanaAnterior,
                    onSemanaSiguiente = onSemanaSiguiente,
                    onSemanaActual = onSemanaActual,
                    onToggleViaje = onToggleViaje,
                    onMarcarPagados = onMarcarPagados,
                    onMarcarCobroMl = onMarcarCobroMl
                )
            }
        }
    }

    if (viajePorBorrar != null) {
        AlertDialog(
            onDismissRequest = { confirmarBorrarId = 0L },
            title = { Text("Borrar viaje") },
            text = {
                Text(
                    "Se va a borrar el viaje del " +
                        FECHA_FORMAT.format(Date(viajePorBorrar.fechaInicio)) +
                        ". Esta acción no se puede deshacer."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEliminarViaje(viajePorBorrar)
                        confirmarBorrarId = 0L
                        notice = "Viaje borrado."
                    }
                ) {
                    Text("Borrar")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarBorrarId = 0L }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (mostrarDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = utcDesdeLocal(fechaViaje)
        )
        DatePickerDialog(
            onDismissRequest = { mostrarDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        onFechaChange(localDesdeUtc(datePickerState.selectedDateMillis))
                        mostrarDatePicker = false
                    }
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDatePicker = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

/** Sección Viaje: el formulario del viaje en curso más su historial de 7 días. */
@OptIn(ExperimentalMaterial3Api::class)
private fun LazyListScope.viajeFormulario(
    fechaViaje: Long,
    kmInicialText: String,
    kmFinalText: String,
    pagoViajeText: String,
    peajeUsado: Boolean,
    peajeDireccion: PeajeDireccion,
    kmRecorridosText: String,
    litrosText: String,
    costoTotalText: String,
    tarifaPeajeText: String,
    pagoText: String,
    peajeTotalText: String,
    netoText: String,
    netoNegativo: Boolean,
    historial: List<TripEntity>,
    onPedirFecha: () -> Unit,
    onKmInicialChange: (String) -> Unit,
    onKmFinalChange: (String) -> Unit,
    onPagoViajeChange: (String) -> Unit,
    onPeajeUsadoChange: (Boolean) -> Unit,
    onPeajeDireccionChange: (PeajeDireccion) -> Unit,
    onNuevoViaje: () -> Unit,
    onEliminarViaje: (TripEntity) -> Unit
) {
    item {
        OutlinedButton(
            onClick = onPedirFecha,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Icon(Icons.Filled.CalendarMonth, contentDescription = null)
            Spacer(Modifier.size(10.dp))
            Text(
                text = "Fecha del viaje: " + FECHA_FORMAT.format(Date(fechaViaje)),
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }

    item {
        OutlinedTextField(
            shape = FieldShape,
            value = pagoViajeText,
            onValueChange = onPagoViajeChange,
            label = { Text("Me pagan por el viaje") },
            prefix = { Text("$ ") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )
    }

    item {
        OutlinedTextField(
            shape = FieldShape,
            value = kmInicialText,
            onValueChange = onKmInicialChange,
            label = { Text("Km inicial (odómetro)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )
    }

    item {
        OutlinedTextField(
            shape = FieldShape,
            value = kmFinalText,
            onValueChange = onKmFinalChange,
            label = { Text("Km final (odómetro)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )
    }

    item {
        PeajeCard(
            usado = peajeUsado,
            direccion = peajeDireccion,
            tarifa = tarifaPeajeText,
            total = peajeTotalText,
            onUsadoChange = onPeajeUsadoChange,
            onDireccionChange = onPeajeDireccionChange
        )
    }

    item {
        ResultsCard(
            kmRecorridos = kmRecorridosText,
            litros = litrosText,
            costoCombustible = costoTotalText,
            peajeTotal = peajeTotalText,
            pago = pagoText,
            neto = netoText,
            netoNegativo = netoNegativo
        )
    }

    item {
        FilledTonalButton(
            onClick = onNuevoViaje,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Nuevo viaje", style = MaterialTheme.typography.bodyLarge)
        }
    }

    item {
        Text(
            text = "Historial de viajes (últimos 7 días)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 8.dp)
        )
    }

    if (historial.isEmpty()) {
        item {
            Text(
                text = "No hay viajes cargados en los últimos 7 días. Terminá un viaje tocando \"Nuevo viaje\".",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        items(historial, key = { it.id }) { trip ->
            TripHistoryCard(
                trip = trip,
                onDelete = { onEliminarViaje(trip) }
            )
        }
    }

    item { Spacer(Modifier.height(18.dp)) }
}

/** Sección Consolidado: semana de lunes a domingo, viajes marcados y total de nafta. */
@OptIn(ExperimentalMaterial3Api::class)
private fun LazyListScope.consolidado(
    etiquetaSemana: String,
    semanaActual: Long,
    semanaInicio: Long,
    viajesSemana: List<TripEntity>,
    viajesSeleccionados: Set<Long>,
    onSemanaAnterior: () -> Unit,
    onSemanaSiguiente: () -> Unit,
    onSemanaActual: () -> Unit,
    onToggleViaje: (Long) -> Unit,
    onMarcarPagados: (Boolean) -> Unit,
    onMarcarCobroMl: (Boolean) -> Unit
) {
    val seleccionados = viajesSemana.filter { it.id in viajesSeleccionados }
    val marcados = seleccionados.size
    val conPago = seleccionados.filter { it.pagoViaje != null && costoCombustibleDe(it) != null }
    val totalNafta = seleccionados.sumOf { costoCombustibleDe(it) ?: 0.0 }
    val totalPeaje = seleccionados.sumOf { peajeDe(it) ?: 0.0 }
    val totalNaftaConPago = conPago.sumOf { costoCombustibleDe(it) ?: 0.0 }
    val totalPeajeConPago = conPago.sumOf { peajeDe(it) ?: 0.0 }
    val totalCobrado = conPago.sumOf { it.pagoViaje ?: 0.0 }
    val totalNeto = totalCobrado - totalNaftaConPago - totalPeajeConPago
    val fueraDelNeto = seleccionados.size - conPago.size

    item {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onSemanaAnterior) {
                Icon(
                    imageVector = Icons.Filled.ChevronLeft,
                    contentDescription = "Semana anterior"
                )
            }
            Text(
                text = "Semana $etiquetaSemana",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            IconButton(onClick = onSemanaSiguiente) {
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = "Semana siguiente"
                )
            }
        }
    }

    if (semanaInicio != semanaActual) {
        item {
            FilledTonalButton(
                onClick = onSemanaActual,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Ir a la semana actual")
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
            Column(Modifier.padding(20.dp)) {
                Text(
                    text = "$marcados de ${viajesSemana.size} viajes marcados",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.height(8.dp))
                ResultRow(
                    label = "Nafta de los marcados",
                    value = CostCalculator.formatCurrency(totalNafta)
                )
                Spacer(Modifier.height(4.dp))
                ResultRow(
                    label = "Peajes de los marcados",
                    value = CostCalculator.formatCurrency(totalPeaje)
                )
                if (conPago.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Neto de ${conPago.size} viajes con pago",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = CostCalculator.formatCurrency(totalNeto),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (totalNeto < 0.0) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    ResultRow("Cobrado", CostCalculator.formatCurrency(totalCobrado))
                    Spacer(Modifier.height(4.dp))
                    ResultRow("Nafta (con pago)", CostCalculator.formatCurrency(totalNaftaConPago))
                    Spacer(Modifier.height(4.dp))
                    ResultRow("Peajes (con pago)", CostCalculator.formatCurrency(totalPeajeConPago))
                } else if (seleccionados.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Cargá \"me pagan\" y completá los km para ver el neto.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                if (fueraDelNeto > 0 && conPago.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "$fueraDelNeto viaje(s) sin pago o sin km no incluido(s) en el neto.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }

    if (viajesSemana.isNotEmpty()) {
        item {
            val hayNaftaPendiente = seleccionados.any { it.pagadoEn == null }
            val hayNaftaSaldada = seleccionados.any { it.pagadoEn != null }
            val hayMlPendiente = seleccionados.any { it.cobroMlEn == null }
            val hayMlCobrado = seleccionados.any { it.cobroMlEn != null }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Nafta",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FilledTonalButton(
                        onClick = { onMarcarPagados(true) },
                        enabled = hayNaftaPendiente,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Nafta saldada")
                    }
                    OutlinedButton(
                        onClick = { onMarcarPagados(false) },
                        enabled = hayNaftaSaldada,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Nafta pendiente")
                    }
                }
                Text(
                    text = "Mercado Libre",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FilledTonalButton(
                        onClick = { onMarcarCobroMl(true) },
                        enabled = hayMlPendiente,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("ML cobrado")
                    }
                    OutlinedButton(
                        onClick = { onMarcarCobroMl(false) },
                        enabled = hayMlCobrado,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("ML pendiente")
                    }
                }
            }
        }
    }

    if (viajesSemana.isEmpty()) {
        item {
            Text(
                text = "No hay viajes cerrados en esa semana.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        items(viajesSemana, key = { it.id }) { trip ->
            ConsolidadoTripCard(
                trip = trip,
                marcado = trip.id in viajesSeleccionados,
                onToggle = { onToggleViaje(trip.id) }
            )
        }
    }

    item { Spacer(Modifier.height(18.dp)) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeajeCard(
    usado: Boolean,
    direccion: PeajeDireccion,
    tarifa: String,
    total: String,
    onUsadoChange: (Boolean) -> Unit,
    onDireccionChange: (PeajeDireccion) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = usado, onCheckedChange = onUsadoChange)
                Text(
                    text = "Usé peaje",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (usado) {
                Spacer(Modifier.height(8.dp))
                val opciones = PeajeDireccion.values()
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    opciones.forEachIndexed { index, opcion ->
                        SegmentedButton(
                            selected = direccion == opcion,
                            onClick = { onDireccionChange(opcion) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = opciones.size
                            ),
                            label = { Text(opcion.etiqueta) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Peaje por cruce",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = tarifa,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Total peaje",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = total,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "El precio por cruce se configura en Config.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ResultsCard(
    kmRecorridos: String,
    litros: String,
    costoCombustible: String,
    peajeTotal: String,
    pago: String,
    neto: String,
    netoNegativo: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(Modifier.padding(20.dp)) {
            ResultRow("Km recorridos", kmRecorridos)
            Spacer(Modifier.height(8.dp))
            ResultRow("Litros a cargar", litros)
            Spacer(Modifier.height(8.dp))
            ResultRow("Costo combustible", costoCombustible)
            Spacer(Modifier.height(8.dp))
            ResultRow("Peaje", peajeTotal)
            Spacer(Modifier.height(8.dp))
            ResultRow("Me pagan", pago)
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Me queda",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = neto,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = if (netoNegativo) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                }
            )
        }
    }
}

@Composable
private fun ResultRow(label: String, value: String) {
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

@Composable
private fun TripHistoryCard(trip: TripEntity, onDelete: () -> Unit) {
    val km = CostCalculator.recorrido(trip.kmInicial, trip.kmFinal)
    val litros = CostCalculator.litros(km, trip.rendimiento)
    val costo = costoCombustibleDe(trip)
    val peaje = peajeDe(trip)
    val neto = CostCalculator.neto(trip.pagoViaje, costo, peaje)
    val fecha = trip.fechaInicio

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = FECHA_FORMAT.format(Date(fecha)),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (trip.pagadoEn != null) {
                        Spacer(Modifier.size(8.dp))
                        EtiquetaEstado(
                            texto = "Nafta saldada",
                            container = MaterialTheme.colorScheme.tertiaryContainer,
                            content = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    if (trip.cobroMlEn != null) {
                        Spacer(Modifier.size(8.dp))
                        EtiquetaEstado(
                            texto = "ML cobrado",
                            container = MaterialTheme.colorScheme.secondaryContainer,
                            content = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Km: " + (km?.let { CostCalculator.formatNumber(it, 1) } ?: "—"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Litros: " + (litros?.let { CostCalculator.formatNumber(it, 2) } ?: "—"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Combustible: " + monto(costo),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Peaje: " + monto(peaje ?: 0.0),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Me pagan: " + monto(trip.pagoViaje),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Neto: " + monto(neto),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (neto != null && neto < 0.0) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Borrar viaje",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ConsolidadoTripCard(trip: TripEntity, marcado: Boolean, onToggle: () -> Unit) {
    val km = CostCalculator.recorrido(trip.kmInicial, trip.kmFinal)
    val litros = CostCalculator.litros(km, trip.rendimiento)
    val costo = costoCombustibleDe(trip)
    val peaje = peajeDe(trip)
    val neto = CostCalculator.neto(trip.pagoViaje, costo, peaje)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = FECHA_FORMAT.format(Date(trip.fechaInicio)),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (trip.pagadoEn != null) {
                        Spacer(Modifier.size(8.dp))
                        EtiquetaEstado(
                            texto = "Nafta saldada",
                            container = MaterialTheme.colorScheme.tertiaryContainer,
                            content = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    if (trip.cobroMlEn != null) {
                        Spacer(Modifier.size(8.dp))
                        EtiquetaEstado(
                            texto = "ML cobrado",
                            container = MaterialTheme.colorScheme.secondaryContainer,
                            content = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Km: " + (km?.let { CostCalculator.formatNumber(it, 1) } ?: "—"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Litros: " + (litros?.let { CostCalculator.formatNumber(it, 2) } ?: "—"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Combustible: " + monto(costo),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Peaje: " + monto(peaje ?: 0.0),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Me pagan: " + monto(trip.pagoViaje),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Neto: " + monto(neto),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (neto != null && neto < 0.0) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
            }
            Checkbox(checked = marcado, onCheckedChange = { onToggle() })
        }
    }
}

@Composable
private fun EtiquetaEstado(
    texto: String,
    container: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color
) {
    Surface(
        color = container,
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = content,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

private fun costoCombustibleDe(trip: TripEntity): Double? =
    CostCalculator.costo(
        CostCalculator.litros(
            CostCalculator.recorrido(trip.kmInicial, trip.kmFinal),
            trip.rendimiento
        ),
        trip.precioPorLitro
    )

private fun peajeDe(trip: TripEntity): Double? =
    if (trip.peajeDireccion != null || trip.peajeMonto != null) trip.peajeMonto else null

private fun monto(value: Double?): String =
    value?.let { CostCalculator.formatCurrency(it) } ?: "—"

/**
 * El DatePicker devuelve medianoche UTC; esto lo convierte a mediodía local de esa
 * fecha, para que el huso no corra el día.
 */
private fun localDesdeUtc(utcMillis: Long?): Long {
    val fuente = utcMillis ?: return System.currentTimeMillis()
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = fuente }
    return Calendar.getInstance().apply {
        clear()
        set(
            utc.get(Calendar.YEAR),
            utc.get(Calendar.MONTH),
            utc.get(Calendar.DAY_OF_MONTH),
            12,
            0,
            0
        )
    }.timeInMillis
}

/** Inversa de [localDesdeUtc]: la fecha local en el formato UTC que espera el DatePicker. */
private fun utcDesdeLocal(localMillis: Long): Long {
    val local = Calendar.getInstance().apply { timeInMillis = localMillis }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(
            local.get(Calendar.YEAR),
            local.get(Calendar.MONTH),
            local.get(Calendar.DAY_OF_MONTH),
            12,
            0,
            0
        )
    }.timeInMillis
}
