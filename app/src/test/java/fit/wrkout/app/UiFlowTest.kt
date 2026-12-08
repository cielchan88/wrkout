package fit.wrkout.app

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Drives the real app through onboarding → plan → a workout set → each tab, saving screenshots. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
open class UiFlowTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    /** Screenshot subfolder for this device configuration. */
    protected open val variant: String get() = ""

    private val outDir by lazy { File(System.getProperty("screenshotDir") ?: "build/screenshots", variant).apply { mkdirs() } }

    private fun shot(name: String) {
        rule.waitForIdle()
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(android.graphics.Canvas(bmp)) }
        File(outDir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun fullFlow() {
        shot("01_onboarding_goal")
        rule.onNodeWithText("Get stronger").performClick()
        rule.onNodeWithText("Continue").performClick()
        rule.onNodeWithText("Intermediate").performClick()
        rule.onNodeWithText("Continue").performClick()
        rule.onNodeWithText("Continue").performClick() // home
        rule.onNodeWithText("Dumbbells").performClick()
        rule.onNodeWithText("Bench").performClick()
        shot("02_onboarding_equipment")
        rule.onNodeWithText("Continue").performClick()
        shot("03_onboarding_schedule")
        rule.onNodeWithText("Build my plan").performClick()
        shot("04_plan")
        // Content scrolled under the top bar: the bar should take a tonal fill instead of cutting content off.
        rule.onNode(hasScrollToIndexAction()).performTouchInput { swipeUp() }
        shot("04b_plan_scrolled")
        repeat(2) { rule.onNode(hasScrollToIndexAction()).performTouchInput { swipeDown() } }

        rule.onNodeWithText("Workouts").performClick()
        shot("05_workouts")
        rule.onAllNodesWithText("Full body", substring = true)[0].performClick()
        shot("06_workout_detail")
        rule.onNodeWithContentDescription("Back").performClick()

        rule.onNodeWithText("Exercises").performClick()
        shot("07_library")
        // Words match in any order, across name, muscle and equipment: both incline presses come up.
        rule.onNodeWithText("Search", substring = true).performTextInput("incline bench press")
        rule.onNodeWithText("Incline barbell bench press").assertExists()
        rule.onNodeWithText("Incline dumbbell press").assertExists()
        rule.onNodeWithText("2 results").assertExists()
        shot("07b_library_search")
        rule.onNode(hasSetTextAction()).performTextReplacement("shrug")
        rule.onNodeWithText("4 results").assertExists()
        rule.onNodeWithText("Dumbbell shrug").performClick()
        shot("08_exercise_detail")
        rule.onNodeWithContentDescription("Back").performClick()

        rule.onNodeWithText("Plan").performClick()
        rule.onAllNodesWithText("Start workout")[0].performClick()
        rule.mainClock.autoAdvance = false // the player has running timers
        rule.mainClock.advanceTimeBy(1_500) // let the nav crossfade finish
        shot("09_player")
        rule.onNodeWithText("Weight (kg)").performTextInput("40")
        rule.mainClock.advanceTimeBy(100)
        rule.onNodeWithText("Done").performClick()
        rule.mainClock.advanceTimeBy(3_000)
        shot("10_rest")
        rule.onNodeWithContentDescription("End workout").performClick()
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithText("Finish now").performClick()
        rule.mainClock.advanceTimeBy(500)
        shot("11_summary")
        rule.onNodeWithText("200 kg").assertExists() // 40 kg × 5 reps
        rule.onNodeWithText("Save workout").performClick()
        rule.mainClock.autoAdvance = true

        rule.onNodeWithText("Progress").performClick()
        shot("12_progress")
        rule.onNodeWithText("Plan").performClick()
        rule.onNodeWithText("Day 1 of 21").performScrollTo().performClick()
        shot("13_challenge")
        rule.onNodeWithContentDescription("Back").performClick()

        // Custom plan: chest, shoulders and triceps on Monday, legs on Wednesday, back and biceps on Friday.
        rule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Customize days"))
        rule.onNodeWithText("Customize days").performClick()
        shot("14_custom_plan")
        rule.onNodeWithText("Push").performScrollTo().performClick() // Monday starts open
        fun pick(day: String, preset: String) {
            rule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(day))
            rule.onNodeWithText(day).performClick()
            rule.onNodeWithText(preset).performScrollTo().performClick()
        }
        pick("Wednesday", "Legs")
        pick("Friday", "Pull")
        rule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Friday"))
        shot("15_custom_plan_edited")
        rule.onNodeWithText("Save plan").performClick()
        rule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Custom plan", substring = true))
        rule.onNodeWithText("Custom plan", substring = true).assertExists()
        for (title in listOf("Chest · Shoulders · Triceps", "Leg day", "Back · Biceps")) {
            rule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(title))
            rule.onAllNodesWithText(title).onFirst().assertExists()
        }
        rule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("This week"))
        shot("16_plan_custom")

        // Settings and the schedule step reflect the custom week.
        rule.onNodeWithContentDescription("Settings").performClick()
        rule.onNodeWithText("Custom: Mon, Wed, Fri", substring = true).assertExists()
        rule.onNodeWithText("lbs").performScrollTo().performClick()
        shot("17_settings_custom")
        rule.onNodeWithText("Edit preferences").performClick()
        repeat(4) { rule.onNodeWithText("Continue").performClick() }
        rule.onNodeWithText("You're on a custom weekly plan").assertExists()
        rule.onNodeWithText("Fri · Back · Biceps").assertExists()
        rule.onNode(hasText("lbs") and isSelected()).performScrollTo().assertExists()
        shot("18_schedule_custom")

        // Leave without saving, then read Progress in pounds: the 40 kg × 5 set from earlier.
        repeat(5) { rule.onNodeWithContentDescription("Back").performClick() } // steps 5 → 1, then cancel
        rule.onNodeWithContentDescription("Back").performClick() // Settings → Plan
        rule.onNodeWithText("Progress").performClick()
        for (text in listOf("88.2 lbs × 5", "102.9 lbs", "440.9 lbs")) {
            rule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(text, substring = true))
            rule.onNodeWithText(text, substring = true).assertExists()
        }
        shot("19_progress_lbs")
    }
}

/** Same flow on a small phone with the system font at 130%, where tight layouts break first. */
@Config(sdk = [34], qualifiers = "w360dp-h740dp-xxhdpi", fontScale = 1.3f)
class UiFlowSmallScreenLargeFontTest : UiFlowTest() {
    override val variant: String get() = "small-screen-large-font"
}
