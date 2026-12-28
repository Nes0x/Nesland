package pl.nes0x.nesland.ui.design

import androidx.compose.runtime.Composable
import androidx.compose.material3.Text
import com.sameerasw.essentials.translation.TranslatableText
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import pl.nes0x.nesland.R
import com.sameerasw.essentials.ui.core.cards.MessageSeverity
import pl.nes0x.taskerislandintegration.design.HostDialogRequest

/** All native consumers render shared Kit modals through the same app-level dialog surface. */
internal val NativeKitDialogRenderer: @Composable (HostDialogRequest) -> Unit = { request ->
    NeslandDialog(
        onDismissRequest = request.onDismissRequest,
        title = if (request.informational) {
            { TranslatableText(stringResId = R.string.message_information_title) }
        } else request.title,
        confirmButton = request.confirmButton,
        text = request.text,
        dismissButton = request.dismissButton,
        severity = if (request.informational) MessageSeverity.Information else null,
        scrollContent = !request.contentOwnsScroll,
    )
}
