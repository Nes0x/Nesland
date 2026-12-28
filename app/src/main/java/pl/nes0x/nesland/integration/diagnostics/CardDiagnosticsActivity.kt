package pl.nes0x.nesland.integration.diagnostics

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.sameerasw.essentials.ui.theme.EssentialsTheme

/** External plugin editors retain their own back stack. The main app routes this intent internally. */
class CardDiagnosticsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EssentialsTheme(pitchBlackTheme = false) {
                CardDiagnosticsScreen(onClose = { finish() })
            }
        }
    }
}
