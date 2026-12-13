package app.bordas.core

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.MediaStore
import android.view.KeyEvent

class ActionRunner(private val service: AccessibilityService) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = service.getSystemService(AudioManager::class.java)
    private val cameraManager = service.getSystemService(CameraManager::class.java)

    private var torchCameraId: String? = null
    private var torchOn = false
    private var lastAppRunnable: Runnable? = null

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId) {
                torchOn = enabled
            }
        }

        override fun onTorchModeUnavailable(cameraId: String) {
            if (cameraId == torchCameraId) {
                torchOn = false
            }
        }
    }

    init {
        torchCameraId = findFlashCameraId()
        if (torchCameraId != null) {
            runCatching {
                cameraManager?.registerTorchCallback(torchCallback, mainHandler)
            }
        }
    }

    private fun findFlashCameraId(): String? {
        val cm = cameraManager ?: return null
        return runCatching {
            val ids = cm.cameraIdList
            // Prefer rear-facing camera with flash instead of front selfie flash
            val rearWithFlash = ids.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            }
            rearWithFlash ?: ids.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }

    fun run(action: Action): Boolean {
        if (Build.VERSION.SDK_INT < action.type.minApi) return false

        return when (action.type) {
            ActionType.NONE -> true
            ActionType.BACK -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            ActionType.HOME -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            ActionType.RECENTS -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
            ActionType.LAST_APP -> switchToLastApp()
            ActionType.NOTIFICATIONS -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
            ActionType.QUICK_SETTINGS -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
            ActionType.SCREENSHOT -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
                } else {
                    false
                }
            }
            ActionType.LOCK -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
                } else {
                    false
                }
            }
            ActionType.POWER -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
            ActionType.SPLIT_SCREEN -> {
                @Suppress("DEPRECATION")
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
            }
            ActionType.FLASHLIGHT -> toggleFlashlight()
            ActionType.PLAY_PAUSE -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            ActionType.NEXT_TRACK -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
            ActionType.PREV_TRACK -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            ActionType.VOLUME_UP -> adjustVolume(AudioManager.ADJUST_RAISE)
            ActionType.VOLUME_DOWN -> adjustVolume(AudioManager.ADJUST_LOWER)
            ActionType.VOLUME_PANEL -> adjustVolume(AudioManager.ADJUST_SAME)
            ActionType.CAMERA -> launchActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
            ActionType.QR_SCANNER -> launchQrScanner()
            ActionType.ASSISTANT -> launchActivity(Intent(Intent.ACTION_VOICE_COMMAND))
            ActionType.OPEN_APP -> {
                val intent = service.packageManager.getLaunchIntentForPackage(action.param) ?: return false
                launchActivity(intent)
            }
            ActionType.OPEN_SHORTCUT -> {
                IntentExecutor.executeShortcutUri(service, action.param)
            }
            ActionType.OPEN_ACTIVITY -> {
                IntentExecutor.executeActivityComponent(service, action.param)
            }
            ActionType.OPEN_URL -> {
                val trimmed = action.param.trim()
                if (trimmed.isEmpty()) return false
                if (trimmed.startsWith("intent:", ignoreCase = true)) {
                    IntentExecutor.executeShortcutUri(service, trimmed)
                } else {
                    val normalized = UrlNormalizer.normalize(trimmed)
                    if (normalized.isBlank()) return false
                    launchActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
                }
            }
            ActionType.CUSTOM_INTENT -> {
                val spec = CustomIntentSpec.deserialize(action.param) ?: return false
                IntentExecutor.executeCustomIntent(service, spec)
            }
        }
    }

    private fun switchToLastApp(): Boolean {
        lastAppRunnable?.let { mainHandler.removeCallbacks(it) }
        val first = service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
        if (first) {
            val runnable = Runnable {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
                lastAppRunnable = null
            }
            lastAppRunnable = runnable
            mainHandler.postDelayed(runnable, 320L)
        }
        return first
    }

    private fun toggleFlashlight(): Boolean {
        val cm = cameraManager ?: return false
        val id = torchCameraId ?: findFlashCameraId()?.also { torchCameraId = it } ?: return false
        val target = !torchOn
        return runCatching {
            cm.setTorchMode(id, target)
            torchOn = target
            true
        }.getOrDefault(false)
    }

    private fun dispatchMediaKey(keyCode: Int): Boolean {
        val am = audioManager ?: return false
        val now = SystemClock.uptimeMillis()
        am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
        am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        return true
    }

    private fun adjustVolume(direction: Int): Boolean {
        val am = audioManager ?: return false
        am.adjustSuggestedStreamVolume(
            direction,
            AudioManager.USE_DEFAULT_STREAM_TYPE,
            AudioManager.FLAG_SHOW_UI
        )
        return true
    }

    private fun launchQrScanner(): Boolean {
        val candidates = listOfNotNull(
            Intent().setComponent(
                ComponentName(
                    "com.google.android.gms",
                    "com.google.android.gms.mlkit.barcode.ui.PlatformBarcodeScanningActivityProxy"
                )
            ),
            service.packageManager.getLaunchIntentForPackage("com.google.ar.lens"),
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
        )
        for (intent in candidates) {
            if (launchActivity(intent)) return true
        }
        return false
    }

    private fun launchActivity(intent: Intent): Boolean {
        return runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            service.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun release() {
        runCatching {
            cameraManager?.unregisterTorchCallback(torchCallback)
        }
        lastAppRunnable?.let { mainHandler.removeCallbacks(it) }
        lastAppRunnable = null
        mainHandler.removeCallbacksAndMessages(null)
    }
}
