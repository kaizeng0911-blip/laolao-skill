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
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// 分屏弹性双页：弹簧、布局和 iOS 版一致（照搬参考实现），按 393 × 852 的屏幕设计，用 android.graphics 逐帧画
private const val S2_W = 393.0; private const val S2_H = 852.0; private const val S2_TOP = 59.0; private const val S2_LOOP = 5.5; private const val S2_ROW = 44.0
private object S2P {
    val ink = doubleArrayOf(0.035, 0.039, 0.055); val sheet = doubleArrayOf(0.984, 0.978, 0.965); val card = doubleArrayOf(0.948, 0.940, 0.920); val line = doubleArrayOf(0.905, 0.895, 0.872)
    val text = doubleArrayOf(0.085, 0.090, 0.110); val sub = doubleArrayOf(0.545, 0.550, 0.590); val accent = doubleArrayOf(1.0, 0.365, 0.235); val amber = doubleArrayOf(0.965, 0.655, 0.140)
    val teal = doubleArrayOf(0.070, 0.690, 0.560); val violet = doubleArrayOf(0.490, 0.365, 0.985); val sky = doubleArrayOf(0.185, 0.585, 0.985); val pill = doubleArrayOf(0.115, 0.120, 0.145)
}
private fun s2C(c: DoubleArray, a: Double = 1.0) = android.graphics.Color.argb((a.coerceIn(0.0, 1.0) * 255).roundToInt(), (c[0] * 255).roundToInt(), (c[1] * 255).roundToInt(), (c[2] * 255).roundToInt())
private fun s2W(a: Double) = android.graphics.Color.argb((a.coerceIn(0.0, 1.0) * 255).roundToInt(), 255, 255, 255)
private fun s2C01(x: Double) = x.coerceIn(0.0, 1.0)
private fun s2Lerp(a: Double, b: Double, t: Double) = a + (b - a) * t
private fun s2Smooth(x: Double): Double { val u = s2C01(x); return u * u * (3 - 2 * u) }

