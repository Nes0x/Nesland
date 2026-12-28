package pl.nes0x.nesland.integration.tasker

/** A query queued before a compatibility pause cannot retrieve a pre-pause event on resume. */
internal fun compatibilityEventNonce(epoch: Long, nonce: String): String = "$epoch:$nonce"

internal fun currentCompatibilityNonce(epoch: Long, scopedNonce: String): String? =
    scopedNonce.takeIf { it.startsWith("$epoch:") }?.substringAfter(':')?.takeIf(String::isNotEmpty)