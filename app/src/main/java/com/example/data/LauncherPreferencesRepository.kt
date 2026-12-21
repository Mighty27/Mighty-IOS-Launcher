package com.example.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppFolder
import com.example.model.AtmoEffect
import com.example.model.AtmoWallpaperConfig
import com.example.model.BuiltInWallpapers
import com.example.model.GlassMaterialMode
import com.example.model.IconStyleMode
import com.example.model.LockClockStyle
import com.example.model.ReminderItem
import com.example.model.TodayWidgetConfig
import com.example.model.WallpaperBehaviorMode
import com.example.model.WallpaperSource
import com.example.model.XosSetupChecklist
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "glasshome_prefs")

data class PersistedLauncherSettings(
    val iconStyleMode: IconStyleMode = IconStyleMode.LIGHT,
    val iconTintColor: Color = Color(0xFF38BDF8),
    val iconScale: Float = 1.0f,
    val glassMaterialMode: GlassMaterialMode = GlassMaterialMode.CLEAR,
    val wallpaperConfig: AtmoWallpaperConfig = AtmoWallpaperConfig(),
    val widgetConfig: TodayWidgetConfig = TodayWidgetConfig(),
    val reminders: List<ReminderItem> = defaultReminders(),
    val customFolders: List<AppFolder>? = null,
    val hiddenHomePackages: Set<String> = emptySet(),
    val autoStartConfirmed: Boolean = false,
    val batteryUnrestrictedConfirmed: Boolean = false,
    val refreshRate144Confirmed: Boolean = false
)

fun defaultReminders(): List<ReminderItem> = listOf(
    ReminderItem("rem_1", "Tes refresh rate 144Hz", "Hari ini • XOS 16", false),
    ReminderItem("rem_2", "Atur playlist Atmo Engine", "Selesai • Offline", true),
    ReminderItem("rem_3", "Upload ikon squircle", "Hari ini • Custom", false)
)

class LauncherPreferencesRepository(private val context: Context) {

    private object Keys {
        val ICON_STYLE = stringPreferencesKey("icon_style_mode")
        val ICON_TINT_ARGB = intPreferencesKey("icon_tint_argb")
        val ICON_SCALE = floatPreferencesKey("icon_scale")
        val GLASS_MATERIAL = stringPreferencesKey("glass_material_mode")

        val WP_ACTIVE_ID = stringPreferencesKey("wp_active_id")
        val WP_ACTIVE_TITLE = stringPreferencesKey("wp_active_title")
        val WP_ACTIVE_URI = stringPreferencesKey("wp_active_uri")
        val WP_EFFECT = stringPreferencesKey("wp_effect")
        val WP_BLUR_DP = floatPreferencesKey("wp_blur_dp")
        val WP_DIMNESS = floatPreferencesKey("wp_dimness")
        val WP_GRAIN = floatPreferencesKey("wp_grain")
        val WP_TRANSITION_MS = intPreferencesKey("wp_transition_ms")
        val WP_BEHAVIOR = stringPreferencesKey("wp_behavior")
        val WP_LOCK_CLOCK = stringPreferencesKey("wp_lock_clock")
        val WP_AUTO_ROTATE = booleanPreferencesKey("wp_auto_rotate")
        val WP_PLAYLIST_JSON = stringPreferencesKey("wp_playlist_json")

        val W_BATTERIES = booleanPreferencesKey("w_batteries")
        val W_REMINDERS = booleanPreferencesKey("w_reminders")
        val W_SCREENTIME = booleanPreferencesKey("w_screentime")
        val W_WORLDCLOCK = booleanPreferencesKey("w_worldclock")
        val W_MEMORIES = booleanPreferencesKey("w_memories")

        val REMINDERS_JSON = stringPreferencesKey("reminders_json")
        val FOLDERS_JSON = stringPreferencesKey("folders_json")
        val HIDDEN_HOME_JSON = stringPreferencesKey("hidden_home_packages_json")

        val XOS_AUTO_START = booleanPreferencesKey("xos_auto_start")
        val XOS_BATTERY = booleanPreferencesKey("xos_battery_unrestricted")
        val XOS_REFRESH_144 = booleanPreferencesKey("xos_refresh_144")
    }

