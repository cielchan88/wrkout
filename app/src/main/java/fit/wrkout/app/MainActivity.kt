package fit.wrkout.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import fit.wrkout.app.ui.WrkoutApp
import fit.wrkout.app.ui.theme.WrkoutTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WrkoutTheme {
                // Surface supplies the light content colour for screens that have no Scaffold.
                Surface(color = MaterialTheme.colorScheme.background) { WrkoutApp() }
            }
        }
    }
}
