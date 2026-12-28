package pl.nes0x.nesland.integration.preview

import android.content.Context
import pl.nes0x.nesland.integration.host.IslandEvents
import pl.nes0x.nesland.integration.tasker.NeslandTaskerProtocol

/** Send exactly the canonical event, never a command or a change to the actual stored Island. */
internal fun dispatchPreviewEvent(context: Context, event: PreviewEvent) {
    IslandEvents.log("preview event ${event.kind}:${event.key} ${event.gesture}")
    IslandEvents.broadcast(context, event)
    NeslandTaskerProtocol.emit(context, event)
}
