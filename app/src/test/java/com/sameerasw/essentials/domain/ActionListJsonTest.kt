package com.sameerasw.essentials.domain

import com.sameerasw.essentials.domain.diy.Action
import com.sameerasw.essentials.domain.diy.ActionGsonAdapter
import org.junit.Assert.assertEquals
import org.junit.Test

class ActionListJsonTest {
    @Test
    fun listRoundTripKeepsOrderAndDuplicates() {
        val actions = listOf(Action.ToggleFlashlight, Action.ToggleFlashlight)
        assertEquals(actions, ActionGsonAdapter.listFromJson(ActionGsonAdapter.listToJson(actions)))
    }

    @Test
    fun unknownEntriesAreSkipped() {
        val json = """[{"type":"RemovedAction"},{"type":"ToggleFlashlight"}]"""
        assertEquals(listOf(Action.ToggleFlashlight), ActionGsonAdapter.listFromJson(json))
    }

    @Test
    fun invalidJsonGivesEmptyList() {
        assertEquals(emptyList<Action>(), ActionGsonAdapter.listFromJson("not json"))
    }

    @Test
    fun circleToSearchRoundTrip() {
        val actions = listOf(Action.CircleToSearch(method = Action.CircleToSearchMethod.SHIZUKU))
        assertEquals(actions, ActionGsonAdapter.listFromJson(ActionGsonAdapter.listToJson(actions)))
    }

    @Test
    fun openAppMissingFieldsLoadEmpty() {
        val singleAction = ActionGsonAdapter.fromJson("""{"type":"OpenApp"}""")
        assertEquals(Action.OpenApp(packageName = ""), singleAction)

        val json = """[{"type":"OpenApp","label":"Hi"}]"""
        val expected = listOf(Action.OpenApp(packageName = ""))
        assertEquals(expected, ActionGsonAdapter.listFromJson(json))
    }
}
