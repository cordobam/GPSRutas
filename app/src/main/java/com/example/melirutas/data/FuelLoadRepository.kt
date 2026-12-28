package com.example.melirutas.data

import com.example.melirutas.data.db.FuelLoadDao
import com.example.melirutas.data.db.FuelLoadEntity
import kotlinx.coroutines.flow.Flow

class FuelLoadRepository(private val dao: FuelLoadDao) {

    fun observarTodas(): Flow<List<FuelLoadEntity>> = dao.observarTodas()

    suspend fun guardar(fechaCarga: Long, monto: Double, precioPorLitro: Double) {
        require(monto > 0.0) { "monto debe ser mayor a 0" }
        require(precioPorLitro > 0.0) { "precioPorLitro debe ser mayor a 0" }
        dao.insertar(
            FuelLoadEntity(
                fechaCarga = fechaCarga,
                monto = monto,
                precioPorLitro = precioPorLitro,
                litros = monto / precioPorLitro
            )
        )
    }

    suspend fun eliminar(carga: FuelLoadEntity) = dao.eliminar(carga)
}
