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
import android.graphics.LinearGradient
import android.graphics.Paint as APaint
import android.graphics.Path as APath
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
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

// 午夜睡眠计时滚轮：时间线、弹簧、配色和 iOS 版一致（照搬参考实现），用 android.graphics 逐帧画；坐标单位是 dp
private const val SL_LOOP = 5.5
private val SL_OPTS = listOf("1 分钟" to 1, "5 分钟" to 5, "10 分钟" to 10, "15 分钟" to 15, "20 分钟" to 20, "25 分钟" to 25, "30 分钟" to 30, "45 分钟" to 45,
    "50 分钟" to 50, "55 分钟" to 55, "1 小时" to 60, "1 小时 30 分" to 90, "2 小时" to 120, "2 小时 30 分" to 150, "3 小时" to 180)
private val SL_HI = (SL_OPTS.size - 1).toDouble()
// 云海 5 层：cy、顶色、中色、底色、描边色，后面是穹顶（x, r, dy, 相位）
private class SlCloud(val cy: Double, val top: Long, val mid: Long, val base: Long, val rim: Long, val domes: List<DoubleArray>)
private val SL_CLOUDS = listOf(
    SlCloud(0.500, 0x4A2390, 0x321A78, 0x22145E, 0x8A5CE0, listOf(doubleArrayOf(0.04, 0.21, 0.012, 0.3), doubleArrayOf(0.34, 0.27, -0.006, 1.7), doubleArrayOf(0.64, 0.22, 0.016, 3.1), doubleArrayOf(0.93, 0.26, 0.0, 4.4))),
    SlCloud(0.575, 0x3A2AB8, 0x271C96, 0x1B1478, 0x7B6CF2, listOf(doubleArrayOf(-0.03, 0.24, 0.0, 2.2), doubleArrayOf(0.22, 0.20, 0.018, 0.9), doubleArrayOf(0.50, 0.29, -0.004, 5.0), doubleArrayOf(0.80, 0.22, 0.014, 3.6), doubleArrayOf(1.04, 0.21, 0.0, 1.2))),
    SlCloud(0.665, 0x3434DC, 0x2020B4, 0x16169A, 0x7F86FF, listOf(doubleArrayOf(0.12, 0.28, 0.0, 4.0), doubleArrayOf(0.44, 0.22, 0.02, 2.6), doubleArrayOf(0.73, 0.31, -0.008, 0.4), doubleArrayOf(1.02, 0.22, 0.012, 5.5))),
    SlCloud(0.785, 0x3D48F8, 0x2228D8, 0x181CC0, 0x8E9BFF, listOf(doubleArrayOf(-0.06, 0.30, 0.01, 1.0), doubleArrayOf(0.30, 0.34, -0.006, 3.3), doubleArrayOf(0.66, 0.26, 0.02, 5.2), doubleArrayOf(0.97, 0.33, 0.0, 2.0))),
    SlCloud(0.935, 0x4C60FF, 0x2A38F2, 0x1E28DC, 0xA4B4FF, listOf(doubleArrayOf(0.08, 0.35, 0.0, 0.0), doubleArrayOf(0.50, 0.39, 0.012, 2.9), doubleArrayOf(0.93, 0.36, -0.004, 4.7))))
// 54 颗星：固定种子的随机数（和 iOS 版同一个 LCG，所以位置完全一样）
private val SL_STARS: List<DoubleArray> = run {
    var s = 20261130L
    fun next(): Double { s = s * 6364136223846793005L + 1442695040888963407L; return ((s ushr 33) and 0xFFFFFFL).toDouble() / 0xFFFFFF.toDouble() }
    List(54) { val x = next(); val y = next() * 0.46; val r = 0.5 + next() * 1.1; val k = (1 + (next() * 2.99).toInt()).toDouble(); val ph = next() * 6.283; doubleArrayOf(x, y, r, k, ph) }
}
private fun slC01(x: Double) = x.coerceIn(0.0, 1.0)
private fun slLerp(a: Double, b: Double, t: Double) = a + (b - a) * t
private fun slSmooth(a: Double, b: Double, x: Double): Double { val u = slC01((x - a) / (b - a)); return u * u * (3 - 2 * u) }
private fun slSpring(u: Double, damp: Double, freq: Double) = if (u <= 0) 0.0 else if (u >= 1.6) 1.0 else 1 - exp(-damp * u) * (cos(freq * u) + damp / freq * sin(freq * u))
private fun slBump(x: Double, a: Double, b: Double): Double { val u = (x - a) / (b - a); return if (u <= 0 || u >= 1) 0.0 else sin(u * PI) }
private fun slRGB(h: Long, a: Double = 1.0) = android.graphics.Color.argb((slC01(a) * 255).roundToInt(), ((h shr 16) and 255).toInt(), ((h shr 8) and 255).toInt(), (h and 255).toInt())

