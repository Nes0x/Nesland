package com.sameerasw.essentials.island.plugins.alarm

import com.sameerasw.essentials.island.plugins.alarm.ClockPendingIntentOwners.Profile
import org.junit.Assert.*
import org.junit.Test

class ClockPendingIntentOwnersTest {
    private val clock = "com.google.android.deskclock"
    private val ownUid = 10234
    private val workUid = 1010234
    private val ownShow = "PendingIntentRecord{abc $clock startActivity}"
    private val ownOperation = "PendingIntentRecord{def $clock broadcastIntent}"
    private val workShow = "PendingIntentRecord{abc1 $clock startActivity}"
    private val workOperation = "PendingIntentRecord{def1 $clock broadcastIntent}"
    private fun dump(vararg rows: Pair<String, Int>): String = buildString {
        appendLine("ACTIVITY MANAGER PENDING INTENTS (dumpsys activity intents)")
        appendLine("  * $clock: ${rows.size} items")
        rows.forEachIndexed { index, (record, uid) ->
            appendLine("    #$index: $record")
            appendLine("      uid=$uid packageName=$clock featureId=null type=startActivity flags=0x4000000")
            appendLine("      requestIntent=Intent { act=android.intent.action.MAIN }")
        }
        appendLine("  * UID: $ownUid total: 3")
        appendLine("  * UID: $workUid total: 3")
    }

    private fun candidate(show: String, operation: String?) = PendingClockAlarm.Candidate(
        PendingClockAlarm.ClockAlarm(123456L, clock), show, operation,
    )

    @Test fun distinguishesSameClockInstalledInTwoProfiles() {
        val owners = requireNotNull(ClockPendingIntentOwners.parse(dump(
            ownShow to ownUid, ownOperation to ownUid, workShow to workUid, workOperation to workUid,
        ), clock))
        assertEquals(Profile.Current, ClockPendingIntentOwners.profile(candidate(ownShow, ownOperation), owners, ownUid))
        assertEquals(Profile.Other, ClockPendingIntentOwners.profile(candidate(workShow, workOperation), owners, ownUid))
        // In the work profile, only that profile's own creator is eligible.
        assertEquals(Profile.Current, ClockPendingIntentOwners.profile(candidate(workShow, workOperation), owners, workUid))
        assertEquals(Profile.Other, ClockPendingIntentOwners.profile(candidate(ownShow, ownOperation), owners, workUid))
    }

    @Test fun cannotInferOwnerFromPackageNameOrOnePendingIntent() {
        val owners = requireNotNull(ClockPendingIntentOwners.parse(dump(ownShow to ownUid), clock))
        assertEquals(Profile.Unverified, ClockPendingIntentOwners.profile(candidate(ownShow, ownOperation), owners, ownUid))
        assertEquals(Profile.Unverified, ClockPendingIntentOwners.profile(candidate(ownShow, null), owners, ownUid))
        assertEquals(Profile.Unverified, ClockPendingIntentOwners.profile(candidate(workShow, workOperation), owners, ownUid))
    }

    @Test fun rejectsConflictingCreatorUids() {
        val owners = requireNotNull(ClockPendingIntentOwners.parse(dump(ownShow to ownUid, ownOperation to workUid), clock))
        assertEquals(Profile.Unverified, ClockPendingIntentOwners.profile(candidate(ownShow, ownOperation), owners, ownUid))
    }

    @Test fun rejectsDuplicateIdentityAndTruncatedListing() {
        assertNull(ClockPendingIntentOwners.parse(dump(ownShow to ownUid, ownShow to workUid), clock))
        val data = dump(ownShow to ownUid, ownOperation to ownUid)
        assertNull(ClockPendingIntentOwners.parse(data.replace("2 items", "3 items"), clock))
        assertNull(ClockPendingIntentOwners.parse(data.replace("uid=$ownUid", "uid=invalid"), clock))
        assertNull(ClockPendingIntentOwners.parse(data.replace("packageName=$clock", "packageName=other.app"), clock))
        assertNull(ClockPendingIntentOwners.parse(data.replace("    #1:", "    #0:"), clock))
    }

    @Test fun rejectsHashMatchWithDifferentRecordType() {
        val owners = requireNotNull(ClockPendingIntentOwners.parse(dump(ownShow to ownUid, ownOperation to ownUid), clock))
        val differentType = ownShow.replace("startActivity", "startService")
        assertEquals(Profile.Unverified, ClockPendingIntentOwners.profile(candidate(differentType, ownOperation), owners, ownUid))
    }

    @Test fun contradictoryOwnerLinesCannotVerifyAProfile() {
        val data = dump(ownShow to ownUid, ownOperation to ownUid)
        val first = data.lines().first { it.contains("uid=") }
        val extra = first.replace("uid=$ownUid", "uid=$workUid")
        assertNull(ClockPendingIntentOwners.parse(data.replaceFirst(first, "$first\n$extra"), clock))
    }
}
