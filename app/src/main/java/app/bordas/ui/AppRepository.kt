package app.bordas.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Resources
import android.content.res.XmlResourceParser
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.util.Locale

data class AppEntry(
    val label: String,
    val packageName: String,
    val icon: ImageBitmap?
)

data class ActivityEntry(
    val className: String,
    val label: String
)

data class AppShortcutEntry(
    val id: String,
    val label: String,
    val appLabel: String,
    val packageName: String,
    val intentUri: String,
    val icon: ImageBitmap?
)

data class ShortcutCreatorEntry(
    val label: String,
    val appLabel: String,
    val packageName: String,
    val className: String,
    val icon: ImageBitmap?
)

data class AppActionsCatalog(
    val shortcuts: List<AppShortcutEntry>,
    val creators: List<ShortcutCreatorEntry>
)

object AppIconCache {
    private val cache = LruCache<String, ImageBitmap>(128)

    fun get(packageName: String): ImageBitmap? = cache.get(packageName)

    fun put(packageName: String, bitmap: ImageBitmap) {
        cache.put(packageName, bitmap)
    }
}

object AppRepository {

    private const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
    private const val SHORTCUTS_META_DATA = "android.app.shortcuts"

    suspend fun loadApps(context: Context, includeAll: Boolean): List<AppEntry> =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val iconSizePx = (40 * context.resources.displayMetrics.density).toInt().coerceAtLeast(32)
            val selfPkg = context.packageName

