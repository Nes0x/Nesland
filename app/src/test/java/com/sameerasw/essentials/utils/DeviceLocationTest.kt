package com.sameerasw.essentials.utils

import android.Manifest
import android.app.Application
import android.location.LocationManager
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class DeviceLocationTest {
    @Test
    fun balancedProvidersPrecedeGps() {
        assertEquals(
            listOf("fused", LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER),
            DeviceLocation.providerOrder(
                setOf("fused", "network", "gps", "passive"), fine = true, coarse = true,
            ),
        )
    }

    @Test
    fun approximatePermissionCannotRequestGps() {
        assertEquals(
            listOf("fused", LocationManager.NETWORK_PROVIDER),
            DeviceLocation.providerOrder(
                setOf("fused", "network", "gps"), fine = false, coarse = true,
            ),
        )
    }

    @Test
    fun gpsOnlyDeviceDoesNotNeedPlayServices() {
        assertEquals(
            listOf(LocationManager.GPS_PROVIDER),
            DeviceLocation.providerOrder(setOf("gps"), fine = true, coarse = false),
        )
    }

    @Test
    fun noPermissionOrNoEnabledProvidersReturnsEmpty() {
        assertEquals(emptyList<String>(), DeviceLocation.providerOrder(setOf("gps"), false, false))
        assertEquals(emptyList<String>(), DeviceLocation.providerOrder(emptySet(), true, true))
        assertEquals(emptyList<String>(), DeviceLocation.providerOrder(setOf("passive"), true, true))
    }

    @Test
    fun currentFixWithRevokedPermissionReturnsNull() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).denyPermissions(
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION,
        )
        assertNull(DeviceLocation.current(app))
    }

}
