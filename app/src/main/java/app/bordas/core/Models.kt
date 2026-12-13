package app.bordas.core

import java.net.URLDecoder
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

enum class Side(val label: String) {
    LEFT("Esquerda"),
    RIGHT("Direita");

    fun opposite(): Side = if (this == LEFT) RIGHT else LEFT
}

enum class Gesture(
    val label: String,
    val isLong: Boolean
) {
    STRAIGHT("Reto", false),
    STRAIGHT_LONG("Reto, longo", true),
    DIAGONAL_UP("Diagonal para cima", false),
    DIAGONAL_UP_LONG("Diagonal para cima, longo", true),
    DIAGONAL_DOWN("Diagonal para baixo", false),
    DIAGONAL_DOWN_LONG("Diagonal para baixo, longo", true),
    UP("Para cima", false),
    DOWN("Para baixo", false);

    fun arrow(side: Side): String {
        val left = side == Side.LEFT
        return when (this) {
            STRAIGHT -> if (left) "→" else "←"
            STRAIGHT_LONG -> if (left) "⇒" else "⇐"
            DIAGONAL_UP, DIAGONAL_UP_LONG -> if (left) "↗" else "↖"
            DIAGONAL_DOWN, DIAGONAL_DOWN_LONG -> if (left) "↘" else "↙"
            UP -> "↑"
            DOWN -> "↓"
        }
    }

    companion object {
        val shortGestures: List<Gesture> = listOf(UP, DIAGONAL_UP, STRAIGHT, DIAGONAL_DOWN, DOWN)
        val longGestures: List<Gesture> = listOf(STRAIGHT_LONG, DIAGONAL_UP_LONG, DIAGONAL_DOWN_LONG)
    }
}

enum class ActionType(
    val label: String,
    val minApi: Int = 0
) {
    NONE("Nada"),
    BACK("Voltar"),
    HOME("Tela inicial"),
    RECENTS("Apps recentes"),
    LAST_APP("Voltar ao último app"),
    NOTIFICATIONS("Abrir notificações"),
    QUICK_SETTINGS("Configurações rápidas"),
    SCREENSHOT("Captura de tela", 28),
    LOCK("Bloquear a tela", 28),
    POWER("Menu de energia"),
    SPLIT_SCREEN("Tela dividida"),
    FLASHLIGHT("Lanterna (liga/desliga)"),
    PLAY_PAUSE("Tocar/pausar música"),
    NEXT_TRACK("Próxima faixa"),
    PREV_TRACK("Faixa anterior"),
    VOLUME_UP("Aumentar volume"),
    VOLUME_DOWN("Diminuir volume"),
    VOLUME_PANEL("Mostrar volume"),
    CAMERA("Abrir câmera"),
    QR_SCANNER("Escanear QR code"),
    ASSISTANT("Assistente de voz"),
    OPEN_APP("Abrir um app…"),
    OPEN_SHORTCUT("Ação / atalho de um app…"),
    OPEN_ACTIVITY("Abrir uma tela de um app…"),
    OPEN_URL("Abrir link ou atalho…"),
    CUSTOM_INTENT("Intent ou Broadcast…")
}

enum class IntentLaunchMode(val label: String) {
    ACTIVITY("Abrir tela"),
    BROADCAST("Broadcast")
}

