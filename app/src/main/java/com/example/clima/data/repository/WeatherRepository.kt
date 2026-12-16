package com.example.clima.data.repository

import com.example.clima.data.api.WeatherApi
import com.example.clima.data.local.ForecastEntity
import com.example.clima.data.local.WeatherDao
import com.example.clima.data.local.WeatherEntity
import com.example.clima.data.model.DailyForecast
import com.example.clima.data.model.WeatherData
import com.example.clima.data.model.WeatherResponse

class WeatherRepository(
    private val api: WeatherApi,
    private val dao: WeatherDao? = null
) {

    companion object {
        private const val CACHE_MAX_AGE_MS = 30 * 60 * 1000L // 30 minutos
    }

    suspend fun getWeather(
        latitude: Double,
        longitude: Double,
        city: String
    ): WeatherResponse {

        return try {
            // Intentar obtener de la API
            val response = fetchFromApi(latitude, longitude, city)

            // Guardar en cache si tenemos DAO
            dao?.let { saveToCache(it, response, latitude, longitude) }

            response

        } catch (exception: Exception) {
            // Si falla, intentar cache
            val cached = dao?.let { getFromCache(it) }

            if (cached != null) {
                cached
            } else {
                throw exception
            }
        }
    }

    suspend fun getWeatherFromCache(): WeatherResponse? {
        return dao?.let { getFromCache(it) }
    }

    private suspend fun fetchFromApi(
        latitude: Double,
        longitude: Double,
        city: String
    ): WeatherResponse {

        val response = api.getWeather(
            latitude = latitude,
            longitude = longitude
        )

        val current = WeatherData(
            city = city,
            temperature = response.current.temperature.toInt(),
            description = getWeatherDescription(
                response.current.weatherCode
            ),
            weatherCode = response.current.weatherCode,
            humidity = response.current.humidity,
            windSpeed = response.current.windSpeed,
            latitude = latitude,
            longitude = longitude
        )

        val forecast = response.daily.dates.indices.map { index ->

            DailyForecast(
                date = response.daily.dates[index],
                maxTemperature = response.daily.maxTemperatures[index].toInt(),
                minTemperature = response.daily.minTemperatures[index].toInt(),
                weatherCode = response.daily.weatherCodes[index],
                rainProbability = response.daily.rainProbabilities[index]
            )
        }

        return WeatherResponse(
            current = current,
            forecast = forecast
        )
    }

    private suspend fun saveToCache(
        dao: WeatherDao,
        weather: WeatherResponse,
        latitude: Double,
        longitude: Double
    ) {
        dao.insertWeather(
            WeatherEntity(
                city = weather.current.city,
                temperature = weather.current.temperature,
                description = weather.current.description,
                weatherCode = weather.current.weatherCode,
                humidity = weather.current.humidity,
                windSpeed = weather.current.windSpeed,
                latitude = latitude,
                longitude = longitude
            )
        )

        dao.clearForecast()
        dao.insertForecast(
            weather.forecast.map { day ->
                ForecastEntity(
                    date = day.date,
                    maxTemperature = day.maxTemperature,
                    minTemperature = day.minTemperature,
                    weatherCode = day.weatherCode,
                    rainProbability = day.rainProbability
                )
            }
        )
    }

    private suspend fun getFromCache(
        dao: WeatherDao
    ): WeatherResponse? {

        val cachedWeather = dao.getCachedWeather() ?: return null
        val cachedForecast = dao.getCachedForecast()

        // Comprobar si el cache es demasiado antiguo
        val age = System.currentTimeMillis() - cachedWeather.timestamp
        if (age > CACHE_MAX_AGE_MS) return null

        val current = WeatherData(
            city = cachedWeather.city,
            temperature = cachedWeather.temperature,
            description = cachedWeather.description,
            weatherCode = cachedWeather.weatherCode,
            humidity = cachedWeather.humidity,
            windSpeed = cachedWeather.windSpeed,
            latitude = cachedWeather.latitude,
            longitude = cachedWeather.longitude,
            timestamp = cachedWeather.timestamp
        )

        val forecast = cachedForecast.map { entity ->
            DailyForecast(
                date = entity.date,
                maxTemperature = entity.maxTemperature,
                minTemperature = entity.minTemperature,
                weatherCode = entity.weatherCode,
                rainProbability = entity.rainProbability
            )
        }

        return WeatherResponse(
            current = current,
            forecast = forecast
        )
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
