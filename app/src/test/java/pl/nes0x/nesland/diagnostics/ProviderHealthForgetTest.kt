package pl.nes0x.nesland.diagnostics

import android.app.Application
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.remote.ProviderTrustStore
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ProviderHealthForgetTest {
    @Test fun forgetRemovesOnlyTheReviewedLocalApprovalAndRejectsReplacement() {
        val context = RuntimeEnvironment.getApplication()
        val settings = SettingsRepository(context)
        val trust = ProviderTrustStore(settings)
        val key = SettingsRepository.KEY_ISLAND_PROVIDERS
        settings.putString(key, """{"example.missing":"old","example.other":"other"}""")
        val problem = ProviderHealth.read(context, trust).first { it.packageName == "example.missing" }
        assertEquals(ProviderProblemReason.Unavailable, problem.reason)

        settings.putString(key, """{"example.missing":"replacement","example.other":"other"}""")
        assertFalse(ProviderHealth.forget(context, problem))
        assertEquals(mapOf("example.missing" to "replacement", "example.other" to "other"), trust.trusted())

        val current = ProviderHealth.read(context, trust).first { it.packageName == "example.missing" }
        assertTrue(ProviderHealth.forget(context, current))
        assertEquals(mapOf("example.other" to "other"), trust.trusted())
        assertFalse(ProviderHealth.forget(context, current))
    }
}
