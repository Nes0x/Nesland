package pl.nes0x.nesland.integration.builder

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalView
import com.sameerasw.essentials.ui.navigation.PredictiveBackAction
import com.sameerasw.essentials.utils.HapticUtil
import pl.nes0x.taskerislandintegration.builder.BuilderOrderRequest
import pl.nes0x.taskerislandintegration.builder.SharedBuilderOrderEditor

@Composable
internal fun BuilderOrderEditor(request: BuilderOrderRequest): Boolean {
    val view = LocalView.current
    return SharedBuilderOrderEditor(
        request,
        onHaptic = { HapticUtil.performVirtualKeyHaptic(view) },
        backHandler = { enabled, cancel -> PredictiveBackAction(enabled = enabled) { cancel() } },
    )
}