// —— 弹簧模拟：p = 页面（0 首页，1 日历），e = 展开（0 一周，1 整月）——
private class SplitSim(val haptic: () -> Unit) {
    var p = 0.0; var pv = 0.0; var e = 0.0; var ev = 0.0; var touch = 0.0; private var start = -1.0; var last = 0.0
    private var dragging = false; private var userUntil = -1.0; private var userP = 0.0; private var userE = 0.0; private var dragStartE = 0.0
    private var x0 = 0.0; private var y0 = 0.0; private var vy = 0.0; private var lastY = 0.0; private var lastT = 0.0
    fun step(now: Double) {
        if (start < 0) { start = now; last = now; return }
        var dt = (now - last).coerceIn(0.0, 0.05); last = now
        val tau = (now - start) % S2_LOOP
        var pt: Double; var et = 0.0; var ke = 190.0; var ze = 0.5; var touchT = 0.0
        if (dragging || now < userUntil) { pt = userP; et = userE; if (dragging) { ke = 900.0; ze = 1.0 } }
        else {
            pt = if (tau >= 0.75 && tau < 4.78) 1.0 else 0.0
            if (tau >= 1.55 && tau < 2.15) { et = 1.14 * s2Smooth((tau - 1.55) / 0.6); ke = 800.0; ze = 1.0; touchT = 1.0 }
            else if (tau >= 2.15 && tau < 3.35) { et = 1.0; if (tau > 3.2) touchT = 1.0 }
            else if (tau >= 3.35 && tau < 3.9) { et = 1 - 1.075 * s2Smooth((tau - 3.35) / 0.55); ke = 800.0; ze = 1.0; touchT = 1.0 }
            else if (tau >= 1.42 && tau < 1.55) touchT = 1.0
        }
        val kp = 210.0; val zp = 0.68
        while (dt > 0) {
            val h = min(dt, 1.0 / 240)
            val ap = -kp * (p - pt) - 2 * zp * sqrt(kp) * pv; pv += ap * h; p += pv * h
            val ae = -ke * (e - et) - 2 * ze * sqrt(ke) * ev; ev += ae * h; e += ev * h
            touch += (touchT - touch) * min(1.0, h * 16); dt -= h
        }
    }
    private fun rub(d: Double) = 0.3 * (1 - exp(-d * 2.2))
    fun down(x: Double, y: Double, now: Double) { dragging = true; x0 = x; y0 = y; lastY = y; lastT = now; vy = 0.0; userP = if (p > 0.5) 1.0 else 0.0; dragStartE = if (userP == 1.0) (if (e > 0.5) 1.0 else 0.0) else 0.0; userE = dragStartE }
    fun move(y: Double, now: Double) {
        if (now > lastT) { vy = vy * 0.5 + (y - lastY) / (now - lastT) * 0.5; lastY = y; lastT = now }
        val dy = y - y0; if (abs(dy) <= 4) return
        // 在首页往下拖：直接切到日历并跟着手指展开（原版在首页只会被弹回，用户容易以为拖不动）
        if (userP == 0.0 && dy > 4) { userP = 1.0; dragStartE = 0.0; y0 += 4; haptic() }
        val raw = dragStartE + (y - y0) / 176
        userE = if (userP == 1.0) (if (raw < 0) -rub(-raw) * 0.4 else if (raw > 1) 1 + rub(raw - 1) else raw) else (if (raw < 0) -rub(-raw) * 1.2 else rub(raw) * 3)
    }
    fun up(x: Double, y: Double, now: Double) {
        dragging = false; userUntil = now + 3.0
        val dx = x - x0; val dy = y - y0
        if (abs(dx) + abs(dy) < 8) {
            if (y > S2_H - 92) { val idx = floor(x / (S2_W / 5)).toInt(); if (idx == 0) { userP = 0.0; userE = 0.0; haptic() }; if (idx == 1) { userP = 1.0; userE = 0.0; haptic() } }
            else if (userP == 1.0) { userE = if (dragStartE > 0.5) 0.0 else 1.0; haptic() }
        } else if (userP == 1.0) { val v = if (dragStartE + (dy + vy * 0.2) / 176 > 0.5) 1.0 else 0.0; if (v != dragStartE) haptic(); userE = v }
        else userE = 0.0
    }
}

