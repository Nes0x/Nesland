package com.sameerasw.essentials.island.plugins.flashlight

import org.junit.Assert.*
import org.junit.Test

class PrivilegedTorchReaderTest {
    private fun snapshot(enabled: String, available: String = "true", camera: String = "0") =
        """
            SERVICE com.android.systemui/.SystemUIService
              FlashlightControllerImpl:
              FlashlightController state:
                mCameraId=$camera
                mFlashlightEnabled=$enabled
                mTorchAvailable=$available
        """.trimIndent()

    @Test fun onlyConfirmedStateCanBeRead() {
        assertEquals(true, PrivilegedTorchReader.parse(snapshot("true")))
        assertEquals(false, PrivilegedTorchReader.parse(snapshot("false")))
    }

    @Test fun unavailableOrUninitializedStateIsUnknown() {
        assertNull(PrivilegedTorchReader.parse(snapshot("true", "false")))
        assertNull(PrivilegedTorchReader.parse(snapshot("false", camera = "null")))
        assertNull(PrivilegedTorchReader.parse(snapshot("true", camera = "")))
        assertNull(PrivilegedTorchReader.parse(snapshot("maybe")))
        assertNull(PrivilegedTorchReader.parse("mFlashlightEnabled=true\nmTorchAvailable=true"))
        assertNull(PrivilegedTorchReader.parse(snapshot("true").substringBefore("mTorchAvailable")))
    }

    @Test fun unrelatedDumpSectionCannotSupplyMissingConfirmation() {
        val partial = snapshot("true").substringBefore("mTorchAvailable")
        assertNull(PrivilegedTorchReader.parseSnapshot(partial + "Another controller:\n  mTorchAvailable=true"))
    }

    @Test fun ambiguousOrDuplicatedSnapshotIsRejected() {
        assertNull(PrivilegedTorchReader.parse(snapshot("true") + "\n" + snapshot("false")))
        assertNull(PrivilegedTorchReader.parse(snapshot("true") + "\nmFlashlightEnabled=false"))
    }
}
