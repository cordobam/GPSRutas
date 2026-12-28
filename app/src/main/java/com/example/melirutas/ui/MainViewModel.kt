package com.example.melirutas.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.melirutas.codigos.RutaLogic
import com.example.melirutas.codigos.ResumenRuta
import com.example.melirutas.codigos.ValidacionConteo
import com.example.melirutas.cost.CostCalculator
import com.example.melirutas.cost.Mes
import com.example.melirutas.cost.PeajeDireccion
import com.example.melirutas.cost.Semana
import com.example.melirutas.data.AppPreferences
import com.example.melirutas.data.FuelLoadRepository
import com.example.melirutas.data.RepartoPreferences
import com.example.melirutas.data.ResumenRutaRepository
import com.example.melirutas.data.TripRepository
import com.example.melirutas.data.ZonasAppPreferences
import com.example.melirutas.data.db.FuelLoadEntity
import com.example.melirutas.data.db.MeliRutasDatabase
import com.example.melirutas.data.db.ResumenRutaEntity
import com.example.melirutas.data.db.TripEntity
import com.example.melirutas.reparto.ZonaApp
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

/** Pestañas de la barra inferior. */
enum class AppTab { LOTE, REPARTO, COSTOS, RESUMEN, CONFIG, PERFIL, CARGA_NAFTA }

/** Secciones de la pestaña Costos. */
enum class CostosModo { VIAJE, CONSOLIDADO }

/** Secciones de la pantalla de perfil. */
enum class PerfilModo { ACTIVIDAD, RENDIMIENTO }

/** Métricas acumuladas que se muestran en la pantalla de perfil. */
data class PerfilEstadisticas(
    val viajes: String,
    val kmTotales: String,
    val kmPromedio: String,
    val cobrado: String,
    val nafta: String,
    val peaje: String,
    val neto: String,
    val netoPromedio: String,
    val mejorViaje: String,
    val estadoPagos: String,
    val paquetes: String,
    val paquetesEntregados: String,
    val paquetesTotales: String,
    val tasaEntrega: String,
    val paradas: String,
    val puntos: String,
    val paradasPromedio: String,
    val puntosPromedio: String,
    val diasConResumen: String,
    val duracionPromedio: String,
    val paquetesPorHora: String,
    val mejorDia: String,
    val mejorDiaRendimiento: String
)

data class CargaNaftaResumen(
    val cantidad: String,
    val totalMonto: String,
    val totalLitros: String
)

private fun kmDe(viaje: TripEntity): Double? =
    CostCalculator.recorrido(viaje.kmInicial, viaje.kmFinal)

private fun naftaDe(viaje: TripEntity): Double? =
    CostCalculator.costo(
        CostCalculator.litros(kmDe(viaje), viaje.rendimiento),
        viaje.precioPorLitro
    )

private fun peajeDe(viaje: TripEntity): Double? = viaje.peajeMonto

private fun netoDe(viaje: TripEntity): Double? =
    CostCalculator.neto(viaje.pagoViaje, naftaDe(viaje), peajeDe(viaje))

