package fit.wrkout.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Brand = Color(0xFFFFC400)
val BrandDeep = Color(0xFFFF9F0A)
val Bg = Color(0xFF0F0F10)
val Surface1 = Color(0xFF1A1A1C)
val Surface2 = Color(0xFF242427)
val TextDim = Color(0xFFA0A0A8)
val Good = Color(0xFF34C759)

private val scheme = darkColorScheme(
    primary = Brand,
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF3A2F00),
    onPrimaryContainer = Brand,
    secondary = BrandDeep,
    onSecondary = Color.Black,
    // Selected chips and segmented buttons and the slider track read from these; Material's default is purple.
    secondaryContainer = Color(0xFF3A2F00),
    onSecondaryContainer = Brand,
    background = Bg,
    onBackground = Color.White,
    surface = Bg,
    onSurface = Color.White,
    surfaceVariant = Surface1,
    onSurfaceVariant = TextDim,
    surfaceContainer = Surface1,
    surfaceContainerHigh = Surface2,
    surfaceContainerHighest = Surface2,
    surfaceContainerLow = Surface1,
    outline = Color(0xFF3A3A40),
    outlineVariant = Color(0xFF2C2C31),
    error = Color(0xFFFF453A),
)

private val base = Typography()
private val typography = base.copy(
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Black),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Black),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 15.sp, letterSpacing = 0.3.sp),
)

@Composable
fun WrkoutTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = typography, content = content)
}