private class SlLayout(val W: Double, val H: Double, val u: Double, val top: Double) {
    val sheetH = H * 0.64; val rowH = 37 * u; val fabSize = 56 * u; val fabX = W - 50 * u; val fabY = H - 92 * u
    fun sheetTop(s: Double) = H - sheetH * s
    fun wheelCY(s: Double) = sheetTop(s) + sheetH * 0.435
    /** x, y, 宽, 高 */
    fun startRect(s: Double): DoubleArray { val h = 48 * u; val w = W - 84 * u; return doubleArrayOf((W - w) / 2, sheetTop(s) + sheetH - 118 * u - h / 2, w, h) }
}
private class SlSnap(var s: Double = 0.0, var w: Double = 5.0, var fabPress: Double = 0.0, var startPress: Double = 0.0, var chipAlpha: Double = 0.0, var chipSeconds: Int = 60, val ripples: MutableList<DoubleArray> = mutableListOf())

// —— 引擎：没人碰时按 5.5 秒脚本自动演示；一碰就切到手动（弹簧），4 秒没人碰再回到演示 ——
private class SleepEngine(val onTick: () -> Unit, val onTap: () -> Unit) {
    var L = SlLayout(390.0, 844.0, 1.0, 59.0)
    var t0 = -1.0; private var autoStart = 0.0; private var manual = false; private var lastTouch = 0.0; private var lastT = 0.0
    private var s = 0.0; private var sVel = 0.0; private var sTarget = 0.0; private var w = 5.0; private var wVel = 0.0; private var wTarget = 5.0
    private var touching = false; private var dragging = false; private var dragStartW = 5.0; private var lastDragW = 5.0
    private var chipOn = false; private var chipEnd = 0.0; private var chipAlpha = 0.0; private var chipSecs = 60; private var fabPressT = -10.0; private var startPressT = -10.0
    private val taps = mutableListOf<DoubleArray>(); private var lastIdx = 5
    private var x0 = 0.0; private var y0 = 0.0; private var vy = 0.0; private var lastY = 0.0; private var lastMT = 0.0

