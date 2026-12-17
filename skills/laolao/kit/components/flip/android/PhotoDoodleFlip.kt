// 文件最上面的 package 请按自己项目的包名补上
import android.view.HapticFeedbackConstants
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Camera as ACamera
import android.graphics.Canvas as ACanvas
import android.graphics.LinearGradient
import android.graphics.Matrix as AMatrix
import android.graphics.Paint as APaint
import android.graphics.Path as APath
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// 照片 ⇄ 涂鸦翻转卡：时间线、弹簧、两面的画法和 iOS 版一致（照搬参考实现）。
// 卡面里不动的部分（远景、小路、影子、小孩、气球、纸）先画成位图，动的部分每帧画；3D 翻转用 android.graphics.Camera
private const val FL_LOOP = 5.3; private const val FL_A = 0.70; private const val FL_B = 3.35; private const val FL_R = 25.0
private fun flC01(x: Double) = x.coerceIn(0.0, 1.0)
private fun flSmooth(x: Double): Double { val c = flC01(x); return c * c * (3 - 2 * c) }
private fun flSeg(d: Double, a: Double, b: Double) = flSmooth((d - a) / (b - a))
private fun flSpring(u: Double): Double { if (u <= 0) return 0.0; val z = 0.62; val w = 7.5; val wd = w * sqrt(1 - z * z); return 1 - exp(-z * w * u) * (cos(wd * u) + (z * w / wd) * sin(wd * u)) }
private fun flLift(u: Double): Double { if (u <= 0 || u >= 0.95) return 0.0; val s = sin(PI * u / 0.95); return s * s }
private fun flBackOut(x: Double): Double { val c = flC01(x) - 1; return 1 + 2.4 * c * c * c + 1.4 * c * c }
private fun flC(r: Double, g: Double, b: Double, a: Double = 1.0) = android.graphics.Color.argb((flC01(a) * 255).roundToInt(), (r * 255).roundToInt(), (g * 255).roundToInt(), (b * 255).roundToInt())
private fun flC(c: DoubleArray, a: Double = 1.0) = flC(c[0], c[1], c[2], a)
private fun flRnd(a: Int, b: Int): Double { val x = sin(a * 127.1 + b * 311.7 + 1.3) * 43758.5453; return (x - floor(x)) * 2 - 1 }
private fun F(v: Double) = v.toFloat()

private class FlFrame(val t: Double, val angle: Double, val doodle: Boolean, val draw: Double, val pop: Double, val lift: Double, val tiltX: Double)

// —— 卡片模型：自动脚本 / 手动弹簧 ——
private class DoodleFlipModel(val onFace: () -> Unit) {
    private var origin = -1.0; private var autoOrigin = 0.72; private var manual = false; private var angle = 0.0; private var vel = 0.0; private var target = 0.0
    private var dragging = false; private var dragBase = 0.0; private var dragX = 0.0; private var dragY = 0.0; private var lastTouch = -100.0; private var now = 0.0
    private var doodle = false; private var changedAt = -100.0; private var lift = 0.0; private var tiltX = 0.0
    fun step(abs: Double): FlFrame {
        if (origin < 0) origin = abs
        val t = abs - origin; val dt = (t - now).coerceIn(0.0, 0.05); now = t
        if (manual) {
            if (dragging) { val na = dragBase + dragX * 0.75; if (dt > 0) vel = vel * 0.6 + ((na - angle) / dt) * 0.4; angle = na }
            else { val h = dt / 4; repeat(4) { val acc = -130 * (angle - target) - 13.5 * vel; vel += acc * h; angle += vel * h } }
            val busy = dragging || abs(target - angle) > 4
            lift += ((if (busy) 1.0 else 0.0) - lift) * min(1.0, dt * 9)
            val tx = if (dragging) (-dragY * 0.09).coerceIn(-14.0, 14.0) else 0.0
            tiltX += (tx - tiltX) * min(1.0, dt * 10)
            if (!dragging && t - lastTouch > 2.4 && abs(angle - target) < 0.3 && abs(vel) < 2) { manual = false; autoOrigin = t - (if (cos(target * PI / 180) < 0) 2.75 else 0.0) }
        }
        if (!manual) {
            var tau = (t - autoOrigin) % FL_LOOP; if (tau < 0) tau += FL_LOOP
            angle = 180 * (flSpring(tau - FL_A) + flSpring(tau - FL_B)); lift = flLift(tau - FL_A) + flLift(tau - FL_B)
            tiltX += (0 - tiltX) * min(1.0, dt * 10); vel = 0.0
        }
        val isD = cos(angle * PI / 180) < 0
        if (isD != doodle) { doodle = isD; changedAt = t; if (manual) onFace() }   // 手动翻到另一面时轻震（原版没有震动）
        var a = angle % 360; if (a < 0) a += 360
        var pop = if (doodle) flBackOut((t - changedAt - 0.22) / 0.5) * (if (t - changedAt > 0.22) 1 else 0) else 1 - flC01((t - changedAt) / 0.16)
        if (changedAt < -50) pop = 0.0
        return FlFrame(t, a, doodle, if (doodle) flC01((t - changedAt - 0.04) / 1.25) else 0.0, pop, lift, tiltX)
    }
    private fun enter() { if (!manual) { manual = true; target = (angle / 180).roundToInt() * 180.0; vel = 0.0 }; lastTouch = now }
    fun dragChanged(dx: Double, dy: Double) { enter(); if (!dragging) { dragging = true; dragBase = angle }; dragX = dx; dragY = dy }
    fun flip() { enter(); target = ((angle / 180).roundToInt() + 1) * 180.0; vel += 240; lastTouch = now }
    fun dragEnded(dx: Double, dy: Double) {
        enter(); dragging = false
        if (abs(dx) < 8 && abs(dy) < 8) flip() else { val v = vel.coerceIn(-900.0, 900.0); target = ((angle + v * 0.16) / 180).roundToInt() * 180.0 }
        lastTouch = now
    }
}

// —— 手绘线：先展平成点列，方便按长度「一笔一笔」画出来 ——
private class FlPts { var x = DoubleArray(48); var y = DoubleArray(48); var n = 0
    fun add(px: Double, py: Double) { if (n == x.size) { x = x.copyOf(n * 2); y = y.copyOf(n * 2) }; x[n] = px; y[n] = py; n++ } }