            if (includeAll) {
                val installed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getInstalledApplications(0)
                }
                installed
                    .asSequence()
                    .filter { it.packageName != selfPkg }
                    .map { info ->
                        val label = runCatching { info.loadLabel(pm).toString() }
                            .getOrDefault(info.packageName)
                        val icon = loadAndCacheIcon(info.packageName, iconSizePx) {
                            info.loadIcon(pm)
                        }
                        AppEntry(label = label, packageName = info.packageName, icon = icon)
                    }
                    .sortedBy { it.label.lowercase(Locale.getDefault()) }
                    .toList()
            } else {
                val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.queryIntentActivities(launcherIntent, 0)
                }
                resolved
                    .asSequence()
                    .distinctBy { it.activityInfo.packageName }
                    .filter { it.activityInfo.packageName != selfPkg }
                    .map { ri ->
                        val pkg = ri.activityInfo.packageName
                        val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
                        val icon = loadAndCacheIcon(pkg, iconSizePx) { ri.loadIcon(pm) }
                        AppEntry(label = label, packageName = pkg, icon = icon)
                    }
                    .sortedBy { it.label.lowercase(Locale.getDefault()) }
                    .toList()
            }
        }

    suspend fun loadExportedActivities(context: Context, packageName: String): List<ActivityEntry> =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val pkgInfo = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(
                        packageName,
                        PackageManager.PackageInfoFlags.of(PackageManager.GET_ACTIVITIES.toLong())
                    )
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(packageName, PackageManager.GET_ACTIVITIES)
                }
            }.getOrNull() ?: return@withContext emptyList()

            val activities = pkgInfo.activities ?: return@withContext emptyList()
            activities
                .asSequence()
                .filter { it.exported && it.enabled && it.permission == null }
                .map { act ->
                    val label = runCatching { act.loadLabel(pm).toString() }.getOrDefault("")
                    ActivityEntry(className = act.name, label = label)
                }
                .sortedBy { it.className.substringAfterLast('.').lowercase(Locale.getDefault()) }
                .toList()
        }

    /**
     * Discovers both static App Shortcuts declared in installed apps' `android.app.shortcuts` XML
     * (e.g., "Pagar", "Área Pix", "Nova conversa") and native `ACTION_CREATE_SHORTCUT` pickers
     * (e.g., Automate flows, WhatsApp chats, Contacts, Settings).
     */
    suspend fun loadAppActionsCatalog(context: Context): AppActionsCatalog =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val iconSizePx = (40 * context.resources.displayMetrics.density).toInt().coerceAtLeast(32)
            val selfPkg = context.packageName
            val locale = Locale.getDefault()

            // 1. Parse launchable static app shortcuts from android.app.shortcuts metadata
            val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val launcherApps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(
                    launcherIntent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.GET_META_DATA.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launcherIntent, PackageManager.GET_META_DATA)
            }

            val shortcuts = mutableListOf<AppShortcutEntry>()
            val seenShortcutKeys = HashSet<String>()

            for (ri in launcherApps) {
                val actInfo = ri.activityInfo ?: continue
                val pkg = actInfo.packageName
                if (pkg == selfPkg) continue
                val meta = actInfo.metaData ?: continue
                if (meta.getInt(SHORTCUTS_META_DATA, 0) == 0) continue

                val appLabel = runCatching {
                    pm.getApplicationLabel(actInfo.applicationInfo).toString()
                }.getOrElse {
                    runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
                }
                val appIcon = loadAndCacheIcon(pkg, iconSizePx) {
                    pm.getApplicationIcon(actInfo.applicationInfo)
                }

                val parsed = parseStaticShortcuts(pm, actInfo, appLabel, appIcon)
                for (entry in parsed) {
                    val dedupeKey = "${entry.packageName}|${entry.id}|${entry.label}"
                    if (seenShortcutKeys.add(dedupeKey)) {
                        shortcuts.add(entry)
                    }
                }
            }

            // 2. Discover native ACTION_CREATE_SHORTCUT providers (Automate, WhatsApp, Settings, etc.)
            val creatorIntent = Intent(Intent.ACTION_CREATE_SHORTCUT)
            val creatorResolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(creatorIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(creatorIntent, 0)
            }

            val creators = creatorResolved
                .asSequence()
                .filter { ri ->
                    val info = ri.activityInfo
                    info != null &&
                        info.packageName != selfPkg &&
                        info.exported &&
                        info.enabled &&
                        info.permission == null
                }
                .map { ri ->
                    val info = ri.activityInfo
                    val pkg = info.packageName
                    val appLabel = runCatching {
                        pm.getApplicationLabel(info.applicationInfo).toString()
                    }.getOrDefault(pkg)
                    val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(appLabel)
                    val icon = loadAndCacheIcon(pkg, iconSizePx) {
                        pm.getApplicationIcon(info.applicationInfo)
                    }
                    ShortcutCreatorEntry(
                        label = label,
                        appLabel = appLabel,
                        packageName = pkg,
                        className = info.name,
                        icon = icon
                    )
                }
                .distinctBy { "${it.packageName}/${it.className}" }
                .sortedWith(
                    compareBy<ShortcutCreatorEntry> { it.appLabel.lowercase(locale) }
                        .thenBy { it.label.lowercase(locale) }
                )
                .toList()

            shortcuts.sortWith(
                compareBy<AppShortcutEntry> { it.appLabel.lowercase(locale) }
                    .thenBy { it.label.lowercase(locale) }
            )

            AppActionsCatalog(shortcuts = shortcuts, creators = creators)
        }

    private fun parseStaticShortcuts(
        pm: PackageManager,
        actInfo: ActivityInfo,
        appLabel: String,
        appIcon: ImageBitmap?
    ): List<AppShortcutEntry> {
        val pkg = actInfo.packageName
        val appRes = runCatching { pm.getResourcesForApplication(actInfo.applicationInfo) }.getOrNull()
            ?: return emptyList()
        val parser = runCatching { actInfo.loadXmlMetaData(pm, SHORTCUTS_META_DATA) }.getOrNull()
            ?: return emptyList()

        val result = mutableListOf<AppShortcutEntry>()
        try {
            var inShortcut = false
            var shortcutEnabled = true
            var shortcutId = ""
            var shortLabel = ""
            var longLabel = ""
            val intents = mutableListOf<Intent>()
            var currentIntent: Intent? = null

            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        when (parser.name) {
                            "shortcut" -> {
                                inShortcut = true
                                shortcutEnabled = resolveAttrBoolean(parser, appRes, "enabled", true)
                                shortcutId = resolveAttrString(parser, appRes, "shortcutId").orEmpty()
                                shortLabel = resolveAttrString(parser, appRes, "shortcutShortLabel").orEmpty()
                                longLabel = resolveAttrString(parser, appRes, "shortcutLongLabel").orEmpty()
                                intents.clear()
                                currentIntent = null
                            }

                            "intent" -> if (inShortcut && shortcutEnabled) {
                                val intent = parseShortcutIntent(parser, appRes, pkg)
                                intents.add(intent)
                                currentIntent = intent
                            }

                            "extra" -> if (inShortcut && shortcutEnabled && currentIntent != null) {
                                applyShortcutExtra(parser, appRes, currentIntent)
                            }
                        }
                    }

                    XmlPullParser.END_TAG -> {
                        when (parser.name) {
                            "intent" -> currentIntent = null
                            "shortcut" -> {
                                if (inShortcut && shortcutEnabled) {
                                    val label = longLabel.ifBlank { shortLabel }.trim()
                                    val leafIntent = intents.lastOrNull()
                                    if (label.isNotEmpty() && leafIntent != null) {
                                        val launchable = makeLaunchableIntent(pm, leafIntent, pkg)
                                        if (launchable != null) {
                                            val uri = launchable.toUri(Intent.URI_INTENT_SCHEME)
                                            result.add(
                                                AppShortcutEntry(
                                                    id = shortcutId.ifBlank { label },
                                                    label = label,
                                                    appLabel = appLabel,
                                                    packageName = pkg,
                                                    intentUri = uri,
                                                    icon = appIcon
                                                )
                                            )
                                        }
                                    }
                                }
                                inShortcut = false
                                currentIntent = null
                            }
                        }
                    }
                }
                eventType = parser.next()
            }
        } catch (_: Throwable) {
            // Ignore malformed third-party shortcut XML
        } finally {
            runCatching { parser.close() }
        }
        return result
    }

    private fun parseShortcutIntent(
        parser: XmlResourceParser,
        res: Resources,
        defaultPackage: String
    ): Intent {
        val action = resolveAttrString(parser, res, "action")
        val targetPackage = resolveAttrString(parser, res, "targetPackage")
            ?.takeIf { it.isNotBlank() }
            ?: defaultPackage
        val rawClass = resolveAttrString(parser, res, "targetClass")?.takeIf { it.isNotBlank() }
        val data = resolveAttrString(parser, res, "data")?.takeIf { it.isNotBlank() }
        val mimeType = resolveAttrString(parser, res, "mimeType")?.takeIf { it.isNotBlank() }

        return Intent().apply {
            this.action = action ?: if (data != null) Intent.ACTION_VIEW else Intent.ACTION_MAIN
            when {
                data != null && mimeType != null -> setDataAndType(Uri.parse(data), mimeType)
                data != null -> this.data = Uri.parse(data)
                mimeType != null -> this.type = mimeType
            }
            if (rawClass != null) {
                val fullClass = if (rawClass.startsWith(".")) targetPackage + rawClass else rawClass
                component = ComponentName(targetPackage, fullClass)
            } else {
                setPackage(targetPackage)
            }
        }
    }

    private fun applyShortcutExtra(
        parser: XmlResourceParser,
        res: Resources,
        intent: Intent
    ) {
        val key = resolveAttrString(parser, res, "name")?.takeIf { it.isNotBlank() } ?: return
        val resId = parser.getAttributeResourceValue(ANDROID_NS, "value", 0)
        if (resId != 0) {
            runCatching {
                when (res.getResourceTypeName(resId)) {
                    "bool" -> intent.putExtra(key, res.getBoolean(resId))
                    "integer" -> intent.putExtra(key, res.getInteger(resId))
                    else -> intent.putExtra(key, res.getString(resId))
                }
            }
            return
        }
        val rawVal = parser.getAttributeValue(ANDROID_NS, "value") ?: return
        when {
            rawVal.equals("true", ignoreCase = true) -> intent.putExtra(key, true)
            rawVal.equals("false", ignoreCase = true) -> intent.putExtra(key, false)
            rawVal.toIntOrNull() != null -> intent.putExtra(key, rawVal.toInt())
            else -> intent.putExtra(key, rawVal)
        }
    }

    private fun makeLaunchableIntent(
        pm: PackageManager,
        intent: Intent,
        fallbackPackage: String
    ): Intent? {
        if (isIntentLaunchable(pm, intent)) return intent

        // If explicit targetClass is non-exported but intent carries a deep-link data URI,
        // try resolving it implicitly within the same app package.
        if (intent.component != null && intent.data != null) {
            val implicit = Intent(intent).apply {
                component = null
                setPackage(intent.component?.packageName ?: fallbackPackage)
                if (action.isNullOrBlank()) action = Intent.ACTION_VIEW
            }
            if (isIntentLaunchable(pm, implicit)) return implicit
        }
        return null
    }

    private fun isIntentLaunchable(pm: PackageManager, intent: Intent): Boolean {
        val resolved = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.resolveActivity(intent, 0)
            }
        }.getOrNull() ?: return false
        val info = resolved.activityInfo ?: return false
        return info.exported && info.enabled && info.permission == null
    }

    private fun resolveAttrString(
        parser: XmlResourceParser,
        res: Resources,
        attrName: String
    ): String? {
        val resId = parser.getAttributeResourceValue(ANDROID_NS, attrName, 0)
        if (resId != 0) {
            return runCatching { res.getString(resId) }.getOrNull()
        }
        return parser.getAttributeValue(ANDROID_NS, attrName)
    }

    private fun resolveAttrBoolean(
        parser: XmlResourceParser,
        res: Resources,
        attrName: String,
        defaultValue: Boolean
    ): Boolean {
        val resId = parser.getAttributeResourceValue(ANDROID_NS, attrName, 0)
        if (resId != 0) {
            return runCatching { res.getBoolean(resId) }.getOrDefault(defaultValue)
        }
        return parser.getAttributeBooleanValue(ANDROID_NS, attrName, defaultValue)
    }

    suspend fun loadAppSummary(context: Context, packageName: String): AppEntry =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val iconSizePx = (40 * context.resources.displayMetrics.density).toInt().coerceAtLeast(32)
            val label = runCatching {
                val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getApplicationInfo(packageName, 0)
                }
                pm.getApplicationLabel(info).toString()
            }.getOrDefault(packageName)

            val icon = loadAndCacheIcon(packageName, iconSizePx) {
                pm.getApplicationIcon(packageName)
            }
            AppEntry(label = label, packageName = packageName, icon = icon)
        }

    private inline fun loadAndCacheIcon(
        packageName: String,
        sizePx: Int,
        loader: () -> android.graphics.drawable.Drawable
    ): ImageBitmap? {
        AppIconCache.get(packageName)?.let { return it }
        return runCatching {
            loader().toBitmap(sizePx, sizePx).asImageBitmap().also {
                AppIconCache.put(packageName, it)
            }
        }.getOrNull()
    }
}

@Composable
fun rememberAppIcon(packageName: String): State<ImageBitmap?> {
    val context = LocalContext.current
    val state = remember(packageName) { mutableStateOf(AppIconCache.get(packageName)) }
    LaunchedEffect(packageName) {
        if (state.value == null && packageName.isNotBlank()) {
            state.value = withContext(Dispatchers.IO) {
                runCatching {
                    val icon = context.packageManager.getApplicationIcon(packageName)
                    icon.toBitmap(96, 96).asImageBitmap().also {
                        AppIconCache.put(packageName, it)
                    }
                }.getOrNull()
            }
        }
    }
    return state
}
