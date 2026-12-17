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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// 侧边磁吸灵动条：状态机、弹簧、形状、时序和 iOS 版一致（照搬参考实现），用 android.graphics 逐帧画
private class EdgePerson(val name: String, val status: Int, val bg1: Int, val bg2: Int, val skin: Int, val hair: Int, val shirt: Int)
private fun eRgb(r: Double, g: Double, b: Double, a: Double = 1.0) = android.graphics.Color.argb((a.coerceIn(0.0, 1.0) * 255).roundToInt(), (r * 255).roundToInt(), (g * 255).roundToInt(), (b * 255).roundToInt())
private val EdgePeople = listOf(
    EdgePerson("陈晨", 0, eRgb(0.99, 0.78, 0.45), eRgb(0.96, 0.45, 0.35), eRgb(0.98, 0.84, 0.72), eRgb(0.16, 0.12, 0.12), eRgb(0.2, 0.25, 0.4)),
    EdgePerson("金素妍", 0, eRgb(0.98, 0.62, 0.75), eRgb(0.72, 0.36, 0.86), eRgb(0.99, 0.88, 0.80), eRgb(0.35, 0.16, 0.12), eRgb(1.0, 1.0, 1.0)),
    EdgePerson("马骁", 1, eRgb(0.45, 0.86, 0.80), eRgb(0.16, 0.55, 0.75), eRgb(0.80, 0.60, 0.46), eRgb(0.10, 0.08, 0.08), eRgb(0.95, 0.95, 0.9)),
    EdgePerson("王艾玛", 0, eRgb(1.0, 0.86, 0.5), eRgb(0.98, 0.6, 0.3), eRgb(0.99, 0.86, 0.76), eRgb(0.85, 0.6, 0.25), eRgb(0.85, 0.25, 0.35)),
    EdgePerson("李杰", 0, eRgb(0.62, 0.70, 1.0), eRgb(0.36, 0.36, 0.9), eRgb(0.93, 0.76, 0.62), eRgb(0.2, 0.14, 0.1), eRgb(0.12, 0.14, 0.2)),
    EdgePerson("欧丽薇", 2, eRgb(0.75, 0.92, 0.55), eRgb(0.25, 0.7, 0.45), eRgb(0.72, 0.52, 0.4), eRgb(0.12, 0.08, 0.07), eRgb(1.0, 0.9, 0.6)),
    EdgePerson("朴大卫", 0, eRgb(0.7, 0.75, 0.82), eRgb(0.36, 0.42, 0.52), eRgb(0.97, 0.82, 0.7), eRgb(0.25, 0.2, 0.18), eRgb(0.25, 0.5, 0.9)),
    EdgePerson("苏菲", 1, eRgb(1.0, 0.7, 0.62), eRgb(0.9, 0.32, 0.5), eRgb(1.0, 0.9, 0.84), eRgb(0.7, 0.3, 0.16), eRgb(0.3, 0.2, 0.45)),
)
private val EdgeStatus = listOf("在线", "离开", "离线")
private val EdgeStatusDot = listOf(eRgb(0.3, 0.85, 0.45), eRgb(1.0, 0.75, 0.25), eRgb(0.56, 0.56, 0.58))
private const val E_N = 5; private const val E_SPACING = 52.0; private const val E_AVATAR_R = 19.0; private const val E_DEPTH = 66.0
private const val E_PERIOD = 5.5; private const val E_LEAD = 1.0; private const val E_TOP = 66.0
private const val E_ROW_H = 58.0; private const val E_ROW_GAP = 10.0; private const val E_PAD_X = 26.0
private fun eClamp(v: Double, a: Double, b: Double) = min(max(v, a), b)
private fun eLerp(a: Double, b: Double, t: Double) = a + (b - a) * t
private fun eSmooth(t: Double): Double { val x = eClamp(t, 0.0, 1.0); return x * x * (3 - 2 * x) }

private class ESpring(val k: Double, val c: Double) { var x = 0.0; var v = 0.0; var target = 0.0 }
private class EGeo(val depth: Double, val halfH: Double, val bulge: Double, val fy: Double, val centerY: Double)
private class EAvatar(val cx: Double, val cy: Double, val scale: Double, val opacity: Double, val ring: Double)

// 贴边灵动条的轮廓：贴边处一段凹圆角融入屏幕边缘，再接一段凸圆角转入平直条身；手指附近鼓出
private fun eBase(g: EGeo, e: Double): Double {
    if (e <= 0 || g.depth <= 0) return 0.0
    val rc = min(g.depth * 0.4, 26.0); val rv = min(g.depth * 0.6, 40.0)
    if (e < rc) return rc - sqrt(rc * rc - e * e)
    if (e < rc + rv) { val q = rv - (e - rc); return g.depth - rv + sqrt(max(0.0, rv * rv - q * q)) }
    return g.depth
}
private fun eProfile(g: EGeo, y: Double): Double {
    val b = eBase(g, g.halfH - abs(y - g.centerY)); if (b <= 0) return 0.0
    val dy = y - g.fy
    return b + g.bulge * exp(-dy * dy / (2 * 50 * 50)) * (b / max(g.depth, 1.0))
}

