package com.example.clima.ui.state

import com.example.clima.data.model.WeatherError
import com.example.clima.data.model.WeatherResponse

sealed interface WeatherUiState {

    data object Loading : WeatherUiState

    data class Success(
        val weather: WeatherResponse,
        val isFromCache: Boolean = false,
        val isUsingGps: Boolean = false
    ) : WeatherUiState

    data class Error(
        val error: WeatherError
    ) : WeatherUiState

    data object Empty : WeatherUiState
}