private fun pt(x: Double, y: Double) = doubleArrayOf(x, y)
private fun FlPts.quad(ax: Double, ay: Double, cx: Double, cy: Double, bx: Double, by: Double) { for (i in 1..6) { val u = i / 6.0; val v = 1 - u; add(v * v * ax + 2 * v * u * cx + u * u * bx, v * v * ay + 2 * v * u * cy + u * u * by) } }
private fun smoothPts(p: List<DoubleArray>, closed: Boolean): FlPts {
    val out = FlPts(); val n = p.size; if (n < 2) return out
    fun mid(a: DoubleArray, b: DoubleArray) = pt((a[0] + b[0]) / 2, (a[1] + b[1]) / 2)
    if (closed) { var cur = mid(p[n - 1], p[0]); out.add(cur[0], cur[1]); for (i in 0 until n) { val to = mid(p[i], p[(i + 1) % n]); out.quad(cur[0], cur[1], p[i][0], p[i][1], to[0], to[1]); cur = to }; return out }
    out.add(p[0][0], p[0][1]); if (n == 2) { out.add(p[1][0], p[1][1]); return out }
    var cur = p[0]
    for (i in 1 until n - 1) { val to = if (i == n - 2) p[n - 1] else mid(p[i], p[i + 1]); out.quad(cur[0], cur[1], p[i][0], p[i][1], to[0], to[1]); cur = to }
    return out
}
/** 把折线细分并抖动成手绘线 */
private fun wobble(pts: List<DoubleArray>, seed: Int, amp: Double, closed: Boolean = false, step: Double = 9.0): FlPts {
    val out = ArrayList<DoubleArray>(); val n = pts.size; var k = 0
    for (i in 0 until (if (closed) n else n - 1)) {
        val a = pts[i]; val b = pts[(i + 1) % n]; val m = max(1, ceil(hypot(b[0] - a[0], b[1] - a[1]) / step).toInt())
        for (j in 0 until m) { val u = j.toDouble() / m; out.add(pt(a[0] + (b[0] - a[0]) * u + flRnd(seed, k) * amp, a[1] + (b[1] - a[1]) * u + flRnd(seed + 57, k) * amp)); k++ }
    }
    if (!closed) { val l = pts[n - 1]; out.add(pt(l[0] + flRnd(seed, k) * amp, l[1] + flRnd(seed + 57, k) * amp)) }
    return smoothPts(out, closed)
}
private fun wobCircle(cx: Double, cy: Double, rx: Double, ry: Double, seed: Int, amp: Double, n: Int = 13, over: Double = 0.12): FlPts {
    val total = (n * (1 + over)).toInt(); val a0 = flRnd(seed, 99) * 3
    return smoothPts((0..total).map { i -> val a = a0 + i.toDouble() / n * 2 * PI; val j = 1 + flRnd(seed, i) * amp / max(rx, 1.0) + i * 0.004; pt(cx + cos(a) * rx * j, cy + sin(a) * ry * j) }, false)
}
/** 锯齿状蜡笔填充：rows 行，每行左右边界由 span(u) 给出 */
private fun zigzag(rows: Int, seed: Int, y0: Double, y1: Double, amp: Double, span: (Double) -> DoubleArray): FlPts {
    val out = FlPts()
    for (k in 0..rows) { val u = k.toDouble() / rows; val y = y0 + (y1 - y0) * u; val s = span(u); out.add((if (k % 2 == 0) s[0] else s[1]) + flRnd(seed, k) * amp, y + flRnd(seed + 9, k) * amp * 0.6) }
    return out
}
private fun circleSpan(cx: Double, r: Double, u: Double): DoubleArray { val y = (u * 2 - 1) * r; val w = sqrt(max(0.0, r * r - y * y)) * 0.9; return doubleArrayOf(cx - w, cx + w) }
private fun pose(t: Double): List<DoubleArray> { val w = 2 * PI / FL_LOOP; return listOf(pt(108.0, 100.0), pt(158.0, 76.0), pt(207.0, 106.0)).mapIndexed { i, b -> pt(b[0] + 5.5 * sin(w * t + i * 1.3) + 2 * sin(w * 3 * t + i * 2.0), b[1] + 3 * sin(w * 2 * t + i * 2.1)) } }
private val FL_HAND = pt(151.0, 199.0)

private val INK = doubleArrayOf(0.13, 0.12, 0.16); private val RED = doubleArrayOf(0.93, 0.25, 0.22); private val YEL = doubleArrayOf(0.99, 0.75, 0.12)
private val BLU = doubleArrayOf(0.18, 0.36, 0.88); private val GRN = doubleArrayOf(0.22, 0.62, 0.36); private val ORG = doubleArrayOf(0.98, 0.52, 0.18)

/** 按 q 像素 / 单位 画好的贴图；(x, y, w, h) 是它在卡面坐标（300 × 400）里的位置 */
private class FlSprite(val bmp: Bitmap, val x: Double, val y: Double, val w: Double, val h: Double)

private class FlipPainter {
    private val f = APaint(APaint.ANTI_ALIAS_FLAG or APaint.FILTER_BITMAP_FLAG); private val l = APaint(APaint.ANTI_ALIAS_FLAG).apply { style = APaint.Style.STROKE; strokeCap = APaint.Cap.ROUND; strokeJoin = APaint.Join.ROUND }
    private val tp = APaint(APaint.ANTI_ALIAS_FLAG); private val path = APath(); private val cam = ACamera(); private val m = AMatrix()
    private var q = 0.0; private var back: FlSprite? = null; private var shadow: FlSprite? = null; private var kid: FlSprite? = null; private var balloons = listOf<FlSprite>(); private var paper: FlSprite? = null
    var cw = 200.0; var ch = 266.0; var cx = 0.0; var cy = 0.0; var btnX = 0.0; var btnY = 0.0; var btnW = 160.0; val btnH = 44.0