    val settingsFlow: Flow<PersistedLauncherSettings> = context.dataStore.data.map { prefs ->
        val iconStyle = prefs[Keys.ICON_STYLE]?.let { name ->
            IconStyleMode.entries.firstOrNull { it.name == name }
        } ?: IconStyleMode.LIGHT

        val tintArgb = prefs[Keys.ICON_TINT_ARGB] ?: Color(0xFF38BDF8).toArgb()
        val glassMaterial = prefs[Keys.GLASS_MATERIAL]?.let { name ->
            GlassMaterialMode.entries.firstOrNull { it.name == name }
        } ?: GlassMaterialMode.CLEAR

        val activeId = prefs[Keys.WP_ACTIVE_ID] ?: BuiltInWallpapers.LiquidGlass.id
        val activeTitle = prefs[Keys.WP_ACTIVE_TITLE] ?: BuiltInWallpapers.LiquidGlass.title
        val activeUri = prefs[Keys.WP_ACTIVE_URI]
        val activeSource: WallpaperSource = if (!activeUri.isNullOrBlank()) {
            WallpaperSource.LocalUri(activeId, activeTitle, activeUri)
        } else {
            BuiltInWallpapers.all.firstOrNull { it.id == activeId } ?: BuiltInWallpapers.LiquidGlass
        }

        val effect = prefs[Keys.WP_EFFECT]?.let { name ->
            AtmoEffect.entries.firstOrNull { it.name == name }
        } ?: AtmoEffect.ATMOSPHERE

        val behavior = when (prefs[Keys.WP_BEHAVIOR]) {
            WallpaperBehaviorMode.ALWAYS.name, "ALWAYS_ON_HOME" -> WallpaperBehaviorMode.ALWAYS
            WallpaperBehaviorMode.NORMAL.name, "UNLOCK_TRANSITION" -> WallpaperBehaviorMode.NORMAL
            WallpaperBehaviorMode.REVERSE.name -> WallpaperBehaviorMode.REVERSE
            else -> WallpaperBehaviorMode.ALWAYS
        }

        val clockStyle = prefs[Keys.WP_LOCK_CLOCK]?.let { name ->
            LockClockStyle.entries.firstOrNull { it.name == name }
        } ?: LockClockStyle.GLASS

        val playlist = prefs[Keys.WP_PLAYLIST_JSON]?.let(::decodePlaylist)
            ?.takeIf { it.isNotEmpty() } ?: BuiltInWallpapers.all

        val wallpaperConfig = AtmoWallpaperConfig(
            activeSource = activeSource,
            effect = effect,
            blurDp = prefs[Keys.WP_BLUR_DP] ?: 14f,
            dimness = prefs[Keys.WP_DIMNESS] ?: 0.12f,
            grainAmount = prefs[Keys.WP_GRAIN] ?: 0.08f,
            transitionDurationMs = prefs[Keys.WP_TRANSITION_MS] ?: 380,
            behaviorMode = behavior,
            lockClockStyle = clockStyle,
            autoRotatePlaylist = prefs[Keys.WP_AUTO_ROTATE] ?: false,
            playlist = playlist
        )

        val widgetConfig = TodayWidgetConfig(
            showBatteries = prefs[Keys.W_BATTERIES] ?: true,
            showReminders = prefs[Keys.W_REMINDERS] ?: true,
            showScreenTime = prefs[Keys.W_SCREENTIME] ?: true,
            showWorldClock = prefs[Keys.W_WORLDCLOCK] ?: true,
            showMemories = prefs[Keys.W_MEMORIES] ?: false
        )

        val reminders = prefs[Keys.REMINDERS_JSON]?.let(::decodeReminders) ?: defaultReminders()
        val folders = prefs[Keys.FOLDERS_JSON]?.let(::decodeFolders)
        val hiddenPackages = prefs[Keys.HIDDEN_HOME_JSON]?.let(::decodeStringSet) ?: emptySet()

        val iconScale = (prefs[Keys.ICON_SCALE] ?: 1.0f).coerceIn(0.80f, 1.20f)

        PersistedLauncherSettings(
            iconStyleMode = iconStyle,
            iconTintColor = Color(tintArgb),
            iconScale = iconScale,
            glassMaterialMode = glassMaterial,
            wallpaperConfig = wallpaperConfig,
            widgetConfig = widgetConfig,
            reminders = reminders,
            customFolders = folders,
            hiddenHomePackages = hiddenPackages,
            autoStartConfirmed = prefs[Keys.XOS_AUTO_START] ?: false,
            batteryUnrestrictedConfirmed = prefs[Keys.XOS_BATTERY] ?: false,
            refreshRate144Confirmed = prefs[Keys.XOS_REFRESH_144] ?: false
        )
    }

    suspend fun setIconStyleMode(mode: IconStyleMode) {
        context.dataStore.edit { it[Keys.ICON_STYLE] = mode.name }
    }

    suspend fun setIconTintColor(color: Color) {
        context.dataStore.edit { it[Keys.ICON_TINT_ARGB] = color.toArgb() }
    }

    suspend fun setIconScale(scale: Float) {
        context.dataStore.edit { it[Keys.ICON_SCALE] = scale.coerceIn(0.80f, 1.20f) }
    }

    suspend fun setGlassMaterialMode(mode: GlassMaterialMode) {
        context.dataStore.edit { it[Keys.GLASS_MATERIAL] = mode.name }
    }

    suspend fun saveWidgetConfig(config: TodayWidgetConfig) {
        context.dataStore.edit { prefs ->
            prefs[Keys.W_BATTERIES] = config.showBatteries
            prefs[Keys.W_REMINDERS] = config.showReminders
            prefs[Keys.W_SCREENTIME] = config.showScreenTime
            prefs[Keys.W_WORLDCLOCK] = config.showWorldClock
            prefs[Keys.W_MEMORIES] = config.showMemories
        }
    }

