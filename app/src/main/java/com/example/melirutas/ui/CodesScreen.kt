package com.example.melirutas.ui

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import com.example.melirutas.ui.theme.FieldShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.melirutas.codigos.ResumenRuta
import com.example.melirutas.codigos.RutaLogic
import com.example.melirutas.cost.CostCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private enum class ResumenModo { CANTIDAD, ZONA }

private enum class HorarioEditando { PRIMERO, ULTIMO }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodesScreen(
    fechaSeleccionada: String,
    diasDisponibles: List<String>,
    resumen: ResumenRuta,
    paquetesText: String,
    paquetesEntregadosText: String,
    paradasText: String,
    puntosText: String,
    puedeEditar: Boolean,
    mensaje: String?,
    capturaZonasPath: String?,
    zonas: List<String>,
    sugerenciasZonas: List<String>,
    onSeleccionarDia: (String) -> Unit,
    onIrAHoy: () -> Unit,
    onPaquetesChange: (String) -> Unit,
    onPaquetesEntregadosChange: (String) -> Unit,
    onParadasChange: (String) -> Unit,
    onPuntosChange: (String) -> Unit,
    onMarcarPrimero: () -> Unit,
    onMarcarUltimo: () -> Unit,
    onCambiarHoraPrimero: (Int, Int) -> Unit,
    onCambiarHoraUltimo: (Int, Int) -> Unit,
    onLimpiarHorarios: () -> Unit,
    onCapturaZonaSeleccionada: (Uri) -> Unit,
    onEliminarCapturaZona: () -> Unit,
    onAgregarZona: (String) -> Unit,
    onQuitarZona: (String) -> Unit,
    onLimpiarMensaje: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var menuDiaAbierto by rememberSaveable { mutableStateOf(false) }
    var modo by rememberSaveable { mutableStateOf(ResumenModo.CANTIDAD) }
    var horarioEditando by rememberSaveable { mutableStateOf<HorarioEditando?>(null) }
    val hoy = RutaLogic.fechaDia(System.currentTimeMillis())

    LaunchedEffect(mensaje) {
        val texto = mensaje ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(texto)
        onLimpiarMensaje()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp)
        ) {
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
                            text = "Día",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        ExposedDropdownMenuBox(
                            expanded = menuDiaAbierto,
                            onExpandedChange = { menuDiaAbierto = it }
                        ) {
                            OutlinedTextField(
                                shape = FieldShape,
                                value = etiquetaDia(fechaSeleccionada, hoy),
                                onValueChange = {},
                                readOnly = true,
                                singleLine = true,
                                label = { Text("Fecha") },
                                leadingIcon = {
                                    Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                                },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(
                                        expanded = menuDiaAbierto
                                    )
                                },
                                supportingText = {
                                    Text(if (puedeEditar) "Día editable" else "Solo lectura")
                                },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = menuDiaAbierto,
                                onDismissRequest = { menuDiaAbierto = false }
                            ) {
                                diasDisponibles.forEach { dia ->
                                    DropdownMenuItem(
                                        text = { Text(etiquetaDia(dia, hoy)) },
                                        onClick = {
                                            onSeleccionarDia(dia)
                                            menuDiaAbierto = false
                                        }
                                    )
                                }
                            }
                        }
                        if (fechaSeleccionada != hoy) {
                            Spacer(Modifier.height(8.dp))
                            TextButton(onClick = onIrAHoy) {
                                Text("Volver a hoy")
                            }
                        }
                    }
                }
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = modo == ResumenModo.CANTIDAD,
                        onClick = { modo = ResumenModo.CANTIDAD },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        label = { Text("Resumen cant.", maxLines = 1) }
                    )
                    SegmentedButton(
                        selected = modo == ResumenModo.ZONA,
                        onClick = { modo = ResumenModo.ZONA },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        label = { Text("Resumen zona", maxLines = 1) }
                    )
                }
            }

            if (!puedeEditar) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        )
                    ) {
                        Text(
                            text = "Este día es de solo lectura. Los datos se cargan automáticamente.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            if (modo == ResumenModo.CANTIDAD) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            SeccionTitulo("Conteo")
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                shape = FieldShape,
                                value = paquetesText,
                                onValueChange = onPaquetesChange,
                                enabled = puedeEditar,
                                label = { Text("Paquetes (total)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                shape = FieldShape,
                                value = paquetesEntregadosText,
                                onValueChange = onPaquetesEntregadosChange,
                                enabled = puedeEditar,
                                label = { Text("Entregados") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                shape = FieldShape,
                                value = paradasText,
                                onValueChange = onParadasChange,
                                enabled = puedeEditar,
                                label = { Text("Paradas") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                shape = FieldShape,
                                value = puntosText,
                                onValueChange = onPuntosChange,
                                enabled = puedeEditar,
                                label = { Text("Puntos") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )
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
                            SeccionTitulo("Horarios")
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(
                                    onClick = onMarcarPrimero,
                                    enabled = puedeEditar,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (resumen.primera == null) "Hora Primero" else "Actualizar primero")
                                }
                                FilledTonalButton(
                                    onClick = onMarcarUltimo,
                                    enabled = puedeEditar && resumen.primera != null,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (resumen.ultima == null) "Hora Ultimo" else "Actualizar último")
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Primero: ${resumen.primera?.let { RutaLogic.formatearFechaHora(it) } ?: "—"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { horarioEditando = HorarioEditando.PRIMERO },
                                    enabled = puedeEditar
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "Editar hora del primer paquete"
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Último: ${resumen.ultima?.let { RutaLogic.formatearFechaHora(it) } ?: "—"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { horarioEditando = HorarioEditando.ULTIMO },
                                    enabled = puedeEditar
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "Editar hora del último paquete"
                                    )
                                }
                            }
                            if (resumen.primera != null || resumen.ultima != null) {
                                TextButton(onClick = onLimpiarHorarios, enabled = puedeEditar) {
                                    Text("Limpiar horarios")
                                }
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
                            SeccionTitulo("Resultado")
                            Spacer(Modifier.height(14.dp))
                            Row(Modifier.fillMaxWidth()) {
                                Metrica(
                                    valor = resumen.paquetesEntregados?.toString() ?: "—",
                                    etiqueta = "Entregados",
                                    modifier = Modifier.weight(1f)
                                )
                                Metrica(
                                    valor = resumen.paquetes?.toString() ?: "—",
                                    etiqueta = "Total",
                                    modifier = Modifier.weight(1f)
                                )
                                Metrica(
                                    valor = resumen.tasaEntrega?.let {
                                        "${CostCalculator.formatNumber(it * 100.0, 1)}%"
                                    } ?: "—",
                                    etiqueta = "% entrega",
                                    modifier = Modifier.weight(1f),
                                    destacado = true
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(Modifier.fillMaxWidth()) {
                                Metrica(
                                    valor = resumen.duracionMillis?.let { RutaLogic.formatearDuracion(it) } ?: "—",
                                    etiqueta = "Duración",
                                    modifier = Modifier.weight(1f)
                                )
                                Metrica(
                                    valor = resumen.paquetesPorHora?.let { "${CostCalculator.formatNumber(it, 1)}/h" } ?: "—",
                                    etiqueta = "Paquetes/hora",
                                    modifier = Modifier.weight(1f)
                                )
                                Metrica(
                                    valor = resumen.paradas?.toString() ?: "—",
                                    etiqueta = "Paradas",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            } else {
                item {
                    ZonasCard(
                        zonas = zonas,
                        sugerenciasZonas = sugerenciasZonas,
                        puedeEditar = puedeEditar,
                        onAgregarZona = onAgregarZona,
                        onQuitarZona = onQuitarZona
                    )
                }
                item {
                    CapturaZonaCard(
                        capturaZonasPath = capturaZonasPath,
                        puedeEditar = puedeEditar,
                        onCapturaSeleccionada = onCapturaZonaSeleccionada,
                        onEliminarCaptura = onEliminarCapturaZona
                    )
                }
            }
        }
    }
    val editando = horarioEditando
    if (editando != null) {
        val base = when (editando) {
            HorarioEditando.PRIMERO -> resumen.primera
            HorarioEditando.ULTIMO -> resumen.ultima
        } ?: System.currentTimeMillis()
        val timePickerState = rememberTimePickerState(
            initialHour = RutaLogic.horaDe(base),
            initialMinute = RutaLogic.minutoDe(base),
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { horarioEditando = null },
            title = {
                Text(
                    if (editando == HorarioEditando.PRIMERO) {
                        "Hora del primer paquete"
                    } else {
                        "Hora del último paquete"
                    }
                )
            },
            text = { TimeInput(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val hora = timePickerState.hour
                        val minuto = timePickerState.minute
                        when (editando) {
                            HorarioEditando.PRIMERO -> onCambiarHoraPrimero(hora, minuto)
                            HorarioEditando.ULTIMO -> onCambiarHoraUltimo(hora, minuto)
                        }
                        horarioEditando = null
                    }
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { horarioEditando = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun SeccionTitulo(texto: String) {
    Text(
        text = texto,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun Metrica(
    valor: String,
    etiqueta: String,
    modifier: Modifier = Modifier,
    destacado: Boolean = false
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = valor,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (destacado) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ZonasCard(
    zonas: List<String>,
    sugerenciasZonas: List<String>,
    puedeEditar: Boolean,
    onAgregarZona: (String) -> Unit,
    onQuitarZona: (String) -> Unit
) {
    var nuevaZona by rememberSaveable { mutableStateOf("") }
    val consulta = nuevaZona.trim()
    val sugerencias = if (consulta.isEmpty()) {
        sugerenciasZonas.filter { sugerida -> zonas.none { it.equals(sugerida, ignoreCase = true) } }.take(6)
    } else {
        sugerenciasZonas.filter { sugerida ->
            sugerida.contains(consulta, ignoreCase = true) && zonas.none { it.equals(sugerida, ignoreCase = true) }
        }.take(6)
    }

    fun agregar(nombre: String) {
        val limpio = nombre.trim()
        if (limpio.isEmpty()) return
        onAgregarZona(limpio)
        nuevaZona = ""
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(Modifier.padding(16.dp)) {
            SeccionTitulo("Zonas / barrios")
            Spacer(Modifier.height(10.dp))
            if (zonas.isEmpty()) {
                Text(
                    text = "Sin zonas cargadas para este día",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(zonas, key = { it.lowercase() }) { zona ->
                        InputChip(
                            selected = false,
                            onClick = { if (puedeEditar) onQuitarZona(zona) },
                            label = { Text(zona) },
                            enabled = puedeEditar,
                            trailingIcon = if (puedeEditar) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Quitar $zona",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else null
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    shape = FieldShape,
                    value = nuevaZona,
                    onValueChange = { nuevaZona = it },
                    enabled = puedeEditar,
                    label = { Text("Agregar barrio/zona") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions.Default,
                    keyboardActions = KeyboardActions(onDone = { agregar(nuevaZona) }),
                    modifier = Modifier.weight(1f)
                )
                FilledTonalIconButton(
                    onClick = { agregar(nuevaZona) },
                    enabled = puedeEditar && nuevaZona.trim().isNotEmpty()
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Agregar zona")
                }
            }
            if (puedeEditar && sugerencias.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Sugerencias",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(sugerencias, key = { "sug_${it.lowercase()}" }) { sugerida ->
                        androidx.compose.material3.AssistChip(
                            onClick = { agregar(sugerida) },
                            label = { Text(sugerida) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CapturaZonaCard(
    capturaZonasPath: String?,
    puedeEditar: Boolean,
    onCapturaSeleccionada: (Uri) -> Unit,
    onEliminarCaptura: () -> Unit
) {
    val context = LocalContext.current
    val bitmap by produceState<android.graphics.Bitmap?>(initialValue = null, capturaZonasPath) {
        value = withContext(Dispatchers.IO) {
            capturaZonasPath?.let { path ->
                val archivo = File(context.filesDir, path)
                if (archivo.exists()) BitmapFactory.decodeFile(archivo.absolutePath) else null
            }
        }
    }
    var mostrarZoom by rememberSaveable { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onCapturaSeleccionada(uri) }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onCapturaSeleccionada(uri) }

    fun abrirGaleria() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } else {
            docPicker.launch(arrayOf("image/*"))
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(Modifier.padding(16.dp)) {
            SeccionTitulo("Captura de zonas")
            Spacer(Modifier.height(10.dp))
            if (bitmap != null) {
                Image(
                    bitmap = bitmap!!.asImageBitmap(),
                    contentDescription = "Captura de zonas (tocar para ampliar)",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .clickable { mostrarZoom = true },
                    contentScale = ContentScale.Fit
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Sin captura para este día",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = ::abrirGaleria, enabled = puedeEditar) {
                    Text(if (capturaZonasPath == null) "Subir captura" else "Reemplazar")
                }
                if (capturaZonasPath != null) {
                    TextButton(onClick = onEliminarCaptura, enabled = puedeEditar) {
                        Text("Quitar")
                    }
                }
            }
        }
    }

    if (mostrarZoom && bitmap != null) {
        ZoomImagenDialog(bitmap = bitmap!!, onDismiss = { mostrarZoom = false })
    }
}

@Composable
private fun ZoomImagenDialog(
    bitmap: android.graphics.Bitmap,
    onDismiss: () -> Unit
) {
    var escala by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nuevaEscala = (escala * zoom).coerceIn(1f, 5f)
                        val nuevoOffset = if (nuevaEscala > 1f) offset + pan else Offset.Zero
                        escala = nuevaEscala
                        offset = nuevoOffset
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Captura de zonas ampliada",
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = escala,
                        scaleY = escala,
                        translationX = offset.x,
                        translationY = offset.y
                    ),
                contentScale = ContentScale.Fit
            )
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            ) {
                Text("Cerrar", color = Color.White)
            }
        }
    }
}

private fun etiquetaDia(fecha: String, hoy: String): String =
    if (fecha == hoy) {
        "Hoy · ${RutaLogic.formatearDia(fecha)}"
    } else {
        RutaLogic.formatearDia(fecha)
    }
