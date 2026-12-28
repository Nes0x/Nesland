package com.sameerasw.essentials.translation

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import pl.nes0x.taskerislandintegration.translation.translatedStringResource as kitStringResource

/** Keep the existing resource entry point for Nesland screens outside the shared Builder. */
@Composable
fun translatedStringResource(@StringRes id: Int, vararg formatArgs: Any): String =
    kitStringResource(id, *formatArgs)
