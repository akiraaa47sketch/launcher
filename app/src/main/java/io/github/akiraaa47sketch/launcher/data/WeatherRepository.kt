package io.github.akiraaa47sketch.launcher.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.roundToInt

enum class WeatherKind { Clear, PartlyCloudy, Cloudy, Fog, Drizzle, Rain, Storm, Snow }

/** The forecast of one day ([date] is yyyy-MM-dd). */
@Immutable
data class DayForecast(val date: String, val code: Int, val max: Int, val min: Int) {
    val kind: WeatherKind get() = Weather.kindOf(code)
}

@Immutable
data class Weather(
    val temperature: Int,
    val code: Int,
    val isDay: Boolean,
    val max: Int,
    val min: Int,
    val city: String,
    val fetchedAt: Long,
    /** Today and the next days. */
    val days: List<DayForecast> = emptyList(),
) {
    val kind: WeatherKind get() = kindOf(code)
    val description: String get() = describe(code)

    fun toJson(): String = JSONObject().apply {
        put("t", temperature); put("c", code); put("d", isDay); put("max", max); put("min", min)
        put("city", city); put("at", fetchedAt)
        put(
            "days",
            org.json.JSONArray(
                days.map { JSONObject().put("date", it.date).put("c", it.code).put("max", it.max).put("min", it.min) },
            ),
        )
    }.toString()

    companion object {
        fun fromJson(json: String): Weather? = runCatching {
            val o = JSONObject(json)
            val days = o.optJSONArray("days")?.let { a ->
                (0 until a.length()).map { i ->
                    val d = a.getJSONObject(i)
                    DayForecast(d.getString("date"), d.getInt("c"), d.getInt("max"), d.getInt("min"))
                }
            }.orEmpty()
            Weather(
                o.getInt("t"), o.getInt("c"), o.getBoolean("d"), o.getInt("max"), o.getInt("min"),
                o.getString("city"), o.getLong("at"), days,
            )
        }.getOrNull()

        fun kindOf(code: Int): WeatherKind = when (code) {
            0 -> WeatherKind.Clear
            1, 2 -> WeatherKind.PartlyCloudy
            3 -> WeatherKind.Cloudy
            45, 48 -> WeatherKind.Fog
            51, 53, 55, 56, 57 -> WeatherKind.Drizzle
            61, 63, 65, 66, 67, 80, 81, 82 -> WeatherKind.Rain
            71, 73, 75, 77, 85, 86 -> WeatherKind.Snow
            95, 96, 99 -> WeatherKind.Storm
            else -> WeatherKind.Cloudy
        }

        /** WMO weather codes, as used by Open-Meteo, in Brazilian Portuguese. */
        fun describe(code: Int): String = when (code) {
            0 -> "Céu limpo"
            1 -> "Poucas nuvens"
            2 -> "Parcialmente nublado"
            3 -> "Nublado"
            45, 48 -> "Neblina"
            51, 53, 55 -> "Garoa"
            56, 57 -> "Garoa congelante"
            61 -> "Chuva fraca"
            63 -> "Chuva"
            65 -> "Chuva forte"
            66, 67 -> "Chuva congelante"
            71, 73, 75, 77 -> "Neve"
            80, 81 -> "Pancadas de chuva"
            82 -> "Tempestade"
            85, 86 -> "Pancadas de neve"
            95 -> "Trovoadas"
            96, 99 -> "Trovoadas e granizo"
            else -> "Nublado"
        }
    }
}

