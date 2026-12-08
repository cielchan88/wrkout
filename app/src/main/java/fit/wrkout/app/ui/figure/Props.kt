package fit.wrkout.app.ui.figure

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/** A point that may follow the body (a hand, an ankle) or stay fixed in the scene. */
typealias Pt = (Rig) -> P

val RH: Pt = { it.rArm.end }
val LH: Pt = { it.lArm.end }
val HANDS: Pt = { lerp(it.rArm.end, it.lArm.end, 0.5f) }
val RF: Pt = { it.rLeg.end }
val LF: Pt = { it.lLeg.end }
val RK: Pt = { it.rLeg.mid }
val LK: Pt = { it.lLeg.mid }
val RT: Pt = { it.rToe }
val NECK: Pt = { it.neck }
val PELVIS: Pt = { it.pelvis }
fun at(x: Number, y: Number): Pt { val q = p(x, y); return { q } }
fun Pt.off(dx: Number, dy: Number): Pt = { this(it) + p(dx, dy) }
/** A point on the shin, pushed out to the front (+) or back (−) of the leg: machine pads. */
fun shinPad(front: Float): Pt = { r -> val l = r.rLeg; lerp(l.mid, l.end, 0.82f) + (l.end - l.mid).norm().rot(90f) * front }

private val METAL = Color(0xFFA9B2C0)
private val IRON = Color(0xFF353A45)
private val FRAME = Color(0xFF2A2E36)
private val FRAME_EDGE = Color(0xFF474D59)
private val BAND = Color(0xFFFF8A3D)
private val CABLE = Color(0xFFBFC5CF)
private val PAD = Color(0xFF4A5262)
private val TOWEL = Color(0xFFCFE3F2)

class Xf(val map: (P) -> Offset, val s: Float)

sealed class Prop(val inFront: Boolean) {
    abstract fun points(r: Rig): List<P>
    abstract fun draw(d: DrawScope, r: Rig, x: Xf)
}

class Dumbbell(private val at: Pt) : Prop(true) {
    override fun points(r: Rig) = listOf(at(r))
    override fun draw(d: DrawScope, r: Rig, x: Xf) {
        val c = x.map(at(r))
        d.drawCircle(IRON, 7f * x.s, c)
        d.drawCircle(METAL, 7f * x.s, c, style = Stroke(2f * x.s))
        d.drawCircle(METAL, 2.2f * x.s, c)
    }
}

/** Barbell seen end-on: the near plate. */
class Plate(private val at: Pt, private val radius: Float = 18f) : Prop(true) {
    override fun points(r: Rig) = at(r).let { listOf(it + p(-radius, -radius), it + p(radius, radius)) }
    override fun draw(d: DrawScope, r: Rig, x: Xf) {
        val c = x.map(at(r))
        d.drawCircle(IRON.copy(alpha = 0.92f), radius * x.s, c)
        d.drawCircle(METAL, radius * x.s, c, style = Stroke(2.2f * x.s))
        d.drawCircle(METAL, radius * 0.55f * x.s, c, style = Stroke(1.2f * x.s))
        d.drawCircle(METAL, 2.6f * x.s, c)
    }
}

/** Barbell seen from the front, held at [a] and [b]: the bar runs on past the hands to plates seen edge-on. */
class FrontBarbell(private val a: Pt, private val b: Pt, private val radius: Float = 20f) : Prop(true) {
    private fun ends(r: Rig): Pair<P, P> {
        val pa = a(r); val pb = b(r); val u = (pb - pa).norm()
        return pa - u * 30f to pb + u * 30f
    }
    override fun points(r: Rig) = ends(r).let { (l, h) -> listOf(l + p(-8, -radius), h + p(8, radius)) }
    override fun draw(d: DrawScope, r: Rig, x: Xf) {
        val (l, h) = ends(r)
        val u = (h - l).norm()
        d.drawLine(METAL, x.map(l - u * 8f), x.map(h + u * 8f), 3f * x.s, StrokeCap.Round)
        for (c in listOf(l, h)) {
            val tl = x.map(c + p(-3.5, radius)); val br = x.map(c + p(3.5, -radius))
            val size = Size(br.x - tl.x, br.y - tl.y)
            d.drawRoundRect(IRON, tl, size, CornerRadius(2f * x.s))
            d.drawRoundRect(METAL, tl, size, CornerRadius(2f * x.s), style = Stroke(1.6f * x.s))
        }
    }
}

