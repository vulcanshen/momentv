package app.vulcanshen.momentv

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.net.Uri
import android.os.Bundle
import android.text.format.DateFormat
import android.view.SurfaceView
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.width
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale
import java.time.format.TextStyle as JavaTextStyle

private const val WALLPAPER_INTERVAL_MS = 10 * 60_000L
private const val WEATHER_INTERVAL_MS = 30 * 60_000L
private const val RETRY_MS = 60_000L

private val SCREEN_MARGIN_X = 64.dp
private val SCREEN_MARGIN_Y = 40.dp
private val PANEL_PADDING = 16.dp
private val TOP_ROW_HEIGHT = 136.dp
private val FORECAST_WIDTH = 400.dp
private val RIGHT_COLUMN_WIDTH = 292.dp

private val shadowed = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.7f), Offset(0f, 2f), 8f))

private enum class Panel { Menu, Location, Background, Sound, Language, About }

private const val SOURCE_URL = "github.com/vulcanshen/momentv"

/** Languages offered in settings, each shown under its own name. */
private val LANGUAGES = listOf(
    "en" to "English",
    "zh-TW" to "繁體中文",
    "ja" to "日本語",
    "ko" to "한국어",
    "es" to "Español",
)

class MainActivity : ComponentActivity() {
    // Apply the language chosen in settings (or the system one) to resources and to date formatting.
    override fun attachBaseContext(newBase: Context) {
        val tag = newBase.getSharedPreferences("settings", Context.MODE_PRIVATE).getString("language", null)
        val locale = if (tag != null) Locale.forLanguageTag(tag) else Resources.getSystem().configuration.locales[0]
        Locale.setDefault(locale)
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(locale)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) { MomentScreen() }
        }
    }
}