private class EdgeModel(val haptic: (String) -> Unit) {
    var W = 390.0; var H = 760.0
    val btn = ESpring(260.0, 21.0); val isl = ESpring(290.0, 17.0); val mag = ESpring(320.0, 26.0); val sheet = ESpring(170.0, 22.0)
    val alert = ESpring(380.0, 26.0); val fAlpha = ESpring(500.0, 42.0); val fPress = ESpring(600.0, 36.0); val selGlow = ESpring(300.0, 30.0)
    private val springs = listOf(btn, isl, mag, sheet, alert, fAlpha, fPress, selGlow)
    var fingerX = 0.0; var fingerY = 0.0; var fy = 0.0; var fx = 0.0; var centerY = 0.0; var sel = 2
    val ripples = ArrayList<Triple<Double, Double, Double>>()   // x, y, 时间
    var clock = 0.0; private var wasPressed = false
    private var interactive = false; private var touching = false; private var lastTouch = 0.0; private var alertAt: Double? = null
    private var startX = 0.0; private var startY = 0.0; private var grabbed = false; private var last: Double? = null; private var autoStart = 0.0

    fun defaultCenterY() = H * 0.56
    fun buttonCenterY() = E_TOP + 44 + 20 + 16 + 174 + 22
    fun alertCenterY() = H * 0.5
    fun okCenterY() = alertCenterY() + 78 - 16 - 20
    fun rowMidY(i: Int) = E_TOP + 62 + i * (E_ROW_H + E_ROW_GAP) + E_ROW_H / 2
    fun addRipple(x: Double, y: Double) = ripples.add(Triple(x, y, clock))
    fun avatarBaseY(i: Int) = centerY + (i - (E_N - 1) / 2.0) * E_SPACING
    fun nearest(y: Double) = ((y - centerY) / E_SPACING + (E_N - 1) / 2.0).roundToInt().coerceIn(0, E_N - 1)
    fun sheetE() = max(0.0, sheet.x)
    fun magV() = eClamp(mag.x, 0.0, 1.2)
    fun geo(): EGeo {
        val sE = sheetE(); val pull = eClamp((W - 33 - fx) * 0.55, 0.0, 36.0)
        return EGeo(max(0.0, isl.x) * E_DEPTH + eSmooth(sE) * (W + 30) + max(0.0, sheet.x - 1) * 60,
            150 + 34 * eClamp(isl.x, 0.0, 1.3) + 10 * mag.x + sE * H * 1.7,
            max(0.0, mag.x) * (8 + pull) * max(0.0, 1 - sE * 1.5), fy, centerY)
    }
    fun rowAlpha(i: Int) = eSmooth((sheetE() - 0.42 - i * 0.035) / 0.38)
    // 每个头像这一帧在哪、多大：在条上时被手指磁吸放大，展开成名单时沿弧线飞到列表里
    fun avatar(i: Int, g: EGeo): EAvatar {
        val sS = eSmooth(sheetE()); val tx = E_PAD_X + 32; val ty = rowMidY(i)
        if (i >= E_N) { val a = rowAlpha(i); return EAvatar(tx + (1 - a) * 46, ty, 1.0, a, 0.0) }
        val m = magV(); val by = avatarBaseY(i); val dy = by - fy; val gg = exp(-dy * dy / (2 * 36 * 36))
        val push = m * 15 * (dy / E_SPACING) * exp(-dy * dy / (2 * 80 * 80)); val iy = by + push
        val prof = min(eProfile(g, iy), 130.0); val ix = W - prof + 33 + m * gg * 4
        val appear = eSmooth((isl.x - 0.2 - abs(i - 2) * 0.08) / 0.5); val vis = max(appear, sS)
        val fly = eSmooth((sheetE() - 0.05) / 0.85); val arc = sin(fly * PI) * -24 * (if (i == sel) 1.6 else 1.0)
        val scale = eLerp((1 + 0.42 * m * gg) * (0.4 + 0.6 * vis), 1.0, fly); val focus = maxOf(gg * m, 1 - m * 0.55, fly)
        return EAvatar(eLerp(ix, tx, fly), eLerp(iy, ty, fly) + arc, scale, eClamp(vis * (0.45 + 0.55 * focus), 0.0, 1.0), eClamp(m * gg * (1 - fly * 2), 0.0, 1.0))
    }
    // 自动演示时手指的路线（关键帧之间 smoothstep）
    private fun scriptFinger(t: Double): Pair<Double, Double> {
        val bx = W / 2; val by = buttonCenterY(); val ix = W - 33; val ok = okCenterY()
        fun I(i: Double, dx: Double) = Pair(ix + dx, defaultCenterY() + (i - 2) * E_SPACING)
        val P = Pair(W * 0.74, H * 0.74)
        val keys = listOf(0.0 to Pair(bx + 56, by + 120), 0.36 to Pair(bx + 8, by + 3), 0.56 to Pair(bx + 8, by + 3), 1.05 to I(0.0, -2.0), 1.2 to I(0.0, -2.0),
            1.7 to I(2.0, -14.0), 2.1 to I(4.0, -30.0), 2.55 to I(1.0, -40.0), 2.95 to I(3.0, -12.0), 3.12 to I(3.0, -12.0), 3.13 to P, 3.8 to P,
            4.2 to Pair(W / 2 + 6, ok + 3), 4.6 to Pair(W / 2 + 6, ok + 3), 5.5 to Pair(W / 2 + 40, ok + 90))
        for (i in 0 until keys.size - 1) {
            val (t0, p0) = keys[i]; val (t1, p1) = keys[i + 1]
            if (t in t0..t1) { val u = eSmooth((t - t0) / max(t1 - t0, 1e-4)); return Pair(eLerp(p0.first, p1.first, u), eLerp(p0.second, p1.second, u)) }
        }
        return keys.last().second
    }
    fun step(now: Double, w: Double, h: Double) {
        W = w; H = h
        if (centerY == 0.0) { centerY = defaultCenterY(); fy = centerY; fx = W }
        val l = last ?: run { last = now; autoStart = now; return }
        var dt = now - l; last = now
        if (dt <= 0) return
        dt = min(dt, 1.0 / 20); clock += dt
        if (interactive) {
            alertAt?.let { if (clock >= it && sheet.target > 0.5) { alert.target = 1.0; alertAt = null } }
            if (!touching) {
                val idle = clock - lastTouch
                if (idle > 4.0) { alert.target = 0.0; sheet.target = 0.0; isl.target = 0.0; btn.target = 0.0; mag.target = 0.0 }
                if (idle > 5.0) { interactive = false; autoStart = now - E_LEAD; centerY = defaultCenterY() }
            }
            fAlpha.target = if (touching) 1.0 else 0.0; fPress.target = if (touching) 1.0 else 0.0
        }
        if (!interactive) {
            val el = now - autoStart - E_LEAD; val t = if (el < 0) 0.0 else el % E_PERIOD
            val open = t >= 0.46 && t < 4.5
            btn.target = if (open) 1.0 else 0.0; isl.target = if (open) 1.0 else 0.0
            val dragging = t >= 1.05 && t < 3.0
            mag.target = if (dragging) 1.0 else 0.0
            sheet.target = if (t >= 3.0 && t < 4.5) 1.0 else 0.0
            alert.target = if (t >= 3.5 && t < 4.4) 1.0 else 0.0
            val f = scriptFinger(t); fingerX = f.first; fingerY = f.second
            if (t < 3.0) { fy = fingerY; fx = fingerX }
            if (dragging) sel = nearest(fy)
            fAlpha.target = if ((t >= 0.06 && t < 3.06) || (t >= 3.82 && t < 4.62)) 1.0 else 0.0
            val pressed = (t >= 0.38 && t < 0.52) || dragging || (t >= 4.25 && t < 4.4)
            fPress.target = if (pressed) 1.0 else 0.0
            if (pressed && !wasPressed) addRipple(fingerX, fingerY)
            if (!pressed && wasPressed && t >= 3.0 && t < 3.1) addRipple(fingerX, fingerY)
            wasPressed = pressed
        }
        selGlow.target = sheet.target
        val n = max(1, ceil(dt * 240).toInt()); val hh = dt / n
        repeat(n) { for (s in springs) { val a = -s.k * (s.x - s.target) - s.c * s.v; s.v += a * hh; s.x += s.v * hh } }
        ripples.removeAll { clock - it.third > 0.6 }
    }
    // —— 触摸：从右边缘按住拉出灵动条、上下滑选人；松手展开名单；点按钮开 / 关；深色页任意点收回 ——
    fun touchStart(x: Double, y: Double) {
        interactive = true; touching = true; startX = x; startY = y; grabbed = false; addRipple(x, y)
        if (sheet.target < 0.5) {
            val islandOpen = isl.target > 0.5; val nearIsland = islandOpen && x > W - 120 && abs(y - centerY) < 190
            if ((!islandOpen && x > W - 60) || nearIsland) {
                if (!islandOpen && isl.x < 0.15) centerY = eClamp(y, 230.0, H - 230)
                isl.target = 1.0; btn.target = 1.0; mag.target = 1.0; grabbed = true; haptic("grab")
            }
        }
        touchMove(x, y)
    }
    fun touchMove(x: Double, y: Double) {
        lastTouch = clock; fingerX = x; fingerY = y
        if (grabbed) { fy = y; fx = x; val n = nearest(y); if (n != sel) { sel = n; haptic("select") } }
    }
    fun touchEnd(x: Double, y: Double) {
        touching = false; lastTouch = clock
        if (sheet.target > 0.5) { alert.target = 0.0; sheet.target = 0.0; isl.target = 0.0; btn.target = 0.0; alertAt = null }
        else if (grabbed) { mag.target = 0.0; if (x > W - 150) { sheet.target = 1.0; alertAt = clock + 0.6; haptic("open"); addRipple(x, y) } }
        else {
            val moved = hypot(x - startX, y - startY)
            if (moved < 14 && abs(y - buttonCenterY()) < 30 && abs(x - W / 2) < W / 2 - 30) {
                val open = isl.target > 0.5
                if (!open) { centerY = defaultCenterY(); fy = centerY; fx = W }
                isl.target = if (open) 0.0 else 1.0; btn.target = if (open) 0.0 else 1.0; haptic("button")
            } else if (moved < 14 && isl.target > 0.5) { isl.target = 0.0; btn.target = 0.0 }
        }
        grabbed = false
    }
}

