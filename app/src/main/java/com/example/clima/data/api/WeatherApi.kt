package com.example.clima.data.api

import retrofit2.http.GET
import retrofit2.http.Query

interface WeatherApi {

    @GET("v1/forecast")
    suspend fun getWeather(

        @Query("latitude")
        latitude: Double,

        @Query("longitude")
        longitude: Double,

        @Query("current")
        current: String =
            "temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code",

        @Query("daily")
        daily: String =
            "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max",

        @Query("timezone")
        timezone: String = "auto",

        @Query("forecast_days")
        forecastDays: Int = 5,

        @Query("wind_speed_unit")
        windSpeedUnit: String = "kmh"
    ): WeatherApiResponse
}
