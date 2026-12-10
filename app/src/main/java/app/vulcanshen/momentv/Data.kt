package app.vulcanshen.momentv

import android.content.Context
import android.content.SharedPreferences
import android.graphics.BitmapFactory
import android.icu.text.Transliterator
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

data class Place(val name: String, val lat: Double, val lon: Double, val region: String = "")

/** A looping video with sound that can replace the photo background. */
data class Scene(val id: String, val name: String, val url: String)

private const val MEDIA = "https://github.com/vulcanshen/momentv/releases/download/media"

/** Names are place names and stay in their original form in every language. */
val SCENES = listOf(
    Scene("lower-falls", "Lower Falls · Yellowstone", "$MEDIA/lower-falls.mp4"),
    Scene("castle-geyser", "Castle Geyser · Yellowstone", "$MEDIA/castle-geyser.mp4"),
    Scene("grand-prismatic", "Grand Prismatic Spring · Yellowstone", "$MEDIA/grand-prismatic.mp4"),
    Scene("firehole-river", "Firehole River · Yellowstone", "$MEDIA/firehole-river.mp4"),
    Scene("gallatin-range", "Gallatin Range · Yellowstone", "$MEDIA/gallatin-range.mp4"),
)

/** Slow pieces from the Open Goldberg Variations, played in place of a scene's own sound. */
val MUSIC = listOf("aria", "variatio-13", "variatio-25", "aria-da-capo")

data class DayForecast(val date: LocalDate, val code: Int, val high: Int, val low: Int)

/** Current conditions plus a daily forecast starting today. */
data class Weather(val temp: Int, val code: Int, val days: List<DayForecast>)

private fun <T> get(url: String, read: (java.io.InputStream) -> T): T {
    val conn = URL(url).openConnection() as HttpURLConnection
    conn.connectTimeout = 10_000
    conn.readTimeout = 20_000
    try {
        return conn.inputStream.use(read)
    } finally {
        conn.disconnect()
    }
}

private fun getJson(url: String) = JSONObject(get(url) { it.bufferedReader().readText() })

/** A random 1080p photo from Lorem Picsum, or null when the network fails. */
suspend fun fetchWallpaper(): ImageBitmap? = withContext(Dispatchers.IO) {
    runCatching {
        get("https://picsum.photos/1920/1080") { BitmapFactory.decodeStream(it) }?.asImageBitmap()
    }.getOrNull()
}

/** The local copy of a scene video, downloading it first if needed; null when the download fails. */
suspend fun fetchScene(context: Context, scene: Scene): File? =
    fetchMedia(context, "scenes/${scene.id}.mp4", scene.url)

/** The local copies of all the music, downloading what is missing; null when a download fails. */
suspend fun fetchMusic(context: Context): List<File>? =
    MUSIC.map { fetchMedia(context, "music/$it.ogg", "$MEDIA/music-$it.ogg") ?: return null }

/**
 * Deletes downloaded media that is no longer in use, so that the app never holds more than
 * one scene and the music: every scene video except the one for [sceneId], and the music
 * unless [music].
 */
suspend fun pruneMedia(context: Context, sceneId: String?, music: Boolean) = withContext(Dispatchers.IO) {
    File(context.filesDir, "scenes").listFiles()?.forEach { if (it.name != "$sceneId.mp4") it.delete() }
    if (!music) File(context.filesDir, "music").deleteRecursively()
}

private suspend fun fetchMedia(context: Context, path: String, url: String): File? = withContext(Dispatchers.IO) {
    val file = File(context.filesDir, path)
    if (file.exists()) return@withContext file
    runCatching {
        file.parentFile?.mkdirs()
        // Download under another name so an interrupted download is never mistaken for a whole file.
        val partial = File(file.path + ".part")
        get(url) { input -> partial.outputStream().use { input.copyTo(it) } }
        check(partial.renameTo(file))
        file
    }.getOrNull()
}

/** Rough location from the public IP address. */
suspend fun locateByIp(): Place? = withContext(Dispatchers.IO) {
    runCatching {
        val o = getJson("https://ipwho.is/")
        Place(o.getString("city"), o.getDouble("latitude"), o.getDouble("longitude"))
    }.getOrNull()
}

suspend fun searchPlaces(query: String, locale: Locale): List<Place> = withContext(Dispatchers.IO) {
    runCatching {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        val results = getJson("https://geocoding-api.open-meteo.com/v1/search?name=$q&count=5&language=${locale.language}")
            .optJSONArray("results") ?: return@runCatching emptyList()
        (0 until results.length()).map { i ->
            val o = results.getJSONObject(i)
            val region = listOf(o.optString("admin1"), o.optString("country")).filter { it.isNotEmpty() }
            Place(
                traditional(o.getString("name"), locale),
                o.getDouble("latitude"),
                o.getDouble("longitude"),
                traditional(region.joinToString(", "), locale),
            )
        }
    }.getOrDefault(emptyList())
}

/** The geocoding API only has one Chinese variant, often Simplified; convert it for Traditional Chinese locales. */
private fun traditional(text: String, locale: Locale): String {
    val wanted = locale.language == "zh" && (locale.script == "Hant" || locale.country in setOf("TW", "HK", "MO"))
    if (!wanted || Build.VERSION.SDK_INT < 29) return text
    return Transliterator.getInstance("Simplified-Traditional").transliterate(text)
}

suspend fun fetchWeather(place: Place): Weather? = withContext(Dispatchers.IO) {
    runCatching {
        val o = getJson(
            "https://api.open-meteo.com/v1/forecast?latitude=${place.lat}&longitude=${place.lon}" +
                "&current=temperature_2m,weather_code&daily=weather_code,temperature_2m_max,temperature_2m_min" +
                "&timezone=auto&forecast_days=7"
        )
        val current = o.getJSONObject("current")
        val daily = o.getJSONObject("daily")
        Weather(
            temp = current.getDouble("temperature_2m").roundToInt(),
            code = current.getInt("weather_code"),
            days = (0 until daily.getJSONArray("time").length()).map { i ->
                DayForecast(
                    date = LocalDate.parse(daily.getJSONArray("time").getString(i)),
                    code = daily.getJSONArray("weather_code").getInt(i),
                    high = daily.getJSONArray("temperature_2m_max").getDouble(i).roundToInt(),
                    low = daily.getJSONArray("temperature_2m_min").getDouble(i).roundToInt(),
                )
            },
        )
    }.getOrNull()
}

/** WMO weather code to an emoji and a label. */
fun weatherLook(code: Int): Pair<String, Int> = when (code) {
    0 -> "☀️" to R.string.weather_clear
    1, 2 -> "⛅" to R.string.weather_partly_cloudy
    3 -> "☁️" to R.string.weather_overcast
    45, 48 -> "🌫️" to R.string.weather_fog
    in 51..57 -> "🌦️" to R.string.weather_drizzle
    in 71..77, 85, 86 -> "❄️" to R.string.weather_snow
    in 95..99 -> "⛈️" to R.string.weather_thunderstorm
    else -> "🌧️" to R.string.weather_rain
}

fun loadPlace(prefs: SharedPreferences): Place? {
    val name = prefs.getString("name", null) ?: return null
    return Place(name, prefs.getFloat("lat", 0f).toDouble(), prefs.getFloat("lon", 0f).toDouble())
}

fun savePlace(prefs: SharedPreferences, place: Place) {
    prefs.edit()
        .putString("name", place.name)
        .putFloat("lat", place.lat.toFloat())
        .putFloat("lon", place.lon.toFloat())
        .apply()
}