private class EdgePainter {
    val fill = APaint(APaint.ANTI_ALIAS_FLAG).apply { style = APaint.Style.FILL }
    val line = APaint(APaint.ANTI_ALIAS_FLAG).apply { style = APaint.Style.STROKE; strokeCap = APaint.Cap.ROUND; strokeJoin = APaint.Join.ROUND }
    val txt = APaint(APaint.ANTI_ALIAS_FLAG)
    val p = APath()
    fun F(v: Double) = v.toFloat()
    fun rr(c: ACanvas, x: Double, y: Double, w: Double, h: Double, r: Double, color: Int) { fill.shader = null; fill.color = color; val rr = min(r, min(w, h) / 2); c.drawRoundRect(RectF(F(x), F(y), F(x + w), F(y + h)), F(rr), F(rr), fill) }
    fun circle(c: ACanvas, x: Double, y: Double, r: Double, color: Int) { fill.shader = null; fill.color = color; c.drawCircle(F(x), F(y), F(max(0.0, r)), fill) }
    fun ring(c: ACanvas, x: Double, y: Double, r: Double, color: Int, w: Double) { line.color = color; line.strokeWidth = F(w); c.drawCircle(F(x), F(y), F(r), line) }
    fun text(c: ACanvas, s: String, x: Double, y: Double, size: Double, bold: Boolean, color: Int, align: APaint.Align = APaint.Align.LEFT) {
        txt.textSize = F(size); txt.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT; txt.color = color; txt.textAlign = align
        val fm = txt.fontMetrics; c.drawText(s, F(x), F(y - (fm.ascent + fm.descent) / 2), txt)
    }
    // 纯图形画的小头像
    fun avatar(c: ACanvas, ps: EdgePerson, cx: Double, cy: Double, d: Double, alpha: Double = 1.0) {
        val r = d / 2; val a = (alpha.coerceIn(0.0, 1.0) * 255).roundToInt()
        c.saveLayerAlpha(F(cx - r), F(cy - r), F(cx + r), F(cy + r), a)
        val clip = APath().apply { addCircle(F(cx), F(cy), F(r), APath.Direction.CW) }; c.clipPath(clip)
        fill.shader = LinearGradient(F(cx - r), F(cy - r), F(cx + r), F(cy + r), ps.bg1, ps.bg2, Shader.TileMode.CLAMP); c.drawRect(F(cx - r), F(cy - r), F(cx + r), F(cy + r), fill); fill.shader = null
        fill.color = ps.shirt; c.drawOval(RectF(F(cx - r * 0.78), F(cy + r * 1.17 - r * 0.75), F(cx + r * 0.78), F(cy + r * 1.17 + r * 0.75)), fill)
        rr(c, cx - r * 0.17, cy + r * 0.1, r * 0.34, r * 0.5, r * 0.12, ps.skin)
        fill.color = ps.hair; c.drawOval(RectF(F(cx - r * 0.47), F(cy - r * 0.66), F(cx + r * 0.47), F(cy + r * 0.26)), fill)
        fill.color = ps.skin; c.drawOval(RectF(F(cx - r * 0.36), F(cy - r * 0.44), F(cx + r * 0.36), F(cy + r * 0.38)), fill)
        p.reset(); p.arcTo(RectF(F(cx - r * 0.42), F(cy - r * 0.6), F(cx + r * 0.42), F(cy + r * 0.24)), 180f, 180f, true)
        p.quadTo(F(cx - r * 0.05), F(cy - r * 0.42), F(cx - r * 0.42), F(cy - r * 0.18)); p.close(); fill.color = ps.hair; c.drawPath(p, fill)
        fill.shader = LinearGradient(F(cx), F(cy - r), F(cx), F(cy), eRgb(1.0, 1.0, 1.0, 0.2), eRgb(1.0, 1.0, 1.0, 0.0), Shader.TileMode.CLAMP); c.drawRect(F(cx - r), F(cy - r), F(cx + r), F(cy + r), fill); fill.shader = null
        c.restore()
    }