/**
 * Estado de nivel app: pestaña activa, resumen de ruta y calculadora de costos.
 * Sobrevive a rotación de pantalla; además el viaje en curso se autoguarda en la DB.
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = AppPreferences(application)
    private val zonasAppPrefs = ZonasAppPreferences(application)
    private val repartoPrefs = RepartoPreferences(application)
    private val database = MeliRutasDatabase.getInstance(application)
    private val repository = TripRepository(database.tripDao())
    private val resumenRepository = ResumenRutaRepository(database.resumenRutaDao())
    private val fuelLoadRepository = FuelLoadRepository(database.fuelLoadDao())

    private val _selectedTab = MutableStateFlow(AppTab.LOTE)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _kmInicialText = MutableStateFlow("")
    val kmInicialText: StateFlow<String> = _kmInicialText.asStateFlow()

    private val _kmFinalText = MutableStateFlow("")
    val kmFinalText: StateFlow<String> = _kmFinalText.asStateFlow()

    private val _rendimientoText = MutableStateFlow(plainNumber(prefs.kmPerLiter.value))
    val rendimientoText: StateFlow<String> = _rendimientoText.asStateFlow()

    private val _precioText = MutableStateFlow(plainNumber(prefs.pricePerLiter.value))
    val precioText: StateFlow<String> = _precioText.asStateFlow()

    /** Precio de la nafta por litro ("$ 1.500,00"). */
    val precioNaftaActualText: StateFlow<String> = prefs.pricePerLiter
        .map { CostCalculator.formatCurrency(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, CostCalculator.formatCurrency(0.0))

    /** Rendimiento del auto ("12,5 km/l") o "—" si no está configurado. */
    val rendimientoActualText: StateFlow<String> = prefs.kmPerLiter
        .map { kmPorLitro ->
            if (kmPorLitro <= 0.0) {
                SIN_DATO
            } else {
                "${CostCalculator.formatNumber(kmPorLitro, 2)} km/l"
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SIN_DATO)

    private val _pagoViajeText = MutableStateFlow("")
    val pagoViajeText: StateFlow<String> = _pagoViajeText.asStateFlow()

    private val _peajeUsado = MutableStateFlow(false)
    val peajeUsado: StateFlow<Boolean> = _peajeUsado.asStateFlow()

    private val _peajeDireccion = MutableStateFlow(PeajeDireccion.IDA_VUELTA)
    val peajeDireccion: StateFlow<PeajeDireccion> = _peajeDireccion.asStateFlow()

    private val _precioPeajeText = MutableStateFlow(plainNumber(prefs.tollPrice.value))
    val precioPeajeText: StateFlow<String> = _precioPeajeText.asStateFlow()

    private val _nuevaZonaAppText = MutableStateFlow("")
    val nuevaZonaAppText: StateFlow<String> = _nuevaZonaAppText.asStateFlow()

    val zonasApp: StateFlow<List<ZonaApp>> = zonasAppPrefs.zonasApp

    /** Fecha elegida para el viaje en curso (la usa el date picker de Costos). */
    private val _fechaViaje = MutableStateFlow(System.currentTimeMillis())
    val fechaViaje: StateFlow<Long> = _fechaViaje.asStateFlow()

    private val _fechaResumenSeleccionada =
        MutableStateFlow(RutaLogic.fechaDia(System.currentTimeMillis()))
    val fechaResumenSeleccionada: StateFlow<String> = _fechaResumenSeleccionada.asStateFlow()

    private val _diaResumenElegidoManualmente = MutableStateFlow(false)

    val diaEditableResumen: StateFlow<String> = _fechaViaje
        .map { RutaLogic.fechaDia(it) }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            RutaLogic.fechaDia(System.currentTimeMillis())
        )

    private val diasConViajes: Flow<Set<String>> = combine(
        repository.viajeAbierto(),
        repository.todosLosViajes()
    ) { abierto, cerrados ->
        (listOfNotNull(abierto) + cerrados)
            .map { RutaLogic.fechaDia(it.fechaInicio) }
            .toSet()
    }

    val diasDisponibles: StateFlow<List<String>> = combine(
        diasConViajes,
        resumenRepository.fechasConResumen(),
        _fechaResumenSeleccionada,
        diaEditableResumen
    ) { conViajes, conResumen, seleccionada, editable ->
        (conViajes + conResumen +
            RutaLogic.fechaDia(System.currentTimeMillis()) +
            editable +
            seleccionada).sortedDescending()
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        listOf(RutaLogic.fechaDia(System.currentTimeMillis()))
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val resumenDelDia: StateFlow<ResumenRuta> = _fechaResumenSeleccionada
        .flatMapLatest { resumenRepository.porFecha(it) }
        .map { RutaLogic.resumen(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, RutaLogic.resumen(null))

    private val _paquetesText = MutableStateFlow("")
    val paquetesText: StateFlow<String> = _paquetesText.asStateFlow()

    private val _paquetesEntregadosText = MutableStateFlow("")
    val paquetesEntregadosText: StateFlow<String> = _paquetesEntregadosText.asStateFlow()

    private val _paradasText = MutableStateFlow("")
    val paradasText: StateFlow<String> = _paradasText.asStateFlow()

    private val _puntosText = MutableStateFlow("")
    val puntosText: StateFlow<String> = _puntosText.asStateFlow()

    private val _primerPedidoEn = MutableStateFlow<Long?>(null)
    private val _ultimoPedidoEn = MutableStateFlow<Long?>(null)
    private val _capturaZonasPath = MutableStateFlow<String?>(null)
    val capturaZonasPath: StateFlow<String?> = _capturaZonasPath.asStateFlow()

    private val _zonas = MutableStateFlow<List<String>>(emptyList())
    val zonas: StateFlow<List<String>> = _zonas.asStateFlow()

    val puedeEditarResumen: StateFlow<Boolean> = combine(
        _fechaResumenSeleccionada,
        diaEditableResumen
    ) { seleccionada, editable ->
        seleccionada == RutaLogic.fechaDia(System.currentTimeMillis()) || seleccionada == editable
    }.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    private val _mensajeResumen = MutableStateFlow<String?>(null)
    val mensajeResumen: StateFlow<String?> = _mensajeResumen.asStateFlow()

    private val kmRecorrido = combine(_kmInicialText, _kmFinalText) { inicial, fin ->
        CostCalculator.recorrido(
            CostCalculator.parseDecimal(inicial),
            CostCalculator.parseDecimal(fin)
        )
    }

    private val litrosEstimados = combine(kmRecorrido, _rendimientoText) { km, rendimiento ->
        CostCalculator.litros(km, CostCalculator.parseDecimal(rendimiento))
    }

    /** Km recorridos formateados ("350 km") o "—" si falta algún dato. */
    val kmRecorridosText: StateFlow<String> = kmRecorrido
        .map { km -> km?.let { "${CostCalculator.formatNumber(it, 1)} km" } ?: SIN_DATO }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SIN_DATO)

    /** Litros a cargar ("35 l") o "—". */
    val litrosText: StateFlow<String> = litrosEstimados
        .map { litros -> litros?.let { "${CostCalculator.formatNumber(it, 2)} l" } ?: SIN_DATO }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SIN_DATO)

    private val costoCombustible = combine(litrosEstimados, _precioText) { litros, precio ->
        CostCalculator.costo(litros, CostCalculator.parseDecimal(precio))
    }

    /** Costo total ("$ 52.500,00") o "—". */
    val costoTotalText: StateFlow<String> = costoCombustible
        .map { costo -> costo?.let { CostCalculator.formatCurrency(it) } ?: SIN_DATO }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SIN_DATO)

    private val pago = _pagoViajeText.map { CostCalculator.parseDecimal(it) }

    private val peajeTotal = combine(_peajeUsado, _peajeDireccion, prefs.tollPrice) { usado, direccion, tarifa ->
        if (usado) CostCalculator.peaje(tarifa, direccion) else null
    }

    /** Pago del viaje ("$ 80.000,00") o "—". */
    val pagoText: StateFlow<String> = pago
        .map { valor -> valor?.let { CostCalculator.formatCurrency(it) } ?: SIN_DATO }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SIN_DATO)

    /** Precio del peaje por cruce ("$ 1.500,00"). */
    val tarifaPeajeText: StateFlow<String> = prefs.tollPrice
        .map { CostCalculator.formatCurrency(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, CostCalculator.formatCurrency(0.0))

    /** Peaje total del viaje ("$ 3.000,00") o "$ 0,00" si no se usó. */
    val peajeTotalText: StateFlow<String> = peajeTotal
        .map { valor -> valor?.let { CostCalculator.formatCurrency(it) } ?: CostCalculator.formatCurrency(0.0) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, CostCalculator.formatCurrency(0.0))

    private val neto = combine(pago, costoCombustible, peajeTotal) { pago, costo, peaje ->
        CostCalculator.neto(pago, costo, peaje)
    }

    /** Lo que queda después de combustible y peaje ("$ 26.500,00") o "—". */
    val netoText: StateFlow<String> = neto
        .map { valor -> valor?.let { CostCalculator.formatCurrency(it) } ?: SIN_DATO }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SIN_DATO)

    val netoNegativo: StateFlow<Boolean> = neto
        .map { valor -> valor != null && valor < 0.0 }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Viajes finalizados de los últimos 7 días, del más reciente al más viejo. */
    val historial: StateFlow<List<TripEntity>> = repository.historial()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Todos los viajes cerrados: los que se agrupan por semana en el consolidado. */
    val todosCerrados: StateFlow<List<TripEntity>> = repository.todosLosViajes()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val todosLosResumenes: StateFlow<List<ResumenRutaEntity>> =
        resumenRepository.todosLosResumenes()
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Mes seleccionado en la pantalla de perfil. */
    private val _perfilMesInicio = MutableStateFlow(Mes.inicioDe(System.currentTimeMillis()))
    val perfilMesInicio: StateFlow<Long> = _perfilMesInicio.asStateFlow()

    /** Estadísticas del mes seleccionado que se muestran en la pantalla de perfil. */
    val perfilEstadisticas: StateFlow<PerfilEstadisticas> = combine(
        todosCerrados,
        todosLosResumenes,
        _perfilMesInicio
    ) { viajes, resumenes, mesInicio ->
        val viajes = viajes.filter { Mes.contiene(mesInicio, it.fechaInicio) }
        val resumenes = resumenes.filter { Mes.pertenece(it.fecha, mesInicio) }
        val conPago = viajes.filter { it.pagoViaje != null && naftaDe(it) != null }
        val totalKm = viajes.sumOf { kmDe(it) ?: 0.0 }
        val totalNafta = viajes.sumOf { naftaDe(it) ?: 0.0 }
        val totalPeaje = viajes.sumOf { peajeDe(it) ?: 0.0 }
        val totalCobrado = conPago.sumOf { it.pagoViaje ?: 0.0 }
        val totalNaftaConPago = conPago.sumOf { naftaDe(it) ?: 0.0 }
        val totalPeajeConPago = conPago.sumOf { peajeDe(it) ?: 0.0 }
        val totalNeto = totalCobrado - totalNaftaConPago - totalPeajeConPago
        val mejor = conPago
            .mapNotNull { viaje -> netoDe(viaje)?.let { viaje to it } }
            .maxByOrNull { it.second }
        val naftaSaldados = viajes.count { it.pagadoEn != null }
        val mlCobrados = viajes.count { it.cobroMlEn != null }
        val resumenesDelDia = resumenes.map { it to RutaLogic.resumen(it) }
        val duraciones = resumenesDelDia.mapNotNull { it.second.duracionMillis }
        val porHora = resumenesDelDia.mapNotNull { it.second.paquetesPorHora }
        val totalPaquetes = resumenes.sumOf { it.paquetes ?: 0 }
        val totalEntregados = resumenes.sumOf { it.paquetesEntregados ?: 0 }
        val totalParadas = resumenes.sumOf { it.paradas ?: 0 }
        val totalPuntos = resumenes.sumOf { it.puntos ?: 0 }
        val diasConResumen = resumenes.size
        val mejorDia = resumenesDelDia
            .mapNotNull { (entity, resumen) ->
                resumen.paquetesPorHora?.let { entity to it }
            }
            .maxByOrNull { it.second }

        PerfilEstadisticas(
            viajes = viajes.size.toString(),
            kmTotales = "${CostCalculator.formatNumber(totalKm, 1)} km",
            kmPromedio = if (viajes.isEmpty()) SIN_DATO
            else "${CostCalculator.formatNumber(totalKm / viajes.size, 1)} km",
            cobrado = CostCalculator.formatCurrency(totalCobrado, 0),
            nafta = CostCalculator.formatCurrency(totalNafta),
            peaje = CostCalculator.formatCurrency(totalPeaje),
            neto = CostCalculator.formatCurrency(totalNeto, 0),
            netoPromedio = if (conPago.isEmpty()) SIN_DATO
            else CostCalculator.formatCurrency(totalNeto / conPago.size, 0),
            mejorViaje = mejor?.let { (viaje, monto) ->
                val fecha = java.text.SimpleDateFormat("dd/MM/yy", java.util.Locale.getDefault())
                    .format(java.util.Date(viaje.fechaInicio))
                "$fecha · ${CostCalculator.formatCurrency(monto, 0)}"
            } ?: SIN_DATO,
            estadoPagos = "$naftaSaldados nafta sald. · $mlCobrados ML cobr.",
            paquetes = totalEntregados.toString(),
            paquetesEntregados = totalEntregados.toString(),
            paquetesTotales = totalPaquetes.toString(),
            tasaEntrega = if (totalPaquetes <= 0) SIN_DATO
            else "${CostCalculator.formatNumber(totalEntregados.toDouble() / totalPaquetes.toDouble() * 100.0, 1)}%",
            paradas = totalParadas.toString(),
            puntos = totalPuntos.toString(),
            paradasPromedio = if (diasConResumen == 0) SIN_DATO
            else CostCalculator.formatNumber(totalParadas.toDouble() / diasConResumen, 1),
            puntosPromedio = if (diasConResumen == 0) SIN_DATO
            else CostCalculator.formatNumber(totalPuntos.toDouble() / diasConResumen, 1),
            diasConResumen = diasConResumen.toString(),
            duracionPromedio = if (duraciones.isEmpty()) SIN_DATO
            else RutaLogic.formatearDuracion(duraciones.sum() / duraciones.size),
            paquetesPorHora = if (porHora.isEmpty()) SIN_DATO
            else "${CostCalculator.formatNumber(porHora.sum() / porHora.size, 1)} paq/h",
            mejorDia = mejorDia?.let { (entity, _) ->
                RutaLogic.formatearDia(entity.fecha)
            } ?: SIN_DATO,
            mejorDiaRendimiento = mejorDia?.let { (_, rendimiento) ->
                "${CostCalculator.formatNumber(rendimiento, 1)} paq/h"
            } ?: SIN_DATO
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, perfilVacio())

    /** Sección visible de Costos: el formulario del viaje o el consolidado semanal. */
    private val _costosModo = MutableStateFlow(CostosModo.VIAJE)
    val costosModo: StateFlow<CostosModo> = _costosModo.asStateFlow()

    /** Sección visible de Perfil: actividad/costos o rendimiento de ruta. */
    private val _perfilModo = MutableStateFlow(PerfilModo.ACTIVIDAD)
    val perfilModo: StateFlow<PerfilModo> = _perfilModo.asStateFlow()

    /** Lunes 00:00 de la semana que se está mirando en el consolidado. */
    private val _semanaInicio = MutableStateFlow(Semana.inicioDe(System.currentTimeMillis()))
    val semanaInicio: StateFlow<Long> = _semanaInicio.asStateFlow()

    /** Viajes de esa semana que el usuario marcó para ver el total. Arranca vacío. */
    private val _viajesSeleccionados = MutableStateFlow<Set<Long>>(emptySet())
    val viajesSeleccionados: StateFlow<Set<Long>> = _viajesSeleccionados.asStateFlow()

    private val _mesCargaInicio = MutableStateFlow(Mes.inicioDe(System.currentTimeMillis()))
    val mesCargaInicio: StateFlow<Long> = _mesCargaInicio.asStateFlow()

    private val _fechaCargaNafta = MutableStateFlow(System.currentTimeMillis())
    val fechaCargaNafta: StateFlow<Long> = _fechaCargaNafta.asStateFlow()

    private val _montoCargaText = MutableStateFlow("")
    val montoCargaText: StateFlow<String> = _montoCargaText.asStateFlow()

    val cargasNaftaMes: StateFlow<List<FuelLoadEntity>> = combine(
        fuelLoadRepository.observarTodas(),
        _mesCargaInicio
    ) { cargas, mesInicio ->
        cargas.filter { Mes.contiene(mesInicio, it.fechaCarga) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val cargaNaftaResumen: StateFlow<CargaNaftaResumen> = cargasNaftaMes
        .map { cargas ->
            val totalMonto = cargas.sumOf { it.monto }
            val totalLitros = cargas.sumOf { it.litros }
            CargaNaftaResumen(
                cantidad = cargas.size.toString(),
                totalMonto = CostCalculator.formatCurrency(totalMonto, 0),
                totalLitros = "${CostCalculator.formatNumber(totalLitros, 2)} l"
            )
        }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            CargaNaftaResumen("0", CostCalculator.formatCurrency(0.0, 0), "0 l")
        )

    private var guardadoJob: Job? = null
    private var guardadoResumenJob: Job? = null

    init {
        viewModelScope.launch {
            repository.viajeAbierto().first()?.let { viaje ->
                viaje.kmInicial?.let { _kmInicialText.value = plainNumber(it) }
                viaje.kmFinal?.let { _kmFinalText.value = plainNumber(it) }
                viaje.rendimiento?.let { _rendimientoText.value = plainNumber(it) }
                viaje.precioPorLitro?.let { _precioText.value = plainNumber(it) }
                viaje.pagoViaje?.let { _pagoViajeText.value = plainNumber(it) }
                if (viaje.peajeDireccion != null || viaje.peajeMonto != null) {
                    _peajeUsado.value = true
                    viaje.peajeDireccion?.let { nombre ->
                        _peajeDireccion.value = runCatching { PeajeDireccion.valueOf(nombre) }
                            .getOrDefault(PeajeDireccion.IDA_VUELTA)
                    }
                }
                _fechaViaje.value = viaje.fechaInicio
            }
        }
        cargarResumen(_fechaResumenSeleccionada.value)
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
        if (tab == AppTab.RESUMEN && !_diaResumenElegidoManualmente.value) {
            irAHoy()
        }
    }

    fun setCostosModo(modo: CostosModo) {
        _costosModo.value = modo
    }

    fun setPerfilModo(modo: PerfilModo) {
        _perfilModo.value = modo
    }

    fun perfilMesAnterior() {
        _perfilMesInicio.value = Mes.sumarMeses(_perfilMesInicio.value, -1)
    }

    fun perfilMesSiguiente() {
        val siguiente = Mes.sumarMeses(_perfilMesInicio.value, 1)
        if (siguiente <= Mes.inicioDe(System.currentTimeMillis())) {
            _perfilMesInicio.value = siguiente
        }
    }

    fun irAPerfilMesActual() {
        _perfilMesInicio.value = Mes.inicioDe(System.currentTimeMillis())
    }

    fun cargaMesAnterior() {
        _mesCargaInicio.value = Mes.sumarMeses(_mesCargaInicio.value, -1)
    }

    fun cargaMesSiguiente() {
        val siguiente = Mes.sumarMeses(_mesCargaInicio.value, 1)
        if (siguiente <= Mes.inicioDe(System.currentTimeMillis())) {
            _mesCargaInicio.value = siguiente
        }
    }

    fun irACargaMesActual() {
        _mesCargaInicio.value = Mes.inicioDe(System.currentTimeMillis())
    }

    fun onFechaCargaNaftaChange(millis: Long) {
        _fechaCargaNafta.value = millis
    }

    fun onMontoCargaChange(value: String) {
        _montoCargaText.value = value
    }

    fun guardarCargaNafta(): String? {
        val monto = CostCalculator.parseDecimal(_montoCargaText.value)
        if (monto == null || monto <= 0.0) return "Ingresá un monto válido."
        val precioPorLitro = prefs.pricePerLiter.value
        if (precioPorLitro <= 0.0) return "Configurá el precio de la nafta antes de cargar."
        viewModelScope.launch {
            fuelLoadRepository.guardar(
                fechaCarga = _fechaCargaNafta.value,
                monto = monto,
                precioPorLitro = precioPorLitro
            )
        }
        _montoCargaText.value = ""
        _fechaCargaNafta.value = System.currentTimeMillis()
        return null
    }

    fun eliminarCargaNafta(carga: FuelLoadEntity) {
        viewModelScope.launch { fuelLoadRepository.eliminar(carga) }
    }

    fun onKmInicialChange(value: String) {
        _kmInicialText.value = value
        programarGuardado()
    }

    fun onKmFinalChange(value: String) {
        _kmFinalText.value = value
        programarGuardado()
    }

    fun onRendimientoChange(value: String) {
        _rendimientoText.value = value
        CostCalculator.parseDecimal(value)?.let { prefs.setKmPerLiter(it) }
        programarGuardado()
    }

    fun onPrecioChange(value: String) {
        _precioText.value = value
        CostCalculator.parseDecimal(value)?.let { prefs.setPricePerLiter(it) }
        programarGuardado()
    }

    fun onPagoViajeChange(value: String) {
        _pagoViajeText.value = value
        programarGuardado()
    }

    fun onPeajeUsadoChange(usado: Boolean) {
        _peajeUsado.value = usado
        programarGuardado()
    }

    fun onPeajeDireccionChange(direccion: PeajeDireccion) {
        _peajeDireccion.value = direccion
        programarGuardado()
    }

    fun onPrecioPeajeChange(value: String) {
        _precioPeajeText.value = value
        CostCalculator.parseDecimal(value)?.let { prefs.setTollPrice(it) }
        programarGuardado()
    }

    fun onNuevaZonaAppChange(value: String) {
        _nuevaZonaAppText.value = value
    }

    fun agregarZonaApp(): String? {
        val error = zonasAppPrefs.agregar(_nuevaZonaAppText.value)
        if (error == null) _nuevaZonaAppText.value = ""
        return error
    }

    fun editarZonaApp(id: String, nombre: String): String? =
        zonasAppPrefs.editar(id, nombre)

    fun eliminarZonaApp(id: String): String? {
        if (id in repartoPrefs.zonasAppEnUso()) {
            return "No se puede borrar: está asignada a una zona del auto."
        }
        zonasAppPrefs.eliminar(id)
        return null
    }

    /** Cambia la fecha del viaje en curso (para cargar viajes que olvidaron anotar ese día). */
    fun onFechaChange(millis: Long) {
        val diaAnterior = RutaLogic.fechaDia(_fechaViaje.value)
        val diaNuevo = RutaLogic.fechaDia(millis)
        val seguirSeleccion = _fechaResumenSeleccionada.value == diaAnterior

        _fechaViaje.value = millis
        if (seguirSeleccion) {
            _fechaResumenSeleccionada.value = diaNuevo
            _diaResumenElegidoManualmente.value =
                diaNuevo != RutaLogic.fechaDia(System.currentTimeMillis())
            cargarResumen(diaNuevo)
        }
        programarGuardado()
    }

    fun semanaAnterior() {
        _semanaInicio.value = Semana.masDias(_semanaInicio.value, -7)
        _viajesSeleccionados.value = emptySet()
    }

    fun semanaSiguiente() {
        _semanaInicio.value = Semana.masDias(_semanaInicio.value, 7)
        _viajesSeleccionados.value = emptySet()
    }

    fun irASemanaActual() {
        _semanaInicio.value = Semana.inicioDe(System.currentTimeMillis())
        _viajesSeleccionados.value = emptySet()
    }

    fun toggleViaje(id: Long) {
        _viajesSeleccionados.value = _viajesSeleccionados.value.let { actual ->
            if (id in actual) actual - id else actual + id
        }
    }

    /** Marca como saldada/pendiente la nafta de los viajes seleccionados de la semana visible. */
    fun marcarSeleccionadosPagados(pagado: Boolean) {
        val seleccionados = _viajesSeleccionados.value
        val aMarcar = todosCerrados.value.filter { viaje ->
            viaje.id in seleccionados &&
                Semana.contiene(_semanaInicio.value, viaje.fechaInicio) &&
                (viaje.pagadoEn != null) != pagado
        }
        if (aMarcar.isEmpty()) return
        viewModelScope.launch { repository.marcarPagado(aMarcar, pagado) }
    }

    /** Marca como cobrado/pendiente el pago de ML de los viajes seleccionados de la semana visible. */
    fun marcarSeleccionadosCobroMl(cobrado: Boolean) {
        val seleccionados = _viajesSeleccionados.value
        val aMarcar = todosCerrados.value.filter { viaje ->
            viaje.id in seleccionados &&
                Semana.contiene(_semanaInicio.value, viaje.fechaInicio) &&
                (viaje.cobroMlEn != null) != cobrado
        }
        if (aMarcar.isEmpty()) return
        viewModelScope.launch { repository.marcarCobroMl(aMarcar, cobrado) }
    }

    /** Cierra el viaje actual (si tiene datos) y deja el formulario listo para otro. */
    fun nuevoViaje() {
        viewModelScope.launch {
            guardadoJob?.cancel()
            repository.guardarBorrador(
                kmInicial = CostCalculator.parseDecimal(_kmInicialText.value),
                kmFinal = CostCalculator.parseDecimal(_kmFinalText.value),
                rendimiento = CostCalculator.parseDecimal(_rendimientoText.value),
                precioPorLitro = CostCalculator.parseDecimal(_precioText.value),
                fechaInicio = _fechaViaje.value,
                pagoViaje = CostCalculator.parseDecimal(_pagoViajeText.value),
                peajeMonto = peajeActual(),
                peajeDireccion = if (_peajeUsado.value) _peajeDireccion.value.name else null
            )
            repository.nuevoViaje()
            _kmInicialText.value = ""
            _kmFinalText.value = ""
            _rendimientoText.value = plainNumber(prefs.kmPerLiter.value)
            _precioText.value = plainNumber(prefs.pricePerLiter.value)
            _pagoViajeText.value = ""
            _peajeUsado.value = false
            _peajeDireccion.value = PeajeDireccion.IDA_VUELTA
            _fechaViaje.value = System.currentTimeMillis()
            _diaResumenElegidoManualmente.value = false
            _fechaResumenSeleccionada.value = RutaLogic.fechaDia(_fechaViaje.value)
            _mensajeResumen.value = null
            cargarResumen(_fechaResumenSeleccionada.value)
        }
    }

    /** Borra un viaje ya cerrado del historial. */
    fun eliminarViaje(trip: TripEntity) {
        viewModelScope.launch { repository.eliminarViaje(trip) }
    }

    fun seleccionarDia(fecha: String) {
        _fechaResumenSeleccionada.value = fecha
        _diaResumenElegidoManualmente.value =
            fecha != RutaLogic.fechaDia(System.currentTimeMillis())
        cargarResumen(fecha)
    }

    fun irAHoy() {
        seleccionarDia(RutaLogic.fechaDia(System.currentTimeMillis()))
    }

    fun onPaquetesChange(value: String) {
        _paquetesText.value = value
        programarGuardadoResumen()
    }

    fun onPaquetesEntregadosChange(value: String) {
        _paquetesEntregadosText.value = value
        programarGuardadoResumen()
    }

    fun onParadasChange(value: String) {
        _paradasText.value = value
        programarGuardadoResumen()
    }

    fun onPuntosChange(value: String) {
        _puntosText.value = value
        programarGuardadoResumen()
    }

    fun marcarPrimerPedido() {
        if (!puedeEditarResumen.value) return mensajeSoloLectura()

        val ahora = System.currentTimeMillis()
        _primerPedidoEn.value = ahora
        if ((_ultimoPedidoEn.value ?: 0L) < ahora) {
            _ultimoPedidoEn.value = null
        }
        programarGuardadoResumen(0L)
    }

    fun marcarUltimoPedido() {
        if (!puedeEditarResumen.value) return mensajeSoloLectura()

        val primero = _primerPedidoEn.value
        if (primero == null) {
            _mensajeResumen.value = "Marcá primero el primer pedido."
            return
        }

        _ultimoPedidoEn.value = System.currentTimeMillis().coerceAtLeast(primero)
        programarGuardadoResumen(0L)
    }

    fun cambiarHoraPrimerPedido(hora: Int, minuto: Int) {
        if (!puedeEditarResumen.value) return mensajeSoloLectura()

        val nueva = RutaLogic.combinarFechaHora(_fechaResumenSeleccionada.value, hora, minuto)
        if (nueva == null) {
            _mensajeResumen.value = "No se pudo interpretar la fecha."
            return
        }

        val ultima = _ultimoPedidoEn.value
        if (ultima != null && nueva > ultima) {
            _mensajeResumen.value = "El primer pedido no puede ser posterior al último."
            return
        }

        _primerPedidoEn.value = nueva
        programarGuardadoResumen(0L)
    }

    fun cambiarHoraUltimoPedido(hora: Int, minuto: Int) {
        if (!puedeEditarResumen.value) return mensajeSoloLectura()

        val primera = _primerPedidoEn.value
        if (primera == null) {
            _mensajeResumen.value = "Marcá primero el primer pedido."
            return
        }

        val nueva = RutaLogic.combinarFechaHora(_fechaResumenSeleccionada.value, hora, minuto)
        if (nueva == null) {
            _mensajeResumen.value = "No se pudo interpretar la fecha."
            return
        }

        if (nueva < primera) {
            _mensajeResumen.value = "El último pedido no puede ser anterior al primero."
            return
        }

        _ultimoPedidoEn.value = nueva
        programarGuardadoResumen(0L)
    }

    fun limpiarHorarios() {
        if (!puedeEditarResumen.value) return mensajeSoloLectura()

        _primerPedidoEn.value = null
        _ultimoPedidoEn.value = null
        programarGuardadoResumen(0L)
    }

    fun agregarZona(nombre: String) {
        if (!puedeEditarResumen.value) return mensajeSoloLectura()
        val zona = nombre.trim()
        if (zona.isEmpty()) return
        if (_zonas.value.any { it.equals(zona, ignoreCase = true) }) return
        _zonas.value = _zonas.value + zona
        programarGuardadoResumen(0L)
    }

    fun quitarZona(nombre: String) {
        if (!puedeEditarResumen.value) return mensajeSoloLectura()
        _zonas.value = _zonas.value.filterNot { it.equals(nombre, ignoreCase = true) }
        programarGuardadoResumen(0L)
    }

    fun limpiarMensajeResumen() {
        _mensajeResumen.value = null
    }

    fun onCapturaZonaSeleccionada(uri: android.net.Uri) {
        if (!puedeEditarResumen.value) return mensajeSoloLectura()
        val fecha = _fechaResumenSeleccionada.value
        viewModelScope.launch {
            runCatching {
                guardarCapturaZonaInterna(fecha, uri)
            }.onSuccess { path ->
                val anterior = _capturaZonasPath.value
                _capturaZonasPath.value = path
                if (anterior != null && anterior != path) borrarCapturaZona(anterior)
                guardarResumenActual(path)
            }.onFailure {
                _mensajeResumen.value = "No se pudo guardar la captura."
            }
        }
    }

    fun eliminarCapturaZona() {
        if (!puedeEditarResumen.value) return mensajeSoloLectura()
        val anterior = _capturaZonasPath.value
        viewModelScope.launch {
            anterior?.let { borrarCapturaZona(it) }
            _capturaZonasPath.value = null
            guardarResumenActual(null)
        }
    }

    private suspend fun guardarCapturaZonaInterna(fecha: String, uri: android.net.Uri): String =
        withContext(Dispatchers.IO) {
            val app = getApplication<Application>()
            val dir = java.io.File(app.filesDir, "resumen_zonas").apply { mkdirs() }
            val extension = when (app.contentResolver.getType(uri)?.lowercase()) {
                "image/png" -> "png"
                "image/webp" -> "webp"
                else -> "jpg"
            }
            val destino = java.io.File(dir, "${fecha}_${System.currentTimeMillis()}.$extension")
            app.contentResolver.openInputStream(uri)?.use { input ->
                destino.outputStream().use { output -> input.copyTo(output) }
            } ?: error("No se pudo abrir la imagen")
            "resumen_zonas/${destino.name}"
        }

    private suspend fun borrarCapturaZona(path: String) = withContext(Dispatchers.IO) {
        val archivo = java.io.File(getApplication<Application>().filesDir, path)
        if (archivo.exists()) archivo.delete()
    }

    private fun cargarResumen(fecha: String) {
        guardadoResumenJob?.cancel()
        viewModelScope.launch {
            val guardado = resumenRepository.porFecha(fecha).first()
            _paquetesText.value = guardado?.paquetes?.toString() ?: ""
            _paquetesEntregadosText.value = guardado?.paquetesEntregados?.toString() ?: ""
            _paradasText.value = guardado?.paradas?.toString() ?: ""
            _puntosText.value = guardado?.puntos?.toString() ?: ""
            _primerPedidoEn.value = guardado?.primerPedidoEn
            _ultimoPedidoEn.value = guardado?.ultimoPedidoEn
            _capturaZonasPath.value = guardado?.capturaZonasPath
            _zonas.value = RutaLogic.parsearZonas(guardado?.zonas)
        }
    }

    private fun programarGuardadoResumen(retardo: Long = 400L) {
        if (!puedeEditarResumen.value) return mensajeSoloLectura()

        when (val validacion = RutaLogic.validarConteo(
            paquetesTexto = _paquetesText.value,
            paquetesEntregadosTexto = _paquetesEntregadosText.value,
            paradasTexto = _paradasText.value,
            puntosTexto = _puntosText.value
        )) {
            is ValidacionConteo.Error -> _mensajeResumen.value = validacion.mensaje
            is ValidacionConteo.Ok -> Unit
        }

        guardadoResumenJob?.cancel()
        guardadoResumenJob = viewModelScope.launch {
            delay(retardo)
            guardarResumenActual()
        }
    }

    private suspend fun guardarResumenActual(capturaZonasPath: String? = _capturaZonasPath.value) {
        resumenRepository.guardar(
            fecha = _fechaResumenSeleccionada.value,
            paquetes = numeroOpcional(_paquetesText.value),
            paquetesEntregados = numeroOpcional(_paquetesEntregadosText.value),
            paradas = numeroOpcional(_paradasText.value),
            puntos = numeroOpcional(_puntosText.value),
            primerPedidoEn = _primerPedidoEn.value,
            ultimoPedidoEn = _ultimoPedidoEn.value,
            capturaZonasPath = capturaZonasPath,
            zonas = _zonas.value
        )
    }

    private fun mensajeSoloLectura() {
        _mensajeResumen.value = "Ese día es de solo lectura."
    }

    private fun numeroOpcional(texto: String): Int? =
        texto.trim().toIntOrNull()?.takeIf { it >= 0 }

    /** Graba el viaje abierto un ratito después de la última tecla, para no escribir de más. */
    private fun programarGuardado() {
        guardadoJob?.cancel()
        guardadoJob = viewModelScope.launch {
            delay(400)
            repository.guardarBorrador(
                kmInicial = CostCalculator.parseDecimal(_kmInicialText.value),
                kmFinal = CostCalculator.parseDecimal(_kmFinalText.value),
                rendimiento = CostCalculator.parseDecimal(_rendimientoText.value),
                precioPorLitro = CostCalculator.parseDecimal(_precioText.value),
                fechaInicio = _fechaViaje.value,
                pagoViaje = CostCalculator.parseDecimal(_pagoViajeText.value),
                peajeMonto = peajeActual(),
                peajeDireccion = if (_peajeUsado.value) _peajeDireccion.value.name else null
            )
        }
    }

    private fun peajeActual(): Double? =
        if (_peajeUsado.value) {
            CostCalculator.peaje(prefs.tollPrice.value, _peajeDireccion.value)
        } else {
            null
        }

    private fun plainNumber(value: Double): String = when {
        value <= 0.0 -> ""
        value % 1.0 == 0.0 -> value.toLong().toString()
        else -> value.toString().replace('.', ',')
    }

    private companion object {
        const val SIN_DATO = "—"

        fun perfilVacio() = PerfilEstadisticas(
            viajes = "0",
            kmTotales = "0 km",
            kmPromedio = SIN_DATO,
            cobrado = CostCalculator.formatCurrency(0.0, 0),
            nafta = CostCalculator.formatCurrency(0.0),
            peaje = CostCalculator.formatCurrency(0.0),
            neto = CostCalculator.formatCurrency(0.0, 0),
            netoPromedio = SIN_DATO,
            mejorViaje = SIN_DATO,
            estadoPagos = "0 nafta sald. · 0 ML cobr.",
            paquetes = "0",
            paquetesEntregados = "0",
            paquetesTotales = "0",
            tasaEntrega = SIN_DATO,
            paradas = "0",
            puntos = "0",
            paradasPromedio = SIN_DATO,
            puntosPromedio = SIN_DATO,
            diasConResumen = "0",
            duracionPromedio = SIN_DATO,
            paquetesPorHora = SIN_DATO,
            mejorDia = SIN_DATO,
            mejorDiaRendimiento = SIN_DATO
        )
    }
}
