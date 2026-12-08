package fit.wrkout.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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

/** Renders every exercise illustration (start pose + key pose) into contact sheets for review. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class DemoSheetTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun renderSheets() {
        val out = File(System.getProperty("screenshotDir") ?: "build/screenshots", "../demo-sheets").canonicalFile.apply { mkdirs() }
        val only = System.getProperty("sheet")?.takeIf { it.isNotBlank() }?.split(",")?.toSet()
        val pages = ExerciseDb.all.filter { only == null || it.id in only }.chunked(16)
        var page by mutableIntStateOf(0)
        rule.setContent {
            Column(Modifier.fillMaxSize().background(Bg).padding(4.dp)) {
                pages[page].chunked(2).forEach { pair ->
                    Row {
                        pair.forEach { ex ->
                            val demo = Demos.byId.getValue(ex.id)
                            val second = if (demo.frames.size == 1) null else if (demo.thumb != 0) demo.thumb else 1
                            Column(Modifier.width(201.dp).padding(2.dp).background(Surface1)) {
                                Row {
                                    ExerciseFigure(ex, Modifier.size(98.dp, 86.dp), frame = 0)
                                    if (second != null) ExerciseFigure(ex, Modifier.size(98.dp, 86.dp), frame = second)
                                }
                                Text(ex.name, color = Color.White, fontSize = 9.sp, modifier = Modifier.padding(start = 4.dp))
                            }
                        }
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
            File(out, "sheet_$i.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
