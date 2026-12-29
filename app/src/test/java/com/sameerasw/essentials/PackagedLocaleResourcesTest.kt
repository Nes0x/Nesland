package com.sameerasw.essentials

import android.app.Application
import android.content.res.Configuration
import com.sameerasw.essentials.utils.LanguageUtils
import java.util.Locale
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import pl.nes0x.islandkit.cards.ui.R as KitR
import pl.nes0x.nesland.R

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class PackagedLocaleResourcesTest {
    @Test
    fun regionalLanguagesResolveAppAndEditorText() {
        val app = RuntimeEnvironment.getApplication()
        fun localized(tag: String) = app.createConfigurationContext(
            Configuration(app.resources.configuration).apply { setLocale(Locale.forLanguageTag(tag)) }
        )
        val english = localized("en")
        for (language in LanguageUtils.languages.filter { '-' in it.code }) {
            val context = localized(language.code)
            for (id in listOf(R.string.welcome_nesland_title, KitR.string.builder_step_content)) {
                assertNotEquals(language.code, english.getString(id), context.getString(id))
            }
        }
        assertNotEquals(
            localized("pt-BR").getString(KitR.string.builder_preview),
            localized("pt-PT").getString(KitR.string.builder_preview),
        )
    }
}