data class CustomIntentSpec(
    val mode: IntentLaunchMode = IntentLaunchMode.ACTIVITY,
    val action: String = "",
    val dataUri: String = "",
    val packageName: String = "",
    val className: String = "",
    val mimeType: String = "",
    val extrasRaw: String = ""
) {
    fun isValid(): Boolean =
        action.isNotBlank() || dataUri.isNotBlank() || (packageName.isNotBlank() && className.isNotBlank())

    fun summaryLabel(): String {
        val prefix = if (mode == IntentLaunchMode.BROADCAST) "Broadcast: " else ""
        val core = when {
            className.isNotBlank() -> className.substringAfterLast('.')
            action.isNotBlank() -> action.substringAfterLast('.')
            dataUri.isNotBlank() -> dataUri
            packageName.isNotBlank() -> packageName
            else -> "Intent personalizada"
        }
        return prefix + core
    }

    fun serialize(): String = buildString {
        append("mode=").append(mode.name).append('\n')
        append("action=").append(escape(action)).append('\n')
        append("data=").append(escape(dataUri)).append('\n')
        append("pkg=").append(escape(packageName)).append('\n')
        append("cls=").append(escape(className)).append('\n')
        append("mime=").append(escape(mimeType)).append('\n')
        append("extras=").append(escape(extrasRaw))
    }

    companion object {
        fun deserialize(raw: String?): CustomIntentSpec? {
            if (raw.isNullOrBlank()) return null
            val map = HashMap<String, String>()
            for (line in raw.split('\n')) {
                val eq = line.indexOf('=')
                if (eq > 0) {
                    val key = line.substring(0, eq)
                    val value = unescape(line.substring(eq + 1))
                    map[key] = value
                }
            }
            if (map.isEmpty()) return null
            val mode = IntentLaunchMode.entries.firstOrNull { it.name == map["mode"] }
                ?: IntentLaunchMode.ACTIVITY
            return CustomIntentSpec(
                mode = mode,
                action = map["action"].orEmpty(),
                dataUri = map["data"].orEmpty(),
                packageName = map["pkg"].orEmpty(),
                className = map["cls"].orEmpty(),
                mimeType = map["mime"].orEmpty(),
                extrasRaw = map["extras"].orEmpty()
            )
        }

        fun parseExtras(raw: String): List<Pair<String, Any>> {
            if (raw.isBlank()) return emptyList()
            val result = mutableListOf<Pair<String, Any>>()
            for (line in raw.lineSequence()) {
                val trimmed = line.trim()
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue
                val eq = trimmed.indexOf('=')
                if (eq <= 0) continue
                val key = trimmed.substring(0, eq).trim()
                if (key.isEmpty()) continue
                val rawVal = trimmed.substring(eq + 1).trim()
                val typedValue: Any = when {
                    rawVal.startsWith("str:") -> rawVal.removePrefix("str:")
                    rawVal.startsWith("bool:") -> rawVal.removePrefix("bool:").equals("true", ignoreCase = true)
                    rawVal.startsWith("int:") -> rawVal.removePrefix("int:").toIntOrNull() ?: rawVal
                    rawVal.startsWith("long:") -> rawVal.removePrefix("long:").toLongOrNull() ?: rawVal
                    rawVal.startsWith("float:") -> rawVal.removePrefix("float:").toFloatOrNull() ?: rawVal
                    rawVal.equals("true", ignoreCase = true) -> true
                    rawVal.equals("false", ignoreCase = true) -> false
                    rawVal.toIntOrNull() != null -> rawVal.toInt()
                    else -> rawVal
                }
                result.add(key to typedValue)
            }
            return result
        }

        private fun escape(s: String): String = s
            .replace("\\", "\\\\")
            .replace("\n", "\\n")
            .replace("\r", "\\r")

        private fun unescape(s: String): String {
            val sb = StringBuilder(s.length)
            var i = 0
            while (i < s.length) {
                val c = s[i]
                if (c == '\\' && i + 1 < s.length) {
                    when (s[i + 1]) {
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        '\\' -> sb.append('\\')
                        else -> {
                            sb.append(c)
                            sb.append(s[i + 1])
                        }
                    }
                    i += 2
                } else {
                    sb.append(c)
                    i++
                }
            }
            return sb.toString()
        }
    }
}

