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
import android.graphics.Canvas as ACanvas
import android.graphics.LinearGradient
import android.graphics.Paint as APaint
import android.graphics.Path as APath
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

// 液态底栏：弹簧、几何和 iOS 版一致（照搬参考实现）。液体用「有符号距离场 + 平滑并集」逐像素算出来，
// 效果等同 iOS 版的「模糊 + 透明度阈值」，所有安卓版本都能跑
private class LqTab(val title: String, val hint: String, val accent: DoubleArray, val icon: Int)
private val LqTabs = listOf(
    LqTab("文档", "128 份文档", doubleArrayOf(0.45, 0.52, 1.00), 0),
    LqTab("相册", "2,406 张照片和视频", doubleArrayOf(1.00, 0.46, 0.58), 1),
    LqTab("链接", "57 个收藏链接", doubleArrayOf(0.32, 0.90, 0.74), 2),
)
private const val LQ_H = 52.0; private const val LQ_GAP = 12.0; private const val LQ_INSET = 5.0
private fun lqC01(v: Double) = v.coerceIn(0.0, 1.0)
private fun lqMix(a: Double, b: Double, t: Double) = a + (b - a) * t
private fun lqRgb(c: DoubleArray, a: Double) = android.graphics.Color.argb((lqC01(a) * 255).roundToInt(), (c[0] * 255).roundToInt(), (c[1] * 255).roundToInt(), (c[2] * 255).roundToInt())
private fun lqWhite(a: Double) = android.graphics.Color.argb((lqC01(a) * 255).roundToInt(), 255, 255, 255)
private fun lqNow() = System.nanoTime() / 1e9

private class LqMetrics(screenW: Double) {
    val W = max(280.0, min(screenW - 44, 356.0)); val H = LQ_H
    val tabW = (W - H - LQ_GAP - LQ_INSET * 2) / LqTabs.size; val tabsX = H + LQ_GAP + LQ_INSET
    fun tabCenter(i: Int) = tabsX + (i + 0.5) * tabW
    val fieldX = 46.0; val fieldW = W - H - LQ_GAP - 46 - 14
}

// 一个会动的数：弹簧（SwiftUI spring(response, dampingFraction)）或补间
private class LqChan(var v: Double) {
    private var mode = 0; private var to = v; private var vel = 0.0; private var k = 0.0; private var d = 0.0
    private var start = 0.0; private var dur = 1.0; private var from = Double.NaN; private var ease: (Double) -> Double = { it }
    val target get() = to
    fun spring(t: Double, response: Double, damping: Double) { mode = 1; to = t; k = (2 * PI / response).pow(2); d = 4 * PI * damping / response; start = lqNow() }
    fun tween(t: Double, duration: Double, delay: Double = 0.0, e: (Double) -> Double = { u -> 1 - (1 - lqC01(u)).pow(2) }) { mode = 2; to = t; dur = duration; start = lqNow() + delay; from = Double.NaN; ease = e }
    fun snap(x: Double) { v = x; to = x; vel = 0.0; mode = 0 }
    fun step(dt: Double, now: Double) {
        if (mode == 0 || now < start) return
        if (mode == 2) { if (from.isNaN()) from = v; val u = (now - start) / dur; v = lqMix(from, to, ease(u)); if (u >= 1) { v = to; mode = 0 }; return }
        val h = dt / 4
        repeat(4) { vel += (-k * (v - to) - d * vel) * h; v += vel * h }
        if (abs(v - to) < 1e-4 && abs(vel) < 1e-3) { v = to; vel = 0.0; mode = 0 }
    }
}
private val lqEase7: (Double) -> Double = { x -> val u = lqC01(x); if (u < 0.5) 2 * u * u else 1 - (-2 * u + 2).pow(2) / 2 }

