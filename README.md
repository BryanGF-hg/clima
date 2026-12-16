# Diario de desarrollo - WeatherApp

## Paso 1: Esqueleto de la aplicacion

### Que pedi
Crear una aplicacion meteorologica con Jetpack Compose
y arquitectura MVVM.

### Que genero
- Modelo WeatherData.
- Modelo DailyForecast.
- Estado WeatherUiState.
- WeatherViewModel con StateFlow.
- Pantalla principal WeatherScreen.
- Recursos de texto en español e ingles.

### Que revise
- Separacion entre interfaz y logica.
- Uso de StateFlow.
- Estados de pantalla.
- Traducciones mediante strings.xml.
- Conservacion del estado al girar el dispositivo.

### Que cambie y por que
Se separaron los modelos meteorologicos del estado
de la interfaz para facilitar la integracion posterior
con Retrofit y Room.

### Resultado
Aplicacion funcional con datos meteorologicos ficticios.

## Paso 2: Datos reales con Retrofit

### Que pedi
Conectar WeatherApp con Open-Meteo para obtener
informacion meteorologica real.

### Que genero
- WeatherApiResponse.kt
- WeatherApi.kt
- RetrofitClient.kt
- WeatherRepository.kt
- Integracion con WeatherViewModel.

### Que revise
- La URL base utiliza HTTPS.
- El permiso INTERNET esta declarado.
- Retrofit utiliza Gson para interpretar JSON.
- OkHttp gestiona las conexiones.
- Las peticiones se realizan mediante corrutinas.
- El ViewModel no conoce Retrofit.

### Que cambie y por que
Se sustituyeron los datos ficticios por peticiones
reales a Open-Meteo.

Se separaron los modelos de la API de los modelos
utilizados por la interfaz.

### Resultado
WeatherApp obtiene y muestra la prevision meteorologica
real de Valencia.


## Paso 3: Gestion de errores

### Que pedi
Distinguir los errores de conexion, timeout,
servidor y respuestas JSON incorrectas.

### Que genero
- WeatherError.kt
- Clasificacion de excepciones en ViewModel.
- Mensajes de error en strings.xml.
- Tiempos de espera en OkHttp.
- Boton para reintentar.

### Que estaba mal o no entendia
El codigo anterior utilizaba un catch general
que mostraba el mismo mensaje para cualquier error.

No permitia identificar si el problema estaba
en la conexion, el servidor o los datos recibidos.

### Que cambie y por que
Se creo WeatherError para identificar cada
tipo de fallo.

Se configuraron connectTimeout, readTimeout,
writeTimeout y callTimeout.

Los logs de red solo se activan en DEBUG.

Se mantiene HTTPS para evitar conexiones
sin cifrar.

Tambien se evita tratar CancellationException
como un error normal.

### Que probe
- Modo avion.
- Reintento despues de recuperar Internet.
- Timeout.
- Error HTTP.
- Respuesta JSON incorrecta.
- Conexion HTTP sin cifrar.

### Resultado
La aplicacion muestra mensajes especificos
y permite reintentar cuando falla una peticion.
## Paso 4: Ubicación, caché, preferencias, compartir y mapa

### Qué pedí
Integrar GPS con FusedLocationProvider, caché offline
con Room, preferencias de usuario con DataStore,
botón para compartir el tiempo y botón para abrir mapa.

### Qué generó
- LocationClient.kt con FusedLocationProviderClient y Geocoder.
- LocationRepository.kt como capa intermedia de ubicación.
- WeatherEntity.kt y ForecastEntity.kt como entidades Room.
- WeatherDao.kt con operaciones CRUD de caché.
- WeatherDatabase.kt como singleton de Room.
- UserPreferencesRepository.kt con DataStore.
- Actualización de WeatherRepository con estrategia cache-first (30 min).
- Actualización de WeatherScreen con botones de compartir y mapa.
- Actualización de WeatherUiState con isFromCache e isUsingGps.
- Actualización de WeatherViewModel con toggleGps y preferencias.
- Permisos ACCESS_FINE_LOCATION y ACCESS_COARSE_LOCATION en AndroidManifest.
- Plugin KSP y dependencias de Room, DataStore y Play Services en Gradle.

