package app.bordas.ui

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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

object AppIconCache {
    private val cache = LruCache<String, ImageBitmap>(128)

    fun get(packageName: String): ImageBitmap? = cache.get(packageName)

    fun put(packageName: String, bitmap: ImageBitmap) {
        cache.put(packageName, bitmap)
    }
}

object AppRepository {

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
