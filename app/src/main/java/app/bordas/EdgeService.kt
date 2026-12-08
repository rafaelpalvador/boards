package app.bordas

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.Display
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import app.bordas.core.Action
import app.bordas.core.ActionRunner
import app.bordas.core.ActionType
import app.bordas.core.Config
import app.bordas.core.Gesture
import app.bordas.core.Prefs
import app.bordas.core.ServiceHelpers
import app.bordas.core.Side
import app.bordas.overlay.EdgeHandleListener
import app.bordas.overlay.EdgeHandleView
import app.bordas.overlay.FeedbackOverlayView

class EdgeService :
    AccessibilityService(),
    SharedPreferences.OnSharedPreferenceChangeListener,
    EdgeHandleListener {

    private var wm: WindowManager? = null
    private var displayManager: DisplayManager? = null
    private var prefs: Prefs? = null
    private var runner: ActionRunner? = null

    private val handleViews = LinkedHashMap<Side, EdgeHandleView>()
    private var feedbackView: FeedbackOverlayView? = null

    private var cachedConfig: Config = Config()
    private var cachedActions: Map<Pair<Side, Gesture>, Action> = emptyMap()

    private val mainHandler = Handler(Looper.getMainLooper())
    private val refreshRunnable = Runnable { rebuildOverlays() }

    private var connected = false
    private var currentPackage: String? = null
    private var imePackages: Set<String> = emptySet()
    private var keyboardTopY: Int? = null
    private val tempRect = Rect()

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            if (displayId == Display.DEFAULT_DISPLAY) {
                scheduleRefresh()
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        wm = getSystemService(WindowManager::class.java)
        displayManager = getSystemService(DisplayManager::class.java)
        val p = Prefs(this)
        prefs = p
        runner = ActionRunner(this)
        p.prefs.registerOnSharedPreferenceChangeListener(this)
        runCatching {
            displayManager?.registerDisplayListener(displayListener, mainHandler)
        }
        reloadPrefsCache()
        imePackages = loadImePackages()
        connected = true
        rebuildOverlays()
        ServiceHelpers.requestTileSync(this)
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        reloadPrefsCache()
        scheduleRefresh()
        if (key == Prefs.KEY_ENABLED || key == null) {
            ServiceHelpers.requestTileSync(this)
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        scheduleRefresh()
        // Re-check shortly after rotation completes to ensure WindowMetrics settled
        mainHandler.postDelayed(refreshRunnable, 180L)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!connected || event == null) return
        val type = event.eventType
        if (type == AccessibilityEvent.TYPE_WINDOWS_CHANGED) {
            updateKeyboardState()
        } else if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkg = event.packageName?.toString()
            if (pkg != null && pkg != "com.android.systemui" && pkg !in imePackages) {
                val prev = currentPackage
                if (pkg != prev) {
                    currentPackage = pkg
                    val excluded = cachedConfig.excluded
                    if (prev in excluded || pkg in excluded) {
                        scheduleRefresh()
                    }
                }
            }
            updateKeyboardState()
        }
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        teardown()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        teardown()
        super.onDestroy()
    }

    override fun onGestureStart(side: Side, startRawY: Float, shortThresholdPx: Float) {
        feedbackView?.start(side, startRawY, shortThresholdPx)
    }

    override fun onGestureMove(side: Side, dxInward: Float, dy: Float, gesture: Gesture?) {
        val action = gesture?.let { cachedActions[side to it] }
        val label = action?.takeIf { it.type != ActionType.NONE }?.displayLabel()
        feedbackView?.update(dxInward, dy, gesture, label)
    }

    override fun onGestureEnd(side: Side, gesture: Gesture?) {
        feedbackView?.hideAnimated()
        if (gesture == null) return

        val action = cachedActions[side to gesture] ?: prefs?.getAction(side, gesture) ?: return
        val cfg = cachedConfig

        if (cfg.dryRun) {
            if (!cfg.showFeedback || cfg.showToast) {
                Toast.makeText(
                    this,
                    "Teste: ${gesture.label} → ${action.displayLabel()}",
                    Toast.LENGTH_SHORT
                ).show()
            }
            return
        }

        if (cfg.showToast && action.type != ActionType.NONE) {
            Toast.makeText(
                this,
                "${gesture.arrow(side)} ${gesture.label}: ${action.displayLabel()}",
                Toast.LENGTH_SHORT
            ).show()
        }

        val ok = runCatching { runner?.run(action) == true }.getOrDefault(false)
        if (!ok) {
            Toast.makeText(
                this,
                "Não deu para executar: ${action.displayLabel()}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun reloadPrefsCache() {
        val p = prefs ?: return
        cachedConfig = p.getConfig()
        cachedActions = p.getAllActions()
    }

    private fun loadImePackages(): Set<String> = runCatching {
        val imm = getSystemService(InputMethodManager::class.java)
        imm?.enabledInputMethodList?.map { it.packageName }?.toSet() ?: emptySet()
    }.getOrDefault(emptySet())

    private fun updateKeyboardState() {
        val newTop: Int? = runCatching {
            var minTop = Int.MAX_VALUE
            for (win in windows) {
                if (win.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD) {
                    win.getBoundsInScreen(tempRect)
                    if (tempRect.height() > 0 && tempRect.top < minTop) {
                        minTop = tempRect.top
                    }
                }
            }
            if (minTop == Int.MAX_VALUE) null else minTop
        }.getOrNull()

        if (newTop != keyboardTopY) {
            keyboardTopY = newTop
            if (cachedConfig.hideOnKeyboard) {
                scheduleRefresh()
            }
        }
    }

    private fun scheduleRefresh() {
        if (!connected) return
        mainHandler.removeCallbacks(refreshRunnable)
        mainHandler.post(refreshRunnable)
    }

    private fun screenDimensions(): Pair<Int, Int> {
        val windowManager = wm
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && windowManager != null) {
            val bounds = runCatching { windowManager.maximumWindowMetrics.bounds }.getOrNull()
            if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
                return bounds.width() to bounds.height()
            }
        }
        val metrics = DisplayMetrics()
        val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
        @Suppress("DEPRECATION")
        display?.getRealMetrics(metrics)
        if (metrics.widthPixels > 0 && metrics.heightPixels > 0) {
            return metrics.widthPixels to metrics.heightPixels
        }
        val fallback = resources.displayMetrics
        return fallback.widthPixels to fallback.heightPixels
    }

    @android.annotation.SuppressLint("RtlHardcoded")
    private fun rebuildOverlays() {
        if (!connected) return
        val windowManager = wm ?: return
        val cfg = cachedConfig
        val (screenW, screenH) = screenDimensions()
        if (screenW <= 0 || screenH <= 0) return

        val isLandscape = screenW > screenH
        val inSelfApp = currentPackage == packageName
        val isExcluded = !inSelfApp && currentPackage != null && currentPackage in cfg.excluded
        val shortSide = minOf(screenW, screenH)
        val density = resources.displayMetrics.density

        for (side in Side.entries) {
            val shouldShow = (cfg.enabled || (cfg.dryRun && inSelfApp)) &&
                !isExcluded &&
                cfg.isSideEnabled(side) &&
                (!isLandscape || cfg.landscape)

            val existing = handleViews[side]
            if (!shouldShow) {
                if (existing != null) {
                    runCatching { windowManager.removeView(existing) }
                    handleViews.remove(side)
                }
                continue
            }

            val heightPx = (cfg.heightDp * density).toInt().coerceIn(1, screenH)
            val widthPx = (cfg.widthDp * density).toInt().coerceAtLeast(1)
            val topY = (((cfg.position * screenH) / 100f) - (heightPx / 2f))
                .toInt()
                .coerceIn(0, (screenH - heightPx).coerceAtLeast(0))

            val kbTop = keyboardTopY
            val blockedByKeyboard = cfg.hideOnKeyboard && kbTop != null && (topY + heightPx > kbTop)
            if (blockedByKeyboard) {
                if (existing != null) {
                    runCatching { windowManager.removeView(existing) }
                    handleViews.remove(side)
                }
                continue
            }

            val lp = WindowManager.LayoutParams(
                widthPx,
                heightPx,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = (if (side == Side.LEFT) Gravity.LEFT else Gravity.RIGHT) or Gravity.TOP
                x = 0
                y = topY
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
                title = "Bordas ${side.name}"
            }

            if (existing == null) {
                val view = EdgeHandleView(this, side, this).apply {
                    applyConfig(cfg, shortSide)
                }
                val added = runCatching { windowManager.addView(view, lp) }.isSuccess
                if (added) {
                    handleViews[side] = view
                }
            } else {
                existing.applyConfig(cfg, shortSide)
                runCatching { windowManager.updateViewLayout(existing, lp) }
            }
        }

        val showFeedbackOverlay = cfg.showFeedback && handleViews.isNotEmpty()
        val existingFeedback = feedbackView
        if (showFeedbackOverlay) {
            val lp = WindowManager.LayoutParams(
                screenW,
                screenH,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.LEFT or Gravity.TOP
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                    fitInsetsTypes = 0
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
                title = "Bordas seta"
            }
            if (existingFeedback != null) {
                runCatching { windowManager.updateViewLayout(existingFeedback, lp) }
            } else {
                val view = FeedbackOverlayView(this)
                if (runCatching { windowManager.addView(view, lp) }.isSuccess) {
                    feedbackView = view
                }
            }
        } else if (existingFeedback != null) {
            existingFeedback.cancelImmediately()
            runCatching { windowManager.removeView(existingFeedback) }
            feedbackView = null
        }
    }

    private fun teardown() {
        if (!connected) return
        connected = false
        mainHandler.removeCallbacksAndMessages(null)
        runCatching {
            displayManager?.unregisterDisplayListener(displayListener)
        }
        prefs?.prefs?.unregisterOnSharedPreferenceChangeListener(this)

        val windowManager = wm
        for (view in handleViews.values) {
            runCatching { windowManager?.removeView(view) }
        }
        handleViews.clear()

        feedbackView?.let { fv ->
            fv.cancelImmediately()
            runCatching { windowManager?.removeView(fv) }
        }
        feedbackView = null

        runner?.release()
        runner = null
        ServiceHelpers.requestTileSync(this)
    }
}