@Composable
fun MomentScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    var place by remember { mutableStateOf(loadPlace(prefs)) }
    var weather by remember { mutableStateOf<Weather?>(null) }
    var now by remember { mutableStateOf(LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES)) }
    var wallpaper by remember { mutableStateOf<ImageBitmap?>(null) }
    var sceneId by remember { mutableStateOf(prefs.getString("scene", null)) }
    var sceneFile by remember { mutableStateOf<File?>(null) }
    // null is the sound of the scene itself; the other values are "music" and "off".
    var sound by remember { mutableStateOf(prefs.getString("sound", null)) }
    var music by remember { mutableStateOf<List<File>?>(null) }
    var panel by remember { mutableStateOf<Panel?>(null) }
    val focus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES)
            delay(1000)
        }
    }
    // The chosen scene replaces the photos once its video is on the device; until then the photos stay.
    LaunchedEffect(sceneId) {
        sceneFile = null
        pruneMedia(context, sceneId, sound == "music")
        val scene = SCENES.find { it.id == sceneId } ?: return@LaunchedEffect
        while (sceneFile == null) {
            sceneFile = fetchScene(context, scene)
            if (sceneFile == null) delay(RETRY_MS)
        }
    }
    LaunchedEffect(sound) {
        music = null
        pruneMedia(context, sceneId, sound == "music")
        while (sound == "music" && music == null) {
            music = fetchMusic(context)
            if (music == null) delay(RETRY_MS)
        }
    }
    val showPhotos = sceneFile == null
    LaunchedEffect(showPhotos) {
        while (showPhotos) {
            val next = fetchWallpaper()
            if (next != null) wallpaper = next
            delay(if (next != null) WALLPAPER_INTERVAL_MS else RETRY_MS)
        }
    }
    // First run: guess the city from the IP address until the user picks one.
    LaunchedEffect(Unit) {
        while (place == null) {
            val found = locateByIp()
            if (place == null && found != null) {
                savePlace(prefs, found)
                place = found
            }
            if (place == null) delay(RETRY_MS)
        }
    }
    LaunchedEffect(place) {
        val p = place ?: return@LaunchedEffect
        weather = null
        while (true) {
            val latest = fetchWeather(p)
            if (latest != null) weather = latest
            delay(if (latest != null) WEATHER_INTERVAL_MS else RETRY_MS)
        }
    }
    LaunchedEffect(panel) {
        if (panel == null) focus.requestFocus()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(focus)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                panel = Panel.Menu
            }
    ) {
        music?.let { tracks -> key(tracks) { Music(tracks) } }
        val video = sceneFile
        if (video != null) {
            val muted = sound != null
            key(video, muted) { SceneVideo(video, muted) }
        } else {
            Crossfade(wallpaper, Modifier.fillMaxSize(), tween(2000), label = "wallpaper") { image ->
                if (image != null) {
                    Image(image, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
            }
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.3f))
        )
        // Three compact panels pinned to the corners of one shared margin. The top two share a
        // height and the right two share a width, so their edges line up; the rest is left to the photo.
        Box(Modifier.fillMaxSize().padding(horizontal = SCREEN_MARGIN_X, vertical = SCREEN_MARGIN_Y)) {
            Panel(Modifier.align(Alignment.TopStart).size(FORECAST_WIDTH, TOP_ROW_HEIGHT)) {
                weather?.let { WeekForecast(it.days, now.toLocalDate()) }
            }
            Panel(Modifier.align(Alignment.TopEnd).size(RIGHT_COLUMN_WIDTH, TOP_ROW_HEIGHT)) {
                TodayWeather(place, weather)
            }
            Panel(Modifier.align(Alignment.BottomEnd).width(RIGHT_COLUMN_WIDTH)) {
                MonthCalendar(now.toLocalDate())
            }
            if (sceneId != null && sceneFile == null) {
                Text(
                    stringResource(R.string.downloading_scene),
                    Modifier.align(Alignment.BottomCenter),
                    color = Color.White, fontSize = 16.sp, style = shadowed,
                )
            } else if (sound == "music" && music == null) {
                Text(
                    stringResource(R.string.downloading_music),
                    Modifier.align(Alignment.BottomCenter),
                    color = Color.White, fontSize = 16.sp, style = shadowed,
                )
            }
            // The clock sits under the forecast and is sized to span exactly the same width,
            // so its left and right edges line up with that panel.
            Column(
                Modifier.align(Alignment.BottomStart).width(FORECAST_WIDTH).fillMaxHeight().padding(top = TOP_ROW_HEIGHT),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val measurer = rememberTextMeasurer()
                val width = with(LocalDensity.current) { FORECAST_WIDTH.toPx() }
                val clockStyle = shadowed.copy(fontWeight = FontWeight.Light)
                // Digits all have the same width, so any time measures the same.
                val clockSize = remember(width) {
                    100.sp * (width / measurer.measure("00:00", clockStyle.copy(fontSize = 100.sp)).size.width)
                }
                val date = now.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL))
                // Long dates shrink to fit instead of wrapping or sticking out.
                val dateSize = remember(date, width) {
                    val natural = measurer.measure(date, shadowed.copy(fontSize = 30.sp)).size.width
                    if (natural > width) 30.sp * (width / natural) else 30.sp
                }
                Text(
                    now.format(DateTimeFormatter.ofPattern("HH:mm")),
                    color = Color.White, fontSize = clockSize, softWrap = false, style = clockStyle,
                )
                Text(date, color = Color.White, fontSize = dateSize, softWrap = false, style = shadowed)
            }
        }
    }

    when (panel) {
        Panel.Menu -> SettingsPanel(stringResource(R.string.settings_title), onDismiss = { panel = null }) {
            Action(stringResource(R.string.location_title)) { panel = Panel.Location }
            Action(stringResource(R.string.background_title)) { panel = Panel.Background }
            Action(stringResource(R.string.sound_title)) { panel = Panel.Sound }
            Action(stringResource(R.string.language_title)) { panel = Panel.Language }
            Action(stringResource(R.string.about_title)) { panel = Panel.About }
        }
        Panel.Background -> SettingsPanel(stringResource(R.string.background_title), onDismiss = { panel = Panel.Menu }) {
            val choices = listOf(null to stringResource(R.string.background_photos)) + SCENES.map { it.id to it.name }
            choices.forEach { (id, name) ->
                Action(if (id == sceneId) "✓  $name" else name) {
                    // A null id removes the setting, which means the random photos.
                    prefs.edit().putString("scene", id).apply()
                    sceneId = id
                    panel = null
                }
            }
        }
        Panel.Sound -> SettingsPanel(stringResource(R.string.sound_title), onDismiss = { panel = Panel.Menu }) {
            val choices = listOf(
                null to stringResource(R.string.sound_ambient),
                "music" to stringResource(R.string.sound_music),
                "off" to stringResource(R.string.sound_off),
            )
            choices.forEach { (value, name) ->
                Action(if (value == sound) "✓  $name" else name) {
                    prefs.edit().putString("sound", value).apply()
                    sound = value
                    panel = null
                }
            }
        }
        Panel.Location -> LocationPanel(
            onPick = {
                savePlace(prefs, it)
                place = it
                panel = null
            },
            onDismiss = { panel = Panel.Menu },
        )
        Panel.Language -> SettingsPanel(stringResource(R.string.language_title), onDismiss = { panel = Panel.Menu }) {
            val current = prefs.getString("language", null)
            val choices = listOf(null to stringResource(R.string.language_system)) + LANGUAGES
            choices.forEach { (tag, name) ->
                Action(if (tag == current) "✓  $name" else name) {
                    // A null tag removes the setting, which means following the system language.
                    prefs.edit().putString("language", tag).apply()
                    (context as Activity).recreate()
                }
            }
        }
        Panel.About -> SettingsPanel(stringResource(R.string.about_title), onDismiss = { panel = Panel.Menu }) {
            val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("MomenTV", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.about_version, version.orEmpty()), color = Color.White, fontSize = 16.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(R.string.about_source), color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
                    Text(SOURCE_URL, color = Color.White, fontSize = 16.sp)
                }
                // The code for SOURCE_URL, drawn without smoothing so that its squares stay sharp.
                Image(
                    ImageBitmap.imageResource(R.drawable.qr_source),
                    contentDescription = null,
                    Modifier.size(120.dp).clip(RoundedCornerShape(6.dp)),
                    filterQuality = FilterQuality.None,
                )
            }
        }
        null -> {}
    }
}