    private fun sprite(x: Double, y: Double, w: Double, h: Double, draw: (ACanvas) -> Unit): FlSprite {
        val bmp = Bitmap.createBitmap(max(1, ceil(w * q).toInt()), max(1, ceil(h * q).toInt()), Bitmap.Config.ARGB_8888)
        val c = ACanvas(bmp); c.scale(F(q), F(q)); c.translate(F(-x), F(-y)); draw(c); return FlSprite(bmp, x, y, w, h)
    }
    private fun put(c: ACanvas, s: FlSprite, dx: Double = 0.0, dy: Double = 0.0) { f.shader = null; f.alpha = 255; c.drawBitmap(s.bmp, null, RectF(F(s.x + dx), F(s.y + dy), F(s.x + dx + s.w), F(s.y + dy + s.h)), f) }
    private fun oval(cx: Double, cy: Double, rx: Double, ry: Double) = RectF(F(cx - rx), F(cy - ry), F(cx + rx), F(cy + ry))
    private fun lin(x0: Double, y0: Double, x1: Double, y1: Double, cols: IntArray, pos: FloatArray?) = LinearGradient(F(x0), F(y0), F(x1), F(y1), cols, pos, Shader.TileMode.CLAMP)
    /** 起始半径不为 0 的径向渐变：用色标位置模拟 */
    private fun rad(x: Double, y: Double, r0: Double, r1: Double, cols: IntArray, pos: FloatArray): RadialGradient {
        val p0 = F(r0 / r1); return RadialGradient(F(x), F(y), F(r1), cols, FloatArray(pos.size) { p0 + (1 - p0) * pos[it] }, Shader.TileMode.CLAMP)
    }

