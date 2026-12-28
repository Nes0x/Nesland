package pl.nes0x.nesland.config

import android.content.ContentResolver
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Process
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.sameerasw.essentials.ui.theme.EssentialsTheme

/** The external entry accepts one explicitly shared/opened XML document, not arbitrary intents. */
internal fun sharedTaskerExportUri(intent: Intent?): Uri? = runCatching {
    requireNotNull(intent)
    require(intent.type in TaskerMigrationTransfer.xmlTypes)
    require(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
    val clip = intent.clipData?.let { data ->
        require(data.itemCount == 1)
        requireNotNull(data.getItemAt(0).uri)
    }
    val raw = when (intent.action) {
        Intent.ACTION_VIEW -> intent.data
        Intent.ACTION_SEND -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
            }
        }
        else -> return@runCatching null
    }
    val selected = raw ?: clip ?: return@runCatching null
    require(clip == null || clip == selected)
    selected.takeIf { it.scheme == ContentResolver.SCHEME_CONTENT && !it.authority.isNullOrBlank() }
}.getOrNull()

class TaskerMigrationActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val selected = sharedTaskerExportUri(intent)?.takeIf { uri ->
            // The share target must not be used as a deputy to read Nesland's own private data
            // or content that was not granted to this activity by the sharing app.
            val authority = uri.authority ?: return@takeIf false
            runCatching {
                packageManager.resolveContentProvider(authority, 0)?.packageName != packageName &&
                    checkUriPermission(uri, Process.myPid(), Process.myUid(), Intent.FLAG_GRANT_READ_URI_PERMISSION) ==
                    PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false)
        }
        setContent {
            EssentialsTheme(pitchBlackTheme = false) {
                TaskerMigrationSheet(
                    onBack = ::finish,
                    onDismiss = ::finish,
                    initialUri = selected,
                    initialShareInvalid = selected == null,
                )
            }
        }
    }
}
