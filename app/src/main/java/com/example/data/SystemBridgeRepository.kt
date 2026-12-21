package com.example.data

import android.Manifest
import android.app.ActivityManager
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.Process
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Display
import android.view.WindowManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import com.example.model.AppCategory
import com.example.model.AppEntry
import com.example.model.AppInstallState
import com.example.model.DeviceTelemetry
import com.example.model.DockRole
import com.example.model.DockSlot
import com.example.model.PendingAppInstall
import com.example.model.SpotlightContact
import com.example.model.SpotlightFile
import com.example.model.SpotlightFileType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

interface PackageInstallSessionListener {
    fun onSessionCreatedOrUpdated(install: PendingAppInstall)
    fun onSessionProgressChanged(sessionId: Int, progress: Float)
    fun onSessionFinished(sessionId: Int, success: Boolean)
}

class SystemBridgeRepository(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager
    private val packageInstaller: PackageInstaller = packageManager.packageInstaller
    private val launcherApps: LauncherApps? =
        context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()
    private var activeSessionCallback: PackageInstaller.SessionCallback? = null

    fun startPackageInstallListener(listener: PackageInstallSessionListener) {
        if (activeSessionCallback != null) return

        // Inspect existing active installer sessions first
        runCatching {
            packageInstaller.allSessions
                .filter { it.appPackageName != context.packageName && it.isActive }
                .forEach { info ->
                    listener.onSessionCreatedOrUpdated(buildPendingInstall(info))
                }
        }

        val callback = object : PackageInstaller.SessionCallback() {
            override fun onCreated(sessionId: Int) {
                val info = runCatching { packageInstaller.getSessionInfo(sessionId) }.getOrNull()
                if (info?.appPackageName == context.packageName) return
                val pending = if (info != null) {
                    buildPendingInstall(info)
                } else {
                    PendingAppInstall(
                        sessionId = sessionId,
                        packageName = "session.$sessionId",
                        appLabel = "Aplikasi Baru",
                        progress = 0f,
                        state = AppInstallState.WAITING
                    )
                }
                listener.onSessionCreatedOrUpdated(pending)
            }

            override fun onBadgingChanged(sessionId: Int) {
                val info = runCatching { packageInstaller.getSessionInfo(sessionId) }.getOrNull() ?: return
                if (info.appPackageName == context.packageName) return
                listener.onSessionCreatedOrUpdated(buildPendingInstall(info))
            }

            override fun onActiveChanged(sessionId: Int, active: Boolean) {
                val info = runCatching { packageInstaller.getSessionInfo(sessionId) }.getOrNull() ?: return
                if (info.appPackageName == context.packageName) return
                if (active) {
                    listener.onSessionCreatedOrUpdated(buildPendingInstall(info))
                }
            }

            override fun onProgressChanged(sessionId: Int, progress: Float) {
                listener.onSessionProgressChanged(sessionId, progress.coerceIn(0f, 1f))
            }

            override fun onFinished(sessionId: Int, success: Boolean) {
                listener.onSessionFinished(sessionId, success)
            }
        }
        activeSessionCallback = callback
        runCatching {
            packageInstaller.registerSessionCallback(callback, Handler(Looper.getMainLooper()))
        }
    }

    fun stopPackageInstallListener() {
        val cb = activeSessionCallback ?: return
        activeSessionCallback = null
        runCatching {
            packageInstaller.unregisterSessionCallback(cb)
        }
    }

    private fun buildPendingInstall(info: PackageInstaller.SessionInfo): PendingAppInstall {
        val pkg = info.appPackageName?.takeIf { it.isNotBlank() } ?: "session.${info.sessionId}"
        val label = info.appLabel?.toString()?.takeIf { it.isNotBlank() }
            ?: pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        val progress = info.progress.coerceIn(0f, 1f)
        val state = when {
            progress >= 0.90f -> AppInstallState.INSTALLING
            progress > 0.01f -> AppInstallState.DOWNLOADING
            else -> AppInstallState.WAITING
        }
        return PendingAppInstall(
            sessionId = info.sessionId,
            packageName = pkg,
            appLabel = label,
            progress = progress,
            state = state
        )
    }

    suspend fun loadInstalledApps(): List<AppEntry> = withContext(Dispatchers.IO) {
        val selfPkg = context.packageName
        val apps = mutableListOf<AppEntry>()
        val seenKeys = hashSetOf<String>()

        val activities = runCatching {
            launcherApps?.getActivityList(null, Process.myUserHandle()).orEmpty()
        }.getOrDefault(emptyList())

        if (activities.isNotEmpty()) {
            for (info in activities) {
                val pkg = info.applicationInfo.packageName
                if (pkg == selfPkg) continue
                val key = "$pkg/${info.componentName.className}"
                if (!seenKeys.add(key)) continue
                val label = info.label?.toString().orEmpty().ifBlank { pkg }
                val isSystem = (info.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val category = classifyApp(info.applicationInfo, label)
                apps.add(
                    AppEntry(
                        packageName = pkg,
                        activityName = info.componentName.className,
                        label = label,
                        category = category,
                        isSystemApp = isSystem
                    )
                )
            }
        } else {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = packageManager.queryIntentActivities(intent, 0)
            for (ri in resolved) {
                val act = ri.activityInfo ?: continue
                val pkg = act.packageName
                if (pkg == selfPkg) continue
                val key = "$pkg/${act.name}"
                if (!seenKeys.add(key)) continue
                val label = ri.loadLabel(packageManager)?.toString().orEmpty().ifBlank { pkg }
                val isSystem = (act.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val category = classifyApp(act.applicationInfo, label)
                apps.add(
                    AppEntry(
                        packageName = pkg,
                        activityName = act.name,
                        label = label,
                        category = category,
                        isSystemApp = isSystem
                    )
                )
            }
        }

        apps.sortedBy { it.label.lowercase() }
    }

    fun getAppIcon(packageName: String, activityName: String): ImageBitmap? {
        val cacheKey = "$packageName/$activityName"
        iconCache[cacheKey]?.let { return it }

        val drawable: Drawable? = runCatching {
            val component = ComponentName(packageName, activityName)
            packageManager.getActivityIcon(component)
        }.getOrElse {
            runCatching { packageManager.getApplicationIcon(packageName) }.getOrNull()
        }

        val bitmap = drawable?.let { renderDrawableToBitmap(it, 192) }?.asImageBitmap()
        if (bitmap != null) {
            iconCache[cacheKey] = bitmap
        }
        return bitmap
    }

    private fun renderDrawableToBitmap(drawable: Drawable, targetPx: Int): Bitmap {
        if (drawable is AdaptiveIconDrawable) {
            val bg = drawable.background
            val fg = drawable.foreground
            if (bg != null || fg != null) {
                val bitmap = createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                // Expand 108dp adaptive layers over 72dp viewport (18/72 = 0.25 bleed)
                // so our rounded-square mask clips cleanly without inheriting an OS circle mask.
                val bleed = (targetPx * 0.25f).roundToInt()
                bg?.let {
                    it.setBounds(-bleed, -bleed, targetPx + bleed, targetPx + bleed)
                    it.draw(canvas)
                }
                fg?.let {
                    it.setBounds(-bleed, -bleed, targetPx + bleed, targetPx + bleed)
                    it.draw(canvas)
                }
                return bitmap
            }
        }
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val bmp = drawable.bitmap
            if (bmp.width in 128..256 && bmp.height in 128..256) return bmp
        }
        val bitmap = createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, targetPx, targetPx)
        drawable.draw(canvas)
        return bitmap
    }

    fun resolveDockSlots(installedApps: List<AppEntry>): List<DockSlot> {
        fun findMatch(vararg keywords: String): String? {
            return installedApps.firstOrNull { app ->
                val pkg = app.packageName.lowercase()
                val lbl = app.label.lowercase()
                keywords.any { kw -> pkg.contains(kw) || lbl.contains(kw) }
            }?.packageName
        }

        val phonePkg = resolveDefaultPkg(Intent(Intent.ACTION_DIAL))
            ?: findMatch("dialer", "telecom", "phone", "telepon", "kontak")
        val browserPkg = resolveDefaultPkg(Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")))
            ?: findMatch("chrome", "browser", "firefox", "opera", "brave", "edge")
        val msgPkg = resolveDefaultPkg(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING))
            ?: findMatch("messaging", "mms", "sms", "pesan", "whatsapp")
        val camPkg = resolveDefaultPkg(Intent("android.media.action.IMAGE_CAPTURE"))
            ?: findMatch("camera", "kamera")

        return listOf(
            DockSlot(0, DockRole.PHONE, phonePkg),
            DockSlot(1, DockRole.BROWSER, browserPkg),
            DockSlot(2, DockRole.MESSAGES, msgPkg),
            DockSlot(3, DockRole.CAMERA, camPkg)
        )
    }

    private fun resolveDefaultPkg(intent: Intent): String? {
        val ri = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY) ?: return null
        val pkg = ri.activityInfo?.packageName ?: return null
        if (pkg == "android" || pkg == context.packageName) return null
        return pkg
    }

    fun launchApp(app: AppEntry): Boolean {
        return runCatching {
            val component = ComponentName(app.packageName, app.activityName)
            if (launcherApps != null) {
                launcherApps.startMainActivity(component, Process.myUserHandle(), null, null)
                true
            } else {
                val intent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    this.component = component
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                }
                context.startActivity(intent)
                true
            }
        }.getOrElse {
            launchPackageFallback(app.packageName)
        }
    }

    fun launchDockSlot(slot: DockSlot, installedApps: List<AppEntry>): Boolean {
        val pkg = slot.packageName
        if (pkg != null) {
            val match = installedApps.firstOrNull { it.packageName == pkg }
            if (match != null && launchApp(match)) return true
            if (launchPackageFallback(pkg)) return true
        }
        val fallbackIntent = when (slot.role) {
            DockRole.PHONE -> Intent(Intent.ACTION_DIAL)
            DockRole.BROWSER -> Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))
            DockRole.MESSAGES -> Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING)
            DockRole.CAMERA -> Intent("android.media.action.IMAGE_CAPTURE")
        }.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }

        return runCatching {
            context.startActivity(fallbackIntent)
            true
        }.getOrDefault(false)
    }

    private fun launchPackageFallback(packageName: String): Boolean {
        return runCatching {
            val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return false
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun readDeviceTelemetry(): DeviceTelemetry {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val pct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            ?.takeIf { it in 0..100 } ?: 88
        val charging = bm?.isCharging ?: false

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRamGb = if (memInfo.totalMem > 0L) {
            ((memInfo.totalMem / (1024f * 1024f * 1024f)) * 10f).roundToInt() / 10f
        } else 12f
        val availRamGb = if (memInfo.availMem > 0L) {
            ((memInfo.availMem / (1024f * 1024f * 1024f)) * 10f).roundToInt() / 10f
        } else 7.4f

        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
        val refreshHz = display?.mode?.refreshRate?.roundToInt()?.takeIf { it > 0 } ?: 144

        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        val (screenW, screenH) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && wm != null) {
            val bounds = wm.currentWindowMetrics.bounds
            bounds.width().coerceAtLeast(1) to bounds.height().coerceAtLeast(1)
        } else {
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            display?.getRealMetrics(metrics)
            (metrics.widthPixels.takeIf { it > 0 } ?: 1208) to
                (metrics.heightPixels.takeIf { it > 0 } ?: 2644)
        }

        val rawModel = Build.MODEL?.takeIf { it.isNotBlank() && !it.contains("sdk", ignoreCase = true) }
        val manufacturer = Build.MANUFACTURER?.takeIf { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) }
        val modelLabel = when {
            rawModel != null && manufacturer != null && !rawModel.startsWith(manufacturer, ignoreCase = true) ->
                "${manufacturer.replaceFirstChar { it.uppercase() }} $rawModel"
            rawModel != null -> rawModel
            else -> "Infinix GT 50 Pro"
        }

        val androidVer = "Android ${Build.VERSION.RELEASE ?: "16"} (API ${Build.VERSION.SDK_INT})"

        return DeviceTelemetry(
            deviceName = modelLabel,
            chipName = Build.HARDWARE?.takeIf { it.isNotBlank() && it != "ranchu" } ?: "Dimensity 8400 Ultimate",
            androidVersionLabel = androidVer,
            screenWidthPx = screenW,
            screenHeightPx = screenH,
            batteryCapacityMah = 6500,
            batteryPercent = pct,
            isCharging = charging,
            chargingWattageLabel = if (charging) "Mengisi Cepat 45W" else "45W Wired / 30W Wireless",
            refreshRateHz = refreshHz,
            totalRamGb = totalRamGb,
            availableRamGb = availRamGb
        )
    }

    fun hasContactsPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    fun hasMediaPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    suspend fun searchContacts(query: String): List<SpotlightContact> = withContext(Dispatchers.IO) {
        if (query.isBlank() || !hasContactsPermission()) return@withContext emptyList()
        val results = mutableListOf<SpotlightContact>()
        val seen = hashSetOf<String>()
        val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ? OR ${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ?"
        val args = arrayOf("%$query%", "%$query%")

        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                selection,
                args,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext() && results.size < 8) {
                    val id = cursor.getString(idIdx) ?: continue
                    val name = cursor.getString(nameIdx) ?: continue
                    val num = cursor.getString(numIdx) ?: ""
                    if (seen.add("$name|$num")) {
                        results.add(SpotlightContact(id = id, name = name, phoneNumber = num))
                    }
                }
            }
        }
        results
    }

    suspend fun searchFiles(query: String): List<SpotlightFile> = withContext(Dispatchers.IO) {
        if (query.isBlank() || !hasMediaPermission()) return@withContext emptyList()
        val results = mutableListOf<SpotlightFile>()

        // 1. Search Images via MediaStore.Images
        runCatching {
            val uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            val proj = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.MIME_TYPE,
                MediaStore.Images.Media.SIZE
            )
            context.contentResolver.query(
                uri,
                proj,
                "${MediaStore.Images.Media.DISPLAY_NAME} LIKE ?",
                arrayOf("%$query%"),
                "${MediaStore.Images.Media.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
                val sizeIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                while (cursor.moveToNext() && results.size < 6) {
                    val id = cursor.getLong(idIdx)
                    val contentUri = ContentUris.withAppendedId(uri, id).toString()
                    results.add(
                        SpotlightFile(
                            id = "img_$id",
                            displayName = cursor.getString(nameIdx) ?: "Gambar",
                            mimeType = cursor.getString(mimeIdx) ?: "image/*",
                            sizeBytes = cursor.getLong(sizeIdx),
                            contentUri = contentUri,
                            fileType = SpotlightFileType.IMAGE
                        )
                    )
                }
            }
        }

        // 2. Search PDF & Documents via MediaStore.Files
        runCatching {
            val filesUri = MediaStore.Files.getContentUri("external")
            val proj = arrayOf(
                MediaStore.Files.FileColumns._ID,
                MediaStore.Files.FileColumns.DISPLAY_NAME,
                MediaStore.Files.FileColumns.MIME_TYPE,
                MediaStore.Files.FileColumns.SIZE
            )
            val sel = "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ? AND (" +
                "${MediaStore.Files.FileColumns.MIME_TYPE} = ? OR " +
                "${MediaStore.Files.FileColumns.MIME_TYPE} LIKE ? OR " +
                "${MediaStore.Files.FileColumns.MIME_TYPE} LIKE ?)"
            val args = arrayOf("%$query%", "application/pdf", "application/%document%", "text/%")
            context.contentResolver.query(
                filesUri,
                proj,
                sel,
                args,
                "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
                val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MIME_TYPE)
                val sizeIdx = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
                while (cursor.moveToNext() && results.size < 10) {
                    val id = cursor.getLong(idIdx)
                    val mime = cursor.getString(mimeIdx) ?: "application/octet-stream"
                    val type = if (mime == "application/pdf") SpotlightFileType.PDF else SpotlightFileType.DOCUMENT
                    val contentUri = ContentUris.withAppendedId(filesUri, id).toString()
                    results.add(
                        SpotlightFile(
                            id = "doc_$id",
                            displayName = cursor.getString(nameIdx) ?: "Dokumen",
                            mimeType = mime,
                            sizeBytes = cursor.getLong(sizeIdx),
                            contentUri = contentUri,
                            fileType = type
                        )
                    )
                }
            }
        }

        results
    }

    fun dialContact(phoneNumber: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phoneNumber)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openFile(file: SpotlightFile) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(file.contentUri), file.mimeType)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
        }
    }

    fun isDefaultHomeApp(): Boolean {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val ri = packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        return ri?.activityInfo?.packageName == context.packageName
    }

    fun isBatteryOptimizationIgnored(): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return runCatching { pm.isIgnoringBatteryOptimizations(context.packageName) }.getOrDefault(false)
    }

    fun openDefaultHomeSettings() {
        val intents = listOf(
            Intent(Settings.ACTION_HOME_SETTINGS),
            Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        launchFirstValidIntent(intents)
    }

    fun openXosAutoStartSettings() {
        val intents = listOf(
            Intent().setComponent(
                ComponentName("com.transsion.phonemaster", "com.cyin.himgr.autostart.AutoStartActivity")
            ),
            Intent().setComponent(
                ComponentName("com.transsion.phonemaster", "com.transsion.phonemaster.MainActivity")
            ),
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
        )
        launchFirstValidIntent(intents)
    }

    fun openBatteryUnrestrictedSettings() {
        val intents = listOf(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")),
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        )
        launchFirstValidIntent(intents)
    }

    fun openDisplayRefreshRateSettings() {
        val intents = listOf(
            Intent(Settings.ACTION_DISPLAY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        launchFirstValidIntent(intents)
    }

    private fun launchFirstValidIntent(intents: List<Intent>) {
        for (intent in intents) {
            val launched = runCatching {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (launched) return
        }
    }

    private fun classifyApp(info: ApplicationInfo, label: String): AppCategory {
        val pkg = info.packageName.lowercase()
        val lbl = label.lowercase()

        when (info.category) {
            ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAMES_ENTERTAINMENT
            ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.SOCIAL
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> return AppCategory.PRODUCTIVITY
            ApplicationInfo.CATEGORY_IMAGE, ApplicationInfo.CATEGORY_VIDEO -> return AppCategory.CREATIVITY
            ApplicationInfo.CATEGORY_AUDIO -> return AppCategory.GAMES_ENTERTAINMENT
        }

        return when {
            listOf("whatsapp", "instagram", "telegram", "facebook", "tiktok", "x.", "twitter", "discord", "threads", "line")
                .any { pkg.contains(it) || lbl.contains(it) } -> AppCategory.SOCIAL
            listOf("camera", "kamera", "photo", "foto", "gallery", "galeri", "capcut", "lightroom", "canva", "snapseed")
                .any { pkg.contains(it) || lbl.contains(it) } -> AppCategory.CREATIVITY
            listOf("game", "pubg", "mobilelegends", "genshin", "arena", "youtube", "netflix", "spotify", "music", "musik", "video")
                .any { pkg.contains(it) || lbl.contains(it) } -> AppCategory.GAMES_ENTERTAINMENT
            listOf("docs", "drive", "sheets", "notion", "notes", "catatan", "calendar", "kalender", "gmail", "mail", "office", "pdf")
                .any { pkg.contains(it) || lbl.contains(it) } -> AppCategory.PRODUCTIVITY
            listOf("settings", "setelan", "clock", "jam", "calc", "kalkulator", "files", "file", "phone", "telepon", "browser", "chrome", "phonemaster")
                .any { pkg.contains(it) || lbl.contains(it) } -> AppCategory.UTILITIES
            else -> AppCategory.OTHER
        }
    }
}
