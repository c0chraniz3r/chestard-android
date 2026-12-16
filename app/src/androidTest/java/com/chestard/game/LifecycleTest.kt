package com.chestard.game

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import org.junit.*

class LifecycleTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test
    fun backgroundDuringRollAndRecreate() {
        ui.mainClock.autoAdvance = false
        lateinit var vm: GameViewModel
        ui.activityRule.scenario.onActivity { vm = ViewModelProvider(it)[GameViewModel::class.java] }
        ui.waitUntil(10000) { vm.page == Page.Menu }
        ui.runOnIdle { vm.start(Mode.Classic) }
        ui.mainClock.advanceTimeBy(100)
        ui.onNodeWithText("ROLL DIE").performClick()
        ui.mainClock.advanceTimeBy(100)
        val scenario = ui.activityRule.scenario
        scenario.moveToState(Lifecycle.State.CREATED)
        scenario.moveToState(Lifecycle.State.RESUMED)
        scenario.recreate()
        ui.mainClock.advanceTimeBy(200)
        ui.onNodeWithText("Resume").assertExists().performClick()
        ui.mainClock.advanceTimeBy(1800)
        ui.runOnIdle {
            Assert.assertEquals(10, vm.data.active?.score)
            Assert.assertEquals(1, vm.data.active?.rolls)
            Assert.assertEquals(1, vm.data.active?.heights?.sum())
        }
    }
}
