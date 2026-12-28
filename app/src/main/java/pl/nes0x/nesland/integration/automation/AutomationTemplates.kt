package pl.nes0x.nesland.integration.automation

import androidx.annotation.StringRes
import pl.nes0x.nesland.R

/** Setup guide for the shared Locale/Tasker plugin used by automation apps. */
data class AutomationTemplate(
    @StringRes val titleRes: Int,
    @StringRes val summaryRes: Int,
    val stepResources: List<Int>,
)

object AutomationTemplates {
    val all: List<AutomationTemplate> = listOf(
        AutomationTemplate(
            titleRes = R.string.guide_title,
            summaryRes = R.string.guide_summary,
            stepResources = listOf(
                R.string.guide_connect,
                R.string.guide_show,
                R.string.guide_query,
                R.string.guide_event,
                R.string.guide_activity,
                R.string.guide_variables,
                R.string.guide_app,
                R.string.guide_access,
                R.string.guide_key,
            ),
        ),
    )
}
