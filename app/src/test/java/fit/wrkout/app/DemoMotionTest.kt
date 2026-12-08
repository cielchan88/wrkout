package fit.wrkout.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fit.wrkout.app.data.ExerciseDb
import fit.wrkout.app.ui.figure.Demos
import fit.wrkout.app.ui.figure.ExerciseFigure
import fit.wrkout.app.ui.theme.Bg
import fit.wrkout.app.ui.theme.Surface1
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Film strips of the animation (six moments across one move) for review: `-Dmotion=id1,id2` picks the
 * exercises, otherwise a fixed sample that covers arcs, presses, floor work and front views.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class DemoMotionTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun renderStrips() {
        val out = File(System.getProperty("screenshotDir") ?: "build/screenshots", "../demo-motion").canonicalFile.apply { mkdirs() }
        val ids = (System.getProperty("motion")?.takeIf { it.isNotBlank() }?.split(",")
            ?: listOf("db_lateral_raise", "db_front_raise", "kb_swing", "db_curl", "bw_squat", "push_up", "jumping_jacks", "db_fly"))
        val pages = ids.mapNotNull { ExerciseDb.byId(it) }.chunked(6)
        var page by mutableStateOf(0)
        rule.setContent {
            Column(Modifier.fillMaxSize().background(Bg).padding(4.dp)) {
                pages[page].forEach { ex ->
                    val demo = Demos.byId.getValue(ex.id)
                    // One move: from the end of the hold on frame 0 to the start of frame 1.
                    val t0 = demo.holdMs.toFloat()
                    Column(Modifier.padding(2.dp).background(Surface1)) {
                        Row {
                            for (k in 0..5) ExerciseFigure(ex, Modifier.size(66.dp, 118.dp), atMs = t0 + demo.moveMs * k / 5f)
                        }
                        Text(ex.name, color = Color.White, fontSize = 9.sp, modifier = Modifier.padding(start = 4.dp))
                    }
                }
            }
        }
        pages.indices.forEach { i ->
            page = i
            rule.waitForIdle()
            val view = rule.activity.window.decorView
            val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            rule.runOnUiThread { view.draw(Canvas(bmp)) }
            File(out, "motion_$i.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
