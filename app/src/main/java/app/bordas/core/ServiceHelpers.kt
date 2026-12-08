package app.bordas.core

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import android.service.quicksettings.TileService
import app.bordas.EdgeService
import app.bordas.GesturesTile

object ServiceHelpers {
    const val REPO_URL = "https://github.com/rafaelpalvador/boards"

    const val OBTAINIUM_REDIRECT_URL =
        "https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/" +
            "%7B%22id%22%3A%22app.bordas.gestos%22%2C" +
            "%22url%22%3A%22https%3A%2F%2Fgithub.com%2Frafaelpalvador%2Fboards%22%2C" +
            "%22author%22%3A%22rafaelpalvador%22%2C" +
            "%22name%22%3A%22Bordas%22%2C" +
            "%22preferredApkIndex%22%3A0%2C" +
            "%22additionalSettings%22%3A%22%7B" +
            "%5C%22includePrereleases%5C%22%3Afalse%2C" +
            "%5C%22fallbackToOlderReleases%5C%22%3Atrue%2C" +
            "%5C%22filterReleaseTitlesByRegEx%5C%22%3A%5C%22%5EBordas%5C%22%2C" +
            "%5C%22filterReleaseNotesByRegEx%5C%22%3A%5C%22%5C%22%2C" +
            "%5C%22verifyLatestTag%5C%22%3Afalse%2C" +
            "%5C%22dontSortReleasesList%5C%22%3Afalse%2C" +
            "%5C%22useLatestAssetDateAsReleaseDate%5C%22%3Afalse%2C" +
            "%5C%22trackOnly%5C%22%3Afalse%2C" +
            "%5C%22versionExtractionRegEx%5C%22%3A%5C%22%5C%22%2C" +
            "%5C%22matchGroupToUse%5C%22%3A%5C%22%5C%22%2C" +
            "%5C%22versionDetection%5C%22%3Atrue%2C" +
            "%5C%22releaseDateAsVersion%5C%22%3Afalse%2C" +
            "%5C%22apkFilterRegEx%5C%22%3A%5C%22%5EBordas%5C%22%2C" +
            "%5C%22invertAPKFilter%5C%22%3Afalse%2C" +
            "%5C%22autoApkFilterByArch%5C%22%3Atrue%2C" +
            "%5C%22appName%5C%22%3A%5C%22Bordas%5C%22%2C" +
            "%5C%22exemptFromBackgroundUpdates%5C%22%3Afalse%2C" +
            "%5C%22skipUpdateNotifications%5C%22%3Afalse%2C" +
            "%5C%22about%5C%22%3A%5C%22%5C%22%7D%22%7D"

    fun isAccessibilityEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val target = ComponentName(context, EdgeService::class.java)
        return enabled.split(':').any { entry ->
            ComponentName.unflattenFromString(entry) == target
        }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(PowerManager::class.java) ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun requestTileSync(context: Context) {
        runCatching {
            TileService.requestListeningState(
                context.applicationContext,
                ComponentName(context.applicationContext, GesturesTile::class.java)
            )
        }
    }

    fun openAccessibilitySettings(context: Context) {
        safeStart(context, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    @android.annotation.SuppressLint("BatteryLife")
    fun openBatteryOptimizationSettings(context: Context) {
        val direct = Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            Uri.parse("package:${context.packageName}")
        )
        if (!safeStart(context, direct)) {
            safeStart(context, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    fun openAppDetails(context: Context) {
        safeStart(
            context,
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}")
            )
        )
    }

    fun openObtainium(context: Context) {
        safeStart(context, Intent(Intent.ACTION_VIEW, Uri.parse(OBTAINIUM_REDIRECT_URL)))
    }

    private fun safeStart(context: Context, intent: Intent): Boolean {
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
