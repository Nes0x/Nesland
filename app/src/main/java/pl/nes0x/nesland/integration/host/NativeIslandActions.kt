package pl.nes0x.nesland.integration.host

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.sameerasw.essentials.domain.registry.islandSourceLabels
import com.sameerasw.essentials.island.model.IslandPresentationAction
import com.sameerasw.essentials.island.model.IslandPresentationCommand
import com.sameerasw.essentials.island.model.IslandPresentationResult
import com.sameerasw.essentials.island.model.IslandPresentationSources
import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.nesland.R

/** Host-only capability catalog and explicit native command wire. Old CardCommand inputs never enter it. */
internal object NativeIslandActions {
    const val SOURCE_FIELD = "native_source"
    const val PEEK_FIELD = "peek_ms"
    val targets = IslandPresentationSources.builtIn.filter { it in islandSourceLabels }.sorted()

    fun action(input: IslandConfiguration): IslandPresentationAction? =
        IslandPresentationAction.fromWire(input[CardCommand.FIELD])

    @StringRes
    fun label(action: IslandPresentationAction): Int = when (action) {
        IslandPresentationAction.HIDE -> R.string.island_native_hide
        IslandPresentationAction.RESTORE -> R.string.island_native_restore
        IslandPresentationAction.EXPAND -> R.string.island_native_expand
        IslandPresentationAction.COLLAPSE -> R.string.island_native_collapse
        IslandPresentationAction.PEEK -> R.string.island_native_peek
    }

    @DrawableRes
    fun icon(action: IslandPresentationAction): Int = when (action) {
        IslandPresentationAction.HIDE -> R.drawable.rounded_visibility_off_24
        IslandPresentationAction.RESTORE -> R.drawable.rounded_visibility_24
        IslandPresentationAction.EXPAND -> R.drawable.rounded_keyboard_arrow_down_24
        IslandPresentationAction.COLLAPSE -> R.drawable.rounded_keyboard_arrow_up_24
        IslandPresentationAction.PEEK -> R.drawable.rounded_timer_24
    }

    @StringRes
    fun sourceLabel(target: String): Int? = when (target) {
        IslandPresentationSources.ALL_BUILT_IN -> R.string.island_native_all_builtin
        IslandPresentationSources.ALL_ELEMENTS -> R.string.island_native_all_elements
        else -> islandSourceLabels[target]?.title
    }

    @DrawableRes
    fun sourceIcon(target: String): Int = islandSourceLabels[target]?.icon ?: R.drawable.rounded_widgets_24

    /** No action or source default at the wire boundary; never reinterpret an old/wildcard command. */
    fun parse(input: IslandConfiguration): IslandPresentationCommand? {
        val action = action(input) ?: return null
        val target = input[SOURCE_FIELD] ?: return null
        if (!IslandPresentationSources.supports(target, action)) return null
        if (input.keys.any { it !in setOf(CardCommand.FIELD, SOURCE_FIELD, PEEK_FIELD, "token") }) return null
        val duration = IslandPresentationCommand.parsePeekMs(input[PEEK_FIELD]) ?: return null
        return IslandPresentationCommand(action, target, duration)
    }

    fun configuration(command: IslandPresentationCommand): IslandConfiguration =
        buildMap {
            put(CardCommand.FIELD, command.action.wire)
            put(SOURCE_FIELD, command.target)
            if (command.action == IslandPresentationAction.PEEK) put(PEEK_FIELD, command.peekMs.toString())
        }

    fun execute(context: Context, input: IslandConfiguration): IslandCommandResult {
        val command = requireNotNull(parse(input)) { context.getString(R.string.island_tasker_err_configuration) }
        val host = IslandApiRuntime.host ?: return IslandCommandResult(IslandDelivery.BLOCKED)
        val result = host.presentationCommand(command)
        return IslandCommandResult(when (result) {
            IslandPresentationResult.APPLIED -> IslandDelivery.SENT
            IslandPresentationResult.MISSING -> IslandDelivery.MISSING
            IslandPresentationResult.BLOCKED -> IslandDelivery.BLOCKED
            IslandPresentationResult.NO_VIEW -> IslandDelivery.NO_VIEW
            IslandPresentationResult.NO_LINE -> IslandDelivery.NO_LINE
        })
    }
}
