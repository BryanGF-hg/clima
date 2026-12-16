package com.example.clima.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "forecast_cache")
data class ForecastEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val date: String,
    val maxTemperature: Int,
    val minTemperature: Int,
    val weatherCode: Int,
    val rainProbability: Int,
    val timestamp: Long = System.currentTimeMillis()
)
