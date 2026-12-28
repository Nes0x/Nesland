package com.sameerasw.essentials.island.plugins.signal

import android.telephony.TelephonyManager
import org.junit.Assert.assertEquals
import org.junit.Test

class SignalDataTypeTest {
    @Test
    fun directReadingTakesPriorityAndUnknownFallsBackToDisplayCallback() {
        assertEquals(TelephonyManager.NETWORK_TYPE_NR,
            resolveDataType(TelephonyManager.NETWORK_TYPE_NR, TelephonyManager.NETWORK_TYPE_LTE))
        assertEquals(TelephonyManager.NETWORK_TYPE_LTE,
            resolveDataType(TelephonyManager.NETWORK_TYPE_UNKNOWN, TelephonyManager.NETWORK_TYPE_LTE))
        assertEquals(TelephonyManager.NETWORK_TYPE_UNKNOWN,
            resolveDataType(TelephonyManager.NETWORK_TYPE_UNKNOWN, TelephonyManager.NETWORK_TYPE_UNKNOWN))
    }
}
