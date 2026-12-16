package com.example.clima.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "weather_cache")
data class WeatherEntity(
    @PrimaryKey
    val id: Int = 1,
    val city: String,
    val temperature: Int,
    val description: String,
    val weatherCode: Int,
    val humidity: Int,
    val windSpeed: Double,
    val latitude: Double,
    val longitude: Double,
    val timestamp: Long = System.currentTimeMillis()
)
