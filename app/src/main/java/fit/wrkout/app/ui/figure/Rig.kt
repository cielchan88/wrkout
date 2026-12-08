package fit.wrkout.app.ui.figure

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sign
import kotlin.math.PI

/** 2D point in figure space: x to the right, y up, floor at y = 0, standing height ≈ 170. */
data class P(val x: Float, val y: Float) {
    operator fun plus(o: P) = P(x + o.x, y + o.y)
    operator fun minus(o: P) = P(x - o.x, y - o.y)
    operator fun times(k: Float) = P(x * k, y * k)
    val len: Float get() = hypot(x, y)
    fun norm(): P = len.let { if (it < 1e-4f) P(0f, -1f) else P(x / it, y / it) }
    fun rot(deg: Float): P {
        val r = Math.toRadians(deg.toDouble())
        val c = cos(r).toFloat(); val s = sin(r).toFloat()
        return P(x * c - y * s, x * s + y * c)
    }
}

fun p(x: Number, y: Number) = P(x.toFloat(), y.toFloat())
fun dir(deg: Float) = P(1f, 0f).rot(deg)
fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
fun lerp(a: P, b: P, t: Float) = P(lerp(a.x, b.x, t), lerp(a.y, b.y, t))

/** SIDE: figure faces +x, "r" limbs are the near side. FRONT: figure faces the viewer, "r" is screen-right. */
enum class View { SIDE, FRONT }

object Body {
    const val HEAD_R = 10f
    const val NECK = 7f
    const val TORSO = 50f
    const val UPPER_ARM = 29f
    const val FOREARM = 30f
    const val THIGH = 43f
    const val SHIN = 42f
    const val FOOT = 17f
    const val SHOULDER_HALF = 17f
    const val HIP_HALF = 9f
}

/**
 * One keyframe. Limbs are placed by two-bone IK: you give where the hands (grip point) and ankles
 * should be, and the elbows and knees are solved. [torso] is the pelvis→shoulder angle in degrees.
 */
data class Pose(
    val pelvis: P,
    val torso: Float,
    val rh: P, val lh: P = rh,
    val rf: P, val lf: P = rf,
    val head: Float = 0f,            // neck tilt relative to the torso
    val point: Float = 0f,           // ankle plantar-flexion in degrees (SIDE view)
    val lPoint: Float? = null,       // far foot, when it differs
    val straightArms: Boolean = false, // draw arms straight to the target (foreshortened)
    val straightLegs: Boolean = false,
    val torsoLen: Float = Body.TORSO, // < TORSO fakes foreshortening in FRONT view
    val elbows: Int = -1,            // flip to +1 when the arm leaves the side plane (bar on the back)
    val legs: Boolean = true,
    val shrug: Float = 0f,           // shoulders lifted toward the ears, along the torso (figure units)
)

fun lerp(a: Pose, b: Pose, t: Float) = a.copy(
    pelvis = lerp(a.pelvis, b.pelvis, t), torso = lerp(a.torso, b.torso, t),
    rh = lerp(a.rh, b.rh, t), lh = lerp(a.lh, b.lh, t), rf = lerp(a.rf, b.rf, t), lf = lerp(a.lf, b.lf, t),
    head = lerp(a.head, b.head, t), point = lerp(a.point, b.point, t),
    lPoint = if (a.lPoint == null && b.lPoint == null) null else lerp(a.lPoint ?: a.point, b.lPoint ?: b.point, t), torsoLen = lerp(a.torsoLen, b.torsoLen, t),
    shrug = lerp(a.shrug, b.shrug, t),
)

/** A solved two-bone limb. [bend] is the IK side the middle joint was put on (see [limb]). */
class Limb(val root: P, val mid: P, val end: P, val reach: Float, val bend: Int = 1) {
    /**
     * Unit vector across a bone toward the side the joint folds to: the biceps on the upper arm, the
     * hamstrings on the thigh, the calf on the shin. Valid in SIDE view, where the limb bends in the picture plane.
     */
    fun flexor(upper: Boolean): P = (if (upper) mid - root else end - mid).norm().rot(-bend * 90f)
}

class Rig(
    val view: View,
    val pelvis: P, val neck: P, val head: P, val torsoDir: P,
    val rArm: Limb, val lArm: Limb, val rLeg: Limb, val lLeg: Limb,
    val rToe: P, val lToe: P, val legs: Boolean,
    /** How far the shoulders are lifted ([Pose.shrug]); the top of the torso outline rises with them. */
    val shrug: Float = 0f,
) {
    /** Facing direction of the face/chest (SIDE view). */
    val front: P get() = P(torsoDir.y, -torsoDir.x)
    val chest: P get() = lerp(pelvis, neck, 0.62f)
}

/** Two-bone IK. sign +1 puts the middle joint on the left of root→target, -1 on the right. */
fun limb(root: P, target: P, a: Float, b: Float, sign: Int, straight: Boolean): Limb {
    val v = target - root
    val dist = v.len
    val reach = dist / (a + b)
    if (straight) {
        val end = if (dist > a + b) root + v.norm() * (a + b) else target
        return Limb(root, lerp(root, end, a / (a + b)), end, reach, sign)
    }
    val dc = dist.coerceIn(abs(a - b) + 0.01f, a + b - 0.01f)
    val base = atan2(v.y, v.x)
    val cosA = ((a * a + dc * dc - b * b) / (2 * a * dc)).coerceIn(-1f, 1f)
    val ang = base + sign * acos(cosA)
    val mid = root + P(cos(ang), sin(ang)) * a
    return Limb(root, mid, mid + (target - mid).norm() * b, reach, sign)
}