private class SplitPainter {
    val f = APaint(APaint.ANTI_ALIAS_FLAG); val l = APaint(APaint.ANTI_ALIAS_FLAG).apply { style = APaint.Style.STROKE; strokeCap = APaint.Cap.ROUND; strokeJoin = APaint.Join.ROUND }
    val t = APaint(APaint.ANTI_ALIAS_FLAG)
    private fun F(v: Double) = v.toFloat()
    fun rr(c: ACanvas, x: Double, y: Double, w: Double, h: Double, r: Double, color: Int) { f.shader = null; f.color = color; val q = min(r, min(w, h) / 2); c.drawRoundRect(RectF(F(x), F(y), F(x + w), F(y + h)), F(q), F(q), f) }
    fun circ(c: ACanvas, x: Double, y: Double, r: Double, color: Int) { f.shader = null; f.color = color; c.drawCircle(F(x), F(y), F(max(0.0, r)), f) }
    fun poly(c: ACanvas, color: Int, w: Double, vararg p: Double) { l.color = color; l.strokeWidth = F(w); val path = APath(); path.moveTo(F(p[0]), F(p[1])); var i = 2; while (i < p.size) { path.lineTo(F(p[i]), F(p[i + 1])); i += 2 }; c.drawPath(path, l) }
    // 文字：y 是竖直中线（top = true 时是顶边）；spacing 是字间距
    fun T(c: ACanvas, s: String, x: Double, y: Double, size: Double, bold: Boolean, color: Int, align: APaint.Align = APaint.Align.LEFT, top: Boolean = false, spacing: Double = 0.0): Double {
        t.textSize = F(size); t.typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT; t.color = color; t.textAlign = align
        t.letterSpacing = F(spacing / size); val fm = t.fontMetrics
        c.drawText(s, F(x), F(if (top) y - fm.ascent else y - (fm.ascent + fm.descent) / 2), t); return t.measureText(s).toDouble()
    }
    fun icon(c: ACanvas, name: String, x: Double, y: Double, color: Int, k: Double = 1.0) {
        c.save(); c.translate(F(x), F(y)); c.scale(F(k), F(k)); f.shader = null; f.color = color
        when (name) {
            "grid" -> for ((dx, dy) in listOf(-4.5 to -4.5, 4.5 to -4.5, -4.5 to 4.5, 4.5 to 4.5)) circ(c, dx, dy, 3.4, color)
            "stack" -> { rr(c, -6.0, -2.0, 12.0, 9.0, 2.5, color); rr(c, -4.5, -6.0, 9.0, 3.0, 1.5, color) }
            "doc" -> { rr(c, -5.5, -7.0, 11.0, 14.0, 2.5, color); l.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR); poly(c, color, 1.6, -2.5, -2.0, 2.5, -2.0); poly(c, color, 1.6, -2.5, 1.5, 2.5, 1.5); l.xfermode = null }
            "bars" -> { rr(c, -7.0, 0.0, 3.5, 7.0, 1.0, color); rr(c, -1.75, -4.0, 3.5, 11.0, 1.0, color); rr(c, 3.5, -7.0, 3.5, 14.0, 1.0, color) }
            "arrow" -> { poly(c, color, 2.6, -5.0, 5.0, 5.0, -5.0); poly(c, color, 2.6, -2.0, -5.0, 5.0, -5.0, 5.0, 2.0) }
            "house" -> { val p = APath(); p.moveTo(-8f, -0.5f); p.lineTo(0f, -8f); p.lineTo(8f, -0.5f); p.lineTo(6f, -0.5f); p.lineTo(6f, 7.5f); p.lineTo(2f, 7.5f); p.lineTo(2f, 2.5f); p.lineTo(-2f, 2.5f); p.lineTo(-2f, 7.5f); p.lineTo(-6f, 7.5f); p.lineTo(-6f, -0.5f); p.close(); c.drawPath(p, f) }
            "calendar" -> { l.color = color; l.strokeWidth = 1.8f; c.drawRoundRect(RectF(-8f, -6.5f, 8f, 8f), 3f, 3f, l); poly(c, color, 1.8, -8.0, -2.0, 8.0, -2.0); poly(c, color, 1.8, -4.0, -9.0, -4.0, -5.0); poly(c, color, 1.8, 4.0, -9.0, 4.0, -5.0) }
            "people" -> { circ(c, -3.5, -3.5, 3.4, color); circ(c, 4.5, -2.5, 2.8, color); c.drawArc(RectF(-10f, 2f, 3f, 10f), 180f, 180f, true, f); c.drawArc(RectF(0.5f, 2.6f, 9.5f, 9.4f), 180f, 180f, true, f) }
            "pie" -> { c.drawArc(RectF(-8f, -8f, 8f, 8f), -90f, 306f, true, f); c.drawArc(RectF(-5.5f, -8.5f, 8.5f, 5.5f), -90f, 72f, true, f) }
            else -> { val p = APath(); for (i in 0 until 8) { val a = i / 8.0 * PI * 2; if (i == 0) p.moveTo(F(cos(a) * 8), F(sin(a) * 8)) else p.lineTo(F(cos(a) * 8), F(sin(a) * 8)); p.lineTo(F(cos(a + 0.2) * 6), F(sin(a + 0.2) * 6)) }; p.close(); c.drawPath(p, f)
                f.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR); c.drawCircle(0f, 0f, 2.8f, f); f.xfermode = null }
        }
        c.restore()
    }

    // —— 首页上半：问候 + 本周进度 ——
    fun homeTop(c: ACanvas, W: Double, p: Double, time: Double) {
        val L = 20.0; val R = W - 30
        rr(c, L, 4.0, 30.0, 30.0, 9.0, s2C(S2P.accent)); circ(c, L + 12, 16.0, 6.0, s2W(1.0)); l.color = s2W(1.0); l.strokeWidth = 2.2f; c.drawCircle(F(L + 18), 22f, 6f, l)
        T(c, "日程本", L + 39, 19.0, 19.0, true, s2C(S2P.text))
        c.save(); c.clipPath(APath().apply { addCircle(F(R - 18), 19f, 18f, APath.Direction.CW) }); circ(c, R - 18, 19.0, 18.0, s2C(S2P.card)); circ(c, R - 18, 15.0, 5.5, s2C(S2P.text, 0.75)); rr(c, R - 27.5, 23.5, 19.0, 9.0, 4.5, s2C(S2P.text, 0.75)); c.restore()
        val k = (time / 1.1) % 1.0
        l.color = s2C(S2P.accent, 0.7 * (1 - k)); l.strokeWidth = 1.5f; c.drawCircle(F(R - 4.5), 5.5f, F((9 + 16 * k) / 2), l)
        circ(c, R - 4.5, 5.5, 4.5, s2C(S2P.accent)); l.color = s2C(S2P.sheet); l.strokeWidth = 2f; c.drawCircle(F(R - 4.5), 5.5f, 4.5f, l)
        T(c, "晚上好", L, 61.0, 11.0, true, s2C(S2P.sub), spacing = 1.4)
        T(c, "你好，访客", L, 88.0, 31.0, true, s2C(S2P.text)); T(c, "6月18日 周四", R, 93.0, 13.0, false, s2C(S2P.sub), APaint.Align.RIGHT)
        val y = 120.0; rr(c, L, y, R - L, 92.0, 22.0, s2C(S2P.card, 0.75))
        T(c, "本周", L + 16, y + 27, 15.0, true, s2C(S2P.text)); circ(c, R - 26, y + 27, 10.0, s2C(S2P.text)); poly(c, s2W(1.0), 1.8, R - 30, y + 27, R - 22, y + 27); poly(c, s2W(1.0), 1.8, R - 26, y + 23, R - 26, y + 31)
        T(c, "已预约", L + 16, y + 47, 12.0, false, s2C(S2P.sub)); T(c, "1,860 / 3,000", R - 16, y + 47, 12.0, true, s2C(S2P.text, 0.8), APaint.Align.RIGHT)
        val bx = L + 16; val bw = R - L - 32; val by = y + 64; rr(c, bx, by, bw, 7.0, 3.5, s2C(S2P.line))
        val fw = bw * max(0.03, 0.62 * (1 - s2Smooth(p * 1.3)))
        c.save(); c.clipPath(APath().apply { addRoundRect(RectF(F(bx), F(by), F(bx + fw), F(by + 7)), 3.5f, 3.5f, APath.Direction.CW) })
        f.shader = LinearGradient(F(bx), 0f, F(bx + fw), 0f, s2C(S2P.amber), s2C(S2P.accent), Shader.TileMode.CLAMP); c.drawRect(F(bx), F(by), F(bx + fw), F(by + 7), f)
        val kk = (time / 1.375) % 1.0; val sx = bx - 70 + 420 * kk
        f.shader = LinearGradient(F(sx), 0f, F(sx + 70), 0f, intArrayOf(s2W(0.0), s2W(0.75), s2W(0.0)), null, Shader.TileMode.CLAMP); c.drawRect(F(sx), F(by), F(sx + 70), F(by + 7), f); f.shader = null; c.restore()
    }
    // —— 日历上半：一行周 ↔ 整月 ——
    private val dots = setOf(3, 9, 11, 16, 18, 19, 24, 26)
    fun calendarTop(c: ACanvas, W: Double, eo: Double, rh: Double, gridH: Double) {
        val L = 20.0; val R = W - 30; val cw = (R - L) / 7
        T(c, "日历", L, 19.0, 22.0, true, s2C(S2P.text))
        val w0 = T(c, "本周共 ", L, 63.0, 14.0, false, s2C(S2P.sub)); T(c, "10 小时", L + w0, 63.0, 14.0, true, s2C(S2P.text))
        t.textSize = 13f; val pw = t.measureText("汇总") + 28.0; rr(c, R - pw, 48.0, pw, 30.0, 15.0, s2C(S2P.card)); T(c, "汇总", R - pw / 2, 63.0, 13.0, true, s2C(S2P.text), APaint.Align.CENTER)
        T(c, "2026年6月", L, 106.0, 16.0, true, s2C(S2P.text))
        poly(c, s2C(S2P.text, 0.7), 1.8, R - 27, 101.0, R - 32, 106.0, R - 27, 111.0); poly(c, s2C(S2P.text, 0.7), 1.8, R - 7, 101.0, R - 2, 106.0, R - 7, 111.0)
        listOf("一", "二", "三", "四", "五", "六", "日").forEachIndexed { i, d -> T(c, d, L + cw * (i + 0.5), 136.0, 11.0, true, s2C(S2P.sub, 0.8), APaint.Align.CENTER) }
        // 有弹性的格子：平时一行，展开五行
        val gy = 146.0; c.save(); c.clipRect(0f, F(gy), F(W), F(gy + max(S2_ROW, gridH)))
        for (r in 0 until 5) {
            val isSel = r == 2; val vis = if (isSel) 1.0 else s2Smooth(eo * 1.5 - abs(r - 2) * 0.22); if (vis <= 0.005) continue
            val ry = gy + r * rh - 2 * rh * (1 - eo) + (rh - S2_ROW) / 2; val sc = if (isSel) 1.0 else 0.9 + 0.1 * vis
            c.saveLayerAlpha(null, (vis * 255).roundToInt()); c.scale(F(sc), F(sc), F(W / 2 - 5), F(ry + S2_ROW / 2))
            for (k in 0 until 7) {
                val day = r * 7 + k + 1; val inMonth = day <= 30; val sel = day == 18; val cx = L + cw * (k + 0.5); val cy = ry + 18.5
                if (sel) { f.setShadowLayer(5f, 0f, 2f, s2C(S2P.accent, 0.35)); circ(c, cx, cy, 15.0, s2C(S2P.accent)); f.clearShadowLayer() }
                T(c, "${if (inMonth) day else day - 30}", cx, cy + 0.5, 14.0, sel, if (sel) s2W(1.0) else if (inMonth) s2C(S2P.text) else s2C(S2P.sub, 0.45), APaint.Align.CENTER)
                if (day in dots) circ(c, cx, cy + 20, 2.0, if (sel) s2C(S2P.accent) else s2C(S2P.text, 0.55))
            }
            c.restore()
        }
        c.restore()
    }
    // —— 首页下半：快捷入口 + 今天的预约 ——
    fun homeBottom(c: ACanvas, W: Double, p: Double) {
        val L = 14.0; val inner = W - 38; val cw = inner / 5
        listOf(Triple("收入", S2P.teal, "grid"), Triple("定金", S2P.accent, "stack"), Triple("发票", S2P.sky, "doc"), Triple("分析", S2P.violet, "bars"), Triple("提现", S2P.amber, "arrow")).forEachIndexed { i, (name, tc, ic) ->
            val cx = L + cw * (i + 0.5); val y = 6 + p * i * 5
            f.shader = LinearGradient(0f, F(y), 0f, F(y + 46), s2C(tc, 0.82), s2C(tc), Shader.TileMode.CLAMP); f.setShadowLayer(6f, 0f, 3f, s2C(tc, 0.28))
            c.drawRoundRect(RectF(F(cx - 23), F(y), F(cx + 23), F(y + 46)), 14f, 14f, f); f.clearShadowLayer(); f.shader = null
            c.saveLayer(null, null); icon(c, ic, cx, y + 23, s2W(1.0)); c.restore(); T(c, name, cx, y + 62, 11.0, false, s2C(S2P.sub), APaint.Align.CENTER)
        }
        val w = T(c, "今天", L + 8, 99.0, 11.0, true, s2C(S2P.sub), spacing = 1.3); circ(c, L + 8 + w + 7.5, 99.0, 1.5, s2C(S2P.sub)); T(c, "4 场预约", L + 8 + w + 15, 99.0, 11.0, true, s2C(S2P.sub), spacing = 1.3)
        listOf(listOf("10:00", "林米拉", "首次咨询", "280", "1"), listOf("12:30", "奥安塞", "复诊", "90", "1"), listOf("15:00", "卡朱诺", "皮肤咨询", "420", "0"), listOf("17:30", "林佩特", "咨询", "免费", "1")).forEachIndexed { i, r ->
            val y = 110.0 + i * 63 + p * (i + 1) * 9; val x0 = L + 8; val x1 = W - 10 - L - 8; val ok = r[4] == "1"
            T(c, r[0], x0, y + 9, 14.0, true, s2C(S2P.text), top = true); T(c, r[1], x0 + 62, y + 9, 15.0, true, s2C(S2P.text), top = true); T(c, r[2], x0 + 62, y + 32, 12.0, false, s2C(S2P.sub), top = true)
            T(c, r[3], x1, y + 9, 15.0, true, s2C(S2P.text), APaint.Align.RIGHT, top = true)
            val st = if (ok) "已确认" else "待确认"; val sc = if (ok) S2P.teal else S2P.amber; t.textSize = 11f; val sw = t.measureText(st)
            circ(c, x1 - sw - 7, y + 37, 3.0, s2C(sc)); T(c, st, x1, y + 37, 11.0, true, s2C(sc), APaint.Align.RIGHT)
            if (i < 3) { f.color = s2C(S2P.line); c.drawRect(F(x0), F(y + 62), F(x1), F(y + 63), f) }
        }
    }
    // —— 日历下半：当天时间轴 ——
    fun dayBottom(c: ACanvas, W: Double, lift: Double, time: Double) {
        val L = 22.0; val R = W - 32
        val w = T(c, "今天共 ", L, 15.0, 14.0, false, s2C(S2P.sub)); T(c, "5 小时 30 分", L + w, 15.0, 14.0, true, s2C(S2P.text)); T(c, "今天", R, 15.0, 13.0, true, s2C(S2P.accent), APaint.Align.RIGHT)
        val y0 = 40 - lift * 10; val hh = 58.0
        listOf("09:00", "10:00", "11:00", "12:00", "13:00", "14:00", "15:00").forEachIndexed { i, h -> val y = y0 + i * hh + 7; T(c, h, L, y, 11.0, false, s2C(S2P.sub)); f.color = s2C(S2P.line); c.drawRect(F(L + 50), F(y), F(R), F(y + 1), f) }
        fun card(y: Double, h: Double, name: String, sub: String, price: String, tint: DoubleArray, tag: String) {
            val x = L + 52; rr(c, x, y, R - x, h, 16.0, s2C(tint, 0.10)); rr(c, x + 8, y + 10, 4.0, h - 20, 2.0, s2C(tint))
            T(c, name, x + 22, y + 10, 15.0, true, s2C(S2P.text), top = true); T(c, sub, x + 22, y + 32, 12.0, false, s2C(S2P.sub), top = true)
            T(c, price, R - 14, y + 10, 15.0, true, s2C(S2P.text), APaint.Align.RIGHT, top = true); t.textSize = 11f; val tw = t.measureText(tag)
            circ(c, R - 14 - tw - 7, y + 38, 3.0, s2C(tint)); T(c, tag, R - 14, y + 38, 11.0, true, s2C(tint), APaint.Align.RIGHT)
        }
        card(y0 + hh + 11, hh * 1.5 - 8, "林米拉", "首次咨询", "280", S2P.teal, "已确认"); card(y0 + hh * 3.5 + 11, hh - 8, "奥安塞", "复诊", "90", S2P.violet, "已确认")
        val k = (time / 1.1) % 1.0; val ny = y0 + hh * 0.62 + 7   // 「现在」的指针
        circ(c, L + 48, ny, (8 + 20 * k) / 2, s2C(S2P.accent, 0.35 * (1 - k))); circ(c, L + 48, ny, 4.0, s2C(S2P.accent)); f.color = s2C(S2P.accent); c.drawRect(F(L + 52), F(ny - 0.75), F(R), F(ny + 0.75), f)
    }
    // —— 底部标签栏：小红条在两个标签之间移动时被拉长 ——
    fun tabBar(c: ACanvas, W: Double, p: Double) {
        val cell = W / 5; f.color = s2C(S2P.sheet); c.drawRect(0f, 0f, F(W), 86f, f); f.color = s2C(S2P.line); c.drawRect(0f, 0f, F(W), 1f, f)
        listOf("house", "calendar", "people", "pie", "gear").forEachIndexed { i, n ->
            val on = if (i == 0) 1 - s2C01(p) else if (i == 1) s2C01(p) else 0.0; val cx = cell * (i + 0.5); val k = 1 + 0.1 * on
            c.saveLayerAlpha(null, ((1 - on) * 255).roundToInt()); icon(c, n, cx, 31.0, s2C(S2P.sub, 0.7), k); c.restore()
            if (on > 0.01) { c.saveLayerAlpha(null, (on * 255).roundToInt()); icon(c, n, cx, 31.0, s2C(S2P.text), k); c.restore() }
        }
        val pp = p * (1 - p); val stretch = 1 + 2.2 * (if (pp > 0) pp * 4 else 0.0) * 0.35
        rr(c, cell * 0.5 + cell * p - 9 * stretch, -2.0, 18 * stretch, 4.0, 2.0, s2C(S2P.accent))
    }

    /** 画一整屏（逻辑尺寸 393 × 852） */
    fun draw(c: ACanvas, S: SplitSim, time: Double) {
        val W = S2_W; val H = S2_H; val m = 5.0; val p = S.p; val e = S.e; val pc = s2C01(p); val eo = e.coerceIn(0.0, 1.0)
        val rh = S2_ROW * (1 + max(0.0, e - 1) * 0.85); val gridH = rh * (1 + 4 * eo)
        val calExtra = if (e < 0) 176 * e else gridH - S2_ROW; val extra = s2Lerp(44 * e, calExtra, pc)
        val split = s2Lerp(S2_TOP + 226, S2_TOP + 212, p) + extra; val gap = max(5.0, s2Lerp(7.0, 58.0, p)); val botTop = split + gap; val sheetW = W - 2 * m
        f.color = s2C(S2P.ink); c.drawRect(0f, 0f, F(W), F(H), f)
        // 上面那张纸
        val th = max(60.0, split - m)
        c.save(); c.clipPath(APath().apply { addRoundRect(RectF(F(m), F(m), F(m + sheetW), F(m + th)), 42f, 42f, APath.Direction.CW) }); f.color = s2C(S2P.sheet); c.drawRect(F(m), F(m), F(m + sheetW), F(m + th), f)
        val ha = 1 - s2Smooth((pc - 0.08) / 0.6)
        if (ha > 0.01) { c.saveLayerAlpha(null, (ha * 255).roundToInt()); c.translate(F(m), F(m + S2_TOP + 4 - 14 * pc)); c.scale(F(1 - 0.03 * pc), F(1 - 0.03 * pc), F(sheetW / 2), 0f); homeTop(c, W, pc, time); c.restore() }
        val ca = s2Smooth((pc - 0.32) / 0.6)
        if (ca > 0.01) { c.saveLayerAlpha(null, (ca * 255).roundToInt()); c.translate(F(m), F(m + S2_TOP + 4 + 18 * (1 - p))); calendarTop(c, W, eo, rh, gridH); c.restore() }
        rr(c, W / 2 - 17, m + th - 10, 34.0, 4.0, 2.0, s2C(S2P.line)); c.restore()
        // 缝里的按钮：缝越宽越饱满
        val ba = s2Smooth(pc * 1.6 - 0.5)
        if (ba > 0.01) {
            val bw = sheetW - 26; val sx = 0.86 + 0.14 * p; val sy = ((gap - 10) / 48).coerceIn(0.2, 1.08)
            c.saveLayerAlpha(null, (ba * 255).roundToInt()); c.translate(F(m + 13 + bw / 2), F(split + gap / 2)); c.scale(F(sx), F(sy))
            rr(c, -bw / 2, -21.0, bw, 42.0, 21.0, s2C(S2P.pill)); l.color = s2W(0.07); l.strokeWidth = 1f; c.drawRoundRect(RectF(F(-bw / 2), -21f, F(bw / 2), 21f), 21f, 21f, l)
            t.textSize = 15f; val tw = t.measureText("新建预约"); val x0 = -(tw + 20) / 2.0
            c.save(); c.translate(F(x0 + 6), 0f); c.rotate(F(90 * (1 - pc) + 90 * e)); rr(c, -6.0, -1.0, 12.0, 2.0, 1.0, s2W(1.0)); rr(c, -1.0, -6.0, 2.0, 12.0, 1.0, s2W(1.0)); c.restore()
            T(c, "新建预约", x0 + 20, 0.5, 15.0, true, s2W(1.0)); c.restore()
        }
        // 下面那张纸
        val bh = max(100.0, H - m - botTop)
        c.save(); c.clipPath(APath().apply { addRoundRect(RectF(F(m), F(botTop), F(m + sheetW), F(botTop + bh)), 42f, 42f, APath.Direction.CW) }); f.color = s2C(S2P.sheet); c.drawRect(F(m), F(botTop), F(m + sheetW), F(botTop + bh), f)
        if (ha > 0.01) { c.saveLayerAlpha(null, (ha * 255).roundToInt()); c.translate(F(m), F(botTop + 20 + 22 * pc)); homeBottom(c, W, pc); c.restore() }
        if (ca > 0.01) { c.saveLayerAlpha(null, (ca * 255).roundToInt()); c.translate(F(m), F(botTop + 20 + 26 * (1 - p))); dayBottom(c, W, e, time); c.restore() }
        rr(c, W / 2 - 17, botTop + 7, 34.0, 4.0, 2.0, s2C(S2P.line))
        c.save(); c.translate(F(m), F(botTop + bh - 86)); tabBar(c, sheetW, p); c.restore()
        c.restore()
        if (S.touch > 0.01) {   // 演示用的手指
            val sc = 1.25 - 0.25 * S.touch
            c.saveLayerAlpha(null, (S.touch * 0.95 * 255).roundToInt()); c.translate(F(W * 0.5 + 96), F(split + gap / 2)); c.scale(F(sc), F(sc))
            circ(c, 0.0, 0.0, 25.0, s2W(0.30)); l.color = s2W(0.75); l.strokeWidth = 1.5f; c.drawCircle(0f, 0f, 24.25f, l); circ(c, 0.0, 0.0, 14.0, s2C(S2P.accent, 0.35)); c.restore()
        }
    }
}

