package com.fancyfin.tv.ui

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fancyfin.tv.BuildConfig
import com.fancyfin.tv.MainActivity
import com.fancyfin.tv.Updater

/** How rounded the windows, posters and buttons are. */
enum class Corner(val label: String, val card: Dp, val tile: Dp, val button: Dp) {
    Square("Square", 0.dp, 0.dp, 0.dp),
    Light("Lightly rounded", 6.dp, 10.dp, 6.dp),
    Round("Rounded", 12.dp, 20.dp, 18.dp),
}

/** How see-through the glass is. */
enum class Glass(val label: String, val fill: Float, val strong: Float, val panel: Float) {
    Subtle("Subtle", 0.10f, 0.18f, 0.55f),
    Balanced("Balanced", 0.20f, 0.30f, 0.72f),
    Frosted("Frosted", 0.30f, 0.42f, 0.88f),
}

/** The colour used for buttons, highlights and the gradient background. */
enum class AccentChoice(val label: String, val color: Color) {
    Amber("Amber", Color(0xFFFFC145)),
    Lime("Lime", Color(0xFF9BD64B)),
    Teal("Teal", Color(0xFF3DD6C3)),
    Sky("Sky Blue", Color(0xFF4DA3FF)),
    Violet("Violet", Color(0xFFA78BFA)),
    Pink("Pink", Color(0xFFF472B6)),
    Red("Red", Color(0xFFF0584F)),
    Orange("Orange", Color(0xFFFF9A3D)),
    Silver("Silver", Color(0xFFC4C9D4)),
}

/** The base colour behind everything, separate from the accent. */
enum class BackgroundChoice(val label: String, val color: Color) {
    Midnight("Midnight", Color(0xFF07080B)),
    Black("Black", Color(0xFF000000)),
    Charcoal("Charcoal", Color(0xFF14161A)),
    Grey("Grey", Color(0xFF24272D)),
    Slate("Slate", Color(0xFF1A2230)),
    Navy("Navy", Color(0xFF0A1530)),
    Blue("Deep Blue", Color(0xFF0B2250)),
    Red("Dark Red", Color(0xFF2E0A10)),
    Maroon("Maroon", Color(0xFF45121F)),
    Green("Forest", Color(0xFF0B2418)),
    Plum("Plum", Color(0xFF260D33)),
}

/** Look-and-feel choices, remembered between launches. Reading them in a screen updates it when they change. */
object UiSettings {
    var cornerChoice by mutableStateOf(Corner.Light)
        private set
    /** The Blocks look: flat colour blocks, square corners, Big Shoulders type. Off gives the older glass look. */
    var blocks by mutableStateOf(true)
        private set
    val corner: Corner get() = if (blocks) Corner.Square else cornerChoice
    var posterBorder by mutableStateOf(true)
        private set
    var showUpNext by mutableStateOf(true)
        private set
    var glass by mutableStateOf(Glass.Balanced)
        private set
    var accent by mutableStateOf(AccentChoice.Teal)
        private set
    var backgroundPicture by mutableStateOf(true)
        private set
    var background by mutableStateOf(BackgroundChoice.Midnight)
        private set
    /** Switches on the library-editing tools (an Edit button on every title and so on). */
    var advanced by mutableStateOf(false)
        private set
    /** Preferred audio language code for playback ("" = whatever the file says first). */
    var audioLang by mutableStateOf("")
        private set
    /** Preferred subtitle language code; "" = automatic (none unless forced), "off" = never. */
    var subLang by mutableStateOf("")
        private set
    /** Highest video height to play at; 0 = play the original. */
    var maxHeight by mutableStateOf(0)
        private set
    /** Play the best copy straight away instead of asking which copy. */
    var bestCopy by mutableStateOf(false)
        private set
    /** Ask which quality profile, folder and season to use when adding to Radarr / Sonarr. */
    var askArr by mutableStateOf(true)
        private set

    private var prefs: SharedPreferences? = null

