package com.example.clima.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.clima.R
import com.example.clima.data.model.DailyForecast
import com.example.clima.data.model.WeatherData
import com.example.clima.data.model.WeatherError
import com.example.clima.data.model.WeatherResponse
import com.example.clima.ui.state.WeatherUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherScreen(
    state: WeatherUiState,
    isUsingGps: Boolean = false,
    onRefresh: () -> Unit = {},
    onToggleGps: (Boolean) -> Unit = {},
    onShare: (String) -> Unit = {},
    onOpenMap: (Double, Double) -> Unit = { _, _ -> }
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    // Botón GPS
                    IconButton(onClick = { onToggleGps(!isUsingGps) }) {
                        Icon(
                            imageVector = if (isUsingGps) Icons.Filled.LocationOn
                            else Icons.Outlined.LocationOff,
                            contentDescription = stringResource(
                                if (isUsingGps) R.string.gps_on else R.string.gps_off
                            ),
                            tint = if (isUsingGps) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Botón refrescar
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.refresh)
                        )
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (state) {
                is WeatherUiState.Loading -> LoadingContent()
                is WeatherUiState.Error -> ErrorContent(
                    error = state.error,
                    onRetry = onRefresh
                )
                is WeatherUiState.Empty -> EmptyContent(onRefresh = onRefresh)
                is WeatherUiState.Success -> SuccessContent(
                    weather = state.weather,
                    isFromCache = state.isFromCache,
                    isUsingGps = state.isUsingGps,
                    onShare = onShare,
                    onOpenMap = onOpenMap
                )
            }
        }
    }
}

@Composable
private fun LoadingContent() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.loading),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun ErrorContent(
    error: WeatherError,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Text(
                text = "⚠️",
                style = MaterialTheme.typography.displayMedium
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = when (error) {
                    is WeatherError.NoConnection -> stringResource(R.string.error_no_connection)
                    is WeatherError.Timeout -> stringResource(R.string.error_timeout)
                    is WeatherError.Server -> stringResource(R.string.error_server)
                    is WeatherError.InvalidResponse -> stringResource(R.string.error_invalid_response)
                    is WeatherError.Unknown -> stringResource(R.string.error_unknown)
                },
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onRetry) {
                Text(stringResource(R.string.retry))
            }
        }
    }
}

@Composable
private fun EmptyContent(onRefresh: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.empty_state),
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onRefresh) {
                Text(stringResource(R.string.refresh))
            }
        }
    }
}

@Composable
private fun SuccessContent(
    weather: WeatherResponse,
    isFromCache: Boolean,
    isUsingGps: Boolean,
    onShare: (String) -> Unit,
    onOpenMap: (Double, Double) -> Unit
) {
    val current = weather.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Indicador de caché
        if (isFromCache) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.cached_data),
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Indicador GPS
        if (isUsingGps) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.using_gps),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Ciudad
        Text(
            text = current.city,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Icono del clima
        Text(
            text = getWeatherEmoji(current.weatherCode),
            style = MaterialTheme.typography.displayLarge
        )

        // Temperatura
        Text(
            text = "${current.temperature}°C",
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Light
        )

        // Descripción
        Text(
            text = current.description,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Detalles
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                DetailItem(
                    label = stringResource(R.string.humidity),
                    value = "${current.humidity}%"
                )
                DetailItem(
                    label = stringResource(R.string.wind),
                    value = "${current.windSpeed} km/h"
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Botones de acción
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            // Compartir
            OutlinedButton(
                onClick = {
                    val shareText = buildString {
                        append("🌤 ${current.city}: ${current.temperature}°C\n")
                        append("${current.description}\n")
                        append("💧 ${current.humidity}% | 💨 ${current.windSpeed} km/h")
                    }
                    onShare(shareText)
                }
            ) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.share))
            }

            // Mapa
            OutlinedButton(
                onClick = {
                    onOpenMap(current.latitude, current.longitude)
                }
            ) {
                Icon(
                    imageVector = Icons.Filled.Map,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.open_map))
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Pronóstico
        if (weather.forecast.isNotEmpty()) {
            Text(
                text = stringResource(R.string.forecast_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )

            weather.forecast.forEach { day ->
                ForecastItem(day = day)
                Spacer(modifier = Modifier.height(4.dp))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Hint para shake
        Text(
            text = stringResource(R.string.shake_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun DetailItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ForecastItem(day: DailyForecast) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Fecha
            Text(
                text = day.date,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )

            // Icono
            Text(
                text = getWeatherEmoji(day.weatherCode),
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Temperaturas
            Text(
                text = "${day.maxTemperature}° / ${day.minTemperature}°",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Lluvia
            Text(
                text = "💧${day.rainProbability}%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun getWeatherEmoji(code: Int): String {
    return when (code) {
        0 -> "☀️"
        1, 2, 3 -> "⛅"
        45, 48 -> "🌫️"
        51, 53, 55 -> "🌦️"
        56, 57 -> "🌧️❄️"
        61, 63, 65 -> "🌧️"
        66, 67 -> "🌧️❄️"
        71, 73, 75 -> "🌨️"
        77 -> "❄️"
        80, 81, 82 -> "🌧️"
        85, 86 -> "🌨️"
        95 -> "⛈️"
        96, 99 -> "⛈️🧊"
        else -> "🌡️"
    }
}
