package com.example.clima.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.clima.data.location.LocationRepository
import com.example.clima.data.model.WeatherError
import com.example.clima.data.preferences.UserPreferences
import com.example.clima.data.preferences.UserPreferencesRepository
import com.example.clima.data.repository.WeatherRepository
import com.example.clima.ui.state.WeatherUiState
import com.google.gson.JsonParseException
import com.google.gson.stream.MalformedJsonException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.EOFException
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeoutException

class WeatherViewModel(
    private val repository: WeatherRepository,
    private val locationRepository: LocationRepository? = null,
    private val preferencesRepository: UserPreferencesRepository? = null
) : ViewModel() {

    private val _uiState =
        MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)

    val uiState: StateFlow<WeatherUiState> =
        _uiState.asStateFlow()

    private val _isUsingGps = MutableStateFlow(false)
    val isUsingGps: StateFlow<Boolean> = _isUsingGps.asStateFlow()

    companion object {
        private const val DEFAULT_CITY = "Valencia"
        private const val DEFAULT_LATITUDE = 39.4699
        private const val DEFAULT_LONGITUDE = -0.3763
    }

    init {
        loadFromPreferences()
    }

    private fun loadFromPreferences() {
        viewModelScope.launch {
            try {
                val prefs = preferencesRepository
                    ?.preferencesFlow?.first()
                    ?: UserPreferences()

                _isUsingGps.value = prefs.useGps

                if (prefs.useGps) {
                    loadWeatherFromGps()
                } else {
                    loadWeather(
                        city = prefs.lastCity,
                        latitude = prefs.lastLatitude,
                        longitude = prefs.lastLongitude
                    )
                }
            } catch (_: Exception) {
                loadWeather()
            }
        }
    }

    fun loadWeather(
        city: String = DEFAULT_CITY,
        latitude: Double = DEFAULT_LATITUDE,
        longitude: Double = DEFAULT_LONGITUDE
    ) {
        viewModelScope.launch {

            _uiState.value = WeatherUiState.Loading

            try {
                val weather = repository.getWeather(
                    latitude = latitude,
                    longitude = longitude,
                    city = city
                )

                _uiState.value = WeatherUiState.Success(
                    weather = weather,
                    isFromCache = false,
                    isUsingGps = _isUsingGps.value
                )

                // Guardar ultima ubicacion
                preferencesRepository?.updateLastLocation(
                    city, latitude, longitude
                )

            } catch (exception: CancellationException) {
                throw exception

            } catch (exception: Exception) {

                // Intentar cache
                val cached = repository.getWeatherFromCache()
                if (cached != null) {
                    _uiState.value = WeatherUiState.Success(
                        weather = cached,
                        isFromCache = true,
                        isUsingGps = _isUsingGps.value
                    )
                } else {
                    _uiState.value = WeatherUiState.Error(
                        classifyError(exception)
                    )
                }
            }
        }
    }

    fun loadWeatherFromGps() {
        viewModelScope.launch {
            _uiState.value = WeatherUiState.Loading

            try {
                val location = locationRepository?.getCurrentLocation()

                if (location != null) {
                    val weather = repository.getWeather(
                        latitude = location.latitude,
                        longitude = location.longitude,
                        city = location.cityName
                    )

                    _uiState.value = WeatherUiState.Success(
                        weather = weather,
                        isFromCache = false,
                        isUsingGps = true
                    )

                    preferencesRepository?.updateLastLocation(
                        location.cityName,
                        location.latitude,
                        location.longitude
                    )
                } else {
                    loadWeather()
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {

                val cached = repository.getWeatherFromCache()
                if (cached != null) {
                    _uiState.value = WeatherUiState.Success(
                        weather = cached,
                        isFromCache = true,
                        isUsingGps = false
                    )
                } else {
                    _uiState.value = WeatherUiState.Error(
                        classifyError(exception)
                    )
                }
            }
        }
    }

    fun toggleGps(enabled: Boolean) {
        viewModelScope.launch {
            _isUsingGps.value = enabled
            preferencesRepository?.updateUseGps(enabled)

            if (enabled) {
                loadWeatherFromGps()
            } else {
                loadWeather()
            }
        }
    }

    fun refresh() {
        if (_isUsingGps.value) {
            loadWeatherFromGps()
        } else {
            loadWeather()
        }
    }

    fun toggleNotifications(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository?.updateNotificationsEnabled(enabled)
        }
    }

    private fun classifyError(exception: Exception): WeatherError {

        return when (exception) {

            is SocketTimeoutException,
            is TimeoutException -> WeatherError.Timeout

            is MalformedJsonException,
            is JsonParseException,
            is EOFException -> WeatherError.InvalidResponse

            is retrofit2.HttpException -> WeatherError.Server

            is UnknownHostException,
            is ConnectException,
            is NoRouteToHostException,
            is SocketException,
            is IOException -> WeatherError.NoConnection

            else -> WeatherError.Unknown
        }
    }
}
