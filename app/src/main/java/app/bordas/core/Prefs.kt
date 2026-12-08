package app.bordas.core

import android.content.Context
import android.content.SharedPreferences

class Prefs(context: Context) {
    val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getAction(side: Side, gesture: Gesture): Action {
        val key = actionKey(side, gesture)
        val parsed = Action.deserialize(prefs.getString(key, null))
        return parsed ?: defaultAction(side, gesture)
    }

    fun setAction(side: Side, gesture: Gesture, action: Action) {
        prefs.edit().putString(actionKey(side, gesture), action.serialize()).apply()
    }

    fun getSideActions(side: Side): Map<Gesture, Action> =
        Gesture.entries.associateWith { getAction(side, it) }

    fun getAllActions(): Map<Pair<Side, Gesture>, Action> = buildMap {
        for (side in Side.entries) {
            for (gesture in Gesture.entries) {
                put(side to gesture, getAction(side, gesture))
            }
        }
    }

    fun mirrorSide(from: Side, to: Side) {
        val editor = prefs.edit()
        for (gesture in Gesture.entries) {
            val action = getAction(from, gesture)
            editor.putString(actionKey(to, gesture), action.serialize())
        }
        editor.apply()
    }

    fun getConfig(): Config {
        val defaultAlpha = if (prefs.getBoolean(KEY_LEGACY_SHOW_HANDLE, true)) 40 else 0
        val excluded = prefs.getStringSet(KEY_EXCLUDED, null)?.toSet() ?: emptySet()
        return Config(
            enabled = prefs.getBoolean(KEY_ENABLED, true),
            leftOn = prefs.getBoolean(KEY_LEFT_ON, true),
            rightOn = prefs.getBoolean(KEY_RIGHT_ON, true),
            position = prefs.getInt(KEY_POSITION, 55).coerceIn(5, 95),
            heightDp = prefs.getInt(KEY_HEIGHT_DP, 200).coerceIn(60, 600),
            widthDp = prefs.getInt(KEY_WIDTH_DP, 14).coerceIn(4, 40),
            shortDp = prefs.getInt(KEY_SHORT_DP, 40).coerceIn(16, 120),
            longGestures = prefs.getBoolean(KEY_LONG_GESTURES, false),
            longPct = prefs.getInt(KEY_LONG_PCT, 35).coerceIn(15, 80),
            handleAlpha = prefs.getInt(KEY_HANDLE_ALPHA, defaultAlpha).coerceIn(0, 100),
            showFeedback = prefs.getBoolean(KEY_SHOW_FEEDBACK, true),
            haptic = prefs.getBoolean(KEY_HAPTIC, true),
            showToast = prefs.getBoolean(KEY_SHOW_TOAST, false),
            landscape = prefs.getBoolean(KEY_LANDSCAPE, false),
            hideOnKeyboard = prefs.getBoolean(KEY_HIDE_ON_KEYBOARD, true),
            dryRun = prefs.getBoolean(KEY_DRY_RUN, false),
            excluded = excluded
        )
    }

    fun saveConfig(config: Config) {
        prefs.edit()
            .putBoolean(KEY_ENABLED, config.enabled)
            .putBoolean(KEY_LEFT_ON, config.leftOn)
            .putBoolean(KEY_RIGHT_ON, config.rightOn)
            .putInt(KEY_POSITION, config.position)
            .putInt(KEY_HEIGHT_DP, config.heightDp)
            .putInt(KEY_WIDTH_DP, config.widthDp)
            .putInt(KEY_SHORT_DP, config.shortDp)
            .putBoolean(KEY_LONG_GESTURES, config.longGestures)
            .putInt(KEY_LONG_PCT, config.longPct)
            .putInt(KEY_HANDLE_ALPHA, config.handleAlpha)
            .putBoolean(KEY_SHOW_FEEDBACK, config.showFeedback)
            .putBoolean(KEY_HAPTIC, config.haptic)
            .putBoolean(KEY_SHOW_TOAST, config.showToast)
            .putBoolean(KEY_LANDSCAPE, config.landscape)
            .putBoolean(KEY_HIDE_ON_KEYBOARD, config.hideOnKeyboard)
            .putBoolean(KEY_DRY_RUN, config.dryRun)
            .putStringSet(KEY_EXCLUDED, HashSet(config.excluded))
            .apply()
    }

    fun resetAll() {
        prefs.edit().clear().apply()
    }

    companion object {
        const val PREFS_NAME = "bordas"
        const val KEY_ENABLED = "enabled"
        const val KEY_LEFT_ON = "left_on"
        const val KEY_RIGHT_ON = "right_on"
        const val KEY_POSITION = "position"
        const val KEY_HEIGHT_DP = "height_dp"
        const val KEY_WIDTH_DP = "width_dp"
        const val KEY_SHORT_DP = "short_dp"
        const val KEY_LONG_GESTURES = "long_gestures"
        const val KEY_LONG_PCT = "long_pct"
        const val KEY_HANDLE_ALPHA = "handle_alpha"
        const val KEY_LEGACY_SHOW_HANDLE = "show_handle"
        const val KEY_SHOW_FEEDBACK = "show_feedback"
        const val KEY_HAPTIC = "haptic"
        const val KEY_SHOW_TOAST = "show_toast"
        const val KEY_LANDSCAPE = "landscape"
        const val KEY_HIDE_ON_KEYBOARD = "hide_on_keyboard"
        const val KEY_DRY_RUN = "dry_run"
        const val KEY_EXCLUDED = "excluded"

        fun actionKey(side: Side, gesture: Gesture): String = "act_${side.name}_${gesture.name}"

        fun defaultAction(side: Side, gesture: Gesture): Action {
            val type = when (gesture) {
                Gesture.STRAIGHT -> ActionType.BACK
                Gesture.STRAIGHT_LONG -> ActionType.LAST_APP
                Gesture.DIAGONAL_UP -> ActionType.HOME
                Gesture.DIAGONAL_UP_LONG -> ActionType.RECENTS
                Gesture.DIAGONAL_DOWN -> ActionType.NOTIFICATIONS
                Gesture.DIAGONAL_DOWN_LONG ->
                    if (side == Side.LEFT) ActionType.QUICK_SETTINGS else ActionType.FLASHLIGHT
                Gesture.UP -> ActionType.RECENTS
                Gesture.DOWN -> ActionType.QUICK_SETTINGS
            }
            return Action(type)
        }
    }
}
