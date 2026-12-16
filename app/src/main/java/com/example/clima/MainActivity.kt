package com.example.clima

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.example.clima.data.api.RetrofitClient
import com.example.clima.data.local.WeatherDatabase
import com.example.clima.data.location.LocationRepository
import com.example.clima.data.preferences.UserPreferencesRepository
import com.example.clima.data.repository.WeatherRepository
import com.example.clima.notification.NotificationChannels
import com.example.clima.notification.WeatherNotificationManager
import com.example.clima.ui.screen.WeatherScreen
import com.example.clima.ui.sensor.ShakeDetector
import com.example.clima.ui.theme.ClimaTheme
import com.example.clima.ui.viewmodel.WeatherViewModel
import com.example.clima.worker.WeatherWorkManager

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: WeatherViewModel
    private lateinit var shakeDetector: ShakeDetector

    // Launcher para permisos de ubicación
    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        if (fineGranted || coarseGranted) {
            viewModel.toggleGps(true)
        } else {
            Toast.makeText(this, getString(R.string.location_permission_denied), Toast.LENGTH_SHORT).show()
            viewModel.toggleGps(false)
        }
    }

    // Launcher para permiso de notificaciones (API 33+)
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.toggleNotifications(true)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Crear canal de notificaciones
        NotificationChannels.createChannels(this)

        // Inicializar dependencias
        val database = WeatherDatabase.getInstance(this)
        val dao = database.weatherDao()

        val repository = WeatherRepository(
            api = RetrofitClient.api,
            dao = dao
        )

        val locationRepository = LocationRepository(this)

        val preferencesRepository = UserPreferencesRepository(this)

        // Crear ViewModel
        viewModel = ViewModelProvider(
            this,
            WeatherViewModelFactory(repository, locationRepository, preferencesRepository)
        )[WeatherViewModel::class.java]

        // Programar WorkManager
        WeatherWorkManager.schedule(this)

        // Pedir permiso de notificaciones en API 33+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this, Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        // Configurar ShakeDetector
        shakeDetector = ShakeDetector(this) {
            viewModel.refresh()
            Toast.makeText(this, getString(R.string.shake_refresh), Toast.LENGTH_SHORT).show()
        }

        setContent {
            ClimaTheme {
                val uiState by viewModel.uiState.collectAsState()
                val isUsingGps by viewModel.isUsingGps.collectAsState()

                WeatherScreen(
                    state = uiState,
                    isUsingGps = isUsingGps,
                    onRefresh = { viewModel.refresh() },
                    onToggleGps = { enabled ->
                        if (enabled) {
                            requestLocationPermission()
                        } else {
                            viewModel.toggleGps(false)
                        }
                    },
                    onShare = { text ->
                        shareWeather(text)
                    },
                    onOpenMap = { lat, lon ->
                        openMap(lat, lon)
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        shakeDetector.start()
    }

    override fun onPause() {
        super.onPause()
        shakeDetector.stop()
    }

    private fun requestLocationPermission() {
        val fineGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted || coarseGranted) {
            viewModel.toggleGps(true)
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    private fun shareWeather(text: String) {
        val intent = android.content.Intent().apply {
            action = android.content.Intent.ACTION_SEND
            putExtra(android.content.Intent.EXTRA_TEXT, text)
            type = "text/plain"
        }
        startActivity(
            android.content.Intent.createChooser(intent, getString(R.string.share_weather))
        )
    }

    private fun openMap(latitude: Double, longitude: Double) {
        val uri = android.net.Uri.parse("geo:$latitude,$longitude?z=12")
        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, uri)
        if (intent.resolveActivity(packageManager) != null) {
            startActivity(intent)
        } else {
            // Fallback: abrir en navegador
            val webUri = android.net.Uri.parse(
                "https://www.openstreetmap.org/?mlat=$latitude&mlon=$longitude#map=12/$latitude/$longitude"
            )
            startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, webUri))
        }
    }
}

/**
 * Factory para crear WeatherViewModel con sus dependencias.
 */
class WeatherViewModelFactory(
    private val repository: WeatherRepository,
    private val locationRepository: LocationRepository? = null,
    private val preferencesRepository: UserPreferencesRepository? = null
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(WeatherViewModel::class.java)) {
            return WeatherViewModel(repository, locationRepository, preferencesRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