/** 分屏弹性双页：在日历页上下拖两张纸中间的缝，一周 ↔ 整月；点底栏的首页 / 日历切换 */
@Composable
fun SplitDualSheet(modifier: Modifier = Modifier) {
    val view = LocalView.current
    val sim = remember { SplitSim { view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY) } }
    val painter = remember { SplitPainter() }
    var tick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { while (true) withFrameNanos { tick = it; sim.step(it / 1e9) } }
    BoxWithConstraints(modifier.fillMaxSize().background(Color(0xFF090A0E))) {
        val k = min(maxWidth.value / S2_W.toFloat(), maxHeight.value / S2_H.toFloat())   // 按 393 × 852 设计，整体缩放
        val ox = (maxWidth.value - S2_W * k) / 2; val oy = (maxHeight.value - S2_H * k) / 2
        val t = tick
        Canvas(Modifier.fillMaxSize().pointerInput(k) {
            fun lx(x: Float) = (x / density - ox) / k; fun ly(y: Float) = (y / density - oy) / k
            awaitEachGesture {
                val d = awaitFirstDown(); sim.down(lx(d.position.x), ly(d.position.y), sim.last); var last = d.position
                while (true) { val ch = awaitPointerEvent().changes.first(); last = ch.position; ch.consume(); if (!ch.pressed) break; sim.move(ly(last.y), sim.last) }
                sim.up(lx(last.x), ly(last.y), sim.last)
            }
        }) {
            drawIntoCanvas { cv -> val n = cv.nativeCanvas; n.save(); n.translate(F(ox * density), F(oy * density)); n.scale(k * density, k * density); painter.draw(n, sim, t / 1e9); n.restore() }
        }
    }
}
private fun F(v: Double) = v.toFloat()