/** A translucent frame; every panel has the same inner padding. */
@Composable
private fun Panel(modifier: Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier
            .background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .padding(PANEL_PADDING),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** Plays the music in a random order, over and over, for as long as the app is in front. */
@Composable
private fun Music(tracks: List<File>) {
    val context = LocalContext.current
    val player = remember {
        ExoPlayer.Builder(context).build().apply {
            setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                true,
            )
            setMediaItems(tracks.shuffled().map { MediaItem.fromUri(Uri.fromFile(it)) })
            repeatMode = Player.REPEAT_MODE_ALL
            prepare()
        }
    }
    LifecycleStartEffect(player) {
        player.play()
        onStopOrDispose { player.pause() }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
}

/** Plays a scene video in a loop, with its sound, for as long as the app is in front. */
@Composable
private fun SceneVideo(file: File, muted: Boolean) {
    val context = LocalContext.current
    val player = remember {
        ExoPlayer.Builder(context).build().apply {
            // A muted scene must not ask for the audio focus, or it would take it from the music.
            setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),
                !muted,
            )
            volume = if (muted) 0f else 1f
            setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
            repeatMode = Player.REPEAT_MODE_ONE
            videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
            prepare()
        }
    }
    LifecycleStartEffect(player) {
        player.play()
        onStopOrDispose { player.pause() }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    AndroidView(factory = { SurfaceView(it).also(player::setVideoSurfaceView) }, modifier = Modifier.fillMaxSize())
}

@Composable
fun TodayWeather(place: Place?, weather: Weather?) {
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (place == null) {
            Text(
                stringResource(R.string.set_location_hint),
                color = Color.White, fontSize = 18.sp, textAlign = TextAlign.Center,
            )
            return@Column
        }
        if (weather != null) {
            val (emoji, label) = weatherLook(weather.code)
            val today = weather.days.first()
            Text("$emoji ${weather.temp}°C", color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Light)
            Text(
                "${stringResource(label)}  ·  ${today.high}° / ${today.low}°",
                color = Color.White, fontSize = 20.sp,
            )
        }
        Text(place.name, color = Color.White.copy(alpha = 0.7f), fontSize = 16.sp)
    }
}

