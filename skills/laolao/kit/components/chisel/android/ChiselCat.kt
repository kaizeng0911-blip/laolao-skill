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

import android.graphics.Canvas as ACanvas
import android.graphics.Paint as APaint
import android.graphics.Path as APath
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

// 凿石小猫：画面是「时间的纯函数」，和 iOS 版同一套时序和颜色（照搬参考实现），用 android.graphics 直接画
private const val LOOP_T = 4.5f; private const val T_ANTIC = 1.50f; private const val T_BURST = 1.72f
private const val T_SQUAT = 3.72f; private const val T_DUST = 3.86f; private const val T_SWAP = 4.02f
private object ChP {
    const val bg0 = 0x1B2530; const val bg1 = 0x0E1319; const val card = 0xC9EFE2; const val cardHi = 0xE4FAF1; const val cardLo = 0x8CC9B8
    const val grass = 0x4DBE38; const val grassHi = 0x63D148; const val grassLo = 0x379F2F; const val hedge = 0x2C8E2E; const val hedgeHi = 0x3BA637
    const val stoneHi = 0xEEFDFA; const val stone = 0xCDEFEC; const val stoneMid = 0xB4E2DF; const val stoneSide = 0x86C8C6; const val stoneDeep = 0x64A9AC
    const val carve = 0x79BDBD; const val track = 0x5FA596; const val gold = 0xFFE27A; const val white = 0xFFFFFF
}
private fun chC(hex: Int, a: Float = 1f) = android.graphics.Color.argb((a.coerceIn(0f, 1f) * 255).toInt(), (hex shr 16) and 255, (hex shr 8) and 255, hex and 255)
private fun chRnd(i: Int, salt: Int): Float { val x = sin(i * 127.1 + salt * 311.7 + 0.5) * 43758.5453; return (x - floor(x)).toFloat() }
private fun chClamp(x: Float) = x.coerceIn(0f, 1f)
private fun chSmooth(a: Float, b: Float, x: Float): Float { val t = chClamp((x - a) / (b - a)); return t * t * (3 - 2 * t) }
private const val DX = 0.55f; private const val DY = -0.40f   // 斜着往右上的厚度方向
private val CHISEL_PTS = arrayOf(floatArrayOf(-13f, -86f), floatArrayOf(15f, -55f), floatArrayOf(-7f, -27f))
private val CHISEL_T = floatArrayOf(0.50f, 0.86f, 1.22f)
private val BLOCK = arrayOf(-35f to 0f, -37f to -38f, -31f to -76f, -34f to -103f, -21f to -118f, 7f to -122f, 27f to -113f, 31f to -84f, 36f to -52f, 33f to -20f, 35f to 0f)

// 小猫尾巴：一段三次曲线描成 12 宽的圆头粗线，先算成多边形（和身体同一个绕向，填充时自然合并）
private val TAIL: List<Pair<Float, Float>> = run {
    val P = arrayOf(24f to -7f, 50f to -4f, 56f to -30f, 46f to -46f); val n = 24; val hw = 6f
    fun at(t: Float, k: Int): Float { val u = 1 - t; val v = { p: Pair<Float, Float> -> if (k == 0) p.first else p.second }
        return u * u * u * v(P[0]) + 3 * u * u * t * v(P[1]) + 3 * u * t * t * v(P[2]) + t * t * t * v(P[3]) }
    fun dt(t: Float, k: Int): Float { val u = 1 - t; val v = { p: Pair<Float, Float> -> if (k == 0) p.first else p.second }
        return 3 * u * u * (v(P[1]) - v(P[0])) + 6 * u * t * (v(P[2]) - v(P[1])) + 3 * t * t * (v(P[3]) - v(P[2])) }
    val L = ArrayList<Pair<Float, Float>>(); val R = ArrayList<Pair<Float, Float>>()
    for (i in 0..n) {
        val t = i.toFloat() / n; val px = at(t, 0); val py = at(t, 1); val dx = dt(t, 0); val dy = dt(t, 1)
        val l = max(1e-4f, hypot(dx, dy)); val nx = -dy / l; val ny = dx / l
        L.add(px + nx * hw to py + ny * hw); R.add(px - nx * hw to py - ny * hw)
    }
    val e = at(1f, 0) to at(1f, 1); val s = at(0f, 0) to at(0f, 1)
    val side = sign((L[n].first - e.first) * (R[n].second - e.second) - (L[n].second - e.second) * (R[n].first - e.first)).let { if (it == 0f) 1f else it }
    fun cap(c: Pair<Float, Float>, from: Pair<Float, Float>): List<Pair<Float, Float>> {
        val a0 = atan2(from.second - c.second, from.first - c.first)
        return (1 until 8).map { k -> val a = a0 + PI.toFloat() * k / 8 * (-side); c.first + cos(a) * hw to c.second + sin(a) * hw }
    }
    val poly = ArrayList<Pair<Float, Float>>()
    poly.addAll(L); poly.addAll(cap(e, L[n])); poly.addAll(R.reversed()); poly.addAll(cap(s, R[0]))
    var area = 0f
    for (i in poly.indices) { val a = poly[i]; val b = poly[(i + 1) % poly.size]; area += a.first * b.second - b.first * a.second }
    if (area < 0) poly.reverse()
    poly
}