/** Where the limbs attach for a pose: shoulders and hips. In SIDE view both sides share one point. Shrugging lifts the shoulders. */
class Joints(val neck: P, val side: P, val rs: P, val ls: P, val rhip: P, val lhip: P)

fun joints(pose: Pose, view: View): Joints {
    val d = dir(pose.torso)
    val neck = pose.pelvis + d * pose.torsoLen
    val side = P(d.y, -d.x) // screen-right when upright
    val front = view == View.FRONT
    val lift = d * pose.shrug
    return Joints(
        neck, side,
        rs = (if (front) neck + side * Body.SHOULDER_HALF else neck) + lift,
        ls = (if (front) neck - side * Body.SHOULDER_HALF else neck) + lift,
        rhip = if (front) pose.pelvis + side * Body.HIP_HALF else pose.pelvis,
        lhip = if (front) pose.pelvis - side * Body.HIP_HALF else pose.pelvis,
    )
}

/**
 * In-between pose for the animation. Body and joints interpolate linearly; a hand or foot that moves
 * at a roughly constant distance from its shoulder or hip (raises, flyes, swings, kicks) travels on an
 * arc around that joint instead of cutting the chord, so straight limbs keep their length. Presses and
 * pulls, where that distance changes a lot, keep a straight path. Planted hands and feet stay put.
 */
fun blend(a: Pose, b: Pose, t: Float, view: View): Pose {
    var base = lerp(a, b, t)
    fun arc(ea: P, eb: P, ra: P, rb: P, rt: P, lin: P, prefer: P): P {
        val move = (eb - ea).len
        if (move < 1f) return lin
        val va = ea - ra; val vb = eb - rb
        val la = va.len; val lb = vb.len
        if (la < 1f || lb < 1f) return lin
        // Arc only when the limb swings about its joint: similar reach at both ends, and the joint itself
        // moving little compared with the hand or foot (not a foot sliding along while the hips travel).
        val w = (1f - abs(la - lb) / maxOf(la, lb) * 4f).coerceIn(0f, 1f) *
            (1f - (rb - ra).len / move).coerceIn(0f, 1f)
        if (w <= 0f) return lin
        val a0 = atan2(va.y, va.x)
        var da = atan2(vb.y, vb.x) - a0
        while (da > PI.toFloat()) da -= (2 * PI).toFloat()
        while (da < -PI.toFloat()) da += (2 * PI).toFloat()
        // Near-half-turns are ambiguous: swing through the preferred side (in front, or outward).
        if (abs(da) > Math.toRadians(150.0).toFloat()) {
            val mid = a0 + da / 2
            if (cos(mid) * prefer.x + sin(mid) * prefer.y < 0) da -= sign(da) * (2 * PI).toFloat()
        }
        val ang = a0 + da * t
        val onArc = rt + P(cos(ang), sin(ang)) * lerp(la, lb, t)
        return lerp(lin, onArc, w)
    }
    // Body pivoting over planted feet (push-ups, inchworm): the hips travel on an arc around the feet,
    // so straight legs stay straight instead of folding halfway.
    if (a.legs && (b.rf - a.rf).len < 6f) {
        base = base.copy(pelvis = arc(a.pelvis, b.pelvis, a.rf, b.rf, base.rf, base.pelvis, P(0f, 1f)))
    }
    val ja = joints(a, view); val jb = joints(b, view); val jt = joints(base, view)
    // SIDE: `side` is the way the figure faces. FRONT: it points out past the right shoulder.
    val outR = jt.side
    val outL = if (view == View.FRONT) jt.side * -1f else jt.side
    return base.copy(
        rh = arc(a.rh, b.rh, ja.rs, jb.rs, jt.rs, base.rh, outR),
        lh = arc(a.lh, b.lh, ja.ls, jb.ls, jt.ls, base.lh, outL),
        rf = arc(a.rf, b.rf, ja.rhip, jb.rhip, jt.rhip, base.rf, outR),
        lf = arc(a.lf, b.lf, ja.lhip, jb.lhip, jt.lhip, base.lf, outL),
    )
}

fun solve(pose: Pose, view: View): Rig {
    val d = dir(pose.torso)
    val j = joints(pose, view)
    val neck = j.neck
    val neckLen = (Body.NECK + Body.HEAD_R) * if (view == View.FRONT) pose.torsoLen / Body.TORSO else 1f
    val head = neck + dir(pose.torso + pose.head) * neckLen
    val side = j.side
    val front = view == View.FRONT
    val rs = j.rs; val ls = j.ls; val rhip = j.rhip; val lhip = j.lhip
    val e = pose.elbows
    val rArm = limb(rs, pose.rh, Body.UPPER_ARM, Body.FOREARM, e, pose.straightArms)
    val lArm = limb(ls, pose.lh, Body.UPPER_ARM, Body.FOREARM, if (front) -e else e, pose.straightArms)
    val rLeg = limb(rhip, pose.rf, Body.THIGH, Body.SHIN, 1, pose.straightLegs)
    val lLeg = limb(lhip, pose.lf, Body.THIGH, Body.SHIN, if (front) -1 else 1, pose.straightLegs)
    fun toe(l: Limb, s: Float, point: Float): P {
        val shin = (l.end - l.mid).norm()
        return if (front) l.end + shin * 5f + side * (4f * s)
        else l.end + shin.rot(90f - point) * Body.FOOT
    }
    return Rig(
        view, pose.pelvis, neck, head, d, rArm, lArm, rLeg, lLeg,
        toe(rLeg, 1f, pose.point), toe(lLeg, -1f, pose.lPoint ?: pose.point), pose.legs, pose.shrug,
    )
}
