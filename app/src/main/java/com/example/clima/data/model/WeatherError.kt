package com.example.clima.data.model

sealed interface WeatherError {

    data object NoConnection : WeatherError

    data object Timeout : WeatherError

    data object Server : WeatherError

    data object InvalidResponse : WeatherError

    data object Unknown : WeatherError
}
