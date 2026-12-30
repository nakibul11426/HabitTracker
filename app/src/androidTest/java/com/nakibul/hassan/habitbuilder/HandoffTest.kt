package com.nakibul.hassan.habitbuilder

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nakibul.hassan.habitbuilder.ui.component.Handoff
import com.nakibul.hassan.habitbuilder.ui.component.ScreenSkeleton
import com.nakibul.hassan.habitbuilder.ui.theme.HabitBuilderTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HandoffTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    private var value by mutableStateOf<String?>(null)

    private fun show() {
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread {
            rule.activity.setContent {
                HabitBuilderTheme(darkTheme = false) { Handoff(value, { ScreenSkeleton(PaddingValues(24.dp), strip = true) }) { Text(it) } }
            }
        }
        rule.mainClock.advanceTimeByFrame()
    }

    private fun loading(count: Int) = rule.onAllNodesWithContentDescription("Loading").assertCountEquals(count)

    @Test fun quickLoadNeverShowsTheSkeleton() {
        show()
        rule.mainClock.advanceTimeBy(60)
        value = "Habits"
        repeat(30) { rule.mainClock.advanceTimeByFrame(); loading(0) }
        rule.onAllNodesWithText("Habits").assertCountEquals(1)
    }

    @Test fun slowLoadShowsTheSkeletonAndThenHandsOver() {
        show()
        rule.mainClock.advanceTimeBy(400)
        loading(1)
        value = "Habits"
        rule.mainClock.advanceTimeBy(800)
        loading(0)
        rule.onAllNodesWithText("Habits").assertCountEquals(1)
    }
}