private class ChiselPainter {
    val fill = APaint(APaint.ANTI_ALIAS_FLAG).apply { style = APaint.Style.FILL }
    val line = APaint(APaint.ANTI_ALIAS_FLAG).apply { style = APaint.Style.STROKE; strokeCap = APaint.Cap.ROUND; strokeJoin = APaint.Join.ROUND }
    val p = APath()

    fun ell(path: APath, cx: Float, cy: Float, rx: Float, ry: Float) = path.addOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), APath.Direction.CW)
    fun poly(path: APath, pts: List<Pair<Float, Float>>, ox: Float = 0f, oy: Float = 0f) {
        path.moveTo(pts[0].first + ox, pts[0].second + oy); for (i in 1 until pts.size) path.lineTo(pts[i].first + ox, pts[i].second + oy); path.close()
    }
    fun rrect(path: APath, x: Float, y: Float, w: Float, h: Float, r: Float) = path.addRoundRect(RectF(x, y, x + w, y + h), r, r, APath.Direction.CW)
    fun starPath(path: APath, r: Float, pinch: Float = 0.16f, ox: Float = 0f, oy: Float = 0f) {
        val tips = arrayOf(0f to -r, r * 0.82f to 0f, 0f to r, -r * 0.82f to 0f)
        path.moveTo(tips[0].first + ox, tips[0].second + oy)
        for (i in 1..4) { val a = tips[i - 1]; val b = tips[i % 4]
            path.quadTo((a.first + b.first) * pinch + ox, (a.second + b.second) * pinch + oy, b.first + ox, b.second + oy) }
        path.close()
    }
    // 小猫轮廓：身体 + 头 + 两只耳朵 + 尾巴，全部顺时针
    fun catShape(path: APath, ox: Float = 0f, oy: Float = 0f) {
        path.moveTo(-31f + ox, 0f + oy); path.cubicTo(-36f + ox, -24f + oy, -27f + ox, -46f + oy, -17f + ox, -54f + oy)
        path.lineTo(17f + ox, -54f + oy); path.cubicTo(27f + ox, -46f + oy, 36f + ox, -24f + oy, 31f + ox, 0f + oy); path.close()
        ell(path, 0f + ox, -72f + oy, 38f, 29f)
        path.moveTo(-36f + ox, -78f + oy); path.quadTo(-37f + ox, -104f + oy, -30f + ox, -121f + oy); path.quadTo(-20f + ox, -116f + oy, -5f + ox, -97f + oy); path.close()
        path.moveTo(5f + ox, -97f + oy); path.quadTo(20f + ox, -116f + oy, 30f + ox, -121f + oy); path.quadTo(37f + ox, -104f + oy, 36f + ox, -78f + oy); path.close()
        poly(path, TAIL, ox, oy)
    }
    fun fillCat(c: ACanvas, color: Int, ox: Float = 0f, oy: Float = 0f) { p.reset(); catShape(p, ox, oy); fill.shader = null; fill.color = color; c.drawPath(p, fill) }
    // 石块：多边形外扩 2.5 的圆角（填充 + 5 宽圆角描边）
    fun fillBlock(c: ACanvas, color: Int, ox: Float = 0f, oy: Float = 0f) {
        p.reset(); poly(p, BLOCK.toList(), ox, oy); fill.shader = null; fill.color = color; c.drawPath(p, fill)
        line.color = color; line.strokeWidth = 5f; c.drawPath(p, line)
    }
    fun star(c: ACanvas, x: Float, y: Float, r: Float, rot: Float, color: Int) {
        if (r <= 0.2f) return
        c.save(); c.translate(x, y); c.rotate(rot * 180f / PI.toFloat()); p.reset(); starPath(p, r); fill.shader = null; fill.color = color; c.drawPath(p, fill); c.restore()
    }
    fun glow(c: ACanvas, x: Float, y: Float, r: Float, hex: Int, a: Float) {
        if (r <= 0.5f) return
        fill.shader = RadialGradient(x, y, r, chC(hex, a), chC(hex, 0f), Shader.TileMode.CLAMP); c.drawCircle(x, y, r, fill); fill.shader = null
    }
    fun box(c: ACanvas, cx: Float, bottom: Float, w: Float, h: Float, d: Float, shiftD: Float = 0f) {
        val ox = shiftD * DX; val oy = shiftD * DY
        val x0 = cx - w / 2 + ox; val x1 = cx + w / 2 + ox; val y1 = bottom + oy; val y0 = y1 - h; val dx = d * DX; val dy = d * DY
        fill.shader = null
        p.reset(); poly(p, listOf(x1 to y0, x1 + dx to y0 + dy, x1 + dx to y1 + dy, x1 to y1)); fill.color = chC(ChP.stoneSide); c.drawPath(p, fill)
        p.reset(); poly(p, listOf(x0 to y0, x0 + dx to y0 + dy, x1 + dx to y0 + dy, x1 to y0)); fill.color = chC(ChP.stoneHi); c.drawPath(p, fill)
        fill.color = chC(ChP.stone); c.drawRect(x0, y0, x0 + w, y0 + h, fill)
        fill.color = chC(ChP.stoneMid); c.drawRect(x0, y1 - 3, x0 + w, y1, fill)
    }
    // 挤出厚度：往右上一层层叠，再盖亮面、内侧压一层本色当倒角
    fun extrude(c: ACanvas, shape: (APath) -> Unit, fillFn: (Int, Float, Float) -> Unit, depth: Float) {
        val n = (depth * 2).toInt()
        for (i in n downTo 1) { val k = i / 2f; fillFn(chC(if (i > n - 2) ChP.stoneDeep else ChP.stoneSide), k * DX, k * DY) }
        fillFn(chC(ChP.stoneHi), 0f, 0f)
        val clip = APath(); shape(clip); c.save(); c.clipPath(clip); fillFn(chC(ChP.stone), 2.2f, 2.4f); c.restore()
    }

    fun drawBlock(c: ACanvas, rawT: Float) {
        val t = if (rawT >= T_SWAP) rawT - LOOP_T else rawT
        extrude(c, { poly(it, BLOCK.toList()) }, { col, ox, oy -> fillBlock(c, col, ox, oy) }, 16f)
        val clip = APath(); poly(clip, BLOCK.toList()); c.save(); c.clipPath(clip)
        fun F(pts: List<Pair<Float, Float>>, col: Int) { p.reset(); poly(p, pts); fill.color = col; c.drawPath(p, fill) }
        F(listOf(-40f to -125f, 12f to -125f, -4f to -92f, -40f to -70f), chC(ChP.stoneHi, 0.75f))
        F(listOf(40f to -60f, 8f to -34f, 14f to 4f, 40f to 4f), chC(ChP.stoneMid))
        F(listOf(-40f to -30f, -16f to -18f, -22f to 4f, -40f to 4f), chC(ChP.stoneMid, 0.7f))
        fill.color = chC(ChP.carve, 0.8f)
        for ((x, y, r) in listOf(Triple(14f, -96f, 3.2f), Triple(-20f, -52f, 2.4f), Triple(20f, -14f, 2.0f), Triple(-6f, -108f, 1.8f))) c.drawOval(RectF(x - r, y - r * 0.7f, x + r, y + r * 0.7f), fill)
        // 每凿一下，裂纹从落点长出来
        for (i in 0..2) {
            val d = t - CHISEL_T[i]; if (d < 0) continue
            val g = 1 - exp(-14 * d); val o = CHISEL_PTS[i]
            fun crack(ox: Float, oy: Float): APath { val path = APath()
                for (b in 0..2) {
                    var ang = b / 3f * 2 * PI.toFloat() + chRnd(i, 30 + b) * 1.2f; var qx = o[0]; var qy = o[1]
                    path.moveTo(qx + ox, qy + oy)
                    for (s in 0..2) { ang += (chRnd(i * 3 + b, 40 + s) - 0.5f) * 1.3f; val len = (9 + 9 * chRnd(i * 3 + b, 50 + s)) * g; qx += cos(ang) * len; qy += sin(ang) * len; path.lineTo(qx + ox, qy + oy) }
                }
                return path }
            line.color = chC(ChP.stoneHi); line.strokeWidth = 1.4f; c.drawPath(crack(0.9f, 0.9f), line)
            line.color = chC(ChP.stoneDeep); line.strokeWidth = 1.7f; c.drawPath(crack(0f, 0f), line)
            fill.color = chC(ChP.carve); c.drawCircle(o[0], o[1], 4.5f * g, fill)
        }
        c.restore()
        val a = chSmooth(T_ANTIC, T_BURST, t)   // 快炸开前整块发白
        if (a > 0) fillBlock(c, chC(ChP.white, 0.85f * a * a))
    }

    fun drawCat(c: ACanvas, t: Float, tb: Float) {
        extrude(c, { catShape(it) }, { col, ox, oy -> fillCat(c, col, ox, oy) }, 14f)
        val clip = APath(); catShape(clip); c.save(); c.clipPath(clip)
        p.reset(); poly(p, listOf(44f to -70f, 10f to -40f, 22f to 6f, 60f to 6f)); fill.color = chC(ChP.stoneMid, 0.8f); c.drawPath(p, fill)
        fill.color = chC(ChP.stoneHi, 0.55f); c.drawOval(RectF(-34f, -99f, 6f, -73f), fill)
        // 刻出来的五官：眯眼、胡子、嘴、爪子
        fun carve(ox: Float, oy: Float): APath { val q = APath()
            for (s in floatArrayOf(-1f, 1f)) {
                q.moveTo(s * 22 + ox, -68 + oy); q.quadTo(s * 15.5f + ox, -79 + oy, s * 9 + ox, -68 + oy)
                q.moveTo(s * 25 + ox, -60 + oy); q.lineTo(s * 33 + ox, -62 + oy)
                q.moveTo(s * 25 + ox, -55 + oy); q.lineTo(s * 32 + ox, -53 + oy)
                q.moveTo(0 + ox, -58 + oy); q.quadTo(s * 4 + ox, -51 + oy, s * 8 + ox, -56 + oy)
                q.moveTo(s * 9 + ox, -1 + oy); q.quadTo(s * 3.5f + ox, -9 + oy, s * 9 + ox, -15 + oy)
            }
            return q }
        line.strokeWidth = 3.2f
        line.color = chC(ChP.stoneHi); c.drawPath(carve(1f, 1.1f), line)
        line.color = chC(ChP.stoneDeep); c.drawPath(carve(0f, 0f), line)
        fun solid(ox: Float, oy: Float, col: Int) { p.reset()
            poly(p, listOf(-4f to -63f, 4f to -63f, 0f to -58.5f), ox, oy)
            for (s in floatArrayOf(-1f, 1f)) poly(p, listOf(s * 30 to -90f, s * 28 to -111f, s * 15 to -98f), ox, oy)
            starPath(p, 9.5f, 0.22f, ox, -30f + oy); fill.color = col; c.drawPath(p, fill) }
        solid(1f, 1.1f, chC(ChP.stoneHi)); solid(0f, 0f, chC(ChP.carve))
        val sw = (t - 2.55f) / 0.6f   // 一道反光扫过
        if (sw > 0 && sw < 1) {
            val x = -90 + 180 * (sw * sw * (3 - 2 * sw))
            p.reset(); poly(p, listOf(x to 10f, x + 22 to 10f, x + 62 to -130f, x + 40 to -130f)); fill.color = chC(ChP.white, 0.5f * sin(PI.toFloat() * sw)); c.drawPath(p, fill)
            p.reset(); poly(p, listOf(x + 30 to 10f, x + 36 to 10f, x + 76 to -130f, x + 70 to -130f)); fill.color = chC(ChP.white, 0.35f * sin(PI.toFloat() * sw)); c.drawPath(p, fill)
        }
        c.restore()
        val gd = t - 3.05f   // 胸口的星星闪一下
        if (gd > 0 && gd < 0.5f) { val k = sin(PI.toFloat() * gd / 0.5f); glow(c, 0f, -30f, 18 * k, ChP.white, 0.6f * k); star(c, 0f, -30f, 13 * k, gd * 2, chC(ChP.white)) }
        val fl = exp(-6.5f * tb)   // 刚炸出来时整只是白的，慢慢褪掉
        if (fl > 0.01f) fillCat(c, chC(ChP.white, min(1f, fl * 1.1f)))
    }

    fun drawCard(c: ACanvas, t: Float, tb: Float, burstK: Float) {
        fill.shader = RadialGradient(0f, 125f, 120f, chC(0, 0.45f), chC(0, 0f), Shader.TileMode.CLAMP); c.drawOval(RectF(-120f, 108f, 120f, 142f), fill); fill.shader = null
        fun rr(x: Float, y: Float, w: Float, h: Float, r: Float, col: Int) { fill.color = col; c.drawRoundRect(RectF(x, y, x + w, y + h), r, r, fill) }
        rr(-122f, -129f, 244f, 248f, 22f, chC(ChP.cardLo)); rr(-122f, -138f, 244f, 248f, 22f, chC(ChP.cardHi)); rr(-119.5f, -134f, 239f, 243f, 20f, chC(ChP.card))
        rr(-110f, -123.5f, 220f, 190f, 13f, chC(ChP.cardLo)); rr(-110f, -126f, 220f, 190f, 13f, chC(ChP.grass))
        val lawn = APath(); rrect(lawn, -110f, -126f, 220f, 190f, 13f); c.save(); c.clipPath(lawn)
        fill.color = chC(ChP.grassHi, 0.55f)   // 割草条纹
        for (k in -3 until 6) { val x = k * 52f; p.reset(); poly(p, listOf(x to 70f, x + 26 to 70f, x + 96 to -130f, x + 70 to -130f)); c.drawPath(p, fill) }
        fun hedge(oy: Float) { p.reset(); p.addRect(-112f, -130f + oy, 112f, -100f + oy, APath.Direction.CW)
            for (i in 0 until 12) { val x = -104f + i * 19; val r = 10.5f + 2 * chRnd(i, 60); p.addOval(RectF(x - r, -103 - r * 0.7f + oy, x + r, -103 + r * 0.9f + oy), APath.Direction.CW) } }
        hedge(5f); fill.color = chC(ChP.grassLo); c.drawPath(p, fill)
        hedge(0f); fill.color = chC(ChP.hedge); c.drawPath(p, fill)
        fill.color = chC(ChP.hedgeHi)
        for (i in 0 until 12) { val x = -104f + i * 19 - 2; val y = -117 + 6 * chRnd(i, 61); c.drawOval(RectF(x - 5, y - 3, x + 5, y + 3), fill) }
        // 草丛和小雏菊：跟着爆炸抖一抖
        val tufts = listOf(-84f to 40f, -70f to -40f, 82f to 46f, 74f to -30f, -40f to 54f, 50f to 8f, -90f to -4f)
        tufts.forEachIndexed { i, (x, y) ->
            c.save(); c.translate(x, y)
            val sway = sin(t / LOOP_T * 2 * PI.toFloat() * 2 + i * 1.7f) * 0.06f + burstK * 0.5f * (if (i % 2 == 0) 1 else -1)
            c.rotate(sway * 180f / PI.toFloat()); c.scale(1f, 1 + burstK * 0.35f)
            p.reset()
            for (b in -1..1) { val bx = b * 4f; p.moveTo(bx - 2, 0f); p.quadTo(bx - 1, -6f, bx * 2.1f, -9f - (if (b == 0) 3 else 0)); p.quadTo(bx + 2, -5f, bx + 2, 0f); p.close() }
            fill.color = chC(if (i % 2 == 0) ChP.grassLo else ChP.hedge); c.drawPath(p, fill)
            if (i % 3 == 1) {
                fill.color = chC(ChP.white)
                for (k in 0 until 5) { val a = k / 5f * 2 * PI.toFloat(); c.drawCircle(8 + cos(a) * 2.6f, -4 + sin(a) * 2.6f, 1.8f, fill) }
                fill.color = chC(ChP.gold); c.drawCircle(8f, -4f, 1.4f, fill)
            }
            c.restore()
        }
        c.restore()
        // 卡片下沿的进度条：炸开时往前冲一截，灰尘收回时退回去
        rr(-86f, 79.5f, 172f, 15f, 7.5f, chC(ChP.cardHi)); rr(-86f, 78f, 172f, 15f, 7.5f, chC(ChP.track))
        var frac = 0.34f
        if (tb >= 0) { val up = 1 - exp(-7 * tb) * cos(13 * tb); val down = chSmooth(T_DUST + 0.05f, T_DUST + 0.45f, t); frac = 0.34f + 0.50f * up * (1 - down) }
        val fw = max(15f, 172f * frac)
        rr(-86f, 78f, fw, 15f, 7.5f, chC(ChP.grassHi)); rr(-80f, 81f, max(2f, fw - 12), 3.4f, 1.7f, chC(ChP.white, 0.45f))
        if (tb >= 0 && tb < 0.7f) star(c, -86 + fw - 2, 85.5f, 9 * sin(PI.toFloat() * tb / 0.7f), tb * 3, chC(ChP.white))
    }

    /** 画一整帧：W、H 是 dp，now 是从开始算的秒数，pokes 是用户点过的 (时间, x, y)（场景坐标） */
    fun draw(c: ACanvas, W: Float, H: Float, now: Float, pokes: List<Triple<Float, Float, Float>>) {
        val t = now % LOOP_T; val s = min(W, H) / 330f
        fill.shader = RadialGradient(W / 2, H / 2 - 20 * s, 300 * s, chC(ChP.bg0), chC(ChP.bg1), Shader.TileMode.CLAMP); c.drawRect(0f, 0f, W, H, fill); fill.shader = null
        c.save(); c.translate(W / 2, H / 2 + 12 * s); c.scale(s, s)
        val tb = t - T_BURST; val isCat = t >= T_BURST && t < T_SWAP
        val burstK = if (tb >= 0) exp(-6.5f * tb) * sin(21 * tb) else 0f
        var pokeSq = 0f   // 用户点过：再多弹一下
        for ((pt, _, _) in pokes) { val d = now - pt; if (d >= 0 && d < 2) pokeSq += 0.26f * exp(-5.5f * d) * sin(19 * d) }

        if (tb >= 0 && tb < 0.8f) {   // 爆开时背后的光芒
            c.save(); c.translate(0f, -40f); c.rotate(tb * 0.9f * 180f / PI.toFloat())
            val a = (1 - chSmooth(0.05f, 0.75f, tb)) * 0.20f; val len = 120 + 110 * (1 - exp(-6 * tb))
            p.reset()
            for (i in 0 until 12) { val ang = i / 12f * 2 * PI.toFloat(); val w = 0.085f; p.moveTo(0f, 0f); p.lineTo(cos(ang - w) * len, sin(ang - w) * len); p.lineTo(cos(ang + w) * len, sin(ang + w) * len); p.close() }
            fill.shader = RadialGradient(0f, 0f, len, intArrayOf(chC(ChP.white, min(1f, a * 1.6f)), chC(ChP.white, min(1f, a * 1.6f)), chC(0xBFF6E6, 0f)), floatArrayOf(0f, 30f / len, 1f), Shader.TileMode.CLAMP)
            c.drawPath(p, fill); fill.shader = null; c.restore()
        }
        for (i in 0 until 14) {   // 慢慢往上飘的光点
            val ph = (t / LOOP_T + chRnd(i, 70)) % 1f
            val x = (chRnd(i, 71) - 0.5f) * 320 + sin((ph + chRnd(i, 72)) * 2 * PI.toFloat()) * 8; val y = 170 - ph * 340
            fill.color = chC(0xBFF6E6, sin(PI.toFloat() * ph) * (0.18f + 0.22f * chRnd(i, 74))); c.drawCircle(x, y, 1.2f + 1.8f * chRnd(i, 73), fill)
        }
        c.save()   // 草坪卡片（爆炸时压一下）
        val bump = 1 + 0.035f * burstK - pokeSq * 0.05f
        c.translate(0f, 118f); c.scale(bump, 2 - bump); c.translate(0f, -118f)
        drawCard(c, t, tb, burstK + pokeSq)
        c.restore()

        val ground = 34f   // 雕像的挤压、弹跳、晃动
        var sy = 1f; var rot = 0f; var hop = 0f; var jx = 0f
        if (isCat) {
            sy = 1 - 0.42f * exp(-5f * tb) * cos(15.5f * tb)
            hop = -18 * sin(PI.toFloat() * chClamp(tb / 0.36f))
            rot = 0.05f * exp(-5 * tb) * sin(13 * tb)
            val a = (t - T_SQUAT) / (T_SWAP - T_SQUAT); if (a > 0) sy -= 0.26f * a * a
            val env = chSmooth(2.3f, 2.7f, t) * (1 - chSmooth(3.4f, 3.72f, t))
            sy += 0.016f * env * sin((t - 2.3f) * 2 * PI.toFloat() / 0.7f)
        } else {
            val tt = if (t >= T_SWAP) t - LOOP_T else t
            for (i in 0..2) { val d = tt - CHISEL_T[i]; if (d >= 0) { sy -= 0.075f * exp(-9 * d) * cos(34 * d); rot += (if (i % 2 == 0) 1 else -1) * 0.055f * exp(-8 * d) * sin(38 * d) } }
            val a = chSmooth(T_ANTIC, T_BURST, tt); sy -= 0.22f * a * a; jx = sin(t * 95) * 1.3f * a
            val d = t - T_SWAP; if (d >= 0) sy -= 0.24f * exp(-11 * d) * cos(24 * d)
        }
        sy -= pokeSq
        val sx = 1 + (1 - sy) * 0.55f
        run { val k = 1 + hop / 60; val w = 66 * sx * k; fill.color = chC(0x1E6B22, 0.38f); c.drawOval(RectF(6 - w, ground - 9, 6 + w + 10, ground + 15), fill) }
        val pedSq = 1 - (1 - sy) * 0.18f   // 底座
        c.save(); c.translate(0f, ground + 6); c.scale(2 - pedSq, pedSq)
        box(c, -8f, 0f, 104f, 13f, 30f); box(c, -6f, -13f - 1.6f, 80f, 11f, 22f, 4f)
        c.restore()
        val pedTop = ground + 6 + (-24 - 3.2f - 4) * pedSq
        c.save(); c.translate(-2 + jx, pedTop + hop); c.rotate(rot * 180f / PI.toFloat()); c.scale(sx, sy)
        if (isCat) drawCat(c, t, tb) else drawBlock(c, t)
        c.restore()

        if (t < T_BURST) for (i in 0..2) {   // 凿子落下：火花 + 碎石
            val d = t - CHISEL_T[i]; if (d < 0 || d >= 0.7f) continue
            val ox = -2 + CHISEL_PTS[i][0]; val oy = pedTop + CHISEL_PTS[i][1]
            for (j in 0 until 6) {
                val ang = -PI.toFloat() / 2 + (chRnd(j, i * 7 + 1) - 0.5f) * 2.6f; val sp = 55 + 60 * chRnd(j, i * 7 + 2)
                val r = (2.2f + 2.6f * chRnd(j, i * 7 + 3)) * (1 - chSmooth(0.3f, 0.62f, d))
                c.save(); c.translate(ox + cos(ang) * sp * d, oy + sin(ang) * sp * d + 260 * d * d); c.rotate(d * 9 * (chRnd(j, 5) - 0.5f) * 4 * 180f / PI.toFloat())
                fill.color = chC(if (j % 2 == 0) ChP.stoneHi else ChP.stoneSide); c.drawRoundRect(RectF(-r, -r * 0.7f, r, r * 0.7f), 0.8f, 0.8f, fill); c.restore()
            }
            val k = sin(PI.toFloat() * chClamp(d / 0.42f)); val pop = k * (1 + 0.25f * exp(-12 * d))
            glow(c, ox, oy, 26 * pop, ChP.white, 0.55f * k); star(c, ox, oy, 15 * pop, d * 2.2f, chC(ChP.white))
            star(c, ox + 14, oy - 12, 6 * sin(PI.toFloat() * chClamp((d - 0.06f) / 0.36f)), -d * 3, chC(ChP.gold))
            star(c, ox - 13, oy + 9, 4.5f * sin(PI.toFloat() * chClamp((d - 0.12f) / 0.3f)), d * 3, chC(ChP.white))
        }
        if (tb >= 0 && tb < 1.5f) {   // 炸开：冲击环 + 泡泡和星星
            val ox = -2f; val oy = pedTop - 62
            val rr = 28 + 95 * (1 - exp(-7 * tb)); val ra = 1 - chSmooth(0f, 0.45f, tb)
            if (ra > 0.01f) { line.color = chC(ChP.white, 0.75f * ra); line.strokeWidth = 1 + 7 * ra; c.drawCircle(ox, oy, rr, line) }
            for (i in 0 until 30) {
                val ang = i / 30f * 2 * PI.toFloat() + (chRnd(i, 1) - 0.5f) * 0.5f; val reach = 52 + 72 * chRnd(i, 2); val life = 0.7f + 0.6f * chRnd(i, 3); val e = 1 - exp(-4.6f * tb)
                val x = ox + cos(ang) * reach * e * 1.05f; val y = oy + sin(ang) * reach * e * 0.95f - 16 * e + 46 * tb * tb
                val r = (2.5f + 7.5f * chRnd(i, 4).pow(1.6f)) * chSmooth(0f, 0.07f, tb) * (1 - chSmooth(life * 0.45f, life, tb))
                if (r <= 0.15f) continue
                if (i % 5 == 0) star(c, x, y, r * 1.9f, tb * 3 + i, chC(ChP.gold))
                else { fill.color = chC(if (i % 7 == 3) 0xFFF4BF else if (i % 4 == 1) 0xDDF8F3 else ChP.white); c.drawCircle(x, y, r, fill) }
            }
        }
        if (isCat) for ((ts, x, y, r) in listOf(floatArrayOf(2.25f, -52f, -92f, 9f), floatArrayOf(2.55f, 50f, -70f, 7f), floatArrayOf(2.95f, 40f, -112f, 10f), floatArrayOf(3.25f, -46f, -40f, 6f), floatArrayOf(3.45f, -30f, -118f, 7f)).map { listOf(it[0], it[1], it[2], it[3]) }) {
            val d = t - ts; if (d < 0 || d >= 0.55f) continue   // 停住时身边一闪一闪
            val k = sin(PI.toFloat() * d / 0.55f)
            glow(c, x, y, r * 1.8f * k, ChP.white, 0.35f * k); star(c, x, y, r * k, d * 2.5f, chC(if (ts % 0.5f < 0.26f) ChP.white else ChP.gold))
        }
        val dd = t - T_DUST   // 一团灰尘把小猫收回石头
        if (dd >= 0 && dd < 0.5f) {
            val ox = -2f; val oy = pedTop
            for (i in 0 until 11) {
                val col = i % 3 - 1; val row = i / 3; val k = sin(PI.toFloat() * chClamp((dd - 0.02f * chRnd(i, 9)) / 0.44f)); val late = chSmooth(0.2f, 0.5f, dd)
                val spread = 1 + 0.35f * chSmooth(0f, 0.2f, dd) + 0.75f * late
                val x = ox + 4 + (col * 27 + (chRnd(i, 10) - 0.5f) * 10) * spread; val y = oy - 58 + (42 - row * 36 + (chRnd(i, 11) - 0.5f) * 8) * (0.9f + 0.3f * spread) - 14 * late
                val r = (28 + 7 * chRnd(i, 12)) * k.pow(0.7f) * (1 - 0.35f * late)
                if (r <= 0.2f || r.isNaN()) continue
                fill.color = chC(if (i % 4 == 0) 0xD3F0EC else if (i % 4 == 2) 0xE9F9F6 else ChP.white); c.drawCircle(x, y, r, fill)
            }
            for (i in 0 until 4) {
                val k = sin(PI.toFloat() * chClamp((dd - 0.05f) / 0.4f)); val ang = i / 4f * 2 * PI.toFloat() + 0.6f
                star(c, ox + cos(ang) * 62 * (0.6f + dd), oy - 60 + sin(ang) * 66 * (0.6f + dd), 6 * k, dd * 4, chC(if (i % 2 == 0) ChP.gold else ChP.white))
            }
        }
        pokes.forEachIndexed { pi, (pt, px, py) ->   // 用户点的地方冒星星
            val d = now - pt; if (d < 0 || d >= 1) return@forEachIndexed
            val k = sin(PI.toFloat() * chClamp(d / 0.4f))
            glow(c, px, py, 30 * k, ChP.white, 0.5f * k); star(c, px, py, 16 * k, d * 3, chC(ChP.white))
            for (i in 0 until 10) {
                val ang = i / 10f * 2 * PI.toFloat() + chRnd(i, pi + 20); val e = 1 - exp(-5 * d); val reach = 34 + 30 * chRnd(i, pi + 21); val r = (2 + 4 * chRnd(i, pi + 22)) * (1 - chSmooth(0.3f, 0.9f, d))
                val qx = px + cos(ang) * reach * e; val qy = py + sin(ang) * reach * e + 50 * d * d
                if (i % 3 == 0) star(c, qx, qy, r * 1.8f, d * 4, chC(ChP.gold)) else if (r > 0) { fill.color = chC(ChP.white); c.drawCircle(qx, qy, r, fill) }
            }
        }
        c.restore()
    }
}

