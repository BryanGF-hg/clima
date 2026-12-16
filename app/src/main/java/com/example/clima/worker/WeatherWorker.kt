package com.example.clima.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.clima.data.api.RetrofitClient
import com.example.clima.data.local.WeatherDatabase
import com.example.clima.data.local.WeatherEntity
import com.example.clima.data.local.ForecastEntity
import com.example.clima.data.preferences.UserPreferencesRepository
import com.example.clima.notification.WeatherNotificationManager
import kotlinx.coroutines.flow.first

class WeatherWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val preferencesRepo =
                UserPreferencesRepository(applicationContext)
            val preferences = preferencesRepo.preferencesFlow.first()

            val api = RetrofitClient.api
            val response = api.getWeather(
                latitude = preferences.lastLatitude,
                longitude = preferences.lastLongitude
            )

            // Guardar en cache
            val dao = WeatherDatabase
                .getInstance(applicationContext)
                .weatherDao()

            dao.insertWeather(
                WeatherEntity(
                    city = preferences.lastCity,
                    temperature = response.current.temperature.toInt(),
                    description = getWeatherDescription(
                        response.current.weatherCode
                    ),
                    weatherCode = response.current.weatherCode,
                    humidity = response.current.humidity,
                    windSpeed = response.current.windSpeed,
                    latitude = preferences.lastLatitude,
                    longitude = preferences.lastLongitude
                )
            )

            dao.clearForecast()
            dao.insertForecast(
                response.daily.dates.indices.map { i ->
                    ForecastEntity(
                        date = response.daily.dates[i],
                        maxTemperature = response.daily.maxTemperatures[i].toInt(),
                        minTemperature = response.daily.minTemperatures[i].toInt(),
                        weatherCode = response.daily.weatherCodes[i],
                        rainProbability = response.daily.rainProbabilities[i]
                    )
                }
            )

            // Mostrar notificacion si esta habilitada
            if (preferences.notificationsEnabled) {
                val notificationManager =
                    WeatherNotificationManager(applicationContext)

                notificationManager.showWeatherNotification(
                    city = preferences.lastCity,
                    temperature = response.current.temperature.toInt(),
                    description = getWeatherDescription(
                        response.current.weatherCode
                    )
                )
            }

            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    private fun getWeatherDescription(code: Int): String {
        return when (code) {
            0 -> "Despejado"
            1 -> "Principalmente despejado"
            2 -> "Parcialmente nublado"
            3 -> "Nublado"
            45, 48 -> "Niebla"
            51, 53, 55 -> "Llovizna"
            56, 57 -> "Llovizna helada"
            61, 63, 65 -> "Lluvia"
            66, 67 -> "Lluvia helada"
            71, 73, 75 -> "Nevada"
            77 -> "Granizo"
            80, 81, 82 -> "Chubascos"
            85, 86 -> "Chubascos de nieve"
            95 -> "Tormenta"
            96, 99 -> "Tormenta con granizo"
            else -> "Tiempo desconocido"
        }
    }
}
