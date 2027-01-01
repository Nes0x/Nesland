package pl.nes0x.nesland.integration.automation.app

import android.content.Context
import androidx.annotation.StringRes
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.configshare.SharedSettingSchema
import com.sameerasw.essentials.domain.configshare.SharedSettingSpec
import pl.nes0x.nesland.R

/** One explicitly exposed preference, never a generic path to SharedPreferences. */
class AppAutomationSetting(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val groupRes: Int,
    val preferenceKeys: Set<String>,
    val type: AppAutomationValue,
    private val reader: (Context) -> String,
    private val writer: ((Context, String) -> Unit)?,
    private val available: (Context, String) -> Boolean = { _, _ -> true },
) {
    val canWrite: Boolean get() = writer != null

    fun normalize(raw: String): String = type.normalize(raw)

    fun read(context: Context): String = reader(context)

    /** Validate a proposed value without writing settings or invoking the automation API. */
    internal fun permits(context: Context, canonical: String): Boolean = canWrite && available(context, canonical)

    fun write(context: Context, raw: String): String {
        val canonical = try {
            normalize(raw)
        } catch (_: IllegalArgumentException) {
            throw IllegalArgumentException(context.getString(R.string.app_automation_catalog_invalid))
        }
        val update = requireNotNull(writer) { context.getString(R.string.app_automation_catalog_read_only) }
        require(available(context, canonical)) { context.getString(R.string.app_automation_catalog_unavailable) }
        if (read(context) != canonical) update(context, canonical)
        val actual = read(context)
        require(actual == canonical) { context.getString(R.string.app_automation_catalog_unavailable) }
        return actual
    }
}

/** Registry construction helpers keep typed repository accessors and range schema together. */
internal class AutomationGroup(@StringRes private val groupRes: Int) {
    fun toggle(
        key: String, @StringRes label: Int,
        get: (SettingsRepository) -> Boolean, set: (SettingsRepository, Boolean) -> Unit,
        dependencies: Set<String> = emptySet(),
        canEnable: (Context) -> Boolean = { true },
        canDisable: (Context) -> Boolean = { true },
        id: String = key,
    ) = AppAutomationSetting(id, label, groupRes, setOf(key) + dependencies, AppAutomationValue.Bool,
        reader = { get(SettingsRepository(it)).toString() },
        writer = { context, raw -> set(SettingsRepository(context), raw.toBooleanStrict()) },
        available = { context, raw -> if (raw == "true") canEnable(context) else canDisable(context) },
    )

    fun integer(key: String, @StringRes label: Int, get: (SettingsRepository) -> Int, set: (SettingsRepository, Int) -> Unit) =
        (SharedSettingSchema.specOf(key) as SharedSettingSpec.IntRange).let { spec ->
            AppAutomationSetting(key, label, groupRes, setOf(key), AppAutomationValue.IntRange(spec.min, spec.max),
                { get(SettingsRepository(it)).toString() }, { context, raw -> set(SettingsRepository(context), raw.toInt()) })
        }

    fun long(key: String, @StringRes label: Int, get: (SettingsRepository) -> Long, set: (SettingsRepository, Long) -> Unit) =
        (SharedSettingSchema.specOf(key) as SharedSettingSpec.LongRange).let { spec ->
            AppAutomationSetting(key, label, groupRes, setOf(key), AppAutomationValue.LongRange(spec.min, spec.max),
                { get(SettingsRepository(it)).toString() }, { context, raw -> set(SettingsRepository(context), raw.toLong()) })
        }

    fun float(key: String, @StringRes label: Int, get: (SettingsRepository) -> Float, set: (SettingsRepository, Float) -> Unit) =
        (SharedSettingSchema.specOf(key) as SharedSettingSpec.FloatRange).let { spec ->
            AppAutomationSetting(key, label, groupRes, setOf(key), AppAutomationValue.FloatRange(spec.min, spec.max, spec.zeroIsAuto),
                { get(SettingsRepository(it)).toString() }, { context, raw -> set(SettingsRepository(context), raw.toFloat()) })
        }

    fun choice(
        key: String, @StringRes label: Int,
        get: (SettingsRepository) -> String, set: (SettingsRepository, String) -> Unit,
        options: List<AppAutomationChoice>,
        dependencies: Set<String> = emptySet(),
    ) = AppAutomationSetting(key, label, groupRes, setOf(key) + dependencies, AppAutomationValue.Choice(options),
        { get(SettingsRepository(it)) }, { context, raw -> set(SettingsRepository(context), raw) })
}