    // —— 静态贴图 ——
    private fun build(nq: Double) {
        q = nq; val sun = pt(222.0, 232.0)
        back = sprite(0.0, 0.0, 300.0, 400.0) { c ->
            val p = APaint(APaint.ANTI_ALIAS_FLAG)
            p.shader = rad(sun[0], sun[1], 0.0, 150.0, intArrayOf(flC(1.0, 0.86, 0.6, 0.95), flC(1.0, 0.6, 0.3, 0.45), flC(1.0, 0.5, 0.3, 0.0)), floatArrayOf(0f, 0.5f, 1f)); c.drawRect(0f, 0f, 300f, 400f, p)
            p.shader = null; p.color = flC(1.0, 0.96, 0.84); c.drawCircle(F(sun[0]), F(sun[1]), 15f, p)
            val hill = APath(); hill.moveTo(0f, 400f); var x = 0.0; while (x <= 300) { hill.lineTo(F(x), F(222 - 16 * sin(x * 0.017 + 0.6) - 7 * sin(x * 0.045 + 2))); x += 4 }; hill.lineTo(300f, 400f); hill.close()
            p.color = flC(0.25, 0.20, 0.32); c.drawPath(hill, p)
            val trees = APath(); trees.moveTo(0f, 400f); x = 0.0
            while (x <= 300) { val u = x / 11; val tri = abs(u - floor(u) - 0.5) * 2; val big = 12 + 9 * sin(x * 0.031 + 1) + 6 * sin(x * 0.011); val gap = 1 - 0.75 * exp(-((x - 222) / 34).pow(2))
                trees.lineTo(F(x), F(236 - ((1 - tri) * (9 + 5 * flRnd(8, floor(u).toInt())) + big) * gap)); x += 1.5 }
            trees.lineTo(300f, 400f); trees.close(); p.color = flC(0.045, 0.085, 0.10); c.drawPath(trees, p)
            p.shader = lin(0.0, 234.0, 0.0, 400.0, intArrayOf(flC(0.20, 0.25, 0.13), flC(0.07, 0.15, 0.09), flC(0.02, 0.06, 0.05)), null); c.drawRect(0f, 234f, 300f, 400f, p)
            p.shader = rad(sun[0], 236.0, 0.0, 130.0, intArrayOf(flC(1.0, 0.62, 0.28, 0.5), flC(1.0, 0.6, 0.3, 0.0)), floatArrayOf(0f, 1f)); c.drawRect(0f, 234f, 300f, 400f, p)
            val road = APath(); road.moveTo(196f, 236f); road.quadTo(150f, 290f, 40f, 400f); road.lineTo(215f, 400f); road.quadTo(196f, 300f, 204f, 236f); road.close()   // 小路（模糊）
            p.shader = lin(0.0, 236.0, 0.0, 400.0, intArrayOf(flC(0.95, 0.66, 0.40, 0.75), flC(0.42, 0.34, 0.26, 0.5), flC(0.16, 0.15, 0.13, 0.4)), null); p.maskFilter = BlurMaskFilter(3f, BlurMaskFilter.Blur.NORMAL); c.drawPath(road, p)
        }
        shadow = sprite(15.0, 275.0, 130.0, 70.0) { c ->   // 小孩的影子
            val p = APaint(APaint.ANTI_ALIAS_FLAG).apply { color = flC(0.0, 0.02, 0.03, 0.55); maskFilter = BlurMaskFilter(4f, BlurMaskFilter.Blur.NORMAL) }
            c.drawPath(APath().apply { moveTo(108f, 292f); lineTo(130f, 292f); lineTo(70f, 330f); lineTo(34f, 326f); close() }, p)
        }
        kid = sprite(80.0, 170.0, 90.0, 130.0) { c ->   // 小孩（背影，逆光）
            val p = APaint(APaint.ANTI_ALIAS_FLAG); val skin = flC(0.80, 0.56, 0.44)
            fun rr(x: Double, y: Double, w: Double, h: Double, r: Double, col: Int) { p.color = col; c.drawRoundRect(RectF(F(x), F(y), F(x + w), F(y + h)), F(r), F(r), p) }
            rr(106.5, 262.0, 8.5, 29.0, 4.0, skin); rr(121.0, 262.0, 8.5, 29.0, 4.0, skin); rr(104.5, 287.0, 12.0, 7.0, 3.5, flC(0.9, 0.88, 0.86)); rr(119.5, 287.0, 12.0, 7.0, 3.5, flC(0.9, 0.88, 0.86))
            val arm = APaint(APaint.ANTI_ALIAS_FLAG).apply { style = APaint.Style.STROKE; strokeWidth = 6f; strokeCap = APaint.Cap.ROUND; color = skin }
            c.drawLine(104f, 219f, 98.5f, 241f, arm); c.drawLine(132f, 218f, F(FL_HAND[0]), F(FL_HAND[1]), arm)
            rr(102.0, 244.0, 32.0, 22.0, 5.0, flC(0.16, 0.22, 0.42))
            p.color = flC(0.95, 0.93, 0.90); c.drawPath(APath().apply { moveTo(100f, 219f); quadTo(101f, 211f, 111f, 210f); lineTo(125f, 210f); quadTo(135f, 211f, 136f, 219f); lineTo(135.5f, 250f); quadTo(118f, 254f, 100.5f, 250f); close() }, p)
            p.color = skin; c.drawRect(114f, 204f, 122f, 212f, p); c.drawOval(oval(106.0, 196.5, 2.5, 3.5), p); c.drawOval(oval(130.0, 196.5, 2.5, 3.5), p)
            p.shader = rad(124.0, 190.0, 0.0, 20.0, intArrayOf(flC(0.30, 0.19, 0.13), flC(0.12, 0.07, 0.06)), floatArrayOf(0f, 1f)); c.drawOval(oval(118.0, 195.5, 13.0, 13.5), p)
            p.shader = lin(98.0, 0.0, 137.0, 0.0, intArrayOf(flC(0.03, 0.06, 0.16, 0.62), flC(0.05, 0.08, 0.18, 0.42), flC(1.0, 0.62, 0.30, 0.55), flC(1.0, 0.80, 0.50, 0.85)), floatArrayOf(0f, 0.62f, 0.88f, 1f))
            p.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP); c.drawRect(80f, 170f, 170f, 300f, p)   // 逆光：左侧冷暗、右侧暖色轮廓光
        }
        val cols = listOf(listOf(doubleArrayOf(1.0, 0.52, 0.42), doubleArrayOf(0.86, 0.16, 0.14), doubleArrayOf(0.33, 0.03, 0.08)), listOf(doubleArrayOf(1.0, 0.93, 0.55), doubleArrayOf(0.96, 0.70, 0.10), doubleArrayOf(0.48, 0.25, 0.02)),
            listOf(doubleArrayOf(0.55, 0.72, 1.0), doubleArrayOf(0.16, 0.33, 0.86), doubleArrayOf(0.03, 0.07, 0.34)))
        balloons = cols.map { cl ->   // 气球（以气球中心为原点）
            val r = FL_R
            sprite(-r - 6, -r - 6, 2 * r + 12, 2 * r + 18) { c ->
                val p = APaint(APaint.ANTI_ALIAS_FLAG); p.color = flC(cl[2])
                c.drawPath(APath().apply { moveTo(0f, F(r + 0.5)); lineTo(-3f, F(r + 5.5)); lineTo(3f, F(r + 5.5)); close() }, p)
                val body = APath().apply { addOval(oval(0.0, 0.04 * r, 0.9 * r, 1.04 * r), APath.Direction.CW) }
                p.shader = rad(r * 0.42, -r * 0.05, 0.0, r * 1.75, intArrayOf(flC(cl[0]), flC(cl[1]), flC(cl[2])), floatArrayOf(0f, 0.45f, 1f)); c.drawPath(body, p)
                c.save(); c.clipPath(body)   // 落日的暖色边光 + 天空的冷高光
                val s = APaint(APaint.ANTI_ALIAS_FLAG).apply { style = APaint.Style.STROKE; strokeWidth = 3f; maskFilter = BlurMaskFilter(2.5f, BlurMaskFilter.Blur.NORMAL)
                    shader = lin(-r * 0.2, -r, r, r, intArrayOf(flC(1.0, 0.85, 0.6, 0.0), flC(1.0, 0.85, 0.6, 0.85)), null) }
                c.drawOval(oval(0.0, 0.04 * r, 0.9 * r - 1.5, 1.04 * r - 1.5), s)
                c.drawOval(oval(-r * 0.34, -r * 0.41, r * 0.21, r * 0.31), APaint(APaint.ANTI_ALIAS_FLAG).apply { color = flC(0.85, 0.92, 1.0, 0.5); maskFilter = BlurMaskFilter(2.5f, BlurMaskFilter.Blur.NORMAL) })
                c.restore()
            }
        }
        paper = sprite(0.0, 0.0, 300.0, 400.0) { c ->
            val p = APaint(APaint.ANTI_ALIAS_FLAG); p.shader = lin(0.0, 0.0, 300.0, 400.0, intArrayOf(flC(1.0, 0.995, 0.985), flC(0.985, 0.975, 0.955)), null); c.drawRect(0f, 0f, 300f, 400f, p)
            p.shader = null; p.color = flC(0.5, 0.42, 0.3, 0.07)
            for (i in 0 until 150) c.drawCircle(F((flRnd(41, i) * 0.5 + 0.5) * 300 + 0.7), F((flRnd(42, i) * 0.5 + 0.5) * 400 + 0.7), 0.7f, p)
        }
    }

    // 按长度比例 k 画出点列的前一段
    private fun strokeTrim(c: ACanvas, p: FlPts, color: Int, w: Double, k: Double) {
        if (k <= 0.001 || p.n < 2) return
        var total = 0.0; for (i in 1 until p.n) total += hypot(p.x[i] - p.x[i - 1], p.y[i] - p.y[i - 1])
        val end = total * min(1.0, k); var acc = 0.0
        path.reset(); path.moveTo(F(p.x[0]), F(p.y[0]))
        for (i in 1 until p.n) {
            val seg = hypot(p.x[i] - p.x[i - 1], p.y[i] - p.y[i - 1])
            if (acc + seg <= end) { path.lineTo(F(p.x[i]), F(p.y[i])); acc += seg }
            else { val u = (end - acc) / max(1e-6, seg); path.lineTo(F(p.x[i - 1] + (p.x[i] - p.x[i - 1]) * u), F(p.y[i - 1] + (p.y[i] - p.y[i - 1]) * u)); break }
        }
        l.shader = null; l.color = color; l.strokeWidth = F(w); c.drawPath(path, l)
    }

    // —— 照片面 ——
    private fun drawPhoto(c: ACanvas, fr: FlFrame) {
        val t = fr.t; val w = 2 * PI / FL_LOOP; val b = pose(t)
        f.shader = lin(0.0, 0.0, 0.0, 400.0, intArrayOf(flC(0.03, 0.05, 0.15), flC(0.08, 0.16, 0.33), flC(0.36, 0.30, 0.44), flC(0.93, 0.52, 0.32), flC(0.99, 0.74, 0.42)), floatArrayOf(0f, 0.30f, 0.47f, 0.565f, 0.60f)); c.drawRect(0f, 0f, 300f, 400f, f); f.shader = null
        for (i in 0 until 26) {   // 星
            val x = (flRnd(3, i) * 0.5 + 0.5) * 300; val y = (flRnd(4, i) * 0.5 + 0.5) * 150; val tw = 0.45 + 0.4 * sin(w * 2 * t + i * 1.7); val s = 0.7 + (flRnd(5, i) * 0.5 + 0.5) * 0.9
            f.color = flC(1.0, 0.96, 0.9, tw * (1 - y / 190)); c.drawOval(RectF(F(x), F(y), F(x + s), F(y + s)), f)
        }
        put(c, back!!)
        l.shader = null
        for (i in 0 until 110) {   // 草叶
            val gx = (flRnd(11, i) * 0.5 + 0.5) * 300; val depth = flRnd(12, i) * 0.5 + 0.5; val gy = 240 + depth * depth * 165; val h = 5 + depth * 20; val sway = sin(w * 2 * t + gx * 0.05 + depth * 3) * (1.5 + depth * 4)
            val warm = exp(-((gx - 222) / 80).pow(2)) * (1 - depth)
            path.reset(); path.moveTo(F(gx), F(gy)); path.quadTo(F(gx + flRnd(14, i) * 2), F(gy - h * 0.6), F(gx + sway + flRnd(13, i) * 4), F(gy - h))
            l.color = flC(0.10 + 0.55 * warm, 0.24 + 0.22 * warm - depth * 0.08, 0.10, 0.85); l.strokeWidth = F(0.8 + depth * 1.2); c.drawPath(path, l)
        }
        put(c, shadow!!)
        for (i in 0 until 3) {   // 气球线
            val bx = b[i][0]; val by = b[i][1] + FL_R + 5
            path.reset(); path.moveTo(F(FL_HAND[0]), F(FL_HAND[1])); path.quadTo(F((FL_HAND[0] + bx) / 2 + (i - 1) * 5), F((FL_HAND[1] + by) / 2 + 6), F(bx), F(by))
            l.color = flC(1.0, 0.9, 0.8, 0.55); l.strokeWidth = 0.7f; c.drawPath(path, l)
        }
        put(c, kid!!)
        balloons.forEachIndexed { i, s -> put(c, s, b[i][0], b[i][1]) }
        f.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)   // 萤火 / 散景（叠加发光）
        for (i in 0 until 16) {
            val bx = (flRnd(21, i) * 0.5 + 0.5) * 300 + 9 * sin(w * t + i * 1.9); val by = 215 + (flRnd(22, i) * 0.5 + 0.5) * 170 + 7 * sin(w * 2 * t + i * 0.7)
            val fl = 0.5 + 0.5 * sin(w * 3 * t + i * 2.3); val r = 1.2 + (flRnd(23, i) * 0.5 + 0.5) * 5.5
            f.shader = RadialGradient(F(bx), F(by), F(r * 2.2), flC(1.0, 0.85, 0.45, 0.20 * fl), flC(1.0, 0.7, 0.3, 0.0), Shader.TileMode.CLAMP); c.drawCircle(F(bx), F(by), F(r * 2.2), f); f.shader = null
            f.color = flC(1.0, 0.93, 0.6, 0.75 * fl); c.drawCircle(F(bx), F(by), 0.9f, f)
        }
        f.xfermode = null
        f.shader = rad(160.0, 205.0, 110.0, 285.0, intArrayOf(flC(0.0, 0.0, 0.0, 0.0), flC(0.0, 0.0, 0.03, 0.12), flC(0.0, 0.0, 0.04, 0.62)), floatArrayOf(0f, 0.5f, 1f)); c.drawRect(0f, 0f, 300f, 400f, f); f.shader = null   // 暗角
        val gs = floor(t * 30).toInt() % 64   // 胶片颗粒
        for (bright in listOf(true, false)) {
            path.reset(); var i = if (bright) 0 else 1
            while (i < 360) { val gx = (flRnd(31 + gs, i) * 0.5 + 0.5) * 300; val gy = (flRnd(131 + gs, i) * 0.5 + 0.5) * 400; path.addRect(F(gx), F(gy), F(gx + 1.1), F(gy + 1.1), APath.Direction.CW); i += 2 }
            f.color = if (bright) flC(1.0, 1.0, 1.0, 0.07) else flC(0.0, 0.0, 0.0, 0.10); c.drawPath(path, f)
        }
    }

    // —— 涂鸦面 ——
    private fun drawDoodle(c: ACanvas, fr: FlFrame) {
        val t = fr.t; val d = fr.draw; val boil = floor(t * 7).toInt() % 4; val b = pose(t)   // 线条沸腾：每 1/7 秒换一套抖动
        put(c, paper!!)
        fun st(p: FlPts, col: Int, w: Double, a: Double, bb: Double) = strokeTrim(c, p, col, w, flSeg(d, a, bb))
        st(wobble(listOf(pt(34.0, 296.0), pt(150.0, 293.0), pt(268.0, 297.0)), 100 + boil, 1.3), flC(INK, 0.85), 1.6, 0.0, 0.22)   // 地平线
        val sx = 226.0; val sy = 262.0   // 小太阳（和照片里的落日同位）
        st(zigzag(9, 110 + boil, sy - 11, sy + 11, 1.2) { u -> circleSpan(sx, 12.0, u) }, flC(ORG, 0.9), 3.6, 0.62, 0.86)
        st(wobCircle(sx, sy, 13.0, 13.0, 114 + boil, 0.9), flC(INK), 1.5, 0.55, 0.72)
        for (k in 0 until 7) { val a = -PI + k / 6.0 * PI; val s0 = 0.70 + k * 0.025; st(wobble(listOf(pt(sx + cos(a) * 18, sy + sin(a) * 18), pt(sx + cos(a) * 25, sy + sin(a) * 25)), 120 + k + boil * 7, 0.7), flC(ORG), 2.0, s0, s0 + 0.08) }
        listOf(pt(52.0, 300.0), pt(84.0, 322.0), pt(176.0, 306.0), pt(206.0, 330.0), pt(246.0, 304.0), pt(140.0, 334.0), pt(66.0, 346.0)).forEachIndexed { i, g ->   // 草
            val s0 = 0.18 + i * 0.04; val sw = sin(2 * PI / FL_LOOP * 2 * t + i) * 1.5
            st(wobble(listOf(pt(g[0] - 7, g[1] - 7), pt(g[0] - 3, g[1]), pt(g[0] + sw, g[1] - 12), pt(g[0] + 3, g[1]), pt(g[0] + 8 + sw, g[1] - 8)), 130 + i * 3 + boil, 0.7, false, 30.0), flC(GRN), 2.0, s0, s0 + 0.16)
        }
        // 小孩：先填色，再勾轮廓
        st(zigzag(11, 150 + boil, 214.0, 248.0, 1.2) { doubleArrayOf(103.0, 133.0) }, flC(0.97, 0.90, 0.72, 0.95), 4.2, 0.30, 0.50)
        st(zigzag(6, 154 + boil, 252.0, 264.0, 1.0) { doubleArrayOf(104.0, 132.0) }, flC(BLU, 0.85), 3.8, 0.34, 0.50)
        st(zigzag(9, 158 + boil, 184.0, 203.0, 1.0) { u -> circleSpan(118.0, 13.0, 0.04 + u * 0.72) }, flC(0.36, 0.22, 0.14), 3.4, 0.22, 0.40)
        val ink = flC(INK)
        st(wobCircle(118.0, 196.0, 13.0, 13.5, 160 + boil, 0.8), ink, 1.9, 0.05, 0.20)
        st(wobble(listOf(pt(104.0, 212.0), pt(132.0, 211.0), pt(136.0, 250.0), pt(100.0, 251.0)), 164 + boil, 0.9, true), ink, 1.9, 0.12, 0.30)
        st(wobble(listOf(pt(102.0, 251.0), pt(102.0, 266.0), pt(117.0, 267.0), pt(118.0, 258.0), pt(119.0, 267.0), pt(134.0, 266.0), pt(134.0, 251.0)), 168 + boil, 0.7), ink, 1.9, 0.20, 0.34)
        st(wobble(listOf(pt(110.0, 267.0), pt(109.0, 291.0), pt(102.0, 293.0)), 172 + boil, 0.7), ink, 1.9, 0.26, 0.36)
        st(wobble(listOf(pt(126.0, 267.0), pt(127.0, 291.0), pt(135.0, 293.0)), 176 + boil, 0.7), ink, 1.9, 0.29, 0.39)
        st(wobble(listOf(pt(104.0, 217.0), pt(97.0, 232.0), pt(98.0, 242.0)), 180 + boil, 0.7), ink, 1.9, 0.24, 0.33)
        st(wobble(listOf(pt(132.0, 217.0), pt(142.0, 209.0), FL_HAND), 184 + boil, 0.7), ink, 1.9, 0.27, 0.37)
        for (i in 0 until 3) {   // 气球线
            val bot = pt(b[i][0], b[i][1] + FL_R + 5); val s0 = 0.34 + i * 0.05
            st(smoothPts(listOf(FL_HAND, pt((FL_HAND[0] + bot[0]) / 2 + (i - 1) * 5 + flRnd(190 + i, boil) * 1.2, (FL_HAND[1] + bot[1]) / 2 + 6), bot), false), flC(INK, 0.9), 1.3, s0, s0 + 0.16)
        }
        val crayons = listOf(RED, YEL, BLU)
        for (i in 0 until 3) {   // 气球：旋转的蜡笔涂色 + 轮廓 + 结 + 高光小弧
            val cx = b[i][0]; val cy = b[i][1]; val r = FL_R; val s0 = 0.46 + i * 0.09; val k = flSeg(d, s0 + 0.06, s0 + 0.36)
            if (k > 0.001) {
                c.save(); c.translate(F(cx), F(cy)); c.rotate(F((-0.5 + i * 0.45) * 180 / PI))
                strokeTrim(c, zigzag(13, 200 + i * 5 + boil, -r * 0.95, r * 0.95, 1.6) { u -> circleSpan(0.0, r * 0.98, u).map { it * 0.92 }.toDoubleArray() }, flC(crayons[i], 0.88), 4.6, k)
                strokeTrim(c, zigzag(9, 260 + i * 5 + boil, -r * 0.8, r * 0.8, 2.2) { u -> circleSpan(0.0, r * 0.9, u).map { it * 0.85 }.toDoubleArray() }, flC(crayons[i], 0.45), 3.0, k)
                c.restore()
            }
            st(wobCircle(cx, cy, r * 0.9, r * 1.02, 220 + i * 5 + boil, 1.0), ink, 1.9, s0, s0 + 0.16)
            st(wobble(listOf(pt(cx, cy + r + 1), pt(cx - 3, cy + r + 6), pt(cx + 3, cy + r + 6)), 240 + i + boil, 0.4, true, 30.0), ink, 1.5, s0 + 0.12, s0 + 0.2)
            val arc = FlPts(); for (j in 0..8) { val a = (200 + 50 * j / 8.0) * PI / 180; arc.add(cx + cos(a) * r * 0.58, cy + sin(a) * r * 0.58) }
            st(arc, flC(1.0, 1.0, 1.0, 0.95), 2.6, s0 + 0.3, s0 + 0.4)
        }
        val sig = ArrayList<DoubleArray>(); var x = 126.0   // 签名
        while (x <= 172) { val u = (x - 126) / 46; sig.add(pt(x + cos(u * 17) * 3, 366 + sin(u * 17) * 5.5 * (1 - u * 0.5) - u * 3)); x += 1.6 }
        st(smoothPts(sig, false), flC(INK, 0.7), 1.1, 0.82, 0.97)
        st(wobble(listOf(pt(122.0, 376.0), pt(180.0, 371.0)), 300, 0.6), flC(INK, 0.7), 1.0, 0.94, 1.0)
    }

    // —— 卡片外面弹出来的小涂鸦 ——
    private val marks = listOf(doubleArrayOf(-152.0, -128.0, 0.0, 0.2, 1.0), doubleArrayOf(156.0, -150.0, 1.0, -0.3, 1.0), doubleArrayOf(-162.0, 28.0, 2.0, 0.0, 0.9), doubleArrayOf(160.0, -12.0, 0.0, 0.6, 0.8),
        doubleArrayOf(150.0, 122.0, 3.0, 0.1, 1.0), doubleArrayOf(-146.0, 138.0, 1.0, 0.5, 0.9), doubleArrayOf(-150.0, -52.0, 3.0, -0.4, 0.8), doubleArrayOf(158.0, 58.0, 2.0, 0.0, 0.75))
    private val markCols = listOf(YEL, BLU, BLU, RED, YEL, RED, RED, GRN)
    private fun drawMarks(c: ACanvas, fr: FlFrame) {
        val boil = floor(fr.t * 7).toInt() % 4; val unit = cw / 236
        marks.forEachIndexed { i, mk ->
            val delay = i * 0.035; val p = if (fr.doodle) max(0.0, min(1.15, fr.pop - delay * 2.2 * (1 - flC01(fr.pop)))) else fr.pop
            if (p <= 0.01) return@forEachIndexed
            val k = 0.55 + 0.45 * p; val sd = 400 + i * 11 + boil; val col = flC(markCols[i])
            c.saveLayerAlpha(null, (flC01(p * 1.4) * 255).roundToInt()); c.translate(F(cx + mk[0] * k * unit), F(cy + mk[1] * k * unit)); c.rotate(F((mk[3] + (1 - p) * 0.9) * 180 / PI)); c.scale(F(p * mk[4]), F(p * mk[4]))
            when (mk[2].toInt()) {
                0 -> for (qq in 0 until 4) { val a = qq / 4.0 * PI; val r = if (qq % 2 == 0) 10.0 else 6.5; strokeTrim(c, wobble(listOf(pt(-cos(a) * r, -sin(a) * r), pt(cos(a) * r, sin(a) * r)), sd + qq, 0.6), col, 2.6, 1.0) }   // 星芒
                1 -> strokeTrim(c, wobble((0 until 7).map { qq -> pt(qq * 5 - 15.0, if (qq % 2 == 0) -4.0 else 4.0) }, sd, 0.6, false, 30.0), col, 2.6, 1.0)   // 波浪
                2 -> strokeTrim(c, wobCircle(0.0, 0.0, 7.0, 7.0, sd, 0.7, 9), col, 2.6, 1.0)   // 圈
                else -> for (qq in 0 until 3) { val x = (qq - 1) * 7.0; strokeTrim(c, wobble(listOf(pt(x - 2, 6.0), pt(x + 2, -6.0 - (qq % 2) * 3)), sd + qq, 0.5), col, 2.6, 1.0) }   // 三道小撇
            }
            c.restore()
        }
    }

    fun hitCard(x: Double, y: Double) = abs(x - cx) < cw / 2 + 12 && abs(y - cy) < ch / 2 + 12
    fun hitBtn(x: Double, y: Double) = abs(x - btnX) < btnW / 2 + 6 && abs(y - btnY) < btnH / 2 + 6

    /** 画整屏；W、H 单位 dp */
    fun draw(c: ACanvas, fr: FlFrame, W: Double, H: Double, density: Float) {
        cw = min(W * 0.52, 215.0); ch = cw * 4 / 3; cx = W / 2; cy = H * 0.468; btnX = W / 2; btnY = H - 96
        val nq = (cw / 300 * density * 1.25).coerceIn(0.5, 3.0); if (back == null || abs(nq - q) > 0.02) build(nq)
        val ar = fr.angle * PI / 180; val eff = if (fr.doodle) fr.angle - 180 else (if (fr.angle < 90) fr.angle else fr.angle - 360)
        val wob = 1.1 * sin(2 * PI / FL_LOOP * 2 * fr.t); val rz = -0.6 - 3.6 * cos(ar) + wob; val edge = abs(sin(ar))
        val warm = if (fr.doodle) flC01(fr.pop) else 0.0; val scale = 1 + 0.085 * fr.lift
        f.shader = null; f.color = flC(0.936 + 0.030 * warm, 0.936 + 0.020 * warm, 0.946 - 0.016 * warm); c.drawRect(0f, 0f, F(W), F(H), f)
        drawMarks(c, fr)
        // 3D：绕 y 轴翻、绕 x 轴倾斜（透视距离 = 卡片长边 / 0.6），再绕 z 轴小转、放大
        cam.save(); cam.setLocation(0f, 0f, F(-max(cw, ch) / 0.6 / 72)); cam.rotateX(F(-(fr.tiltX + 5 * sin(ar)))); cam.rotateY(F(-eff)); cam.getMatrix(m); cam.restore()
        m.postRotate(F(rz)); m.postScale(F(scale), F(scale)); m.postTranslate(F(cx), F(cy))
        val k = cw / 300; val rr = 300 * 0.105
        // 卡片投影：沿圆角矩形取点，映射到屏幕上，画两层阴影
        val pts = FloatArray(4 * 7 * 2); var n = 0
        for ((ox, oy, a0) in listOf(Triple(300 - rr, rr, -90.0), Triple(300 - rr, 400 - rr, 0.0), Triple(rr, 400 - rr, 90.0), Triple(rr, rr, 180.0)))
            for (j in 0..6) { val a = (a0 + 15 * j) * PI / 180; pts[n++] = F(((ox + cos(a) * rr) - 150) * k); pts[n++] = F(((oy + sin(a) * rr) - 200) * k) }
        m.mapPoints(pts); val outline = APath(); outline.moveTo(pts[0], pts[1]); var j = 2; while (j < pts.size) { outline.lineTo(pts[j], pts[j + 1]); j += 2 }; outline.close()
        f.color = flC(0.91, 0.91, 0.925)
        f.setShadowLayer(1.5f, 0f, 2f, flC(0.0, 0.0, 0.0, 0.10)); c.drawPath(outline, f)
        f.setShadowLayer(F((16 + 18 * fr.lift) / 2), 0f, F(12 + 20 * fr.lift), flC(0.0, 0.0, 0.0, 0.16 - 0.04 * fr.lift)); c.drawPath(outline, f); f.clearShadowLayer()
        // 卡面
        c.save(); c.concat(m); c.scale(F(k), F(k)); c.translate(-150f, -200f)
        val card = APath().apply { addRoundRect(RectF(0f, 0f, 300f, 400f), F(rr), F(rr), APath.Direction.CW) }
        c.save(); c.clipPath(card)
        if (fr.doodle) drawDoodle(c, fr) else drawPhoto(c, fr)
        val so = min(1.0, edge * 1.6) * (if (fr.doodle) 0.5 else 0.8)   // 扫过卡面的高光
        if (so > 0.005) {
            c.save(); c.translate(F(150 - sin(eff * PI / 180) * 450), 200f); c.scale(1f, 1.4f); c.rotate(14f)
            f.shader = LinearGradient(-120f, 0f, 120f, 0f, intArrayOf(flC(1.0, 1.0, 1.0, 0.0), flC(1.0, 1.0, 1.0, 0.55 * so), flC(1.0, 1.0, 1.0, 0.0)), null, Shader.TileMode.CLAMP); c.drawRect(-120f, -200f, 120f, 200f, f); f.shader = null; c.restore()
        }
        if (edge > 0.01) { f.color = flC(0.0, 0.0, 0.0, 0.30 * edge * edge); c.drawRect(0f, 0f, 300f, 400f, f) }   // 转到侧面时变暗
        c.restore()
        l.shader = null; l.color = if (fr.doodle) flC(0.0, 0.0, 0.0, 0.05) else flC(1.0, 1.0, 1.0, 0.14); l.strokeWidth = F(1 / k)
        val inset = 0.5 / k; c.drawRoundRect(RectF(F(inset), F(inset), F(300 - inset), F(400 - inset)), F(rr), F(rr), l)
        c.restore()
        // 文案
        val ty = cy + ch / 2 + 54; val l1 = ty - 12; val l2 = ty + 15
        tp.textSize = 19f; tp.typeface = Typeface.DEFAULT_BOLD; tp.textAlign = APaint.Align.LEFT; tp.color = flC(0.07, 0.07, 0.09)
        val wa = tp.measureText("把照片变成").toDouble(); val wb = tp.measureText("涂鸦").toDouble(); val x0 = W / 2 - (wa + wb) / 2
        fun mid(y: Double) = F(y - (tp.fontMetrics.ascent + tp.fontMetrics.descent) / 2)
        c.drawText("把照片变成", F(x0), mid(l1), tp); c.drawText("涂鸦", F(x0 + wa), mid(l1), tp)
        val uk = if (fr.doodle) flSeg(fr.draw, 0.55, 0.95) else fr.pop   // 「涂鸦」下面那道红色蜡笔线
        if (uk > 0.01) { val bx = x0 + wa; val by = l1 + 8.5; val boil = floor(fr.t * 7).toInt() % 4
            strokeTrim(c, wobble(listOf(pt(bx - 2, by + 5), pt(bx + wb * 0.5, by + 3.4), pt(bx + wb + 2, by + 5.5), pt(bx + wb * 0.3, by + 8.5), pt(bx + wb * 0.9, by + 8)), 500 + boil, 0.6, false, 14.0), flC(RED), 2.2, uk) }
        tp.textSize = 13.5f; tp.typeface = Typeface.DEFAULT; tp.textAlign = APaint.Align.CENTER; tp.color = flC(0.07, 0.07, 0.09, 0.48); c.drawText("挑一张喜欢的照片，剩下的交给我们画。", F(W / 2), mid(l2), tp)
        // 按钮
        tp.textSize = 15f; tp.typeface = Typeface.DEFAULT_BOLD; tp.textAlign = APaint.Align.LEFT; val tw = tp.measureText("选一张照片"); btnW = 44 + 14 + 7 + tw.toDouble()
        f.color = flC(0.07, 0.07, 0.09); c.drawRoundRect(RectF(F(btnX - btnW / 2), F(btnY - btnH / 2), F(btnX + btnW / 2), F(btnY + btnH / 2)), F(btnH / 2), F(btnH / 2), f)
        f.color = android.graphics.Color.WHITE; val ix = btnX - btnW / 2 + 29
        for ((sx, sy, r) in listOf(Triple(ix - 1, btnY + 1.5, 6.5), Triple(ix + 5, btnY - 5, 3.0))) {   // 小星星图标
            path.reset(); for (q2 in 0 until 8) { val a = q2 * PI / 4 - PI / 2; val rr2 = if (q2 % 2 == 1) r * 0.32 else r; if (q2 == 0) path.moveTo(F(sx + cos(a) * rr2), F(sy + sin(a) * rr2)) else path.lineTo(F(sx + cos(a) * rr2), F(sy + sin(a) * rr2)) }
            path.close(); c.drawPath(path, f)
        }
        tp.color = android.graphics.Color.WHITE; c.drawText("选一张照片", F(btnX - btnW / 2 + 43), mid(btnY + 0.5), tp)
    }
}

