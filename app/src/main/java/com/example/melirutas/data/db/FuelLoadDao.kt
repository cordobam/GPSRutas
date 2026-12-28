package com.example.melirutas.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FuelLoadDao {

    @Query("SELECT * FROM fuel_loads ORDER BY fechaCarga DESC, id DESC")
    fun observarTodas(): Flow<List<FuelLoadEntity>>

    @Insert
    suspend fun insertar(carga: FuelLoadEntity): Long

    @Delete
    suspend fun eliminar(carga: FuelLoadEntity)
}