    fun auto(p: Double): SlSnap {
        val o = SlSnap()
        val rise = slSpring((p - 0.40) / 0.62, 6.2, 5.0); val fu = slC01((p - 4.28) / 0.52); val fall = if (fu < 0.5) 4 * fu * fu * fu else 1 - (-2 * fu + 2).pow(3) / 2
        o.s = rise * (1 - fall)
        fun seg(a: Double, d: Double, delta: Double) = delta * slSpring((p - a) / d, 6.6, 6.4)
        var w = 5 + seg(1.22, 0.62, 6.0) + seg(2.12, 0.42, -1.0) + seg(2.66, 0.62, -9.0) + seg(3.40, 0.40, -1.0)   // 25 分钟 → 1 小时 30 分 → 1 小时 → 5 分钟 → 1 分钟
        if (p > 4.9) w = 5.0
        o.w = w; o.fabPress = slBump(p, 0.16, 0.46); o.startPress = slBump(p, 3.98, 4.30)
        o.chipAlpha = slSmooth(4.40, 4.66, p) * (1 - slSmooth(5.12, 5.42, p)); o.chipSeconds = if (p < 5.02) 60 else 59
        if (p > 0.18 && p < 0.80) o.ripples.add(doubleArrayOf(L.fabX, L.fabY, (p - 0.18) / 0.62))
        if (p > 4.0 && p < 4.5) { val r = L.startRect(o.s); o.ripples.add(doubleArrayOf(r[0] + r[2] / 2, r[1] + r[3] / 2, (p - 4.0) / 0.5)) }
        return o
    }
    fun frame(t: Double): SlSnap {
        if (t0 < 0) { t0 = t; autoStart = t; lastT = t }
        val dt = (t - lastT).coerceIn(0.0, 1.0 / 30); lastT = t
        if (!manual) return auto((t - autoStart) % SL_LOOP)
        repeat(2) {   // 半步细分，保持稳定
            val h = dt / 2
            sVel += (190 * (sTarget - s) - 23 * sVel) * h; s += sVel * h
            if (!dragging) { wVel += (150 * (wTarget - w) - 21 * wVel) * h; w += wVel * h }
        }
        val idx = w.coerceIn(0.0, SL_HI).roundToInt(); if (idx != lastIdx) { lastIdx = idx; onTick() }   // 滚过一格轻震（原版没有震动）
        chipAlpha += ((if (chipOn) 1.0 else 0.0) - chipAlpha) * min(1.0, dt * 9)
        if (chipOn) { chipSecs = max(0, ceil(chipEnd - t).toInt()); if (chipEnd - t <= 0) chipOn = false }
        taps.removeAll { t - it[2] > 0.6 }
        if (!touching && t - lastTouch > 4.0) {   // 闲置后回到自动循环
            sTarget = 0.0; chipOn = false
            if (s < 0.004 && abs(sVel) < 0.02 && chipAlpha < 0.02) { manual = false; autoStart = t; w = 5.0; wTarget = 5.0; wVel = 0.0; s = 0.0; sVel = 0.0; return auto(0.0) }
        }
        return SlSnap(max(0.0, s), w, slBump(t - fabPressT, 0.0, 0.3), slBump(t - startPressT, 0.0, 0.32), chipAlpha, chipSecs, taps.map { doubleArrayOf(it[0], it[1], (t - it[2]) / 0.6) }.toMutableList())
    }
    private fun enterManual(t: Double) {
        if (manual) return
        val p = (t - autoStart) % SL_LOOP; val o = auto(p)
        s = o.s; sVel = 0.0; sTarget = if (p > 0.3 && p < 4.2) 1.0 else 0.0
        w = o.w; wVel = 0.0; wTarget = o.w.roundToInt().toDouble(); lastIdx = o.w.roundToInt()
        chipOn = o.chipAlpha > 0.5; chipAlpha = o.chipAlpha; chipEnd = t + 59.6; chipSecs = 60; manual = true
    }
    private fun rubber(x: Double) = if (x < 0) -(1 - 1 / (1 - x * 0.55)) / 0.55 * 0.9 else if (x > SL_HI) SL_HI + (1 - 1 / (1 + (x - SL_HI) * 0.55)) / 0.55 * 0.9 else x
    fun down(x: Double, y: Double, t: Double) {
        enterManual(t); lastTouch = t; touching = true; x0 = x; y0 = y; lastY = y; lastMT = t; vy = 0.0
        if (sTarget > 0.5 && abs(y - L.wheelCY(s)) < L.rowH * 3.3) { dragging = true; dragStartW = w; wVel = 0.0 }
    }
    fun move(y: Double, t: Double) {
        if (!touching) return; lastTouch = t
        if (t > lastMT) { vy = vy * 0.5 + (y - lastY) / (t - lastMT) * 0.5; lastY = y; lastMT = t }
        if (dragging) { lastDragW = w; w = rubber(dragStartW - (y - y0) / L.rowH) }
    }
    fun up(x: Double, y: Double, t: Double) {
        if (!touching) return; lastTouch = t
        if (hypot(x - x0, y - y0) < 8) {
            taps.add(doubleArrayOf(x, y, t))
            val r = L.startRect(s)
            if (sTarget < 0.5) { if (abs(x - L.fabX) < L.fabSize * 0.9 && abs(y - L.fabY) < L.fabSize * 0.9) { sTarget = 1.0; fabPressT = t; onTap() } }
            else if (y < L.sheetTop(s)) sTarget = 0.0
            else if (x > r[0] - 8 && x < r[0] + r[2] + 8 && y > r[1] - 12 && y < r[1] + r[3] + 12) {
                startPressT = t; sTarget = 0.0; onTap()
                val idx = wTarget.coerceIn(0.0, SL_HI).roundToInt(); chipOn = true; chipEnd = t + SL_OPTS[idx].second * 60 - 0.4
            } else if (dragging) { val d = ((y - L.wheelCY(s)) / L.rowH).roundToInt(); wTarget = (w.roundToInt() + d).toDouble().coerceIn(0.0, SL_HI) }
        } else if (dragging) {
            val proj = dragStartW - (y - y0 + vy * 0.25) / L.rowH   // 按松手时的速度往前预估一段
            wTarget = proj.roundToInt().toDouble().coerceIn(0.0, SL_HI); wVel = (w - lastDragW) * 30
        }
        dragging = false; touching = false
    }
}