    fun load(context: Context) {
        val p = context.getSharedPreferences(MainActivity.PREFS, Context.MODE_PRIVATE)
        prefs = p
        cornerChoice = Corner.values().firstOrNull { it.name == p.getString("ui_corner", null) } ?: Corner.Light
        blocks = p.getBoolean("ui_blocks", true)
        posterBorder = p.getBoolean("ui_poster_border", true)
        showUpNext = p.getBoolean("ui_up_next", true)
        glass = Glass.values().firstOrNull { it.name == p.getString("ui_glass", null) } ?: Glass.Balanced
        accent = AccentChoice.values().firstOrNull { it.name == p.getString("ui_accent", null) } ?: AccentChoice.Teal
        backgroundPicture = p.getBoolean("ui_bg_picture", true)
        advanced = p.getBoolean("ui_advanced", false)
        background = BackgroundChoice.values().firstOrNull { it.name == p.getString("ui_bg_colour", null) } ?: BackgroundChoice.Midnight
        askArr = p.getBoolean("ui_ask_arr", true)
        audioLang = p.getString("pl_audio", "") ?: ""
        subLang = p.getString("pl_sub", "") ?: ""
        maxHeight = p.getInt("pl_max_height", 0)
        bestCopy = p.getBoolean("pl_best_copy", false)
    }

    fun chooseAskArr(value: Boolean) {
        askArr = value
        prefs?.edit()?.putBoolean("ui_ask_arr", value)?.apply()
    }

    fun chooseAudioLang(code: String) {
        audioLang = code
        prefs?.edit()?.putString("pl_audio", code)?.apply()
    }

    fun chooseSubLang(code: String) {
        subLang = code
        prefs?.edit()?.putString("pl_sub", code)?.apply()
    }

    fun chooseMaxHeight(h: Int) {
        maxHeight = h
        prefs?.edit()?.putInt("pl_max_height", h)?.apply()
    }

    fun chooseBestCopy(value: Boolean) {
        bestCopy = value
        prefs?.edit()?.putBoolean("pl_best_copy", value)?.apply()
    }

    /** Set the default profile and folder for "movie" or "series" without changing whether to ask. */
    fun saveArr(kind: String, profile: Int, folder: String) {
        prefs?.edit()?.putInt("arr_${kind}_profile", profile)?.putString("arr_${kind}_folder", folder)?.apply()
    }

    /** The profile and folder last remembered for "movie" or "series", or null if none. */
    fun savedArr(kind: String): Pair<Int, String>? {
        val p = prefs ?: return null
        val folder = p.getString("arr_${kind}_folder", null) ?: return null
        val profile = p.getInt("arr_${kind}_profile", -1)
        return if (profile >= 0) profile to folder else null
    }

    /** Remember these choices and stop asking, until the Settings toggle is switched back on. */
    fun rememberArr(kind: String, profile: Int, folder: String) {
        saveArr(kind, profile, folder)
        chooseAskArr(false)
    }

    fun chooseBlocks(value: Boolean) {
        blocks = value
        prefs?.edit()?.putBoolean("ui_blocks", value)?.apply()
    }

    fun chooseCorner(value: Corner) {
        cornerChoice = value
        prefs?.edit()?.putString("ui_corner", value.name)?.apply()
    }

    fun chooseGlass(value: Glass) {
        glass = value
        prefs?.edit()?.putString("ui_glass", value.name)?.apply()
    }

    fun chooseAccent(value: AccentChoice) {
        accent = value
        prefs?.edit()?.putString("ui_accent", value.name)?.apply()
    }

    fun chooseAdvanced(value: Boolean) {
        advanced = value
        prefs?.edit()?.putBoolean("ui_advanced", value)?.apply()
    }

    fun chooseBackground(value: BackgroundChoice) {
        background = value
        prefs?.edit()?.putString("ui_bg_colour", value.name)?.apply()
    }

    fun chooseBackgroundPicture(value: Boolean) {
        backgroundPicture = value
        prefs?.edit()?.putBoolean("ui_bg_picture", value)?.apply()
    }

    fun chooseUpNext(value: Boolean) {
        showUpNext = value
        prefs?.edit()?.putBoolean("ui_up_next", value)?.apply()
    }

    fun choosePosterBorder(value: Boolean) {
        posterBorder = value
        prefs?.edit()?.putBoolean("ui_poster_border", value)?.apply()
    }
}

@Composable
private fun SettingRow(label: String, content: @Composable () -> Unit) {
    if (UiSettings.blocks) {
        Row(Modifier.fillMaxWidth().padding(end = 4.dp).height(36.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).fillMaxHeight().background(Blocks.Charcoal).padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
                Text(label.caps(), color = Blocks.Cream, fontSize = 12.sp, lineHeight = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2)
            }
            content()
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = Palette.TextMuted, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            content()
        }
    }
}