    // 项目页（按钮会变形成红色关闭键）
    fun projects(c: ACanvas, W: Double, btn: Double, press: Double) {
        fill.shader = LinearGradient(0f, 0f, 0f, 760f, eRgb(0.27, 0.53, 0.97), eRgb(0.2, 0.44, 0.93), Shader.TileMode.CLAMP); c.drawRect(0f, 0f, F(W), 2000f, fill); fill.shader = null
        val L = 20.0; val inner = W - 40 - 32; val b = eClamp(btn, 0.0, 1.0); val blue = eRgb(0.235, 0.49, 0.95); val green = eRgb(0.25, 0.86, 0.45); val white = android.graphics.Color.WHITE
        text(c, "项目", L, E_TOP + 22, 30.0, true, white)
        avatar(c, EdgePeople[5], W - L - 19, E_TOP + 22, 38.0); ring(c, W - L - 19, E_TOP + 22, 19.0, eRgb(1.0, 1.0, 1.0, 0.7), 1.5)
        val cy0 = E_TOP + 64; rr(c, L, cy0, W - 40, 250.0, 22.0, eRgb(1.0, 1.0, 1.0, 0.13))
        val x0 = L + 16; var y = cy0 + 16
        rr(c, x0, y, 44.0, 44.0, 12.0, eRgb(1.0, 1.0, 1.0, 0.18))
        c.save(); c.translate(F(x0 + 22), F(y + 22)); c.rotate(-28.6f); p.reset(); p.moveTo(-8f, 1f); p.lineTo(9f, -7f); p.lineTo(3f, 9f); p.lineTo(0f, 3f); p.close(); fill.color = white; c.drawPath(p, fill); c.restore()
        text(c, "App 改版", x0 + 56, y + 12, 18.0, true, white); text(c, "进行中 · 已完成 68%", x0 + 56, y + 34, 13.0, false, eRgb(1.0, 1.0, 1.0, 0.7))
        y += 56; rr(c, x0, y, inner, 4.0, 2.0, eRgb(1.0, 1.0, 1.0, 0.2)); rr(c, x0, y, inner * 0.68, 4.0, 2.0, green)
        y += 18; text(c, "重新设计界面，让用户更愿意用，", x0, y + 9, 14.0, false, eRgb(1.0, 1.0, 1.0, 0.82)); text(c, "看起来也更新鲜。", x0, y + 29, 14.0, false, eRgb(1.0, 1.0, 1.0, 0.82))
        y += 54; text(c, "成员", x0, y + 15, 13.0, false, eRgb(1.0, 1.0, 1.0, 0.7))
        for (i in 0 until 4) {
            val ax = x0 + inner - 120 + 27 + i * 21 + 15
            if (i < 3) avatar(c, EdgePeople[i], ax, y + 15, 30.0) else { circle(c, ax, y + 15, 15.0, eRgb(1.0, 1.0, 1.0, 0.25)); text(c, "+3", ax, y + 15, 11.0, true, white, APaint.Align.CENTER) }
            ring(c, ax, y + 15, 15.0, blue, 2.0)
        }
        y += 46
        // 会变形的按钮：白色长条 → 红色小圆 ×
        c.save(); c.translate(F(x0 + inner / 2), F(y + 22)); c.scale(F(1 - 0.05 * press), F(1 - 0.05 * press))
        val bw = max(44.0, eLerp(inner, 66.0, btn))
        fill.setShadowLayer(10f, 0f, 5f, eRgb(0.6, 0.05, 0.15, 0.35 * b)); rr(c, -bw / 2, -22.0, bw, 44.0, 22.0, eRgb(eLerp(1.0, 0.93, b), eLerp(1.0, 0.2, b), eLerp(1.0, 0.27, b))); fill.clearShadowLayer()
        val la = 1 - eSmooth(b * 2.2)
        if (la > 0.01) {
            c.saveLayerAlpha(null, (la * 255).roundToInt()); c.scale(F(1 - 0.25 * b), F(1 - 0.25 * b))
            txt.textSize = 15f; txt.typeface = Typeface.DEFAULT_BOLD; val tw = txt.measureText("邀请协作者"); val sx = -(tw + 19) / 2.0
            line.color = blue; line.strokeWidth = 2.2f; c.drawLine(F(sx + 1), 0f, F(sx + 12), 0f, line); c.drawLine(F(sx + 6.5), -5.5f, F(sx + 6.5), 5.5f, line)
            text(c, "邀请协作者", sx + 19, 0.0, 15.0, true, blue); c.restore()
        }
        val xa = eSmooth((b - 0.4) / 0.5)
        if (xa > 0.01) {
            c.saveLayerAlpha(null, (xa * 255).roundToInt()); c.rotate(F(-90 * (1 - btn))); c.scale(F(0.5 + 0.5 * btn), F(0.5 + 0.5 * btn))
            line.color = white; line.strokeWidth = 2.8f; c.drawLine(-6f, -6f, 6f, 6f, line); c.drawLine(6f, -6f, -6f, 6f, line); c.restore()
        }
        c.restore()
        y = cy0 + 250 + 18; rr(c, L, y, W - 40, 150.0, 22.0, eRgb(1.0, 1.0, 1.0, 0.13))
        text(c, "最近动态", x0, y + 27, 17.0, true, white)
        listOf("金素妍更新了设计说明" to "2 小时前", "马骁完成了代码检查" to "5 小时前", "王艾玛分享了 4 张新稿" to "1 天前").forEachIndexed { i, (t, tm) ->
            val yy = y + 62 + i * 32; circle(c, x0 + 3.5, yy, 3.5, green)
            text(c, t, x0 + 17, yy, 14.0, false, eRgb(1.0, 1.0, 1.0, 0.9)); text(c, tm, W - L - 16, yy, 12.0, false, eRgb(1.0, 1.0, 1.0, 0.55), APaint.Align.RIGHT)
        }
        y += 150 + 18; val cw = (W - 40 - 12) / 2
        listOf(Triple("12", "待办任务", 0), Triple("4", "本周到期", 1)).forEachIndexed { i, (n, lb, k) ->
            val x = L + i * (cw + 12); rr(c, x, y, cw, 107.0, 22.0, eRgb(1.0, 1.0, 1.0, 0.13))
            val ix = x + 16; val iy = y + 16; line.color = eRgb(1.0, 1.0, 1.0, 0.8)
            if (k == 0) { line.strokeWidth = 2f; for (j in 0 until 3) { c.drawLine(F(ix + 7), F(iy + 3 + j * 5.5), F(ix + 16), F(iy + 3 + j * 5.5), line); c.drawLine(F(ix), F(iy + 3 + j * 5.5), F(ix + 2.5), F(iy + 3 + j * 5.5), line) } }
            else { line.strokeWidth = 1.8f; c.drawRoundRect(RectF(F(ix), F(iy), F(ix + 16), F(iy + 15)), 3.5f, 3.5f, line); c.drawLine(F(ix), F(iy + 5), F(ix + 16), F(iy + 5), line) }
            text(c, n, x + 16, y + 56, 26.0, true, white); text(c, lb, x + 16, y + 86, 12.0, false, eRgb(1.0, 1.0, 1.0, 0.65))
        }
    }

