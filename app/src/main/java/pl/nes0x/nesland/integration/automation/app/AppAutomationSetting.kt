package pl.nes0x.nesland.integration.automation.app

import android.content.Context
import androidx.annotation.StringRes
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.configshare.SharedSettingSchema
import com.sameerasw.essentials.domain.configshare.SharedSettingSpec
import pl.nes0x.nesland.R

/** Repository-only access for a separately allowlisted, isolated preview configuration. */
class PreviewSettingAccess internal constructor(
    private val reader: (SettingsRepository) -> String,
    private val writer: (SettingsRepository, String) -> Unit,
) {
    internal fun read(repository: SettingsRepository): String {
        check(repository.isPreview)
        return reader(repository)
    }

    internal fun write(repository: SettingsRepository, value: String) {
        check(repository.isPreview)
        if (reader(repository) != value) writer(repository, value)
    }
}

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
    internal val previewAccess: PreviewSettingAccess? = null,
) {
    val canWrite: Boolean get() = writer != null

    fun normalize(raw: String): String = type.normalize(raw)

    fun read(context: Context): String = reader(context)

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
    private fun repositorySetting(
        id: String,
        label: Int,
        keys: Set<String>,
        type: AppAutomationValue,
        read: (SettingsRepository) -> String,
        write: (SettingsRepository, String) -> Unit,
        available: (Context, String) -> Boolean = { _, _ -> true },
    ) = AppAutomationSetting(
        id, label, groupRes, keys, type,
        reader = { read(SettingsRepository(it)) },
        writer = { context, raw -> write(SettingsRepository(context), raw) },
        available = available,
        previewAccess = PreviewSettingAccess(read, write),
    )

    fun toggle(
        key: String, @StringRes label: Int,
        get: (SettingsRepository) -> Boolean, set: (SettingsRepository, Boolean) -> Unit,
        dependencies: Set<String> = emptySet(),
        canEnable: (Context) -> Boolean = { true },
        canDisable: (Context) -> Boolean = { true },
        id: String = key,
    ) = repositorySetting(id, label, setOf(key) + dependencies, AppAutomationValue.Bool,
        { get(it).toString() }, { repo, raw -> set(repo, raw.toBooleanStrict()) },
        available = { context, raw -> if (raw == "true") canEnable(context) else canDisable(context) })

    fun integer(key: String, @StringRes label: Int, get: (SettingsRepository) -> Int, set: (SettingsRepository, Int) -> Unit) =
        (SharedSettingSchema.specOf(key) as SharedSettingSpec.IntRange).let { spec ->
            repositorySetting(key, label, setOf(key), AppAutomationValue.IntRange(spec.min, spec.max),
                { get(it).toString() }, { repo, raw -> set(repo, raw.toInt()) })
        }

    fun long(key: String, @StringRes label: Int, get: (SettingsRepository) -> Long, set: (SettingsRepository, Long) -> Unit) =
        (SharedSettingSchema.specOf(key) as SharedSettingSpec.LongRange).let { spec ->
            repositorySetting(key, label, setOf(key), AppAutomationValue.LongRange(spec.min, spec.max),
                { get(it).toString() }, { repo, raw -> set(repo, raw.toLong()) })
        }

    fun float(key: String, @StringRes label: Int, get: (SettingsRepository) -> Float, set: (SettingsRepository, Float) -> Unit) =
        (SharedSettingSchema.specOf(key) as SharedSettingSpec.FloatRange).let { spec ->
            repositorySetting(key, label, setOf(key), AppAutomationValue.FloatRange(spec.min, spec.max, spec.zeroIsAuto),
                { get(it).toString() }, { repo, raw -> set(repo, raw.toFloat()) })
        }

    fun choice(
        key: String, @StringRes label: Int,
        get: (SettingsRepository) -> String, set: (SettingsRepository, String) -> Unit,
        options: List<AppAutomationChoice>,
        dependencies: Set<String> = emptySet(),
    ) = repositorySetting(key, label, setOf(key) + dependencies, AppAutomationValue.Choice(options), get, set)
}
