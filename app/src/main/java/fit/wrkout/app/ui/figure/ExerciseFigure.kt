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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import fit.wrkout.app.data.Exercise
import fit.wrkout.app.data.Muscle
import fit.wrkout.app.ui.muscleColor
import kotlin.math.atan2
import kotlin.math.hypot

/**
 * An animated demonstration: keyframes played in a loop (0→1→…→0), each held briefly. Moves ease in and
 * out unless [ease] is off (continuous motion such as arm circles).
 */
class Demo(
    val frames: List<Pose>,
    val view: View = View.SIDE,
    val props: List<Prop> = emptyList(),
    val moveMs: Int = 900,
    val holdMs: Int = 250,
    val floor: Boolean = true,
    val thumb: Int = if (frames.size > 1) 1 else 0,
    val ease: Boolean = true,
) {
    val cycleMs: Int get() = frames.size * (moveMs + holdMs)

    fun poseAt(ms: Float): Pose {
        if (frames.size == 1) return frames[0]
        val seg = (moveMs + holdMs).toFloat()
        val i = (ms / seg).toInt().coerceIn(0, frames.lastIndex)
        val local = ms - i * seg - holdMs
        if (local <= 0f) return frames[i]
        val f = (local / moveMs).coerceIn(0f, 1f)
        return blend(frames[i], frames[(i + 1) % frames.size], if (ease) f * f * (3 - 2 * f) else f, view)
    }

    /**
     * Scene bounds. Over the whole loop by default, so the camera never moves while animating;
     * for a still of keyframe [only], cropped to that pose so the figure fills small tiles.
     */
    fun bounds(only: Int? = null): FloatArray {
        val pts = mutableListOf<P>()
        val samples = if (only != null) listOf(frames[only]) else frames.indices.flatMap { i ->
            val next = frames[(i + 1) % frames.size]
            listOf(frames[i]) + listOf(0.25f, 0.5f, 0.75f).map { blend(frames[i], next, it, view) }
        }
        for (pose in samples) {
            val r = solve(pose, view)
            pts += listOf(r.pelvis, r.neck, r.head + p(-12, -12), r.head + p(12, 12), r.rToe, r.lToe)
            val wide = if (view == View.SIDE) 11f else 20f // torso outline beyond its axis
            pts += listOf(0f, 0.75f, 1f).flatMap { t -> lerp(r.pelvis, r.neck, t).let { listOf(it + r.front * wide, it - r.front * wide) } }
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
private val INK = Color(0xFF141519)   // outlines between overlapping body parts
private val EYE = Color(0xFF1B1C20)

/**
 * Animated illustration of an exercise. With [animate] off it shows the demo's thumbnail pose, or keyframe [frame].
 * A still is cropped to its own pose when [tight] (the default for thumbnails); otherwise it keeps the framing of
 * the whole loop, so separate keyframes stay comparable. Draws nothing if the exercise has no demo.
 */
@Composable
fun ExerciseFigure(
    exercise: Exercise, modifier: Modifier = Modifier, animate: Boolean = true, frame: Int? = null, tight: Boolean = frame == null,
    atMs: Float? = null, // freeze the loop at this moment (previews and tests)
) {
    val demo = Demos.byId[exercise.id] ?: return
    val moving = atMs == null && animate && frame == null && demo.frames.size > 1
    val still = (frame ?: demo.thumb).coerceIn(demo.frames.indices)
    val bounds = remember(demo, moving, still, tight, atMs) { if (!moving && atMs == null && tight) demo.bounds(still) else demo.bounds() }
    val time = if (moving) {
        rememberInfiniteTransition(label = "demo").animateFloat(
            0f, demo.cycleMs.toFloat(),
            infiniteRepeatable(tween(demo.cycleMs, easing = LinearEasing), RepeatMode.Restart), label = "t",
        )
    } else null

    Canvas(modifier) {
        val pose = atMs?.let { demo.poseAt(it) } ?: time?.let { demo.poseAt(it.value) } ?: demo.frames[still]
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
        shadow(r, x)
    }
    demo.props.filter { !it.inFront }.forEach { it.draw(this, r, x) }
    val tint = Tint(ex)
    if (r.view == View.SIDE) {
        if (r.legs) limb(r.lLeg, r.lToe, arm = false, FAR, outline = false, tint, 0.6f, x, side = true)
        limb(r.lArm, null, arm = true, FAR, outline = false, tint, 0.6f, x, side = true)
        torso(r, tint, x)
        head(r, x)
        if (r.legs) limb(r.rLeg, r.rToe, arm = false, NEAR, outline = true, tint, 1f, x, side = true)
        limb(r.rArm, null, arm = true, NEAR, outline = true, tint, 1f, x, side = true)
    } else {
        if (r.legs) {
            limb(r.lLeg, r.lToe, arm = false, NEAR, outline = true, tint, 1f, x, side = false)
            limb(r.rLeg, r.rToe, arm = false, NEAR, outline = true, tint, 1f, x, side = false)
        }
        torso(r, tint, x)
        head(r, x)
        limb(r.lArm, null, arm = true, NEAR, outline = true, tint, 1f, x, side = false)
        limb(r.rArm, null, arm = true, NEAR, outline = true, tint, 1f, x, side = false)
        traps(r, tint, x)
    }
    demo.props.filter { it.inFront }.forEach { it.draw(this, r, x) }
}

/** Highlight colour per muscle: strong for the main one, softer for the helpers, none for the rest. */
private class Tint(ex: Exercise) {
    private val alpha = buildMap { ex.secondary.forEach { put(it, 0.5f) }; put(ex.primary, 0.92f) }
    fun of(m: Muscle, dim: Float): Color? = alpha[m]?.let { muscleColor(m).copy(alpha = it * dim) }
}

/** Soft contact shadow on the floor under the body; fades as the body leaves the ground. */
private fun DrawScope.shadow(r: Rig, x: Xf) {
    val pts = listOf(r.pelvis, r.neck, r.head, r.rArm.end, r.lArm.end) +
        if (r.legs) listOf(r.rLeg.mid, r.lLeg.mid, r.rLeg.end, r.lLeg.end, r.rToe, r.lToe) else emptyList()
    val lo = pts.minOf { it.x }; val hi = pts.maxOf { it.x }
    val lift = pts.minOf { it.y }.coerceAtLeast(0f)
    val a = (0.42f * (1f - lift / 140f)).coerceIn(0.12f, 0.42f)
    val c = x.map(P((lo + hi) / 2f, 0f))
    val rx = ((hi - lo) / 2f + 10f) * x.s
    val ry = 5f * x.s
    withTransform({ scale(1f, ry / rx, c) }) {
        drawCircle(Brush.radialGradient(listOf(Color.Black.copy(alpha = a), Color.Transparent), c, rx), rx, c)
    }
}

/** Quadratic edge as a cubic, so it works on every Compose version. */
private fun Path.quad(c: Offset, e: Offset, from: Offset) =
    cubicTo(from.x + (c.x - from.x) * 2f / 3f, from.y + (c.y - from.y) * 2f / 3f, e.x + (c.x - e.x) * 2f / 3f, e.y + (c.y - e.y) * 2f / 3f, e.x, e.y)

/** A bone as a tapered capsule with a slight muscle bulge: widths at [a], halfway and at [b] (figure units). */
private fun capsule(a: P, b: P, w1: Float, wm: Float, w2: Float, x: Xf): Path {
    val pa = x.map(a); val pb = x.map(b)
    val dx = pb.x - pa.x; val dy = pb.y - pa.y
    val len = hypot(dx, dy)
    val r1 = w1 / 2f * x.s; val r2 = w2 / 2f * x.s
    val path = Path()
    if (len < 0.5f) { path.addOval(Rect(pb, maxOf(r1, r2))); return path }
    val n = Offset(-dy / len, dx / len)
    val co = (wm - (w1 + w2) / 4f) * x.s
    val m = Offset((pa.x + pb.x) / 2f, (pa.y + pb.y) / 2f)
    val deg = Math.toDegrees(atan2(dy, dx).toDouble()).toFloat()
    val s1 = pa + n * r1; val e1 = pb + n * r2
    path.moveTo(s1.x, s1.y)
    path.quad(m + n * co, e1, s1)
    path.arcTo(Rect(pb, r2), deg + 90f, -180f, false)
    val s2 = pb - n * r2; val e2 = pa - n * r1
    path.quad(m - n * co, e2, s2)
    path.arcTo(Rect(pa, r1), deg - 90f, -180f, false)
    path.close()
    return path
}

/** Closed Catmull-Rom curve through [pts]. */
private fun smoothClosed(pts: List<Offset>): Path = Path().apply {
    val n = pts.size
    moveTo(pts[0].x, pts[0].y)
    for (i in 0 until n) {
        val p0 = pts[(i - 1 + n) % n]; val p1 = pts[i]; val p2 = pts[(i + 1) % n]; val p3 = pts[(i + 2) % n]
        cubicTo(
            p1.x + (p2.x - p0.x) / 6f, p1.y + (p2.y - p0.y) / 6f,
            p2.x - (p3.x - p1.x) / 6f, p2.y - (p3.y - p1.y) / 6f,
            p2.x, p2.y,
        )
    }
    close()
}

/**
 * Point on the torso: [t] along pelvis→neck, [off] across it (SIDE: + is the chest side; FRONT: + is screen-right).
 * A shrug lifts the shoulder line: fully at the top, fading out down the chest and upper back.
 */
private fun Rig.torsoAt(t: Float, off: Float) =
    lerp(pelvis, neck, t) + front * off + torsoDir * (shrug * ((t - 0.7f) / 0.3f).coerceIn(0f, 1f))

// Torso outlines as (t, off) pairs: chest and belly in front, shoulder blades, low-back curve and glutes behind.
private val SIDE_TORSO = listOf(
    -0.06f to 6.5f, 0.22f to 8.5f, 0.48f to 8.2f, 0.70f to 10.8f, 0.90f to 9f, 1.05f to 2f,
    0.97f to -8f, 0.74f to -10f, 0.45f to -8.2f, 0.16f to -10.5f, -0.04f to -10f, -0.17f to -2f,
)
// Front: hips, waist, the V of the lats and wide shoulders.
private val FRONT_TORSO = listOf(
    -0.12f to 0f, -0.06f to 12.5f, 0.14f to 14f, 0.45f to 12.5f, 0.78f to 16.5f, 0.97f to 20f, 1.08f to 11f,
    1.08f to -11f, 0.97f to -20f, 0.78f to -16.5f, 0.45f to -12.5f, 0.14f to -14f, -0.06f to -12.5f,
)

/** A muscle belly inside a body part: a capsule from [a] to [b], [w] wide, clipped to the part's outline. */
private fun DrawScope.belly(part: Path, a: P, b: P, w: Float, c: Color, x: Xf, minus: Path? = null) =
    clipPath(part) {
        if (minus == null) drawPath(capsule(a, b, w * 0.72f, w, w * 0.6f, x), c)
        else clipPath(minus, ClipOp.Difference) { drawPath(capsule(a, b, w * 0.72f, w, w * 0.6f, x), c) }
    }

private fun DrawScope.torso(r: Rig, tint: Tint, x: Xf) {
    val side = r.view == View.SIDE
    val path = smoothClosed((if (side) SIDE_TORSO else FRONT_TORSO).map { (t, o) -> x.map(r.torsoAt(t, o)) })
    drawPath(path, NEAR)
    fun b(m: Muscle, a: P, e: P, w: Float) = tint.of(m, 1f)?.let { belly(path, a, e, w, it, x) }
    if (side) {
        b(Muscle.GLUTES, r.torsoAt(-0.12f, -7f), r.torsoAt(0.14f, -7.5f), 12f)
        b(Muscle.BACK, r.torsoAt(0.32f, -6.5f), r.torsoAt(0.95f, -6.5f), 10f)
        b(Muscle.TRAPS, r.torsoAt(0.7f, -7.5f), r.torsoAt(1.04f, -4f), 8.5f)
        b(Muscle.ABS, r.torsoAt(0.08f, 5.5f), r.torsoAt(0.56f, 5.5f), 8f)
        b(Muscle.CHEST, r.torsoAt(0.6f, 6.5f), r.torsoAt(0.95f, 6f), 10f)
    } else {
        for (s in listOf(1f, -1f)) {
            b(Muscle.GLUTES, r.torsoAt(-0.02f, 11f * s), r.torsoAt(0.12f, 12f * s), 8f)
            b(Muscle.BACK, r.torsoAt(0.5f, 13f * s), r.torsoAt(0.86f, 16f * s), 7f)
            b(Muscle.CHEST, r.torsoAt(0.80f, 3f * s), r.torsoAt(0.84f, 14f * s), 11f)
            b(Muscle.SHOULDERS, r.torsoAt(0.9f, 14f * s), r.torsoAt(1.04f, 19f * s), 9f)
        }
        tint.of(Muscle.ABS, 1f)?.let { c ->
            belly(path, r.torsoAt(0.12f, 0f), r.torsoAt(0.6f, 0f), 11f, c, x)
            val line = INK.copy(alpha = 0.28f)
            fun seg(a: P, e: P) = drawLine(line, x.map(a), x.map(e), 1.1f * x.s, StrokeCap.Round)
            seg(r.torsoAt(0.16f, 0f), r.torsoAt(0.56f, 0f))
            for (t in listOf(0.27f, 0.38f, 0.49f)) seg(r.torsoAt(t, -4.2f), r.torsoAt(t, 4.2f))
        }
    }
}

/**
 * FRONT view: the upper traps, the slope from the side of the neck over the top of each shoulder. Drawn over
 * the arm roots (where the muscle sits) but never over the head. They bunch up as the shoulders shrug.
 */
private fun DrawScope.traps(r: Rig, tint: Tint, x: Xf) {
    val c = tint.of(Muscle.TRAPS, 1f) ?: return
    val up = r.torsoDir
    val face = Path().apply { addOval(Rect(x.map(r.head), Body.HEAD_R * x.s)) }
    clipPath(face, ClipOp.Difference) {
        for ((s, arm) in listOf(1f to r.rArm, -1f to r.lArm)) {
            val inner = r.neck + r.front * (3.5f * s) + up * (4.5f + 0.3f * r.shrug)
            val outer = arm.root + up * 3f - r.front * (1.5f * s)
            drawPath(capsule(inner, outer, 6f, 7f, 5f, x), c)
        }
    }
}

private fun DrawScope.head(r: Rig, x: Xf) {
    drawPath(capsule(r.neck, r.head, 8.5f, 8f, 7.5f, x), NEAR)
    drawCircle(NEAR, Body.HEAD_R * x.s, x.map(r.head))
    if (r.view == View.SIDE) {
        val hd = (r.head - r.neck).norm()
        drawCircle(EYE, 1.6f * x.s, x.map(r.head + P(hd.y, -hd.x) * 5f + hd * 2f))
    }
}

/**
 * One arm or leg: tapered bones, a hand or foot, an outline that separates it from what is behind it,
 * and the worked muscles tinted where they sit (front or back of the bone in SIDE view).
 */
private fun DrawScope.limb(
    l: Limb, toe: P?, arm: Boolean, color: Color, outline: Boolean, tint: Tint, dim: Float, x: Xf, side: Boolean,
) {
    val upper = if (arm) capsule(l.root, l.mid, 11f, 11.5f, 8.5f, x) else capsule(l.root, l.mid, 15.5f, 15f, 10.5f, x)
    val lower = if (arm) capsule(l.mid, l.end, 8.5f, 8f, 6f, x) else capsule(l.mid, l.end, 10.5f, 10.5f, 7f, x)
    val tip = if (arm) Path().apply { addOval(Rect(x.map(l.end), 4.4f * x.s)) } else capsule(l.end, toe ?: l.end, 7.5f, 7f, 5f, x)
    if (outline) {
        val st = Stroke(2.6f * x.s, join = StrokeJoin.Round)
        listOf(upper, lower, tip).forEach { drawPath(it, INK, style = st) }
    }
    drawPath(upper, color)
    // Muscles on the upper bone, kept off the lower bone where the joint folds over them.
    val across = if (side) l.flexor(upper = true) else P(0f, 0f)
    fun up(m: Muscle, f0: Float, f1: Float, w: Float, shift: Float) = tint.of(m, dim)?.let {
        val o = across * shift
        belly(upper, lerp(l.root, l.mid, f0) + o, lerp(l.root, l.mid, f1) + o, w, it, x, minus = lower)
    }
    if (arm) {
        up(Muscle.SHOULDERS, -0.15f, 0.4f, 13f, 0f)
        up(Muscle.BICEPS, 0.2f, 0.85f, if (side) 10f else 8f, 4.5f)
        up(Muscle.TRICEPS, 0.12f, 0.82f, if (side) 10f else 7f, -4.5f)
    } else {
        if (side) up(Muscle.GLUTES, -0.1f, 0.18f, 14f, 6f)
        up(Muscle.QUADS, 0.08f, 0.88f, if (side) 14f else 12.5f, -4.5f)
        up(Muscle.HAMSTRINGS, 0.12f, 0.9f, if (side) 13f else 7f, 5f)
    }
    // A thin line where the lower bone crosses the upper one (deep curl, deep squat), away from the joint itself.
    clipPath(upper) {
        clipPath(Path().apply { addOval(Rect(x.map(l.mid), 7f * x.s)) }, ClipOp.Difference) {
            drawPath(lower, INK.copy(alpha = if (outline) 1f else 0.6f), style = Stroke(2.2f * x.s))
        }
    }
    drawPath(lower, color)
    if (!arm) tint.of(Muscle.CALVES, dim)?.let {
        val o = if (side) l.flexor(upper = false) * 4f else P(0f, 0f)
        belly(lower, lerp(l.mid, l.end, 0.06f) + o, lerp(l.mid, l.end, 0.62f) + o, if (side) 10f else 9f, it, x)
    }
    drawPath(tip, color)
}
