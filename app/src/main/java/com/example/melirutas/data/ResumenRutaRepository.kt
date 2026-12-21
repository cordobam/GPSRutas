package com.example.melirutas.data

import com.example.melirutas.codigos.RutaLogic
import com.example.melirutas.data.db.ResumenRutaDao
import com.example.melirutas.data.db.ResumenRutaEntity
import kotlinx.coroutines.flow.Flow

class ResumenRutaRepository(private val dao: ResumenRutaDao) {

    fun porFecha(fecha: String): Flow<ResumenRutaEntity?> = dao.porFecha(fecha)

    fun fechasConResumen(): Flow<List<String>> = dao.fechasConResumen()

    fun todosLosResumenes(): Flow<List<ResumenRutaEntity>> = dao.todosLosResumenes()

    suspend fun guardar(
        fecha: String,
        paquetes: Int?,
        paquetesEntregados: Int?,
        paradas: Int?,
        puntos: Int?,
        primerPedidoEn: Long?,
        ultimoPedidoEn: Long?,
        capturaZonasPath: String?,
        zonas: List<String>
    ) {
        dao.guardar(
            ResumenRutaEntity(
                fecha = fecha,
                paquetes = paquetes,
                paquetesEntregados = paquetesEntregados,
                paradas = paradas,
                puntos = puntos,
                primerPedidoEn = primerPedidoEn,
                ultimoPedidoEn = ultimoPedidoEn,
                capturaZonasPath = capturaZonasPath,
                zonas = RutaLogic.serializarZonas(zonas)
            )
        )
    }
}