### Qué revisé
- El Geocoder convierte coordenadas en nombre de ciudad.
- Room cachea el último clima y pronóstico para uso offline.
- DataStore persiste ciudad, coordenadas, GPS on/off e intervalo.
- La estrategia cache-first intenta API primero y recurre a caché si falla.
- El caché expira a los 30 minutos.
- El intent ACTION_SEND comparte texto plano con los datos del tiempo.
- El botón de mapa usa intent geo: con fallback a OpenStreetMap.
- Los permisos de ubicación se solicitan con ActivityResultContracts.

### Qué estaba mal o no entendía
LocationRepository se creaba con dos parámetros en MainActivity
pero su constructor solo aceptaba uno (Context).

WeatherScreen accedía a weather.city directamente sobre WeatherResponse,
pero esos campos están en weather.current (que es WeatherData).

Se importaba ForecastDay en WeatherScreen pero la clase real
se llama DailyForecast.

WeatherData no tenía latitude ni longitude, necesarios
para el botón de mapa.

WeatherDatabase.getDatabase() no existía, el método
se llama getInstance().

### Qué cambié y por qué
Se corrigió MainActivity para pasar solo Context a LocationRepository.

Se añadieron latitude y longitude a WeatherData
para que el mapa y el compartir tengan coordenadas.

Se corrigió WeatherScreen para usar weather.current.city,
weather.current.temperature, etc.

Se renombró ForecastDay a DailyForecast en WeatherScreen.

Se pasaron latitude y longitude al crear WeatherData
tanto desde la API como desde el caché en WeatherRepository.

### Qué probé
- Activar y desactivar GPS desde la UI.
- Obtener clima por ubicación real.
- Funcionar sin conexión con datos cacheados.
- Compartir el clima mediante intent.
- Abrir ubicación en app de mapas.
- Persistencia de preferencias entre sesiones.

### Resultado
La aplicación obtiene el clima por GPS o por ciudad predeterminada,
cachea los datos para uso offline, recuerda preferencias del usuario
y permite compartir el tiempo y ver la ubicación en un mapa.


## Paso 5: Notificaciones, background y shake-to-refresh

### Qué pedí
Añadir notificaciones meteorológicas, actualizaciones
en segundo plano con WorkManager y refresco agitando
el dispositivo.

### Qué generó
- NotificationChannels.kt para crear el canal de notificaciones.
- WeatherNotificationManager.kt para mostrar notificaciones.
- WeatherWorker.kt como CoroutineWorker para actualizaciones periódicas.
- WeatherWorkManager.kt para programar trabajo cada 6 horas.
- ShakeDetector.kt con SensorEventListener de acelerómetro.
- Permiso POST_NOTIFICATIONS en AndroidManifest.
- Solicitud de permiso de notificaciones para API 33+ en MainActivity.

### Qué revisé
- El canal de notificaciones se crea en onCreate de MainActivity.
- WorkManager usa constraint de red para no ejecutar sin conexión.
- El worker obtiene clima desde la API y lanza notificación.
- ShakeDetector usa threshold de 12f y cooldown de 2 segundos.
- El permiso POST_NOTIFICATIONS solo se pide en API 33+.
- ShakeDetector se registra en onResume y se libera en onPause.

### Qué estaba mal o no entendía
El lambda de ShakeDetector devolvía implícitamente
el resultado de Toast.show() en lugar de Unit,
causando error de tipo en el parámetro content.

### Qué cambié y por qué
Se añadió Unit al final del lambda de ShakeDetector
para que el tipo de retorno sea correcto.

### Qué probé
- Recibir notificación tras actualización en background.
- Agitar el dispositivo para refrescar.
- Permiso de notificaciones en API 33+.
- WorkManager ejecutándose con constraint de red.

### Resultado
La aplicación actualiza el clima cada 6 horas en segundo plano,
muestra notificaciones con los datos actualizados
y refresca al agitar el teléfono.
