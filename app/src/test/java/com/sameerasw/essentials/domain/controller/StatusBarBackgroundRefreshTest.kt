package com.sameerasw.essentials.domain.controller

import com.sameerasw.essentials.services.handlers.StatusBarBlacklistRefresh
import org.junit.Assert.assertEquals
import org.junit.Test

class StatusBarBackgroundRefreshTest {
    @Test fun equivalentNetworkEventsSkipReconciliationButWakeForcesIt() {
        val refresh = StatusBarBlacklistRefresh()
        var writes = 0
        val reconcile = { writes++; true }
        val desired = setOf("wifi", "mobile")

        refresh.reconcile(desired, force = false, apply = reconcile)
        refresh.reconcile(setOf("mobile", "wifi"), force = false, apply = reconcile)
        assertEquals(1, writes)

        refresh.reconcile(desired, force = true, apply = reconcile)
        assertEquals(2, writes)

        refresh.reconcile(setOf("wifi"), force = false, apply = reconcile)
        assertEquals(3, writes)
    }

    @Test fun aFailedOrUnverifiedUpdateIsNotCached() {
        val refresh = StatusBarBlacklistRefresh()
        var attempts = 0
        val desired = emptySet<String>()
        refresh.reconcile(desired, force = false) { attempts++; false }
        refresh.reconcile(desired, force = false) { attempts++; true }
        refresh.reconcile(desired, force = false) { attempts++; true }
        assertEquals(2, attempts)

        refresh.reconcile(desired, force = true) { attempts++; false }
        refresh.reconcile(desired, force = false) { attempts++; true }
        assertEquals(4, attempts)
    }
}
