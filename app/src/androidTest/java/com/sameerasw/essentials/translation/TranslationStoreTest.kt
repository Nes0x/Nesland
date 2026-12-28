package com.sameerasw.essentials.translation

import pl.nes0x.taskerislandintegration.translation.TranslationStore
import pl.nes0x.islandkit.cards.ui.R as KitR
import android.content.res.Configuration
import android.os.LocaleList
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import pl.nes0x.nesland.R
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class TranslationStoreTest {
    @Test fun exactResourceOverrideIsLanguageSpecificAndVisibilityIsIndependent() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            val context = instrumentation.targetContext
            val store = TranslationStore.get(context)
            val en = context.createConfigurationContext(Configuration(context.resources.configuration).apply {
                setLocales(LocaleList(Locale.ENGLISH))
            })
            val id = KitR.string.local_translation_title
            val original = store.bundled(en, id, "en")
            val previousEdit = store.editedValue(en, id, "en")
            val previousVisibility = store.showOverrides
            val previousEditing = store.editing
            try {
                assertEquals("local_translation_title", store.resourceKey(en, id))
                assertNull(store.resourceKey(en, android.R.string.cancel))
                store.setEditingEnabled(false)
                store.setOverridesVisible(true)
                assertTrue(store.save(en, id, "en", "Custom test text"))
                assertEquals("Custom test text", store.resolve(en, id))
                assertFalse(store.editing)
                assertNotEquals("Custom test text", store.resolve(en, KitR.string.local_translation_edit))
                store.setOverridesVisible(false)
                assertEquals(original, store.resolve(en, id))
                assertEquals("Custom test text", store.editedValue(en, id, "en"))
                store.setOverridesVisible(true)
                assertTrue(store.exportXml("en").contains("local_translation_title"))
                store.reset(en, id, "en")
                assertEquals(original, store.resolve(en, id))
            } finally {
                if (previousEdit == null) store.reset(en, id, "en") else store.save(en, id, "en", previousEdit)
                store.setOverridesVisible(previousVisibility)
                store.setEditingEnabled(previousEditing)
            }
        }
    }
}
