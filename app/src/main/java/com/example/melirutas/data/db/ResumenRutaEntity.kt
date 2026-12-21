package com.example.melirutas.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "resumen_ruta")
data class ResumenRutaEntity(
    @PrimaryKey val fecha: String,
    /** Total de paquetes del día. */
    val paquetes: Int? = null,
    /** Paquetes efectivamente entregados del día. */
    val paquetesEntregados: Int? = null,
    val paradas: Int? = null,
    val puntos: Int? = null,
    val primerPedidoEn: Long? = null,
    val ultimoPedidoEn: Long? = null,
    /** Ruta interna (relativa a filesDir) de la captura de zonas del día. */
    val capturaZonasPath: String? = null,
    /** Zonas/barrios del día guardados como JSON array de strings. */
    val zonas: String? = null
)
