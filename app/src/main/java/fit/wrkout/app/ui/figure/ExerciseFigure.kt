package fit.wrkout.app.ui.figure

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import fit.wrkout.app.data.Exercise
import fit.wrkout.app.data.Muscle
import fit.wrkout.app.ui.muscleColor

/** An animated demonstration: keyframes played in a loop (0→1→…→0), each held briefly. */
class Demo(
    val frames: List<Pose>,
    val view: View = View.SIDE,
    val props: List<Prop> = emptyList(),
    val moveMs: Int = 900,
    val holdMs: Int = 250,
    val floor: Boolean = true,
    val thumb: Int = if (frames.size > 1) 1 else 0,
) {
    val cycleMs: Int get() = frames.size * (moveMs + holdMs)

    fun poseAt(ms: Float): Pose {
        if (frames.size == 1) return frames[0]
        val seg = (moveMs + holdMs).toFloat()
        val i = (ms / seg).toInt().coerceIn(0, frames.lastIndex)
        val local = ms - i * seg - holdMs
        if (local <= 0f) return frames[i]
        val f = (local / moveMs).coerceIn(0f, 1f)
        return lerp(frames[i], frames[(i + 1) % frames.size], f * f * (3 - 2 * f))
    }

    /**
     * Scene bounds. Over the whole loop by default, so the camera never moves while animating;
     * for a still of keyframe [only], cropped to that pose so the figure fills small tiles.
     */
    fun bounds(only: Int? = null): FloatArray {
        val pts = mutableListOf<P>()
        val samples = if (only != null) listOf(frames[only]) else frames.indices.flatMap { i ->
            val next = frames[(i + 1) % frames.size]
            listOf(frames[i], lerp(frames[i], next, 0.5f))
        }
        for (pose in samples) {
            val r = solve(pose, view)
            pts += listOf(r.pelvis, r.neck, r.head + p(-12, -12), r.head + p(12, 12), r.rToe, r.lToe)
            for (l in listOf(r.rArm, r.lArm, r.rLeg, r.lLeg)) pts += listOf(l.mid, l.end)
            props.forEach { pts += it.points(r) }
        }
        if (floor) pts += P(pts.minOf { it.x }, -2f)
        val pad = 9f
        return floatArrayOf(pts.minOf { it.x } - pad, pts.minOf { it.y } - pad, pts.maxOf { it.x } + pad, pts.maxOf { it.y } + pad)
    }
}

private val NEAR = Color(0xFFE4E6EC)
private val FAR = Color(0xFF858A96)
private val FLOOR = Color(0xFF3A3D46)

/**
 * Animated illustration of an exercise. With [animate] off it shows the demo's thumbnail pose, or keyframe [frame].
 * A still is cropped to its own pose when [tight] (the default for thumbnails); otherwise it keeps the framing of
 * the whole loop, so separate keyframes stay comparable. Draws nothing if the exercise has no demo.
 */
@Composable
fun ExerciseFigure(
    exercise: Exercise, modifier: Modifier = Modifier, animate: Boolean = true, frame: Int? = null, tight: Boolean = frame == null,
) {
    val demo = Demos.byId[exercise.id] ?: return
    val moving = animate && frame == null && demo.frames.size > 1
    val still = (frame ?: demo.thumb).coerceIn(demo.frames.indices)
    val bounds = remember(demo, moving, still, tight) { if (!moving && tight) demo.bounds(still) else demo.bounds() }
    val time = if (moving) {
        rememberInfiniteTransition(label = "demo").animateFloat(
            0f, demo.cycleMs.toFloat(),
            infiniteRepeatable(tween(demo.cycleMs, easing = LinearEasing), RepeatMode.Restart), label = "t",
        )
    } else null

    Canvas(modifier) {
        val pose = time?.let { demo.poseAt(it.value) } ?: demo.frames[still]
        val rig = solve(pose, demo.view)
        val (x0, y0, x1, y1) = bounds.toList()
        val s = minOf(size.width / (x1 - x0), size.height / (y1 - y0))
        val ox = (size.width - (x1 - x0) * s) / 2f
        val oy = (size.height - (y1 - y0) * s) / 2f
        val xf = Xf({ Offset(ox + (it.x - x0) * s, oy + (y1 - it.y) * s) }, s)
        drawScene(demo, rig, exercise, xf)
    }
}