    suspend fun saveWallpaperConfig(config: AtmoWallpaperConfig) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WP_ACTIVE_ID] = config.activeSource.id
            prefs[Keys.WP_ACTIVE_TITLE] = config.activeSource.title
            when (val src = config.activeSource) {
                is WallpaperSource.LocalUri -> prefs[Keys.WP_ACTIVE_URI] = src.uriString
                is WallpaperSource.Preset, is WallpaperSource.GradientPreset -> prefs.remove(Keys.WP_ACTIVE_URI)
            }
            prefs[Keys.WP_EFFECT] = config.effect.name
            prefs[Keys.WP_BLUR_DP] = config.blurDp
            prefs[Keys.WP_DIMNESS] = config.dimness
            prefs[Keys.WP_GRAIN] = config.grainAmount
            prefs[Keys.WP_TRANSITION_MS] = config.transitionDurationMs
            prefs[Keys.WP_BEHAVIOR] = config.behaviorMode.name
            prefs[Keys.WP_LOCK_CLOCK] = config.lockClockStyle.name
            prefs[Keys.WP_AUTO_ROTATE] = config.autoRotatePlaylist
            prefs[Keys.WP_PLAYLIST_JSON] = encodePlaylist(config.playlist)
        }
    }

    suspend fun saveReminders(reminders: List<ReminderItem>) {
        context.dataStore.edit { it[Keys.REMINDERS_JSON] = encodeReminders(reminders) }
    }

    suspend fun saveFolders(folders: List<AppFolder>) {
        context.dataStore.edit { it[Keys.FOLDERS_JSON] = encodeFolders(folders) }
    }

    suspend fun saveHiddenHomePackages(packages: Set<String>) {
        context.dataStore.edit {
            it[Keys.HIDDEN_HOME_JSON] = JSONArray(packages.toList()).toString()
        }
    }

    suspend fun updateXosChecklist(checklist: XosSetupChecklist) {
        context.dataStore.edit { prefs ->
            prefs[Keys.XOS_AUTO_START] = checklist.autoStartConfirmed
            prefs[Keys.XOS_BATTERY] = checklist.batteryUnrestrictedConfirmed
            prefs[Keys.XOS_REFRESH_144] = checklist.refreshRate144Confirmed
        }
    }

    private fun decodeStringSet(json: String): Set<String> = runCatching {
        val arr = JSONArray(json)
        buildSet {
            for (i in 0 until arr.length()) add(arr.getString(i))
        }
    }.getOrElse { emptySet() }

    private fun encodeReminders(items: List<ReminderItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("dueLabel", item.dueLabel)
                put("isCompleted", item.isCompleted)
            })
        }
        return arr.toString()
    }

    private fun decodeReminders(json: String): List<ReminderItem> = runCatching {
        val arr = JSONArray(json)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    ReminderItem(
                        id = obj.getString("id"),
                        title = obj.getString("title"),
                        dueLabel = obj.optString("dueLabel", "Hari ini"),
                        isCompleted = obj.optBoolean("isCompleted", false)
                    )
                )
            }
        }
    }.getOrElse { defaultReminders() }

    private fun encodePlaylist(items: List<WallpaperSource>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                if (item is WallpaperSource.LocalUri) {
                    put("uri", item.uriString)
                }
            })
        }
        return arr.toString()
    }

    private fun decodePlaylist(json: String): List<WallpaperSource> = runCatching {
        val arr = JSONArray(json)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.getString("id")
                val title = obj.getString("title")
                val uri = obj.optString("uri", "")
                if (uri.isNotBlank()) {
                    add(WallpaperSource.LocalUri(id, title, uri))
                } else {
                    BuiltInWallpapers.all.firstOrNull { it.id == id }?.let(::add)
                }
            }
        }
    }.getOrElse { BuiltInWallpapers.all }

    private fun encodeFolders(folders: List<AppFolder>): String {
        val arr = JSONArray()
        folders.forEach { folder ->
            arr.put(JSONObject().apply {
                put("id", folder.id)
                put("title", folder.title)
                put("pageIndex", folder.pageIndex)
                put("packages", JSONArray(folder.packageNames))
            })
        }
        return arr.toString()
    }

    private fun decodeFolders(json: String): List<AppFolder> = runCatching {
        val arr = JSONArray(json)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val pkgArr = obj.getJSONArray("packages")
                val pkgs = buildList {
                    for (j in 0 until pkgArr.length()) add(pkgArr.getString(j))
                }
                add(
                    AppFolder(
                        id = obj.getString("id"),
                        title = obj.getString("title"),
                        packageNames = pkgs,
                        pageIndex = obj.optInt("pageIndex", 1)
                    )
                )
            }
        }
    }.getOrElse { emptyList() }
}