/** 凿石小猫：点一下冒星星、再多弹一下；按住拖动让整块草坪倾斜，松手弹回 */
@Composable
fun ChiselCat(modifier: Modifier = Modifier) {
    val view = LocalView.current
    val painter = remember { ChiselPainter() }
    val pokes = remember { mutableListOf<Triple<Float, Float, Float>>() }
    var now by remember { mutableFloatStateOf(0f) }
    val tiltX = remember { Animatable(0f) }; val tiltY = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val back = spring<Float>(dampingRatio = 0.45f, stiffness = 157.9f)   // response 0.5
    LaunchedEffect(Unit) { val t0 = withFrameNanos { it }; while (true) withFrameNanos { now = (it - t0) / 1e9f } }

    BoxWithConstraints(modifier.fillMaxSize().background(Color(0xFF0E1319))) {
        val W = maxWidth.value; val H = maxHeight.value
        val t = now
        Canvas(
            Modifier.fillMaxSize()
                // 整块画布的倾斜：绕竖轴 tilt.x × 0.09°、绕横轴 −tilt.y × 0.09°
                .graphicsLayer { rotationY = tiltX.value * 0.09f; rotationX = -tiltY.value * 0.09f; cameraDistance = max(W, H) / 0.6f * density }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(); var dx = 0f; var dy = 0f
                        while (true) {
                            val ch = awaitPointerEvent().changes.first()
                            dx = (ch.position.x - down.position.x) / density; dy = (ch.position.y - down.position.y) / density
                            scope.launch { tiltX.snapTo(dx.coerceIn(-160f, 160f)); tiltY.snapTo(dy.coerceIn(-160f, 160f)) }
                            ch.consume(); if (!ch.pressed) break
                        }
                        scope.launch { tiltX.animateTo(0f, back) }; scope.launch { tiltY.animateTo(0f, back) }
                        if (abs(dx) + abs(dy) < 12) {   // 轻点：记下位置（场景坐标），冒星星
                            val s = min(W, H) / 330f
                            val x = down.position.x / density + dx; val y = down.position.y / density + dy
                            pokes.add(Triple(now, (x - W / 2) / s, (y - H / 2) / s - 12))
                            while (pokes.size > 6) pokes.removeAt(0)
                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)   // 原版没有震动，这里加上
                        }
                    }
                }
        ) {
            drawIntoCanvas { c -> val n = c.nativeCanvas; n.save(); n.scale(density, density); painter.draw(n, W, H, t, pokes.toList()); n.restore() }
        }
    }
}