private class LiquidModel(val onTap: () -> Unit) {
    var expanded = false; var selected = 0; var query = ""; var focused = false; var lastTouch = -100.0; private var last = lqNow()
    val sR = LqChan(0.0); val tL = LqChan(0.0); val iL = LqChan(0.0); val iR = LqChan(0.0); val field = LqChan(0.0)
    val glow = LqTabs[0].accent.map { LqChan(it) }; val glowY = LqChan(0.5)
    var pageFrom = 0; var pageTo = 0; val pageT = LqChan(1.0); var capFrom = LqTabs[0].hint; var capTo = LqTabs[0].hint; val capT = LqChan(1.0)
    val ghost = LqChan(0.0); val ghostScale = LqChan(0.45); var ghostX = 0.0; var ghostY = 0.0
    private val all get() = listOf(sR, tL, iL, iR, field, glowY, pageT, capT, ghost, ghostScale) + glow
    private fun caption() = if (expanded) "在「${LqTabs[selected].title}」里搜索" else LqTabs[selected].hint
    private fun setCaption() { val t = caption(); if (t != capTo) { capFrom = capTo; capTo = t; capT.snap(0.0); capT.tween(1.0, 0.32, 0.0, lqEase7) } }
    fun select(i: Int): Boolean {
        if (i == selected || expanded) return false
        val right = i > selected
        // 前沿冲向目标，后沿被拖着走
        if (right) { iR.spring(i.toDouble(), 0.34, 0.80); iL.spring(i.toDouble(), 0.58, 0.66) } else { iL.spring(i.toDouble(), 0.34, 0.80); iR.spring(i.toDouble(), 0.58, 0.66) }
        selected = i
        LqTabs[i].accent.forEachIndexed { k, v -> glow[k].tween(v, 0.7, 0.0, lqEase7) }
        pageFrom = pageTo; pageTo = i; pageT.snap(0.0); pageT.tween(1.0, 0.32, 0.0, lqEase7)
        setCaption(); return true
    }
    fun setExpanded(on: Boolean, focus: Boolean = false): Boolean {
        if (on == expanded) return false
        if (on) { sR.spring(1.0, 0.46, 0.70); tL.spring(1.0, 0.68, 0.74); field.tween(1.0, 0.34, 0.16) }   // 搜索珠先漫过去吞掉标签，标签左沿再松开、凝成关闭钮
        else { tL.spring(0.0, 0.44, 0.72); sR.spring(0.0, 0.66, 0.72); field.tween(0.0, 0.14); query = "" }   // 关闭珠先弹回左边，输入框被拖在后面
        glowY.tween(if (on) 0.62 else 0.5, 0.7, 0.0, lqEase7)
        expanded = on; focused = on && focus; setCaption(); return true
    }
    fun touch() { lastTouch = lqNow() }
    fun idle() = lqNow() - lastTouch >= 3.2
    /** 用户点了哪里（底栏坐标） */
    fun tapBar(x: Double, y: Double, M: LqMetrics): String? {
        touch()
        if (expanded) {
            if (hypot(x - (M.W - M.H / 2), y - M.H / 2) < M.H / 2 + 4) { setExpanded(false); onTap(); return "close" }
            if (x > M.fieldX - 8 && x < M.fieldX + M.fieldW) { focused = true; return "field" }
            return null
        }
        if (hypot(x - M.H / 2, y - M.H / 2) < M.H / 2 + 4) { setExpanded(true, true); onTap(); return "search" }
        for (i in LqTabs.indices) if (abs(x - M.tabCenter(i)) < M.tabW / 2 && y > -6 && y < M.H + 6) { if (select(i)) onTap(); return "tab" }
        return null
    }
    fun step() { val now = lqNow(); val dt = (now - last).coerceIn(0.0, 0.05); last = now; for (c in all) c.step(dt, now) }
}

