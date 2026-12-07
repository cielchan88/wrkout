package fit.wrkout.app.ui.figure

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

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
)

fun lerp(a: Pose, b: Pose, t: Float) = a.copy(
    pelvis = lerp(a.pelvis, b.pelvis, t), torso = lerp(a.torso, b.torso, t),
    rh = lerp(a.rh, b.rh, t), lh = lerp(a.lh, b.lh, t), rf = lerp(a.rf, b.rf, t), lf = lerp(a.lf, b.lf, t),
    head = lerp(a.head, b.head, t), point = lerp(a.point, b.point, t),
    lPoint = if (a.lPoint == null && b.lPoint == null) null else lerp(a.lPoint ?: a.point, b.lPoint ?: b.point, t), torsoLen = lerp(a.torsoLen, b.torsoLen, t),
)

class Limb(val root: P, val mid: P, val end: P, val reach: Float)

class Rig(
    val view: View,
    val pelvis: P, val neck: P, val head: P, val torsoDir: P,
    val rArm: Limb, val lArm: Limb, val rLeg: Limb, val lLeg: Limb,
    val rToe: P, val lToe: P, val legs: Boolean,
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
        return Limb(root, lerp(root, end, a / (a + b)), end, reach)
    }
    val dc = dist.coerceIn(abs(a - b) + 0.01f, a + b - 0.01f)
    val base = atan2(v.y, v.x)
    val cosA = ((a * a + dc * dc - b * b) / (2 * a * dc)).coerceIn(-1f, 1f)
    val ang = base + sign * acos(cosA)
    val mid = root + P(cos(ang), sin(ang)) * a
    return Limb(root, mid, mid + (target - mid).norm() * b, reach)
}

fun solve(pose: Pose, view: View): Rig {
    val d = dir(pose.torso)
    val neck = pose.pelvis + d * pose.torsoLen
    val neckLen = (Body.NECK + Body.HEAD_R) * if (view == View.FRONT) pose.torsoLen / Body.TORSO else 1f
    val head = neck + dir(pose.torso + pose.head) * neckLen
    val side = P(d.y, -d.x) // screen-right when upright
    val front = view == View.FRONT
    val rs = if (front) neck + side * Body.SHOULDER_HALF else neck
    val ls = if (front) neck - side * Body.SHOULDER_HALF else neck
    val rhip = if (front) pose.pelvis + side * Body.HIP_HALF else pose.pelvis
    val lhip = if (front) pose.pelvis - side * Body.HIP_HALF else pose.pelvis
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
        toe(rLeg, 1f, pose.point), toe(lLeg, -1f, pose.lPoint ?: pose.point), pose.legs,
    )
}
