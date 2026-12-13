package app.bordas.core

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Shared Intent builder and launcher used by both [ActionRunner] (AccessibilityService)
 * and UI preview/test buttons inside the configuration sheets.
 */
object IntentExecutor {

    fun buildIntent(spec: CustomIntentSpec): Intent? {
        if (!spec.isValid()) return null

        val trimmedData = spec.dataUri.trim()
        val intent = if (trimmedData.startsWith("intent:", ignoreCase = true)) {
            runCatching { Intent.parseUri(trimmedData, Intent.URI_INTENT_SCHEME) }.getOrNull()
                ?: return null
        } else {
            Intent().apply {
                val act = spec.action.trim()
                if (act.isNotEmpty()) {
                    action = act
                } else if (trimmedData.isNotEmpty() && spec.mode == IntentLaunchMode.ACTIVITY) {
                    action = Intent.ACTION_VIEW
                }

                val mime = spec.mimeType.trim()
                val uri = trimmedData.takeIf { it.isNotEmpty() }?.let { Uri.parse(it) }
                when {
                    uri != null && mime.isNotEmpty() -> setDataAndType(uri, mime)
                    uri != null -> data = uri
                    mime.isNotEmpty() -> type = mime
                }
            }
        }

        val pkg = spec.packageName.trim()
        val cls = spec.className.trim()
        if (pkg.isNotEmpty() && cls.isNotEmpty()) {
            val fullCls = if (cls.startsWith(".")) pkg + cls else cls
            intent.component = ComponentName(pkg, fullCls)
        } else if (pkg.isNotEmpty()) {
            intent.setPackage(pkg)
        }

        if (spec.action.trim().isNotEmpty() && trimmedData.startsWith("intent:", ignoreCase = true)) {
            intent.action = spec.action.trim()
        }

        for ((key, value) in CustomIntentSpec.parseExtras(spec.extrasRaw)) {
            when (value) {
                is Boolean -> intent.putExtra(key, value)
                is Int -> intent.putExtra(key, value)
                is Long -> intent.putExtra(key, value)
                is Float -> intent.putExtra(key, value)
                else -> intent.putExtra(key, value.toString())
            }
        }
        return intent
    }

    fun executeCustomIntent(context: Context, spec: CustomIntentSpec): Boolean {
        val intent = buildIntent(spec) ?: return false
        return when (spec.mode) {
            IntentLaunchMode.BROADCAST -> runCatching {
                context.sendBroadcast(intent)
                true
            }.getOrDefault(false)

            IntentLaunchMode.ACTIVITY -> startActivitySafe(context, intent)
        }
    }

    fun executeShortcutUri(context: Context, intentUri: String): Boolean {
        if (intentUri.isBlank()) return false
        val intent = runCatching {
            Intent.parseUri(intentUri, Intent.URI_INTENT_SCHEME)
        }.getOrNull() ?: return false
        return startActivitySafe(context, intent)
    }

    fun executeActivityComponent(context: Context, flatComponent: String): Boolean {
        val component = ComponentName.unflattenFromString(flatComponent) ?: return false
        return startActivitySafe(context, Intent(Intent.ACTION_MAIN).setComponent(component))
    }

    fun startActivitySafe(context: Context, intent: Intent): Boolean {
        return runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