    fun islandPath(g: EGeo, W: Double, H: Double): APath? {
        if (g.depth <= 0.3) return null
        val y0 = max(-20.0, g.centerY - g.halfH); val y1 = min(H + 20, g.centerY + g.halfH); if (y1 <= y0) return null
        val path = APath(); path.moveTo(F(W + 6), F(y0)); var y = y0
        while (y < y1) { path.lineTo(F(W - eProfile(g, y)), F(y)); y += 1.0 }
        path.lineTo(F(W - eProfile(g, y1)), F(y1)); path.lineTo(F(W + 6), F(y1)); path.close()
        return path
    }

    /** 画一整帧（W、H 是设计尺寸：手机屏宽 × 760） */
    fun draw(c: ACanvas, M: EdgeModel, W: Double, H: Double) {
        val g = M.geo(); val sE = M.sheetE(); val sS = eSmooth(sE); val white = android.graphics.Color.WHITE
        val pressBtn = if (M.fPress.x > 0.5 && abs(M.fingerY - M.buttonCenterY()) < 30 && M.fingerX < W - 110 && sE < 0.3) 1.0 else 0.0
        projects(c, W, M.btn.x, pressBtn)
        val ga = eClamp(1 - M.isl.x * 3, 0.0, 1.0) * (1 - eSmooth(sE * 4))   // 边缘待机小把手
        if (ga > 0.01) rr(c, W - 8, M.defaultCenterY() - 23, 5.0, 46.0, 2.5, eRgb(1.0, 1.0, 1.0, 0.55 * ga))
        val path = islandPath(g, W, H)
        if (path != null) {
            fill.shader = null; fill.color = android.graphics.Color.BLACK
            fill.setShadowLayer(16f, -6f, 8f, eRgb(0.02, 0.06, 0.28, 0.5 * eClamp(g.depth / 40, 0.0, 1.0) * (1 - sS))); c.drawPath(path, fill); fill.clearShadowLayer()
            if (1 - sS > 0.01) {
                line.shader = LinearGradient(0f, F(g.centerY - g.halfH), 0f, F(g.centerY + g.halfH),
                    intArrayOf(eRgb(1.0, 1.0, 1.0, 0.0), eRgb(1.0, 1.0, 1.0, 0.34), eRgb(0.55, 0.72, 1.0, 0.3), eRgb(1.0, 1.0, 1.0, 0.0)), floatArrayOf(0f, 1f / 3, 2f / 3, 1f), Shader.TileMode.CLAMP)
                line.strokeWidth = 1.2f; line.alpha = ((1 - sS) * 255).roundToInt(); c.drawPath(path, line); line.shader = null; line.alpha = 255
            }
            // 名单和头像只露在条体里面
            c.save(); c.clipPath(path)
            if (sE > 0.02) {
                val ta = eSmooth((sE - 0.5) / 0.4); val glow = eClamp(M.selGlow.x, 0.0, 1.0); val accent = eRgb(0.35, 0.62, 1.0)
                if (ta > 0.01) text(c, "邀请协作者", E_PAD_X + 2 + (1 - ta) * 30, E_TOP + 22, 26.0, true, eRgb(1.0, 1.0, 1.0, ta))
                EdgePeople.forEachIndexed { i, ps ->
                    val a = M.rowAlpha(i); if (a <= 0.005) return@forEachIndexed
                    val isSel = i == M.sel; val x = 26 + (1 - a) * 46; val y = M.rowMidY(i); val w = W - 52
                    c.saveLayerAlpha(null, (a * 255).roundToInt())
                    rr(c, x, y - 29, w, 58.0, 18.0, eRgb(1.0, 1.0, 1.0, if (isSel) 0.085 + 0.075 * glow else 0.085))
                    if (isSel && glow > 0.01) { line.color = eRgb(0.35, 0.62, 1.0, 0.9 * glow); line.strokeWidth = 1.6f; c.drawRoundRect(RectF(F(x), F(y - 29), F(x + w), F(y + 29)), 18f, 18f, line) }
                    text(c, ps.name, x + 62, y - 9, 16.0, true, white)
                    circle(c, x + 65.5, y + 11, 3.5, EdgeStatusDot[ps.status]); text(c, EdgeStatus[ps.status], x + 74, y + 11, 12.0, false, eRgb(1.0, 1.0, 1.0, 0.55))
                    val ox = x + w - 26; val ca = if (isSel) 1 - glow else 1.0
                    if (ca > 0.01) { line.color = eRgb(1.0, 1.0, 1.0, 0.25 * ca); line.strokeWidth = 2.2f; p.reset(); p.moveTo(F(ox - 2.5), F(y - 5.5)); p.lineTo(F(ox + 3), F(y)); p.lineTo(F(ox - 2.5), F(y + 5.5)); c.drawPath(p, line) }
                    if (isSel && glow > 0.01) { circle(c, ox, y, 10.0, eRgb(0.35, 0.62, 1.0, glow)); line.color = android.graphics.Color.BLACK; line.strokeWidth = 2.2f; p.reset(); p.moveTo(F(ox - 4.5), F(y)); p.lineTo(F(ox - 1.2), F(y + 3.4)); p.lineTo(F(ox + 4.6), F(y - 3.6)); c.drawPath(p, line) }
                    c.restore()
                }
            }
            EdgePeople.forEachIndexed { i, ps ->
                val st = M.avatar(i, g); if (st.opacity <= 0.005 && st.ring <= 0.005) return@forEachIndexed
                if (st.ring > 0.01) ring(c, st.cx, st.cy, (E_AVATAR_R * 2 + 6) / 2 * st.scale - 0.7, eRgb(1.0, 1.0, 1.0, st.ring * 0.95), 1.4 * st.scale)
                avatar(c, ps, st.cx, st.cy, E_AVATAR_R * 2 * st.scale, st.opacity)
            }
            c.restore()
        }
        val la = eClamp(M.magV(), 0.0, 1.0) * (1 - eSmooth(sE * 3))   // 选中的名字气泡
        if (la > 0.01) {
            val st = M.avatar(M.sel, g); val r = E_AVATAR_R * st.scale; val edge = W - eProfile(g, st.cy); val right = min(edge, st.cx - r) - 12 + (1 - la) * 16
            txt.textSize = 14f; txt.typeface = Typeface.DEFAULT_BOLD; val w = txt.measureText(EdgePeople[M.sel].name) + 26.0
            c.saveLayerAlpha(null, (la * 255).roundToInt())
            fill.setShadowLayer(8f, 0f, 5f, eRgb(0.02, 0.06, 0.3, 0.35)); rr(c, right - w, st.cy - 17, w, 34.0, 17.0, android.graphics.Color.BLACK); fill.clearShadowLayer()
            text(c, EdgePeople[M.sel].name, right - w / 2, st.cy, 14.0, true, white, APaint.Align.CENTER)
            c.restore()
        }
        val al = M.alert.x; val a = eClamp(al, 0.0, 1.0)   // 确认弹窗
        if (al > 0.01) {
            fill.color = eRgb(0.0, 0.0, 0.0, 0.55 * a); c.drawRect(0f, 0f, F(W), F(H), fill)
            val okP = eClamp(M.fPress.x, 0.0, 1.0) * (if (abs(M.fingerY - M.okCenterY()) < 30) 1.0 else 0.0); val ps = EdgePeople[M.sel]
            c.saveLayerAlpha(null, (eSmooth(a * 1.4) * 255).roundToInt()); c.translate(F(W / 2), F(M.alertCenterY())); val sc = F(0.82 + 0.18 * al); c.scale(sc, sc)
            fill.shader = LinearGradient(0f, -78f, 0f, 78f, eRgb(0.2, 0.2, 0.2), eRgb(0.13, 0.13, 0.13), Shader.TileMode.CLAMP); c.drawRoundRect(RectF(-135f, -78f, 135f, 78f), 26f, 26f, fill); fill.shader = null
            line.color = eRgb(1.0, 1.0, 1.0, 0.12); line.strokeWidth = 1f; c.drawRoundRect(RectF(-135f, -78f, 135f, 78f), 26f, 26f, line)
            avatar(c, ps, -97.0, -38.0, 38.0)
            text(c, ps.name, -67.0, -47.0, 17.0, true, white); text(c, "邀请已发送", -67.0, -26.0, 13.0, false, eRgb(1.0, 1.0, 1.0, 0.55))
            c.save(); c.translate(0f, 42f); c.scale(F(1 - 0.04 * okP), F(1 - 0.04 * okP)); rr(c, -119.0, -20.0, 238.0, 40.0, 20.0, eRgb(0.25, 0.52, 0.98, 1 - 0.3 * okP)); text(c, "好的", 0.0, 0.0, 16.0, true, white, APaint.Align.CENTER); c.restore()
            c.restore()
        }
        for ((rx, ry, rt) in M.ripples) {   // 点击涟漪
            val u = eClamp((M.clock - rt) / 0.55, 0.0, 1.0); ring(c, rx, ry, 16 + 34 * (1 - (1 - u).pow(3)), eRgb(1.0, 1.0, 1.0, (1 - u) * 0.5), 2.0)
        }
        val fa = eClamp(M.fAlpha.x, 0.0, 1.0)   // 演示用的手指
        if (fa > 0.01) {
            val pr = eClamp(M.fPress.x, -0.2, 1.2); val r = 23 - 5 * pr; val fx = M.fingerX; val fy = M.fingerY
            c.saveLayerAlpha(null, (fa * 255).roundToInt())
            fill.shader = RadialGradient(F(fx - r * 0.2), F(fy - r * 0.24), F(r * 1.2), eRgb(0.95, 0.95, 0.95, 0.62 + 0.2 * pr), eRgb(0.72, 0.72, 0.72, 0.5 + 0.2 * pr), Shader.TileMode.CLAMP)
            fill.setShadowLayer(6f, 0f, 4f, eRgb(0.0, 0.0, 0.0, 0.25)); c.drawCircle(F(fx), F(fy), F(r), fill); fill.clearShadowLayer(); fill.shader = null
            ring(c, fx, fy, r - 0.6, eRgb(1.0, 1.0, 1.0, 0.75), 1.2)
            c.restore()
        }
    }
}

