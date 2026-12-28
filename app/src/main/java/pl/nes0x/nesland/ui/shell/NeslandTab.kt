package pl.nes0x.nesland.ui.shell

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import pl.nes0x.nesland.R

/** Top-level tabs of the Nesland shell. Order is the dock order. */
enum class NeslandTab(
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
) {
    ISLAND(R.string.nesland_tab_island, R.drawable.rounded_upcoming_24),
    BUILDER(R.string.nesland_tab_builder, R.drawable.rounded_widgets_24),
    INTEGRATIONS(R.string.nesland_tab_integrations, R.drawable.rounded_hub_24),
    TOOLS(R.string.nesland_tab_tools, R.drawable.rounded_handyman_24),
    SETTINGS(R.string.nesland_tab_settings, R.drawable.rounded_settings_24),
    ;

    companion object {
        const val SAVED_KEY = "nesland_tab"

        fun restore(saved: String?): NeslandTab = entries.firstOrNull { it.name == saved } ?: ISLAND

        fun indexOf(tab: NeslandTab): Int = entries.indexOf(tab)

        fun dockTabs(showTools: Boolean): List<NeslandTab> = entries.filter { it != TOOLS || showTools }

        /** Creator opens a dedicated draft editor with its own step navigation; tap to enter it. */
        internal fun swipeNeighbor(tab: NeslandTab, showTools: Boolean, forward: Boolean): NeslandTab? {
            val tabs = dockTabs(showTools).filterNot { it == BUILDER }
            val index = tabs.indexOf(tab).takeIf { it >= 0 } ?: return null
            return tabs.getOrNull(index + if (forward) 1 else -1)
        }
    }
}