class Kettlebell(private val at: Pt) : Prop(true) {
    override fun points(r: Rig) = at(r).let { listOf(it, it + p(0, -22)) }
    override fun draw(d: DrawScope, r: Rig, x: Xf) {
        val h = at(r)
        d.drawCircle(METAL, 5f * x.s, x.map(h + p(0, -3)), style = Stroke(2.2f * x.s))
        d.drawCircle(IRON, 9.5f * x.s, x.map(h + p(0, -14)))
        d.drawCircle(METAL, 9.5f * x.s, x.map(h + p(0, -14)), style = Stroke(1.6f * x.s))
    }
}

class Handle(private val at: Pt) : Prop(true) {
    override fun points(r: Rig) = listOf(at(r))
    override fun draw(d: DrawScope, r: Rig, x: Xf) {
        d.drawCircle(METAL, 4f * x.s, x.map(at(r)), style = Stroke(2f * x.s))
    }
}

/** Cable from a pulley to a body point; drawn behind the body unless it crosses in front of it. */
class Cable(private val from: Pt, private val to: Pt, front: Boolean = false) : Prop(front) {
    override fun points(r: Rig) = listOf(from(r) + p(-6, -6), from(r) + p(6, 6))
    override fun draw(d: DrawScope, r: Rig, x: Xf) {
        d.drawLine(CABLE, x.map(from(r)), x.map(to(r)), 1.4f * x.s)
        d.drawCircle(FRAME_EDGE, 6f * x.s, x.map(from(r)))
        d.drawCircle(METAL, 6f * x.s, x.map(from(r)), style = Stroke(1.5f * x.s))
    }
}

class Band(private val from: Pt, private val to: Pt, front: Boolean = true) : Prop(front) {
    override fun points(r: Rig) = listOf(from(r))
    override fun draw(d: DrawScope, r: Rig, x: Xf) {
        d.drawLine(BAND, x.map(from(r)), x.map(to(r)), 2.6f * x.s, StrokeCap.Round)
    }
}

/** A towel or strap: a thick soft line. */
class Strap(private val from: Pt, private val to: Pt) : Prop(true) {
    override fun points(r: Rig) = listOf(from(r), to(r))
    override fun draw(d: DrawScope, r: Rig, x: Xf) {
        d.drawLine(TOWEL, x.map(from(r)), x.map(to(r)), 5f * x.s, StrokeCap.Round)
    }
}

class Block(private val x1: Float, private val y1: Float, private val x2: Float, private val y2: Float) : Prop(false) {
    constructor(x1: Number, y1: Number, x2: Number, y2: Number) : this(x1.toFloat(), y1.toFloat(), x2.toFloat(), y2.toFloat())
    override fun points(r: Rig) = listOf(P(x1, y1), P(x2, y2))
    override fun draw(d: DrawScope, r: Rig, x: Xf) {
        val tl = x.map(P(x1, y2)); val br = x.map(P(x2, y1))
        val size = Size(br.x - tl.x, br.y - tl.y)
        val cr = CornerRadius(3f * x.s)
        d.drawRoundRect(FRAME, tl, size, cr)
        d.drawRoundRect(FRAME_EDGE, tl, size, cr, style = Stroke(1.5f * x.s))
    }
}

class Pole(private val a: Pt, private val b: Pt, private val w: Float = 4f, private val front: Boolean = false) : Prop(front) {
    override fun points(r: Rig) = listOf(a(r), b(r))
    override fun draw(d: DrawScope, r: Rig, x: Xf) {
        d.drawLine(FRAME_EDGE, x.map(a(r)), x.map(b(r)), w * x.s, StrokeCap.Round)
    }
}

/** Machine pad or a bar seen end-on. */
class Pad(private val at: Pt, private val radius: Float = 7f, private val metal: Boolean = false) : Prop(true) {
    override fun points(r: Rig) = listOf(at(r))
    override fun draw(d: DrawScope, r: Rig, x: Xf) {
        val c = x.map(at(r))
        d.drawCircle(if (metal) METAL else PAD, radius * x.s, c)
        if (!metal) d.drawCircle(FRAME_EDGE, radius * x.s, c, style = Stroke(1.2f * x.s))
    }
}