private fun DrawScope.drawScene(demo: Demo, r: Rig, ex: Exercise, x: Xf) {
    if (demo.floor) {
        val y = x.map(P(0f, 0f)).y
        drawLine(FLOOR, Offset(0f, y), Offset(size.width, y), 1.5f * x.s.coerceAtLeast(1f))
    }
    demo.props.filter { !it.inFront }.forEach { it.draw(this, r, x) }

    fun seg(a: P, b: P, w: Float, c: Color) = drawLine(c, x.map(a), x.map(b), w * x.s, StrokeCap.Round)
    fun arm(l: Limb, c: Color) { seg(l.root, l.mid, 10f, c); seg(l.mid, l.end, 8.5f, c); drawCircle(c, 4.6f * x.s, x.map(l.end)) }
    fun leg(l: Limb, toe: P, c: Color) { seg(l.root, l.mid, 14f, c); seg(l.mid, l.end, 11f, c); seg(l.end, toe, 7f, c) }

    val side = r.view == View.SIDE
    val back = if (side) FAR else NEAR
    if (r.legs) leg(r.lLeg, r.lToe, back)
    if (side) arm(r.lArm, back)
    if (side) {
        seg(r.pelvis, r.neck, 21f, NEAR)
    } else {
        val path = Path().apply {
            listOf(r.rLeg.root, r.rArm.root, r.lArm.root, r.lLeg.root).map(x.map).forEachIndexed { i, o ->
                if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y)
            }
            close()
        }
        drawPath(path, NEAR)
        drawPath(path, NEAR, style = Stroke(11f * x.s, join = StrokeJoin.Round))
    }
    seg(r.neck, r.head, 7f, NEAR)
    drawCircle(NEAR, Body.HEAD_R * x.s, x.map(r.head))
    if (side) {
        val hd = (r.head - r.neck).norm()
        drawCircle(Color(0xFF1B1C20), 1.6f * x.s, x.map(r.head + P(hd.y, -hd.x) * 5f + hd * 2f))
    }
    if (r.legs) leg(r.rLeg, r.rToe, NEAR)
    if (!side) arm(r.lArm, NEAR)
    arm(r.rArm, NEAR)

    highlight(ex.primary, r, x, 0.9f)
    ex.secondary.forEach { highlight(it, r, x, 0.45f) }
    demo.props.filter { it.inFront }.forEach { it.draw(this, r, x) }
}

/** Tint the body parts a muscle group lives on. */
private fun DrawScope.highlight(m: Muscle, r: Rig, x: Xf, alpha: Float) {
    val c = muscleColor(m).copy(alpha = alpha)
    fun seg(a: P, b: P, w: Float) = drawLine(c, x.map(a), x.map(b), w * x.s, StrokeCap.Round)
    val side = r.view == View.SIDE
    val f = r.front * 5f
    val across = P(r.torsoDir.y, -r.torsoDir.x) * 9f
    fun along(t: Float) = lerp(r.pelvis, r.neck, t)
    when (m) {
        Muscle.CHEST -> if (side) seg(along(0.6f) + f, along(0.9f) + f, 9f) else seg(along(0.8f) + across, along(0.8f) - across, 10f)
        Muscle.BACK -> if (side) seg(along(0.35f) - f, along(0.9f) - f, 9f) else seg(along(0.65f) + across, along(0.65f) - across, 12f)
        Muscle.ABS -> if (side) seg(along(0.12f) + f, along(0.52f) + f, 8f) else seg(along(0.15f), along(0.5f), 10f)
        Muscle.SHOULDERS -> listOf(r.rArm.root, r.lArm.root).forEach { drawCircle(c, 7f * x.s, x.map(it)) }
        Muscle.BICEPS, Muscle.TRICEPS -> listOf(r.rArm, r.lArm).forEach { seg(it.root, it.mid, 7f) }
        Muscle.QUADS, Muscle.HAMSTRINGS -> if (r.legs) listOf(r.rLeg, r.lLeg).forEach { seg(it.root, it.mid, 10f) }
        Muscle.CALVES -> if (r.legs) listOf(r.rLeg, r.lLeg).forEach { seg(it.mid, it.end, 8f) }
        Muscle.GLUTES -> if (side) drawCircle(c, 9f * x.s, x.map(r.pelvis - f)) else listOf(r.rLeg.root, r.lLeg.root).forEach { drawCircle(c, 7f * x.s, x.map(it)) }
        Muscle.CARDIO -> Unit
    }
}