/** 照片 ⇄ 涂鸦翻转卡：左右拖卡片手动翻、点卡片或底部按钮翻一次；铺满全屏用 */
@Composable
fun PhotoDoodleFlip(modifier: Modifier = Modifier) {
    val view = LocalView.current
    val model = remember { DoodleFlipModel { view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK) } }
    val painter = remember { FlipPainter() }
    var frameT by remember { mutableDoubleStateOf(-1.0) }
    LaunchedEffect(Unit) { while (true) withFrameNanos { frameT = it / 1e9 } }
    Canvas(modifier.fillMaxSize().pointerInput(Unit) {
        awaitEachGesture {
            val d = awaitFirstDown(); val x0 = d.position.x / density.toDouble(); val y0 = d.position.y / density.toDouble()
            val mode = if (painter.hitBtn(x0, y0)) 1 else if (painter.hitCard(x0, y0)) 2 else 0
            if (mode == 0) return@awaitEachGesture
            if (mode == 2) model.dragChanged(0.0, 0.0)
            var last = d.position
            while (true) {
                val ch = awaitPointerEvent().changes.first(); last = ch.position; ch.consume(); if (!ch.pressed) break
                if (mode == 2) model.dragChanged(last.x / density - x0, last.y / density - y0)
            }
            val x = last.x / density.toDouble(); val y = last.y / density.toDouble()
            if (mode == 2) model.dragEnded(x - x0, y - y0) else if (painter.hitBtn(x, y)) model.flip()
        }
    }) {
        val t = frameT; if (t < 0) return@Canvas
        val fr = model.step(t)
        drawIntoCanvas { cv -> val n = cv.nativeCanvas; n.save(); n.scale(density, density); painter.draw(n, fr, size.width / density.toDouble(), size.height / density.toDouble(), density); n.restore() }
    }
}