private class LiquidPainter {
    val fill = APaint(APaint.ANTI_ALIAS_FLAG); val line = APaint(APaint.ANTI_ALIAS_FLAG).apply { style = APaint.Style.STROKE; strokeCap = APaint.Cap.ROUND; strokeJoin = APaint.Join.ROUND }
    val txt = APaint(APaint.ANTI_ALIAS_FLAG); val p = APath()
    private var gooKey = ""; private var goo: Bitmap? = null; private var px = IntArray(0)
    fun F(v: Double) = v.toFloat()
    fun rr(c: ACanvas, x: Double, y: Double, w: Double, h: Double, r: Double, color: Int) { fill.shader = null; fill.color = color; val q = min(r, min(w, h) / 2); c.drawRoundRect(RectF(F(x), F(y), F(x + w), F(y + h)), F(q), F(q), fill) }
    fun text(c: ACanvas, s: String, x: Double, y: Double, size: Double, bold: Boolean, color: Int, align: APaint.Align = APaint.Align.LEFT) {
        txt.textSize = F(size); txt.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT; txt.color = color; txt.textAlign = align
        val fm = txt.fontMetrics; c.drawText(s, F(x), F(y - (fm.ascent + fm.descent) / 2), txt)
    }
    fun icon(c: ACanvas, kind: Int, x: Double, y: Double, col: Int) {
        c.save(); c.translate(F(x), F(y)); line.color = col; line.strokeWidth = 1.6f
        when (kind) {
            0 -> { c.drawRoundRect(RectF(-5f, -6.5f, 5f, 6.5f), 2f, 2f, line); line.strokeWidth = 1.4f; c.drawLine(-2.5f, -2f, 2.5f, -2f, line); c.drawLine(-2.5f, 1f, 2.5f, 1f, line); c.drawLine(-2.5f, 4f, 1f, 4f, line) }
            1 -> { c.drawRoundRect(RectF(-6.5f, -5f, 6.5f, 5f), 2f, 2f, line); line.strokeWidth = 1.4f; p.reset(); p.moveTo(-4.5f, 3f); p.lineTo(-1f, -0.5f); p.lineTo(1.5f, 2f); p.lineTo(3f, 0.5f); p.lineTo(4.5f, 3f); c.drawPath(p, line); fill.shader = null; fill.color = col; c.drawCircle(2.5f, -2f, 1.2f, fill) }
            else -> { c.rotate(-45f); c.drawRoundRect(RectF(-7f, -2.8f, 1f, 2.8f), 2.8f, 2.8f, line); c.drawRoundRect(RectF(-1f, -2.8f, 7f, 2.8f), 2.8f, 2.8f, line) }
        }
        c.restore()
    }
    private fun sd(px: Double, py: Double, b: DoubleArray): Double {
        val w = b[2]; val h = b[3]; if (w <= 1 || h <= 1) return 1e9
        val r = min(w, h) / 2; val qx = abs(px - (b[0] + w / 2)) - w / 2 + r; val qy = abs(py - (b[1] + h / 2)) - h / 2 + r
        return hypot(max(qx, 0.0), max(qy, 0.0)) + min(max(qx, qy), 0.0) - r
    }
    private fun smin(a: Double, b: Double, k: Double): Double { val h = max(k - abs(a - b), 0.0) / k; return min(a, b) - h * h * k * 0.25 }
    // 液体逐像素画进一张位图（形状变了才重算）
    fun gooBitmap(M: LqMetrics, bodies: List<DoubleArray>, scale: Double): Bitmap {
        val pad = 18.0; val w = ceil((M.W + pad * 2) * scale).toInt(); val h = ceil((M.H + pad * 2) * scale).toInt()
        val key = bodies.joinToString("|") { b -> b.joinToString(",") { "%.2f".format(it) } } + "@$scale"
        var bmp = goo
        if (bmp == null || bmp.width != w || bmp.height != h) { bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); goo = bmp; px = IntArray(w * h); gooKey = "" }
        if (key == gooKey) return bmp!!
        gooKey = key; px.fill(0)
        val top = doubleArrayOf(0.165, 0.165, 0.195); val bot = doubleArrayOf(0.105, 0.105, 0.125)
        for (j in 0 until h) {
            val py = j / scale - pad; val t = lqC01(py / M.H)
            val rim = if (py < M.H / 2) 0.16 * (1 - lqC01(py / (M.H / 2))) else 0.0
            for (i in 0 until w) {
                val pxx = i / scale - pad
                var s = sd(pxx, py, bodies[0]); s = smin(s, sd(pxx, py, bodies[1]), 13.0)
                if (bodies[2][2] > 1) s = smin(s, sd(pxx, py, bodies[2]), 13.0)
                val a = lqC01(0.5 - s * scale); if (a <= 0) continue
                val lift = if (s > -1.4) rim else 0.0
                val r = min(1.0, lqMix(top[0], bot[0], t) + lift); val g = min(1.0, lqMix(top[1], bot[1], t) + lift); val b = min(1.0, lqMix(top[2], bot[2], t) + lift)
                px[j * w + i] = android.graphics.Color.argb((a * 255).roundToInt(), (r * 255).roundToInt(), (g * 255).roundToInt(), (b * 255).roundToInt())
            }
        }
        bmp!!.setPixels(px, 0, w, 0, 0, w, h)
        return bmp
    }

    /** 画一整帧（dp）；返回底栏左上角 */
    fun draw(c: ACanvas, S: LiquidModel, W: Double, H: Double, scale: Double): Pair<Double, Double> {
        val M = LqMetrics(W); val bx = (W - M.W) / 2; val by = H - 34 - M.H; val accent = S.glow.map { it.v }.toDoubleArray()
        fill.shader = null; fill.color = android.graphics.Color.rgb(8, 8, 11); c.drawRect(0f, 0f, F(W), F(H), fill)
        c.save(); c.translate(F(W / 2), F(by - 30)); c.scale(1.25f, F(S.glowY.v))   // 背后的彩色光晕 + 暗角
        fill.shader = RadialGradient(0f, 0f, 300f, lqRgb(accent, 0.20), lqRgb(accent, 0.0), Shader.TileMode.CLAMP); c.drawRect(-300f, -300f, 300f, 300f, fill); c.restore()
        fill.shader = RadialGradient(F(W / 2), F(H / 2), 560f, intArrayOf(0, 0, android.graphics.Color.argb(140, 0, 0, 0)), floatArrayOf(0f, 160f / 560, 1f), Shader.TileMode.CLAMP); c.drawRect(0f, 0f, F(W), F(H), fill); fill.shader = null
        fun page(i: Int, a: Double, dy: Double) {   // 页面内容：标签切换时淡入淡出
            if (a <= 0.01) return
            c.saveLayerAlpha(null, (a * 255).roundToInt()); c.translate(0f, F(dy))
            text(c, LqTabs[i].title, 24.0, 74.0, 30.0, true, android.graphics.Color.WHITE)
            val ac = LqTabs[i].accent
            for (k in 0 until 4) {
                val y = 112.0 + k * 74; rr(c, 20.0, y, W - 40, 62.0, 18.0, lqWhite(0.05))
                rr(c, 32.0, y + 12, 38.0, 38.0, 11.0, lqRgb(ac, 0.22)); icon(c, LqTabs[i].icon, 51.0, y + 31, lqRgb(ac, 0.95))
                rr(c, 84.0, y + 17, (W - 140) * (0.75 - k * 0.1), 10.0, 5.0, lqWhite(0.22)); rr(c, 84.0, y + 35, (W - 140) * (0.45 + (k % 2) * 0.12), 8.0, 4.0, lqWhite(0.10))
            }
            c.restore()
        }
        val pt = lqC01(S.pageT.v); page(S.pageFrom, 1 - pt, -6 * pt); page(S.pageTo, pt, 6 * (1 - pt))
        val ct = lqC01(S.capT.v)   // 底栏上方的一行说明
        if (S.capFrom != S.capTo && ct < 1) text(c, S.capFrom, W / 2, by - 26 - 6 * ct, 13.0, false, lqWhite(0.34 * (1 - ct)), APaint.Align.CENTER)
        text(c, S.capTo, W / 2, by - 26 + 6 * (1 - ct), 13.0, false, lqWhite(0.34 * ct), APaint.Align.CENTER)

        // —— 底栏：几何照搬参考实现 ——
        val sR = S.sR.v; val tL = S.tL.v
        val searchRight = lqMix(M.H, M.W - M.H - LQ_GAP, sR); val tabsLeft = min(lqMix(M.H + LQ_GAP, M.W - M.H, tL), M.W - M.H * 0.72)
        val pull = min(abs(sR - tL), 1.0); val transit = sin(PI * lqC01((sR + tL) / 2)); val thin = 3.2 * pull + 1.2 * transit
        val beadR = 11 * transit; val beadX = (searchRight + tabsLeft) / 2
        val bodies = listOf(doubleArrayOf(0.0, thin / 2, max(searchRight, M.H * 0.8), M.H - thin), doubleArrayOf(tabsLeft, thin / 2, M.W - tabsLeft, M.H - thin), doubleArrayOf(beadX - beadR, M.H / 2 - beadR, beadR * 2, beadR * 2))
        c.save(); c.translate(F(bx), F(by))
        val bmp = gooBitmap(M, bodies, scale)
        fill.shader = null; fill.color = android.graphics.Color.WHITE; fill.setShadowLayer(16f, 0f, 10f, android.graphics.Color.argb(140, 0, 0, 0))
        c.drawBitmap(bmp, null, RectF(-18f, -18f, F(M.W + 18), F(M.H + 18)), fill); fill.clearShadowLayer()
        // 选中块：前沿冲、后沿拖
        val stretch = min(abs(S.iR.v - S.iL.v), 1.4); val indInset = LQ_INSET + 3.6 * stretch; val lo = min(S.iL.v, S.iR.v); val hi = max(S.iL.v, S.iR.v)
        val indL = max(M.tabsX + lo * M.tabW, tabsLeft + LQ_INSET); val indR = min(M.tabsX + (hi + 1) * M.tabW, M.W - LQ_INSET); val indA = 1 - lqC01(tL * 1.7)
        if (indA > 0.01 && indR - indL > 1) {
            val ih = M.H - indInset * 2
            fill.shader = LinearGradient(0f, F(indInset), 0f, F(indInset + ih), lqWhite(0.17 * indA), lqWhite(0.10 * indA), Shader.TileMode.CLAMP)
            c.drawRoundRect(RectF(F(indL), F(indInset), F(indR), F(indInset + ih)), F(ih / 2), F(ih / 2), fill); fill.shader = null
        }
        // 标签文字：被标签那块液体吞掉
        val la = 1 - lqC01(tL * 2.1); val indCenter = (S.iL.v + S.iR.v) / 2
        if (la > 0.01) {
            c.save(); val clip = APath().apply { addRoundRect(RectF(F(tabsLeft + 2), F(thin / 2), F(M.W - 2), F(M.H - thin / 2)), F(M.H / 2), F(M.H / 2), APath.Direction.CW) }; c.clipPath(clip)
            LqTabs.forEachIndexed { i, tb ->
                val near = 1 - min(abs(i - indCenter), 1.0); val col = lqWhite(lqMix(0.40, 0.96, near) * la); val sc = lqMix(0.97, 1.0, near)
                c.save(); c.translate(F(M.tabCenter(i) + lqC01(tL) * 26), F(M.H / 2)); c.scale(F(sc), F(sc))
                txt.textSize = 14.5f; txt.typeface = Typeface.DEFAULT_BOLD; val w = txt.measureText(tb.title) + 19.0
                icon(c, tb.icon, -w / 2 + 6.5, 0.0, col); text(c, tb.title, -w / 2 + 19, 0.5, 14.5, true, col)
                c.restore()
            }
            c.restore()
        }
        // 放大镜：原地不动，液体动的时候呼吸一下
        c.save(); c.translate(F(M.H / 2 - lqC01(sR)), F(M.H / 2)); val ms = F(1 - 0.14 * transit); c.scale(ms, ms)
        line.color = lqWhite(0.92); line.strokeWidth = 2.2f; c.drawCircle(-1.5f, -1.5f, 6f, line); line.strokeWidth = 2.4f; c.drawLine(3f, 3f, 7f, 7f, line); c.restore()
        val closeT = lqC01((tL - 0.45) / 0.55)   // 关闭钮：从液珠里凝出来
        if (closeT > 0.01) {
            c.save(); c.translate(F(M.W - M.H / 2), F(M.H / 2)); c.rotate(F((1 - tL) * -120)); val s = F(lqMix(0.4, 1.0, closeT)); c.scale(s, s)
            line.color = lqWhite(0.92 * closeT); line.strokeWidth = 2.4f; c.drawLine(-5.5f, -5.5f, 5.5f, 5.5f, line); c.drawLine(5.5f, -5.5f, -5.5f, 5.5f, line); c.restore()
        }
        val fa = lqC01(S.field.v)   // 输入框：展开后滑进来（正在输入时由上面的输入框接管文字）
        if (fa > 0.01 && !S.focused) {
            c.save(); c.translate(F(M.fieldX - 14 * (1 - fa)), 0f); c.clipRect(0f, 0f, F(M.fieldW), F(M.H))
            val blink = 0.5 + 0.5 * cos(lqNow() * PI * 2 / 1.05); val caretA = if (blink > 0.45) 1.0 else blink / 0.45
            if (S.query.isEmpty()) { rr(c, 0.0, M.H / 2 - 9.5, 2.0, 19.0, 1.0, lqRgb(accent, caretA * fa)); text(c, "搜索", 3.5, M.H / 2, 16.0, false, lqWhite(0.36 * fa)) }
            else { txt.textSize = 16f; txt.typeface = Typeface.DEFAULT; val tw = txt.measureText(S.query).toDouble(); val off = min(0.0, M.fieldW - 8 - tw); text(c, S.query, off, M.H / 2, 16.0, false, lqWhite(fa)); rr(c, off + tw + 1.5, M.H / 2 - 9.5, 2.0, 19.0, 1.0, lqRgb(accent, caretA * fa)) }
            c.restore()
        }
        val ga = lqC01(S.ghost.v)   // 演示用的手指
        if (ga > 0.01) {
            c.save(); c.translate(F(S.ghostX), F(S.ghostY)); val s = F(S.ghostScale.v); c.scale(s, s)
            fill.shader = null; fill.color = lqWhite(0.20 * ga); c.drawCircle(0f, 0f, 17f, fill); line.color = lqWhite(0.35 * ga); line.strokeWidth = 1f; c.drawCircle(0f, 0f, 16.5f, line); c.restore()
        }
        c.restore()
        return Pair(bx, by)
    }
}