@Composable
private fun SettingHeading(text: String) {
    if (UiSettings.blocks) {
        Box(Modifier.fillMaxWidth().padding(end = 4.dp).height(32.dp).background(Blocks.Tomato), contentAlignment = Alignment.CenterStart) {
            Text(text.caps(), color = Blocks.Ember, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 12.dp))
        }
    } else {
        Text(text, color = Palette.Text, fontSize = if (text == "Settings") 26.sp else 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SettingsScreen(client: com.fancyfin.tv.data.JellyfinClient, onTab: (Tab) -> Unit, onSignOut: () -> Unit) {
    val context = LocalContext.current
    var arrPicker by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    // Back from Settings goes to Home (the menu's own Back handler still wins while the menu is open).
    androidx.activity.compose.BackHandler { onTab(Tab.Movies) }
    Shell(Tab.Settings, onTab, onSignOut) { contentModifier ->
        Box(Modifier.fillMaxSize().background(Palette.Background)) {
            Column(
                contentModifier.fillMaxSize().verticalScroll(rememberScrollState()).then(if (UiSettings.blocks) Modifier.padding(start = 4.dp, top = 4.dp, bottom = 4.dp) else Modifier.padding(start = 48.dp, top = 28.dp, bottom = 40.dp)),
                verticalArrangement = Arrangement.spacedBy(if (UiSettings.blocks) 4.dp else 20.dp),
            ) {
                SettingHeading("Settings")

                SettingRow("Advanced mode  —  library editing tools (change pictures, fix match and more)") {
                    GlassButton("On", { UiSettings.chooseAdvanced(true) }, primary = UiSettings.advanced)
                    GlassButton("Off", { UiSettings.chooseAdvanced(false) }, primary = !UiSettings.advanced)
                }

                SettingRow("Look  —  Blocks is flat colour blocks with Big Shoulders type; Classic is the frosted glass look") {
                    GlassButton("Blocks", { UiSettings.chooseBlocks(true) }, primary = UiSettings.blocks)
                    GlassButton("Classic", { UiSettings.chooseBlocks(false) }, primary = !UiSettings.blocks)
                }

                SettingRow("Window corners  —  Classic look only") {
                    Corner.values().forEach { c ->
                        GlassButton(c.label, { UiSettings.chooseCorner(c) }, primary = c == UiSettings.cornerChoice)
                    }
                }

                SettingRow("Glass strength") {
                    Glass.values().forEach { g ->
                        GlassButton(g.label, { UiSettings.chooseGlass(g) }, primary = g == UiSettings.glass)
                    }
                }

                SettingRow("Accent colour  —  " + UiSettings.accent.label) {
                    AccentChoice.values().forEach { a ->
                        FocusBox(
                            onClick = { UiSettings.chooseAccent(a) },
                            modifier = Modifier.size(34.dp),
                            shape = pillShape(),
                            focusedScale = 1.15f,
                        ) {
                            Box(Modifier.fillMaxSize().background(a.color), contentAlignment = Alignment.Center) {
                                if (a == UiSettings.accent) Text("✓", color = Color.Black, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                SettingRow("Background colour  —  " + UiSettings.background.label) {
                    BackgroundChoice.values().forEach { b ->
                        FocusBox(
                            onClick = { UiSettings.chooseBackground(b) },
                            modifier = Modifier.size(34.dp),
                            shape = pillShape(),
                            focusedScale = 1.15f,
                        ) {
                            Box(Modifier.fillMaxSize().background(b.color), contentAlignment = Alignment.Center) {
                                if (b == UiSettings.background) Text("✓", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                SettingRow("Background") {
                    GlassButton("Picture", { UiSettings.chooseBackgroundPicture(true) }, primary = UiSettings.backgroundPicture)
                    GlassButton("Accent gradient", { UiSettings.chooseBackgroundPicture(false) }, primary = !UiSettings.backgroundPicture)
                }

                SettingRow("Border around posters") {
                    GlassButton("On", { UiSettings.choosePosterBorder(true) }, primary = UiSettings.posterBorder)
                    GlassButton("Off", { UiSettings.choosePosterBorder(false) }, primary = !UiSettings.posterBorder)
                }

                SettingRow("Up next row on the home screen") {
                    GlassButton("On", { UiSettings.chooseUpNext(true) }, primary = UiSettings.showUpNext)
                    GlassButton("Off", { UiSettings.chooseUpNext(false) }, primary = !UiSettings.showUpNext)
                }

                SettingHeading("Playback")

                SettingRow("Default audio language") {
                    GlassButton(languageLabel(UiSettings.audioLang, "Automatic"), { UiSettings.chooseAudioLang(nextLanguage(UiSettings.audioLang, false)) })
                }

                SettingRow("Default subtitles") {
                    GlassButton(
                        if (UiSettings.subLang == "off") "Off" else languageLabel(UiSettings.subLang, "Automatic"),
                        { UiSettings.chooseSubLang(nextLanguage(UiSettings.subLang, true)) },
                    )
                }

                SettingRow("Highest quality to play (higher is converted by Jellyfin)") {
                    MAX_QUALITY.forEach { (h, label) ->
                        GlassButton(label, { UiSettings.chooseMaxHeight(h) }, primary = UiSettings.maxHeight == h)
                    }
                }

                SettingRow("When a title has more than one copy") {
                    GlassButton("Ask which", { UiSettings.chooseBestCopy(false) }, primary = !UiSettings.bestCopy)
                    GlassButton("Play the best copy", { UiSettings.chooseBestCopy(true) }, primary = UiSettings.bestCopy)
                }

                SettingHeading("Radarr and Sonarr")

                SettingRow("Ask for quality profile, folder and season when adding to Radarr / Sonarr") {
                    GlassButton("On", { UiSettings.chooseAskArr(true) }, primary = UiSettings.askArr)
                    GlassButton("Off", { UiSettings.chooseAskArr(false) }, primary = !UiSettings.askArr)
                }

                SettingRow("Default for movies (Radarr)") {
                    GlassButton("Choose profile and folder…", { arrPicker = "movie" })
                    Text(UiSettings.savedArr("movie")?.second ?: "Not set", color = Palette.TextMuted, fontSize = 12.sp)
                }
                SettingRow("Default for shows (Sonarr)") {
                    GlassButton("Choose profile and folder…", { arrPicker = "series" })
                    Text(UiSettings.savedArr("series")?.second ?: "Not set", color = Palette.TextMuted, fontSize = 12.sp)
                }

                if (!UiSettings.blocks) SettingRow("Preview") {
                    repeat(3) {
                        val shape = RoundedCornerShape(UiSettings.corner.card)
                        Box(
                            Modifier.size(72.dp, 108.dp)
                                .background(Palette.GlassFillStrong, shape)
                                .then(if (UiSettings.posterBorder) Modifier.border(1.dp, Palette.GlassEdge, shape) else Modifier),
                        )
                    }
                }

                SettingRow("Fancyfin TV " + BuildConfig.VERSION_NAME) {
                    GlassButton("Check for updates", { (context as? Activity)?.let { Updater.check(it, manual = true) } })
                }
            }
            arrPicker?.let { kind ->
                ArrDialog(
                    app = if (kind == "movie") "Radarr" else "Sonarr",
                    kind = kind,
                    tmdbId = null,
                    client = client,
                    onAdd = { profile, folder, _, _ ->
                        UiSettings.saveArr(kind, profile, folder)
                        arrPicker = null
                    },
                    onClose = { arrPicker = null },
                )
            }
        }
    }
}

private val LANGUAGES = listOf(
    "" to "Automatic", "eng" to "English", "jpn" to "Japanese", "fra" to "French", "deu" to "German",
    "spa" to "Spanish", "ita" to "Italian", "kor" to "Korean", "zho" to "Chinese",
)

private val MAX_QUALITY = listOf(0 to "Original", 2160 to "4K", 1080 to "1080p", 720 to "720p")

private fun languageLabel(code: String, auto: String): String = LANGUAGES.firstOrNull { it.first == code }?.second ?: auto

/** Cycle to the next language; subtitles also have "Off" after Automatic. */
private fun nextLanguage(current: String, withOff: Boolean): String {
    val order = if (withOff) listOf("", "off") + LANGUAGES.drop(1).map { it.first } else LANGUAGES.map { it.first }
    return order[(order.indexOf(current).coerceAtLeast(0) + 1) % order.size]
}
