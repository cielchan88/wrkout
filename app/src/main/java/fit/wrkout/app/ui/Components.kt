package fit.wrkout.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fit.wrkout.app.data.Exercise
import fit.wrkout.app.data.ExerciseDb
import fit.wrkout.app.data.Muscle
import fit.wrkout.app.data.Workout
import fit.wrkout.app.data.WorkoutItem
import fit.wrkout.app.ui.figure.ExerciseFigure
import fit.wrkout.app.ui.theme.Brand
import fit.wrkout.app.ui.theme.Surface1
import fit.wrkout.app.ui.theme.Surface2
import fit.wrkout.app.ui.theme.TextDim

fun muscleColor(m: Muscle): Color = when (m) {
    Muscle.CHEST -> Color(0xFFFF6B4A)
    Muscle.BACK -> Color(0xFF4A9DFF)
    Muscle.SHOULDERS -> Color(0xFFB57BFF)
    Muscle.TRAPS -> Color(0xFF7D7AFF)
    Muscle.BICEPS -> Color(0xFFFF4FA3)
    Muscle.TRICEPS -> Color(0xFFFF8FC8)
    Muscle.ABS -> Brand
    Muscle.QUADS -> Color(0xFF34C759)
    Muscle.HAMSTRINGS -> Color(0xFF2BB8A6)
    Muscle.GLUTES -> Color(0xFF5ED6C9)
    Muscle.CALVES -> Color(0xFF8BD17C)
    Muscle.CARDIO -> Color(0xFFFF9F0A)
}

/** Still illustration of the exercise's key position, on a tile tinted by its main muscle. */
@Composable
fun ExerciseThumb(e: Exercise, size: Dp = 56.dp, corner: Dp = 14.dp) {
    val c = muscleColor(e.primary)
    Box(
        Modifier.size(size).clip(RoundedCornerShape(corner))
            .background(Brush.linearGradient(listOf(c.copy(alpha = 0.24f), c.copy(alpha = 0.06f)))),
    ) {
        ExerciseFigure(e, Modifier.fillMaxSize().padding(size * 0.05f), animate = false)
    }
}

/** Large looping demonstration of the whole movement. */
@Composable
fun ExerciseDemo(e: Exercise, modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(24.dp)).background(Surface1)) {
        ExerciseFigure(e, Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp))
    }
}

fun formatTarget(item: WorkoutItem): String {
    val ex = ExerciseDb.byId(item.exerciseId)
    return if (ex?.timed == true) "${item.sets} × ${item.target}s" else "${item.sets} × ${item.target} reps"
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(top = 20.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        action?.invoke()
    }
}

/** Padded rounded panel. Named apart from Material's Card so overload resolution can never pick that one. */
@Composable
fun Panel(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Surface1)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(16.dp),
        content = content,
    )
}

/** Brand progress bar without Material's end-of-track dot, which reads as a glitch at 0%. */
@Composable
fun ProgressBar(progress: () -> Float, modifier: Modifier = Modifier) {
    LinearProgressIndicator(
        progress = progress, modifier = modifier.height(6.dp).clip(RoundedCornerShape(50)),
        color = Brand, trackColor = Surface2, strokeCap = StrokeCap.Round, gapSize = 0.dp, drawStopIndicator = {},
    )
}

@Composable
fun Pill(text: String, color: Color = TextDim, filled: Boolean = false) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = if (filled) Color.Black else color,
        modifier = Modifier.clip(RoundedCornerShape(50))
            .background(if (filled) color else color.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
fun StatTile(label: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    // Fills the row's height so tiles stay even when one label wraps (rows use IntrinsicSize.Min).
    Column(modifier.fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(Surface1).padding(14.dp)) {
        Icon(icon, null, tint = Brand, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(8.dp))
        Text(value, style = MaterialTheme.typography.headlineSmall)
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextDim)
    }
}

@Composable
fun BigButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null, onClick: () -> Unit) {
    Button(
        onClick = onClick, enabled = enabled,
        modifier = modifier.fillMaxWidth().height(56.dp),
        shape = RoundedCornerShape(16.dp),
    ) {
        if (icon != null) { Icon(icon, null); Spacer(Modifier.width(8.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun ExerciseRow(item: WorkoutItem, onClick: () -> Unit) {
    val ex = ExerciseDb.byId(item.exerciseId) ?: return
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ExerciseThumb(ex)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(ex.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${formatTarget(item)} · rest ${item.restSec}s", style = MaterialTheme.typography.bodySmall, color = TextDim)
        }
        Icon(Icons.Filled.ChevronRight, null, tint = TextDim)
    }
}

@Composable
fun WorkoutCard(w: Workout, modifier: Modifier = Modifier, badge: String? = null, onClick: () -> Unit) {
    val first = w.items.firstOrNull()?.let { ExerciseDb.byId(it.exerciseId) }
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Surface1).clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (first != null) ExerciseThumb(first, 64.dp, 16.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(w.title, style = MaterialTheme.typography.titleMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text("${w.estMinutes} min · ${w.items.size} exercises", style = MaterialTheme.typography.bodySmall, color = TextDim)
            if (badge != null) { Spacer(Modifier.height(6.dp)); Pill(badge, Brand) }
        }
        Icon(Icons.Filled.ChevronRight, null, tint = TextDim)
    }
}

@Composable
fun ChoiceCard(title: String, subtitle: String?, selected: Boolean, icon: ImageVector? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(if (selected) Brand.copy(alpha = 0.12f) else Surface1)
            .border(2.dp, if (selected) Brand else Color.Transparent, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Surface2), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = if (selected) Brand else Color.White)
            }
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextDim)
        }
        if (selected) Icon(Icons.Filled.CheckCircle, null, tint = Brand)
    }
}