private class SleepPainter {
    private val f = APaint(APaint.ANTI_ALIAS_FLAG); private val l = APaint(APaint.ANTI_ALIAS_FLAG).apply { style = APaint.Style.STROKE; strokeCap = APaint.Cap.ROUND; strokeJoin = APaint.Join.ROUND }
    private val t = APaint(APaint.ANTI_ALIAS_FLAG).apply { textAlign = APaint.Align.CENTER }
    private val tf = intArrayOf(500, 600, 700, 800, 900).associateWith { w -> Typeface.create(Typeface.DEFAULT, if (w >= 600) Typeface.BOLD else Typeface.NORMAL) }
    private fun F(v: Double) = v.toFloat()
    private fun oval(x: Double, y: Double, r: Double) = RectF(F(x - r), F(y - r), F(x + r), F(y + r))
    private fun disc(c: ACanvas, x: Double, y: Double, r: Double, color: Int) { f.shader = null; f.color = color; c.drawCircle(F(x), F(y), F(max(0.0, r)), f) }
    private fun rr(x: Double, y: Double, w: Double, h: Double, r: Double) = APath().apply { val q = F(min(r, min(w, h) / 2)); addRoundRect(RectF(F(x), F(y), F(x + w), F(y + h)), q, q, APath.Direction.CW) }
    private fun text(c: ACanvas, s: String, x: Double, y: Double, size: Double, weight: Int, color: Int, align: APaint.Align = APaint.Align.CENTER, spacing: Double = 0.0, mono: Boolean = false) {
        t.textSize = F(size); t.typeface = if (mono) Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) else tf[weight]; t.color = color; t.textAlign = align; t.letterSpacing = F(spacing / size)
        val fm = t.fontMetrics; c.drawText(s, F(x), F(y - (fm.ascent + fm.descent) / 2), t)
    }
    /** 月牙：大圆减去一个偏移的小圆 */
    private fun crescent(c: ACanvas, x: Double, y: Double, r: Double, color: Int, tilt: Double) {
        val off = r * 0.46; val cr = r * 0.90
        val p = APath().apply { addCircle(F(x), F(y), F(r), APath.Direction.CW) }
        p.op(APath().apply { addCircle(F(x + cos(tilt) * off), F(y + sin(tilt) * off), F(cr), APath.Direction.CW) }, APath.Op.DIFFERENCE)
        f.shader = null; f.color = color; c.drawPath(p, f)
    }
    // 起始半径不为 0 的径向渐变：用色标位置模拟
    private fun radial(x: Double, y: Double, r0: Double, r1: Double, c0: Int, c1: Int, c2: Int): RadialGradient {
        val p0 = F(r0 / r1); return RadialGradient(F(x), F(y), F(r1), intArrayOf(c0, c0, c1, c2), floatArrayOf(0f, p0, p0 + (1 - p0) * 0.5f, 1f), Shader.TileMode.CLAMP)
    }

    fun draw(c: ACanvas, L: SlLayout, o: SlSnap, amb: Double) {
        val W = L.W; val H = L.H; val u = L.u; val phase = amb / SL_LOOP * 2 * PI
        // 天空
        val horizon = H * 0.56 - o.s * H * 0.215
        f.shader = LinearGradient(0f, 0f, 0f, F(horizon), intArrayOf(slRGB(0x03040F), slRGB(0x0A0A2C), slRGB(0x2A1466), slRGB(0x6A2494), slRGB(0x8E3AA6)), floatArrayOf(0f, 0.30f, 0.66f, 0.90f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, F(W), F(H), f)
        val breathe = 0.5 + 0.5 * sin(phase); val gr = W * 0.95; val gx = W * 0.62; val gy = horizon + W * 0.10   // 地平线辉光（轻微呼吸）
        f.shader = radial(gx, gy, 0.0, gr, slRGB(0xC050C8, 0.30 + 0.08 * breathe), slRGB(0x7A2CA8, 0.10), slRGB(0x7A2CA8, 0.0)); c.drawCircle(F(gx), F(gy), F(gr), f); f.shader = null
        // 星星
        val sLift = o.s * H * 0.06
        for (st in SL_STARS) {
            val tw = 0.5 + 0.5 * sin(phase * st[3] + st[4]); val a = (0.18 + 0.72 * tw) * (1 - st[1] / 0.46 * 0.75); val r = st[2] * u * (0.8 + 0.3 * tw)
            val px = st[0] * W; val py = st[1] * H - sLift * (0.5 + st[2] * 0.4)
            disc(c, px, py, r, slRGB(0xE6E2FF, a))
            if (st[2] > 1.35) { val g = r * 4; f.shader = radial(px, py, 0.0, g, slRGB(0xBFB4FF, 0.22 * tw), slRGB(0xBFB4FF, 0.11 * tw), slRGB(0xBFB4FF, 0.0)); c.drawCircle(F(px), F(py), F(g), f); f.shader = null }
        }
        // 流星
        val q = ((amb % SL_LOOP) - 4.86) / 0.50
        if (q > 0 && q < 1) {
            val e = 1 - (1 - q).pow(2.2); val a = sin(q * PI); val hx = slLerp(W * 0.86, W * 0.48, e); val hy = slLerp(H * 0.075, H * 0.215, e); val tx = hx + W * 0.20 * a; val ty = hy - H * 0.072 * a
            l.shader = LinearGradient(F(hx), F(hy), F(tx), F(ty), slRGB(0xFFFFFF, 0.9 * a), slRGB(0xB8A8FF, 0.0), Shader.TileMode.CLAMP); l.strokeWidth = F(1.6 * u)
            c.drawLine(F(hx), F(hy), F(tx), F(ty), l); l.shader = null; disc(c, hx, hy, 1.8 * u, slRGB(0xFFFFFF, a))
        }
        // 月亮
        val mx = W * 0.385; val my = L.top + 66 * u - o.s * H * 0.035 + sin(phase) * 1.5 * u; val mr = 17 * u; val mg = mr * 5.2; val pulse = 0.5 + 0.5 * sin(phase + 1)
        f.shader = radial(mx, my, mr * 0.4, mg, slRGB(0xB9B0FF, 0.26 + 0.06 * pulse), slRGB(0x7A6CE8, 0.07), slRGB(0x7A6CE8, 0.0)); c.drawCircle(F(mx), F(my), F(mg), f); f.shader = null
        disc(c, mx, my, mr, slRGB(0x8C86D8, 0.14)); crescent(c, mx, my, mr, slRGB(0xF1EEFF), -0.55)
        // 云海：分层的正圆穹顶，面板升起时一起上浮
        SL_CLOUDS.forEachIndexed { i, layer ->
            val fi = i.toDouble(); val cy = layer.cy * H - o.s * H * (0.200 + 0.014 * fi); val sway = sin(phase + fi * 1.3) * (2 + fi * 1.2) * u; val minY = cy - 0.03 * H
            f.color = slRGB(layer.base); c.drawRect(0f, F(minY), F(W), F(H + 4), f)
            for (d in layer.domes) {
                val r = d[1] * W * (1 + 0.012 * sin(phase * 2 + d[3])); val x = d[0] * W + sway * cos(d[3]); val y = cy + d[2] * H + sin(phase + d[3]) * (2.5 + fi * 0.9) * u
                f.shader = LinearGradient(F(x - r * 0.25), F(y - r), F(x + r * 0.15), F(y + r * 0.9), intArrayOf(slRGB(layer.top), slRGB(layer.mid), slRGB(layer.base)), floatArrayOf(0f, 0.42f, 0.82f), Shader.TileMode.CLAMP)
                c.drawCircle(F(x), F(y), F(r), f); f.shader = null
                l.shader = LinearGradient(F(x), F(y - r), F(x), F(y + r * 0.1), slRGB(layer.rim, 0.62), slRGB(layer.rim, 0.0), Shader.TileMode.CLAMP); l.strokeWidth = F(1.3 * u)   // 顶缘高光
                c.drawCircle(F(x), F(y), F(r), l); l.shader = null
            }
        }
        f.shader = LinearGradient(0f, F(H * 0.80), 0f, F(H), slRGB(0x0A0E7A, 0.0), slRGB(0x0A0E7A, 0.28), Shader.TileMode.CLAMP); c.drawRect(0f, F(H * 0.80), F(W), F(H), f); f.shader = null
        // 右下的月亮按钮
        run {
            val sc = 1 - 0.10 * o.fabPress; val sz = L.fabSize * sc; val x = L.fabX - sz / 2; val y = L.fabY - sz / 2; val path = rr(x, y, sz, sz, 17 * u * sc)
            f.color = slRGB(0x14124A, 0.90); f.setShadowLayer(F(14 * u / 2), 0f, F(8 * u), slRGB(0x05063A, 0.55)); c.drawPath(path, f); f.clearShadowLayer()
            f.shader = LinearGradient(F(x), F(y), F(x + sz), F(y + sz), slRGB(0x2A2478, 0.95), slRGB(0x100E3C, 0.95), Shader.TileMode.CLAMP); c.drawPath(path, f); f.shader = null
            l.color = slRGB(0x9C9CFF, 0.30 + 0.4 * o.fabPress); l.strokeWidth = F(u); c.drawPath(path, l)
            crescent(c, L.fabX - u, L.fabY + u, 10.5 * u * sc, slRGB(0xF1EEFF), -0.55)
            disc(c, L.fabX + 9 * u, L.fabY - 8 * u, 1.5 * u * (0.8 + 0.4 * (0.5 + 0.5 * sin(phase * 2))), slRGB(0xF1EEFF, 0.9))
            if (o.chipAlpha > 0.01) { l.color = slRGB(0xB9B0FF, 0.55 * o.chipAlpha); l.strokeWidth = F(1.2 * u); c.drawPath(rr(x - 4 * u, y - 4 * u, sz + 8 * u, sz + 8 * u, 20 * u), l) }   // 计时中的外环
            text(c, "睡眠定时", L.fabX, L.fabY - L.fabSize / 2 - 11 * u, 9 * u, 600, slRGB(0xDAD6FF, 0.85), spacing = 1.2 * u)
        }
        // 左上角：律动条 + 声音名 + 右上的「…」
        val x0 = 24 * u; val y0 = L.top + 22 * u
        listOf(0.55, 1.0, 0.7, 0.4).forEachIndexed { i, h ->
            val k = if (i % 2 == 0) 2.0 else 3.0; val v = 0.35 + 0.65 * (0.5 + 0.5 * sin(phase * k + i * 1.9)) * h; val bh = 13 * u * v
            f.color = slRGB(0xF1EEFF, 0.92); c.drawPath(rr(x0 + i * 4.6 * u, y0 + 13 * u - bh, 2.6 * u, bh, 1.3 * u), f)
        }
        text(c, "夜间白噪音", x0 + 26 * u, y0 + 7 * u, 11 * u, 600, slRGB(0xE4E0FF, 0.78), APaint.Align.LEFT, 1.2 * u)
        val rcx = W - 34 * u; val rcy = y0 + 7 * u; l.color = slRGB(0xE4E0FF, 0.35); l.strokeWidth = F(u); c.drawCircle(F(rcx), F(rcy), F(13 * u), l)
        for (i in -1..1) disc(c, rcx + i * 4.6 * u, rcy, 1.3 * u, slRGB(0xE4E0FF, 0.8))
        val ca0 = o.chipAlpha   // 倒计时徽标
        if (ca0 > 0.01) {
            val cy = y0 + 40 * u + (1 - ca0) * 8 * u; val ccx = x0 + 7 * u; val cr = 6.5 * u; val pill = rr(x0 - 8 * u, cy - 13 * u, 82 * u, 26 * u, 13 * u)
            f.color = slRGB(0x0A0A2C, 0.45 * ca0); c.drawPath(pill, f); l.color = slRGB(0xB9B0FF, 0.28 * ca0); l.strokeWidth = F(u); c.drawPath(pill, l)
            l.color = slRGB(0xF1EEFF, ca0); l.strokeWidth = F(1.3 * u); c.drawCircle(F(ccx), F(cy), F(cr), l)
            l.strokeWidth = F(1.2 * u); c.drawPath(APath().apply { moveTo(F(ccx), F(cy - cr * 0.55)); lineTo(F(ccx), F(cy)); lineTo(F(ccx + cr * 0.45), F(cy + cr * 0.2)) }, l)
            val sec = o.chipSeconds
            val txt = if (sec >= 3600) "%d:%02d:%02d".format(sec / 3600, (sec / 60) % 60, sec % 60) else "%02d:%02d".format(sec / 60, sec % 60)
            text(c, txt, x0 + 20 * u, cy, 11.5 * u, 600, slRGB(0xF1EEFF, ca0), APaint.Align.LEFT, 0.8 * u, mono = true)
        }
        // 底部面板 + 滚轮
        if (o.s > 0.001) {
            val top = L.sheetTop(o.s)
            f.shader = LinearGradient(0f, F(top - 46 * u), 0f, F(top), slRGB(0x02020A, 0.0), slRGB(0x02020A, 0.55 * min(1.0, o.s * 1.5)), Shader.TileMode.CLAMP); c.drawRect(0f, F(top - 46 * u), F(W), F(top), f); f.shader = null
            f.color = slRGB(0x050509); c.drawRect(0f, F(top), F(W), F(H + 60), f); f.color = slRGB(0x8E7CFF, 0.22); c.drawRect(0f, F(top), F(W), F(top + 1), f)
            val ca = slSmooth(0.25, 0.9, o.s); val slide = (1 - min(1.0, o.s)) * 26 * u
            c.saveLayerAlpha(null, (ca * 255).roundToInt())
            text(c, "定时关闭", W / 2, top + 62 * u + slide, 27 * u, 900, slRGB(0xFFFFFF), spacing = 2 * u)
            text(c, "时间到了，声音会慢慢淡出", W / 2, top + 89 * u + slide, 11 * u, 500, slRGB(0xD8D6E8, 0.85), spacing = 1.2 * u)
            val cy = L.wheelCY(o.s) + slide * 1.4; val rowH = L.rowH; val barW = W * 0.54; val frac = o.w - o.w.roundToInt(); val tick = 1 - min(1.0, abs(frac) * 2)   // 过格时高亮条轻闪
            val bar = rr((W - barW) / 2, cy - rowH / 2, barW, rowH, 7 * u)
            f.color = slRGB(0xFFFFFF, 0.085 + 0.035 * tick); c.drawPath(bar, f); l.color = slRGB(0xA79BFF, 0.10 + 0.10 * tick); l.strokeWidth = F(u); c.drawPath(bar, l)
            val step = 0.33; val R = rowH / step   // 每格对应圆柱上的角度
            for (i in max(0, floor(o.w).toInt() - 4)..min(SL_OPTS.size - 1, ceil(o.w).toInt() + 4)) {
                val d = i - o.w; val th = d * step; if (abs(th) >= 1.5) continue
                val y = cy + R * sin(th) * 1.06; val sy = cos(th); val near = slC01(1 - abs(d))
                val alpha = max(0.0, cos(th * 1.06)).pow(2.4) * slLerp(0.62, 1.0, near); val gray = (slLerp(0.5, 1.0, near) * 255).roundToInt()
                c.saveLayerAlpha(null, (alpha * 255).roundToInt()); c.translate(F(W / 2), F(y)); c.scale(F(slLerp(0.90, 1.0, sy) * (1 + 0.06 * near)), F(sy * (1 + 0.06 * near)))
                text(c, SL_OPTS[i].first, 0.0, 0.0, 22 * u, 800, android.graphics.Color.rgb(gray, gray, gray), spacing = 0.5 * u); c.restore()
            }
            val r = L.startRect(o.s); val by = r[1] + slide * 1.8; val p = o.startPress; val ins = 3 * u * p   // 开始按钮：按下时被白色填满
            val pill = rr(r[0] + ins * 2, by + ins, r[2] - ins * 4, r[3] - ins * 2, r[3] / 2)
            f.color = slRGB(0xFFFFFF, 0.92 * p); c.drawPath(pill, f); l.color = slRGB(0xFFFFFF, 0.95); l.strokeWidth = F(1.6 * u); c.drawPath(pill, l)
            val tg = ((1 - p) * 255).roundToInt(); text(c, "开始", r[0] + r[2] / 2, by + r[3] / 2, 14 * u, 700, android.graphics.Color.rgb(tg, tg, tg), spacing = 6 * u)
            c.restore()
        }
        // 点击涟漪
        for (rp in o.ripples) {
            val qq = slC01(rp[2]); val e = 1 - (1 - qq).pow(3); val r = (10 + 30 * e) * u; val a = (1 - qq) * 0.55
            disc(c, rp[0], rp[1], r, slRGB(0xFFFFFF, a * 0.35)); l.color = slRGB(0xFFFFFF, a); l.strokeWidth = F(1.2 * u); c.drawCircle(F(rp[0]), F(rp[1]), F(r), l)
        }
    }
}

