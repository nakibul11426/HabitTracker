package com.nakibul.hassan.habitbuilder

import android.view.KeyEvent
import androidx.test.platform.app.InstrumentationRegistry
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The main journey a person takes, on the real app. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class JourneyTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun on(m: SemanticsMatcher) = rule.run {
        waitUntilAtLeastOneExists(m, 10_000)
        onAllNodes(m)[0]
    }

    private fun tap(text: String) { on(hasText(text)).performClick() }
    private fun tapIcon(label: String) { on(hasContentDescription(label)).performClick() }
    private fun see(text: String) = rule.waitUntilAtLeastOneExists(hasText(text), 10_000)
    private fun gone(text: String) = rule.waitUntilDoesNotExist(hasText(text), 10_000)

    /** A short press does nothing. Holding for long enough confirms. */
    private fun hold(label: String, title: String) {
        val button = on(hasContentDescription(label))
        rule.mainClock.autoAdvance = false
        button.performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(400)
        button.performTouchInput { up() }
        rule.mainClock.advanceTimeBy(1_500)
        rule.mainClock.autoAdvance = true
        see(title)
        button.performTouchInput { down(center) }
        gone(title)
    }

    /** The party comes once a day, so it depends on what was tested before. */
    private fun closeParty() {
        val shown = runCatching { rule.waitUntilAtLeastOneExists(hasText("Nice!"), 3_000) }.isSuccess
        if (shown) tap("Nice!")
    }

    @Test fun addCheckInUndoEditPauseAndDelete() {
        rule.waitUntil(10_000) {
            rule.onAllNodes(hasText("Skip") or hasText("Today")).fetchSemanticsNodes().isNotEmpty()
        }
        if (rule.onAllNodes(hasText("Skip")).fetchSemanticsNodes().isNotEmpty()) {
            see("Hi, I’m Pip!")
            tap("Next")
            see("Keep a habit, and I grow")
            tap("Next")
            see("Pick one to start")
            tap("Walk")
            tap("Start with Walk")
            // The habit picked with Pip is there.
            tapIcon("Walk done")
            see("All done today!")
            tap("Nice!")
            see("1 of 1 done")
        }
        tapIcon("Settings")
        tap("Delete all data")
        hold("Hold to delete all", "Delete all data?")
        tapIcon("Today")

        // A habit from the list.
        tapIcon("Add habit")
        see("Choose a habit")
        on(hasScrollToNodeAction()).performScrollToNode(hasText("Study"))
        on(hasScrollToNodeAction()).performScrollToNode(hasText("Create your own"))
        tapIcon("Search habits")
        on(hasSetTextAction()).performTextReplacement("zumba")
        see("Create “zumba”")
        on(hasSetTextAction()).performTextReplacement("read")
        gone("Study")
        tap("Reading")
        see("20 minutes")
        tap("Save habit")
        see("0 of 1 done")
        tapIcon("Reading done")
        closeParty()
        see("1 of 1 done")
        tap("Undo")
        see("0 of 1 done")
        tapIcon("Reading done")
        see("1 of 1 done")

        // Own habit. Saving needs a name.
        tapIcon("Add habit")
        tap("Create your own")
        see("Add Habit")
        on(hasText("Save habit")).assertIsNotEnabled()
        on(hasSetTextAction()).performTextReplacement("Stretch")
        tap("Save habit")
        see("1 of 2 done")

        // In the calendar only today can be tapped.
        tap("Reading")
        see("Current streak")
        rule.onAllNodes(hasContentDescription(", today, done", substring = true) and hasClickAction()).assertCountEquals(1)
        rule.onAllNodes(hasContentDescription(", not due", substring = true) and hasClickAction()).assertCountEquals(0)
        tapIcon("Today")

        // Rename from Progress. History stays.
        tap("Reading")
        see("Current streak")
        see("100%")
        tapIcon("Options for Reading")
        tap("Edit habit")
        see("Edit Habit")
        on(hasSetTextAction()).performTextReplacement("Read a book")
        tap("Save habit")
        see("Read a book")
        see("100%")

        // Skip today is offered only while the habit is still open.
        tapIcon("Options for Read a book")
        gone("Skip today")
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        tap("Stretch")
        tapIcon("Options for Stretch")
        tap("Skip today")
        see("Stretch skipped today")
        tap("Undo")
        tap("Read a book")

        // Pause, resume, archive with undo, delete.
        tapIcon("Options for Read a book")
        tap("Pause")
        see("Paused. Your streak is safe.")
        tap("Resume")
        gone("Paused. Your streak is safe.")
        tapIcon("Options for Read a book")
        tap("Archive")
        gone("Read a book")
        tap("Undo")
        see("Read a book")
        tap("Read a book")
        tapIcon("Options for Read a book")
        on(hasText("Delete")).performScrollTo().performClick()
        see("Delete Read a book?")
        // Screen readers use a normal double tap.
        on(hasContentDescription("Hold to delete")).performSemanticsAction(SemanticsActions.OnClick)
        gone("Read a book")
        see("Stretch")
    }
}
