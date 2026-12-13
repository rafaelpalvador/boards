package app.bordas.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardVoice
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.ui.graphics.vector.ImageVector
import app.bordas.core.ActionType

object ActionMetadata {
    val groups: List<Pair<String, List<ActionType>>> = listOf(
        "Navegação" to listOf(
            ActionType.BACK,
            ActionType.HOME,
            ActionType.RECENTS,
            ActionType.LAST_APP,
            ActionType.SPLIT_SCREEN
        ),
        "Sistema" to listOf(
            ActionType.NOTIFICATIONS,
            ActionType.QUICK_SETTINGS,
            ActionType.SCREENSHOT,
            ActionType.LOCK,
            ActionType.POWER,
            ActionType.FLASHLIGHT,
            ActionType.ASSISTANT
        ),
        "Música e volume" to listOf(
            ActionType.PLAY_PAUSE,
            ActionType.NEXT_TRACK,
            ActionType.PREV_TRACK,
            ActionType.VOLUME_UP,
            ActionType.VOLUME_DOWN,
            ActionType.VOLUME_PANEL
        ),
        "Abrir e ações" to listOf(
            ActionType.OPEN_SHORTCUT,
            ActionType.OPEN_APP,
            ActionType.OPEN_ACTIVITY,
            ActionType.CUSTOM_INTENT,
            ActionType.OPEN_URL,
            ActionType.CAMERA,
            ActionType.QR_SCANNER
        ),
        "Outros" to listOf(
            ActionType.NONE
        )
    )

    fun iconFor(type: ActionType): ImageVector = when (type) {
        ActionType.NONE -> Icons.Rounded.Block
        ActionType.BACK -> Icons.AutoMirrored.Rounded.ArrowBack
        ActionType.HOME -> Icons.Rounded.Home
        ActionType.RECENTS -> Icons.Rounded.ViewCarousel
        ActionType.LAST_APP -> Icons.Rounded.History
        ActionType.NOTIFICATIONS -> Icons.Rounded.Notifications
        ActionType.QUICK_SETTINGS -> Icons.Rounded.Tune
        ActionType.SCREENSHOT -> Icons.Rounded.Screenshot
        ActionType.LOCK -> Icons.Rounded.Lock
        ActionType.POWER -> Icons.Rounded.PowerSettingsNew
        ActionType.SPLIT_SCREEN -> Icons.Rounded.Splitscreen
        ActionType.FLASHLIGHT -> Icons.Rounded.FlashlightOn
        ActionType.PLAY_PAUSE -> Icons.Rounded.PlayArrow
        ActionType.NEXT_TRACK -> Icons.Rounded.SkipNext
        ActionType.PREV_TRACK -> Icons.Rounded.SkipPrevious
        ActionType.VOLUME_UP -> Icons.AutoMirrored.Rounded.VolumeUp
        ActionType.VOLUME_DOWN -> Icons.AutoMirrored.Rounded.VolumeDown
        ActionType.VOLUME_PANEL -> Icons.AutoMirrored.Rounded.VolumeUp
        ActionType.CAMERA -> Icons.Rounded.PhotoCamera
        ActionType.QR_SCANNER -> Icons.Rounded.QrCodeScanner
        ActionType.ASSISTANT -> Icons.Rounded.KeyboardVoice
        ActionType.OPEN_APP -> Icons.Rounded.Apps
        ActionType.OPEN_SHORTCUT -> Icons.Rounded.Bolt
        ActionType.OPEN_ACTIVITY -> Icons.AutoMirrored.Rounded.OpenInNew
        ActionType.OPEN_URL -> Icons.Rounded.Link
        ActionType.CUSTOM_INTENT -> Icons.Rounded.RocketLaunch
    }
}
