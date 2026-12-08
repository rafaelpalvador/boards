package app.bordas

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import app.bordas.core.Prefs
import app.bordas.core.ServiceHelpers

class GesturesTile : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        syncTile()
    }

    override fun onClick() {
        super.onClick()
        if (!ServiceHelpers.isAccessibilityEnabled(this)) {
            openAppToEnableService()
            return
        }
        val prefs = Prefs(this)
        val cfg = prefs.getConfig()
        prefs.saveConfig(cfg.copy(enabled = !cfg.enabled))
        syncTile()
    }

    private fun syncTile() {
        val tile = qsTile ?: return
        val serviceOn = ServiceHelpers.isAccessibilityEnabled(this)
        val enabled = Prefs(this).getConfig().enabled

        tile.state = when {
            !serviceOn -> Tile.STATE_INACTIVE
            enabled -> Tile.STATE_ACTIVE
            else -> Tile.STATE_INACTIVE
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                !serviceOn -> "Serviço desligado"
                enabled -> "Ligados"
                else -> "Pausados"
            }
        }
        tile.updateTile()
    }

    private fun openAppToEnableService() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pi)
        } else {
            startActivityAndCollapseLegacy(intent)
        }
    }

    @Suppress("DEPRECATION")
    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun startActivityAndCollapseLegacy(intent: Intent) {
        startActivityAndCollapse(intent)
    }
}