@Composable
fun WeekForecast(days: List<DayForecast>, today: LocalDate) {
    val locale = Locale.getDefault()
    // Fixed-width columns spread edge to edge, so the gap to the frame is the same on every side.
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceBetween) {
        for (day in days) {
            Column(
                Modifier.width(48.dp).fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Today gets the same white highlight as in the calendar.
                val isToday = day.date == today
                Text(
                    day.date.dayOfWeek.getDisplayName(JavaTextStyle.SHORT, locale),
                    Modifier
                        .background(if (isToday) Color.White else Color.Transparent, CircleShape)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    color = if (isToday) Color.Black else Color.White.copy(alpha = 0.7f),
                    fontSize = 14.sp,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                )
                Text(weatherLook(day.code).first, fontSize = 24.sp)
                Text("${day.high}°", color = Color.White, fontSize = 16.sp)
                Text("${day.low}°", color = Color.White.copy(alpha = 0.6f), fontSize = 16.sp)
            }
        }
    }
}

@Composable
fun MonthCalendar(today: LocalDate) {
    val locale = Locale.getDefault()
    val firstDay = WeekFields.of(locale).firstDayOfWeek
    val month = YearMonth.from(today)
    val days = month.lengthOfMonth()
    val offset = (month.atDay(1).dayOfWeek.value - firstDay.value + 7) % 7
    val titlePattern = DateFormat.getBestDateTimePattern(locale, "yMMMM")

    // Days are spread edge to edge, so the gap to the frame is the same on every side.
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            month.format(DateTimeFormatter.ofPattern(titlePattern, locale)),
            Modifier.fillMaxWidth(),
            color = Color.White, fontSize = 20.sp, textAlign = TextAlign.Center,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for (i in 0 until 7) {
                DayCell(firstDay.plus(i.toLong()).getDisplayName(JavaTextStyle.NARROW, locale), dimmed = true)
            }
        }
        for (week in 0 until (offset + days + 6) / 7) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (column in 0 until 7) {
                    val day = week * 7 + column - offset + 1
                    DayCell(if (day in 1..days) day.toString() else "", highlighted = day == today.dayOfMonth)
                }
            }
        }
    }
}

@Composable
private fun DayCell(text: String, highlighted: Boolean = false, dimmed: Boolean = false) {
    Box(
        Modifier.size(28.dp).background(if (highlighted) Color.White else Color.Transparent, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = when {
                highlighted -> Color.Black
                dimmed -> Color.White.copy(alpha = 0.6f)
                else -> Color.White
            },
            fontSize = 16.sp,
            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

/** A settings dialog pinned to the top of the screen so the TV on-screen keyboard does not cover it. */
@Composable
private fun SettingsPanel(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().padding(top = 24.dp), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .width(460.dp)
                    .background(Color(0xFF202124), RoundedCornerShape(16.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(title, color = Color.White, fontSize = 22.sp)
                content()
            }
        }
    }
}

@Composable
private fun LocationPanel(onPick: (Place) -> Unit, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Place>?>(null) }
    val firstResult = remember { FocusRequester() }

    // Moving focus off the text field also closes the on-screen keyboard that would cover the results.
    LaunchedEffect(results) {
        if (!results.isNullOrEmpty()) firstResult.requestFocus()
    }

    SettingsPanel(stringResource(R.string.location_title), onDismiss) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(stringResource(R.string.search_hint)) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                if (query.isNotBlank()) {
                    scope.launch { results = searchPlaces(query, Locale.getDefault()) }
                }
            }),
        )
        results?.let { list ->
            if (list.isEmpty()) {
                Text(stringResource(R.string.no_results), color = Color.White.copy(alpha = 0.7f), fontSize = 16.sp)
            }
            list.forEachIndexed { i, found ->
                Action(
                    listOf(found.name, found.region).filter { it.isNotEmpty() }.joinToString("  ·  "),
                    if (i == 0) Modifier.focusRequester(firstResult) else Modifier,
                ) { onPick(found) }
            }
        }
        Action(stringResource(R.string.use_ip)) {
            scope.launch { locateByIp()?.let(onPick) }
        }
    }
}

@Composable
private fun Action(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Text(
        text,
        modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            .background(Color.White.copy(alpha = if (focused) 0.3f else 0.08f), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        color = Color.White,
        fontSize = 18.sp,
    )
}
