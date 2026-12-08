package app.bordas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.bordas.core.Prefs
import app.bordas.ui.BordasTheme
import app.bordas.ui.MainScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BordasTheme {
                MainScreen()
            }
        }
    }

    override fun onStop() {
        super.onStop()
        val prefs = Prefs(this)
        val cfg = prefs.getConfig()
        if (cfg.dryRun) {
            prefs.saveConfig(cfg.copy(dryRun = false))
        }
    }
}
