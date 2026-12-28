package pl.nes0x.nesland.compatibility

import android.content.SharedPreferences
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import pl.nes0x.nesland.R

/** An explicit manual pause, independent of automatic per-app protection. */
class CompatibilityPauseTileService : TileService() {
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> updateTile() }

    override fun onStartListening() {
        super.onStartListening()
        getSharedPreferences(CompatibilitySettings.preferencesName, MODE_PRIVATE)
            .registerOnSharedPreferenceChangeListener(listener)
        updateTile()
    }

    override fun onStopListening() {
        getSharedPreferences(CompatibilitySettings.preferencesName, MODE_PRIVATE)
            .unregisterOnSharedPreferenceChangeListener(listener)
        super.onStopListening()
    }

    override fun onDestroy() {
        getSharedPreferences(CompatibilitySettings.preferencesName, MODE_PRIVATE)
            .unregisterOnSharedPreferenceChangeListener(listener)
        super.onDestroy()
    }

    override fun onClick() {
        super.onClick()
        val toggle = Runnable {
            CompatibilitySettings.setManualPaused(this, !CompatibilitySettings.read(this).manualPaused)
            updateTile()
        }
        // Do not resume a paused service through a locked screen.
        if (isLocked) unlockAndRun(toggle) else toggle.run()
    }

    private fun updateTile() {
        val paused = CompatibilitySettings.read(this).manualPaused
        qsTile?.apply {
            state = if (paused) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            label = getString(R.string.compatibility_tile_label)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = getString(if (paused) R.string.compatibility_tile_paused else R.string.compatibility_tile_running)
            }
            contentDescription = getString(if (paused) R.string.compatibility_tile_resume else R.string.compatibility_tile_pause)
            updateTile()
        }
    }
}
