package com.example.melirutas.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "fuel_loads")
data class FuelLoadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fechaCarga: Long,
    val monto: Double,
    val precioPorLitro: Double,
    val litros: Double
)
