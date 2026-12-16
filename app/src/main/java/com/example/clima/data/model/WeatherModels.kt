package com.example.clima.data.model

data class WeatherData(
    val city: String,
    val temperature: Int,
    val description: String,
    val weatherCode: Int,
    val humidity: Int,
    val windSpeed: Double,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val timestamp: Long = System.currentTimeMillis()
)

data class DailyForecast(
    val date: String,
    val maxTemperature: Int,
    val minTemperature: Int,
    val weatherCode: Int,
    val rainProbability: Int
)

data class WeatherResponse(
    val current: WeatherData,
    val forecast: List<DailyForecast>
)
