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
class UiFlowTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private val outDir = File(System.getProperty("screenshotDir") ?: "build/screenshots").apply { mkdirs() }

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

        rule.onNodeWithText("Workouts").performClick()
        shot("05_workouts")
        rule.onAllNodesWithText("Full body", substring = true)[0].performClick()
        shot("06_workout_detail")
        rule.onNodeWithContentDescription("Back").performClick()

        rule.onNodeWithText("Exercises").performClick()
        shot("07_library")
        rule.onNodeWithText("Search", substring = true).performTextInput("goblet")
        rule.onNodeWithText("Goblet squat").performClick()
        shot("08_exercise_detail")
        rule.onNodeWithContentDescription("Back").performClick()

        rule.onNodeWithText("Plan").performClick()
        rule.onAllNodesWithText("Start workout")[0].performClick()
        rule.mainClock.autoAdvance = false // the player has running timers
        rule.mainClock.advanceTimeBy(1_500) // let the nav crossfade finish
        shot("09_player")
        rule.onNodeWithText("Done").performClick()
        rule.mainClock.advanceTimeBy(3_000)
        shot("10_rest")
        rule.onNodeWithContentDescription("End workout").performClick()
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithText("Finish now").performClick()
        rule.mainClock.advanceTimeBy(500)
        shot("11_summary")
        rule.onNodeWithText("Save workout").performClick()
        rule.mainClock.autoAdvance = true

        rule.onNodeWithText("Progress").performClick()
        shot("12_progress")
        rule.onNodeWithText("Plan").performClick()
        rule.onNodeWithText("Day 1 of 21").performScrollTo().performClick()
        shot("13_challenge")
    }
}