/** 午夜睡眠计时滚轮：点右下角月亮按钮呼出面板，上下拖滚轮选时长，点「开始」后左上角倒计时；铺满全屏用 */
@Composable
fun SleepTimerWheel(modifier: Modifier = Modifier) {
    val view = LocalView.current
    val engine = remember {
        SleepEngine(onTick = { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }, onTap = { view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY) })
    }
    val painter = remember { SleepPainter() }
    val topInset = with(LocalDensity.current) { WindowInsets.statusBars.getTop(this) / density }
    var frameT by remember { mutableDoubleStateOf(0.0) }
    LaunchedEffect(Unit) { while (true) withFrameNanos { frameT = it / 1e9 } }
    val now = { System.nanoTime() / 1e9 }
    Canvas(modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) {
        awaitEachGesture {
            val d = awaitFirstDown(); engine.down(d.position.x / density.toDouble(), d.position.y / density.toDouble(), now()); var last = d.position
            while (true) { val ch = awaitPointerEvent().changes.first(); last = ch.position; ch.consume(); if (!ch.pressed) break; engine.move(last.y / density.toDouble(), now()) }
            engine.up(last.x / density.toDouble(), last.y / density.toDouble(), now())
        }
    }) {
        val W = size.width / density.toDouble(); val H = size.height / density.toDouble()
        engine.L = SlLayout(W, H, min(W / 390, H / 844 * 1.05), max(topInset.toDouble(), 24.0))
        val t = frameT; if (t == 0.0) return@Canvas
        val snap = engine.frame(t)
        drawIntoCanvas { cv -> val n = cv.nativeCanvas; n.save(); n.scale(density, density); painter.draw(n, engine.L, snap, t - engine.t0); n.restore() }
    }
}