/** 侧边磁吸灵动条：点「邀请协作者」或从右边缘按住拉出；上下滑选人，松手展开名单 */
@Composable
fun EdgeIslandInvite(modifier: Modifier = Modifier) {
    val view = LocalView.current
    val model = remember { EdgeModel { k -> view.performHapticFeedback(if (k == "select") HapticFeedbackConstants.CLOCK_TICK else HapticFeedbackConstants.CONTEXT_CLICK) } }
    val painter = remember { EdgePainter() }
    var tick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { while (true) withFrameNanos { tick = it } }

    BoxWithConstraints(modifier.fillMaxSize().background(Color(0xFF3A7FF2))) {
        val W = maxWidth.value.toDouble(); val H = maxHeight.value.toDouble()
        val t = tick
        Canvas(
            Modifier.fillMaxSize().pointerInput(Unit) {
                awaitEachGesture {
                    val d = awaitFirstDown(); model.touchStart(d.position.x / density.toDouble(), d.position.y / density.toDouble())
                    var last = d.position
                    while (true) { val ch = awaitPointerEvent().changes.first(); last = ch.position; ch.consume(); if (!ch.pressed) break; model.touchMove(last.x / density.toDouble(), last.y / density.toDouble()) }
                    model.touchEnd(last.x / density.toDouble(), last.y / density.toDouble())
                }
            }
        ) {
            model.step(t / 1e9, W, H)
            drawIntoCanvas { cv -> val n = cv.nativeCanvas; n.save(); n.scale(density, density); painter.draw(n, model, W, H); n.restore() }
        }
    }
}
