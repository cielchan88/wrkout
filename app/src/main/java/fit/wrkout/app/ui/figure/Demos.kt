package fit.wrkout.app.ui.figure

import kotlin.math.asin

/** Every exercise's demonstration, keyed by exercise id. */
object Demos {
    val byId: Map<String, Demo> by lazy { chestBack() + shouldersArms() + coreQuads() + lowerCardio() }
}

const val LEG = Body.THIGH + Body.SHIN

/** Standing upright, facing +x. */
internal fun stand(hands: P = p(4, 84), pelvisY: Number = 91, torso: Number = 90, feet: P = p(0, 7)) =
    Pose(p(0, pelvisY), torso.toFloat(), rh = hands, rf = feet)

/** Body held straight from a floor pivot (ankle or knee) up to shoulders at [shoulderY]: returns pelvis and torso angle. */
internal fun line(pivot: P, toPelvis: Float, shoulderY: Number): Pair<P, Float> {
    val sin = ((shoulderY.toFloat() - pivot.y) / (toPelvis + Body.TORSO)).coerceIn(-1f, 1f)
    val ang = Math.toDegrees(asin(sin.toDouble())).toFloat()
    return pivot + dir(ang) * toPelvis to ang
}

/** Like [line], for a body leaning back (head toward −x of the pivot): doorway rows, table rows. */
internal fun lineBack(pivot: P, toPelvis: Float, shoulderY: Number): Pair<P, Float> {
    val (_, ang) = line(pivot, toPelvis, shoulderY)
    return pivot + dir(180f - ang) * toPelvis to 180f - ang
}

internal fun shoulderOf(pelvis: P, torso: Float) = pelvis + dir(torso) * Body.TORSO

/** Leaning back from the feet at (42, 7), body straight, hands on a door frame. */
internal fun doorLean(shoulderY: Number, hands: P): Pose {
    val (pelvis, ang) = lineBack(p(42, 7), LEG, shoulderY)
    return Pose(pelvis, ang, rh = hands, rf = p(42, 7))
}

/** Leg-press sled: seat, back rest and rail (hips at (0, 40)). */
internal fun legPressSled(): List<Prop> =
    listOf(Block(-30, 0, 15, 26), Pole(at(-7.7, 30.8), at(-65.2, 79), 9f), Pole(at(30, 40), at(120, 130), 4f))

/** Seat and back pad of an incline bench (about 50°) with the hips at (0, 52). */
internal fun inclineBench(): List<Prop> = listOf(
    Block(-12, 38, 26, 46), Pole(at(6, 0), at(6, 38), 5f), Pole(at(-9.2, 44.3), at(-54.2, 97.9), 9f),
)

/** Straight-body plank pose on the toes ([ankle]) or knees ([knee]), with hands at [hands]. */
internal fun plank(ankle: P? = null, knee: P? = null, shoulderY: Number, hands: (P) -> P): Pose {
    val pivot = knee ?: ankle!!
    val (pelvis, ang) = line(pivot, if (knee != null) Body.THIGH else LEG, shoulderY)
    val foot = knee?.let { it + p(-40, 4) } ?: ankle!!
    // Kneeling: top of the foot rests flat on the floor.
    return Pose(pelvis, ang, rh = hands(shoulderOf(pelvis, ang)), rf = foot, point = if (knee != null) 90f else 0f)
}

/** Push-up family: hands planted under the top-position shoulders, body pivots on the toes or knees. */
internal fun pushUp(
    ankle: P? = null, knee: P? = null, handY: Number = 2, handDx: Number = 0,
    props: List<Prop> = emptyList(), moveMs: Int = 900,
): Demo {
    val hy = handY.toFloat()
    val top = plank(ankle, knee, hy + 56f) { s -> p(s.x + handDx.toFloat(), hy) }
    val bottom = plank(ankle, knee, hy + 20f) { top.rh }
    // Still image: the top position (arms straight) reads as a push-up; the bottom looks like lying down.
    return Demo(listOf(top, bottom), props = props, moveMs = moveMs, thumb = 0)
}

/** Lying on the back (head toward −x) with knees bent and feet flat. */
internal fun supine(
    hands: P, pelvis: P = p(20, 10), torso: Number = 180, feet: P = p(56, 7), lf: P = feet,
    lh: P = hands, head: Number = 0, point: Number = 0, straightArms: Boolean = false,
) = Pose(
    pelvis, torso.toFloat(), rh = hands, lh = lh, rf = feet, lf = lf, head = head.toFloat(), point = point.toFloat(),
    straightArms = straightArms,
)

/** FRONT-view mirror image (left ↔ right). */
internal fun Pose.mirror(): Pose {
    fun m(q: P) = P(-q.x, q.y)
    return copy(pelvis = m(pelvis), torso = 180f - torso, rh = m(lh), lh = m(rh), rf = m(lf), lf = m(rf))
}

/** A flat bench whose top is at [top], spanning x1..x2, with two legs. */
internal fun bench(x1: Number, x2: Number, top: Number = 45): List<Prop> {
    val a = x1.toFloat(); val b = x2.toFloat(); val t = top.toFloat()
    return listOf(
        Pole(at(a + 8, 0), at(a + 8, t - 6), 4f), Pole(at(b - 8, 0), at(b - 8, t - 6), 4f),
        Block(a, t - 7, b, t),
    )
}

/** Machine column with a pulley at [y] and its cable to [to]. */
internal fun pulley(x: Number, y: Number, to: Pt) = listOf(Block(x.toFloat() - 4, 0f, x.toFloat() + 4, maxOf(y.toFloat() + 12, 40f)), Cable(at(x, y), to))