data class Action(
    val type: ActionType,
    val param: String = "",
    val name: String = ""
) {
    fun displayLabel(): String = when (type) {
        ActionType.OPEN_APP,
        ActionType.OPEN_ACTIVITY,
        ActionType.OPEN_URL -> {
            val target = name.ifBlank { param }
            if (target.isBlank()) type.label else "Abrir $target"
        }
        ActionType.OPEN_SHORTCUT -> {
            name.ifBlank { type.label }
        }
        ActionType.CUSTOM_INTENT -> {
            name.ifBlank { CustomIntentSpec.deserialize(param)?.summaryLabel() ?: type.label }
        }
        else -> type.label
    }

    /**
     * Extracts the target application package name (when applicable) so UI badges can show the app icon.
     */
    fun associatedPackageName(): String? = when (type) {
        ActionType.OPEN_APP -> param.takeIf { it.isNotBlank() }
        ActionType.OPEN_ACTIVITY -> param.substringBefore('/').takeIf { it.isNotBlank() && '/' in param }
        ActionType.OPEN_SHORTCUT -> extractPackageFromIntentUri(param)
        ActionType.CUSTOM_INTENT -> CustomIntentSpec.deserialize(param)?.packageName?.takeIf { it.isNotBlank() }
        else -> null
    }

    fun serialize(): String = listOf(type.name, param, name).joinToString(DELIMITER)

    companion object {
        const val DELIMITER = "\u001F"
        val NONE = Action(ActionType.NONE)

        fun deserialize(raw: String?): Action? {
            if (raw.isNullOrEmpty()) return null
            val parts = raw.split(DELIMITER)
            val type = ActionType.entries.firstOrNull { it.name == parts.getOrNull(0) } ?: return null
            return Action(
                type = type,
                param = parts.getOrElse(1) { "" },
                name = parts.getOrElse(2) { "" }
            )
        }

        fun extractPackageFromIntentUri(uri: String): String? {
            if (uri.isBlank()) return null
            val fragment = uri.substringAfter("#Intent;", missingDelimiterValue = "")
            if (fragment.isEmpty()) return null
            var pkg: String? = null
            for (token in fragment.split(';')) {
                if (token.startsWith("package=")) {
                    val value = token.removePrefix("package=").trim()
                    if (value.isNotEmpty()) return value
                } else if (token.startsWith("component=") && pkg == null) {
                    val comp = runCatching {
                        URLDecoder.decode(token.removePrefix("component="), "UTF-8")
                    }.getOrDefault(token.removePrefix("component="))
                    pkg = comp.substringBefore('/').takeIf { it.isNotBlank() && '/' in comp }
                }
            }
            return pkg
        }
    }
}

data class Config(
    val enabled: Boolean = true,
    val leftOn: Boolean = true,
    val rightOn: Boolean = true,
    val position: Int = 55,
    val heightDp: Int = 200,
    val widthDp: Int = 14,
    val shortDp: Int = 40,
    val longGestures: Boolean = false,
    val longPct: Int = 35,
    val handleAlpha: Int = 40,
    val showFeedback: Boolean = true,
    val haptic: Boolean = true,
    val showToast: Boolean = false,
    val landscape: Boolean = false,
    val hideOnKeyboard: Boolean = true,
    val dryRun: Boolean = false,
    val excluded: Set<String> = emptySet()
) {
    fun isSideEnabled(side: Side): Boolean = if (side == Side.LEFT) leftOn else rightOn
}

/**
 * Pure geometric gesture recognizer, isolated for reliability and unit testing.
 */
object GestureRecognizer {
    /**
     * Classifies a swipe vector ([dxInward], [dy]) where [dxInward] is positive toward the screen center
     * and [dy] is positive downward (Android screen coordinates).
     */
    fun recognize(
        dxInward: Float,
        dy: Float,
        shortThresholdPx: Float,
        longThresholdPx: Float
    ): Gesture? {
        val dist = hypot(dxInward.toDouble(), dy.toDouble()).toFloat()
        if (dist < shortThresholdPx.coerceAtLeast(1f)) return null

        val angleDeg = Math.toDegrees(atan2(-dy.toDouble(), dxInward.toDouble()))
        if (abs(angleDeg) > 150.0) return null

        val isLong = dist >= longThresholdPx
        return when {
            angleDeg > 62.0 -> Gesture.UP
            angleDeg < -62.0 -> Gesture.DOWN
            angleDeg > 22.5 -> if (isLong) Gesture.DIAGONAL_UP_LONG else Gesture.DIAGONAL_UP
            angleDeg < -22.5 -> if (isLong) Gesture.DIAGONAL_DOWN_LONG else Gesture.DIAGONAL_DOWN
            else -> if (isLong) Gesture.STRAIGHT_LONG else Gesture.STRAIGHT
        }
    }
}

object UrlNormalizer {
    private val SCHEME_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:.*")

    fun normalize(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return if (SCHEME_REGEX.matches(trimmed)) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }
}
