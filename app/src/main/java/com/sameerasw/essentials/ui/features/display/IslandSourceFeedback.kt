package com.sameerasw.essentials.ui.features.display

/** An untouched default is not an explicit activation request. */
internal object IslandSourceFeedback {
    fun showIssue(requested: Boolean, attempted: Boolean, savedExplicitly: Boolean): Boolean =
        attempted || (requested && savedExplicitly)
}