/** 液态底栏：点标签切换，点搜索展开成输入框，点 × 收回 */
@Composable
fun LiquidTabBar(modifier: Modifier = Modifier, autoplay: Boolean = true) {
    val view = LocalView.current
    val S = remember { LiquidModel { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) } }
    val painter = remember { LiquidPainter() }
    var tick by remember { mutableLongStateOf(0L) }
    var text by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { while (true) withFrameNanos { tick = it; S.step() } }
    // 自动演示：依次点 相册 → 链接 → 文档 → 搜索（打几个字）→ 关闭；用户碰过要等 3.2 秒
    LaunchedEffect(autoplay) {
        if (!autoplay) return@LaunchedEffect
        suspend fun waitIdle() { while (!S.idle()) kotlinx.coroutines.delay(200) }
        suspend fun demoTap(x: Double, y: Double, action: () -> Unit) {
            waitIdle(); S.ghostX = x; S.ghostY = y; S.ghost.tween(1.0, 0.16); S.ghostScale.tween(1.0, 0.16)
            kotlinx.coroutines.delay(200); action(); S.ghost.tween(0.0, 0.42); S.ghostScale.tween(0.45, 0.42)
        }
        kotlinx.coroutines.delay(800)
        while (true) {
            val M = LqMetrics(view.width / view.resources.displayMetrics.density.toDouble())
            if (S.expanded) { demoTap(M.W - M.H / 2, M.H / 2) { S.setExpanded(false) }; kotlinx.coroutines.delay(1000) }
            for (i in listOf(1, 2, 0)) { demoTap(M.tabCenter(i), M.H / 2) { S.select(i) }; kotlinx.coroutines.delay(850) }
            demoTap(M.H / 2, M.H / 2) { S.setExpanded(true) }; kotlinx.coroutines.delay(950)
            for (ch in "液态底栏") { waitIdle(); if (!S.expanded || S.focused) break; S.query += ch; kotlinx.coroutines.delay(160) }
            kotlinx.coroutines.delay(900)
            demoTap(M.W - M.H / 2, M.H / 2) { S.setExpanded(false) }; kotlinx.coroutines.delay(1250)
        }
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val W = maxWidth.value.toDouble(); val H = maxHeight.value.toDouble()
        val M = LqMetrics(W); val bx = (W - M.W) / 2; val by = H - 34 - M.H
        val t = tick
        Canvas(Modifier.fillMaxSize().pointerInput(Unit) {
            detectTapGestures { o ->
                val hit = S.tapBar(o.x / density - bx, o.y / density - by, M)
                if (hit == "search" || hit == "field") { text = S.query; try { focus.requestFocus() } catch (_: Exception) {} }
            }
        }) {
            drawIntoCanvas { cv -> val n = cv.nativeCanvas; n.save(); n.scale(density, density); painter.draw(n, S, W, H, density.toDouble()); n.restore() }
        }
        // 正在输入：真的输入框盖在输入区上
        if (S.expanded && S.focused && t >= 0) {
            BasicTextField(
                value = text, onValueChange = { text = it; S.query = it; S.touch() },
                modifier = Modifier.offset((bx + M.fieldX).dp, by.dp).size(M.fieldW.dp, M.H.dp).wrapContentHeight().focusRequester(focus),
                textStyle = TextStyle(color = Color.White, fontSize = 16.sp), singleLine = true,
                cursorBrush = SolidColor(Color(LqTabs[S.selected].accent.let { android.graphics.Color.rgb((it[0] * 255).toInt(), (it[1] * 255).toInt(), (it[2] * 255).toInt()) })),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
            )
            LaunchedEffect(Unit) { try { focus.requestFocus() } catch (_: Exception) {} }
        }
    }
}