/** Current weather from Open-Meteo (free, no key), for the phone's location or a chosen city. */
class WeatherRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("weather", Context.MODE_PRIVATE)
    private val mutex = Mutex()

    private val _weather = MutableStateFlow(prefs.getString("last", null)?.let(Weather::fromJson))
    val weather: StateFlow<Weather?> = _weather.asStateFlow()

    var city: String
        get() = prefs.getString("city", DEFAULT_CITY) ?: DEFAULT_CITY
        set(value) = prefs.edit().putString("city", value.trim().ifEmpty { DEFAULT_CITY }).apply()

    var useLocation: Boolean
        get() = prefs.getBoolean("use_location", true)
        set(value) = prefs.edit().putBoolean("use_location", value).apply()

    suspend fun refreshIfStale(maxAgeMillis: Long = 30 * 60 * 1000L) {
        val last = _weather.value
        if (last == null || System.currentTimeMillis() - last.fetchedAt > maxAgeMillis) refresh()
    }

    suspend fun refresh(): Boolean = mutex.withLock {
        withContext(Dispatchers.IO) {
            runCatching {
                val place = (if (useLocation) locate() else null) ?: geocodeCity(city) ?: return@runCatching false
                val weather = fetch(place)
                _weather.value = weather
                prefs.edit().putString("last", weather.toJson()).apply()
                true
            }.getOrDefault(false)
        }
    }

    private data class Place(val lat: Double, val lon: Double, val name: String)

    private fun hasLocationPermission() =
        context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private suspend fun locate(): Place? {
        if (!hasLocationPermission()) return null
        val location = currentLocation() ?: return null
        val name = cityName(location.latitude, location.longitude) ?: _weather.value?.city ?: "Sua localização"
        return Place(location.latitude, location.longitude, name)
    }

    @SuppressLint("MissingPermission")
    private suspend fun currentLocation(): Location? {
        val lm = context.getSystemService(LocationManager::class.java) ?: return null
        val providers = buildList {
            if (Build.VERSION.SDK_INT >= 31) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
            add(LocationManager.GPS_PROVIDER)
        }
        val last = providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
        if (last != null && System.currentTimeMillis() - last.time < 3 * 60 * 60 * 1000L) return last
        if (Build.VERSION.SDK_INT >= 30) {
            val provider = providers.firstOrNull { p ->
                p != LocationManager.PASSIVE_PROVIDER && runCatching { lm.isProviderEnabled(p) }.getOrDefault(false)
            }
            if (provider != null) {
                val fresh = withTimeoutOrNull(12_000) {
                    suspendCancellableCoroutine<Location?> { cont ->
                        val signal = CancellationSignal()
                        cont.invokeOnCancellation { signal.cancel() }
                        try {
                            lm.getCurrentLocation(provider, signal, context.mainExecutor) { location ->
                                if (cont.isActive) cont.resume(location)
                            }
                        } catch (e: Exception) {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                }
                if (fresh != null) return fresh
            }
        }
        return last
    }

    private suspend fun cityName(lat: Double, lon: Double): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.forLanguageTag("pt-BR"))
        fun name(a: Address?): String? = a?.locality ?: a?.subAdminArea ?: a?.adminArea
        return if (Build.VERSION.SDK_INT >= 33) {
            withTimeoutOrNull(8_000) {
                suspendCancellableCoroutine { cont ->
                    try {
                        geocoder.getFromLocation(lat, lon, 1, object : Geocoder.GeocodeListener {
                            override fun onGeocode(addresses: MutableList<Address>) {
                                if (cont.isActive) cont.resume(name(addresses.firstOrNull()))
                            }

                            override fun onError(errorMessage: String?) {
                                if (cont.isActive) cont.resume(null)
                            }
                        })
                    } catch (e: Exception) {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        } else {
            @Suppress("DEPRECATION")
            runCatching { name(geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()) }.getOrNull()
        }
    }

    private fun geocodeCity(name: String): Place? {
        val q = URLEncoder.encode(name, "UTF-8")
        val json = get("https://geocoding-api.open-meteo.com/v1/search?name=$q&count=1&language=pt&format=json")
        val first = JSONObject(json).optJSONArray("results")?.optJSONObject(0) ?: return null
        return Place(first.getDouble("latitude"), first.getDouble("longitude"), first.optString("name", name))
    }

    private fun fetch(place: Place): Weather {
        val url = "https://api.open-meteo.com/v1/forecast?latitude=${place.lat}&longitude=${place.lon}" +
            "&current=temperature_2m,weather_code,is_day" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=6"
        val o = JSONObject(get(url))
        val current = o.getJSONObject("current")
        val daily = o.getJSONObject("daily")
        val dates = daily.getJSONArray("time")
        val codes = daily.optJSONArray("weather_code")
        val maxes = daily.getJSONArray("temperature_2m_max")
        val mins = daily.getJSONArray("temperature_2m_min")
        val days = (0 until dates.length()).mapNotNull { i ->
            runCatching {
                DayForecast(
                    date = dates.getString(i),
                    code = codes?.getInt(i) ?: 0,
                    max = maxes.getDouble(i).roundToInt(),
                    min = mins.getDouble(i).roundToInt(),
                )
            }.getOrNull()
        }
        return Weather(
            temperature = current.getDouble("temperature_2m").roundToInt(),
            code = current.getInt("weather_code"),
            isDay = current.optInt("is_day", 1) == 1,
            max = daily.getJSONArray("temperature_2m_max").getDouble(0).roundToInt(),
            min = daily.getJSONArray("temperature_2m_min").getDouble(0).roundToInt(),
            city = place.name,
            fetchedAt = System.currentTimeMillis(),
            days = days,
        )
    }

    private fun get(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000
        connection.setRequestProperty("User-Agent", "GlassLauncher")
        try {
            if (connection.responseCode !in 200..299) error("HTTP ${connection.responseCode}")
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val DEFAULT_CITY = "Itapetininga"
    }
}
