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

import android.graphics.Camera as ACamera
import android.graphics.Canvas as ACanvas
import android.graphics.Matrix as AMatrix
import android.graphics.Paint as APaint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// 色块卡片滑切 + 数字键盘抽屉：弹簧、布局、时间线和 iOS 版一致（照搬参考实现），用 android.graphics 逐帧画；坐标单位是 dp
private const val PL_LOOP = 5.5
private class PlCard(val r: Double, val g: Double, val b: Double, val num: String, val bal: String)
private val PL_CARDS = listOf(PlCard(0.933, 0.510, 0.220, "8279", "¥2750.32"), PlCard(0.376, 0.863, 0.784, "4108", "¥4279.91"),
    PlCard(0.365, 0.498, 0.518, "5949", "¥1845.63"), PlCard(0.655, 0.520, 0.600, "3360", "¥962.47"))
private fun plC01(x: Double) = x.coerceIn(0.0, 1.0)
private fun plLerp(a: Double, b: Double, t: Double) = a + (b - a) * t
private fun plSmooth(a: Double, b: Double, x: Double): Double { val t = plC01((x - a) / (b - a)); return t * t * (3 - 2 * t) }
private fun plRGB(r: Double, g: Double, b: Double, a: Double = 1.0) = android.graphics.Color.argb((plC01(a) * 255).roundToInt(), (r * 255).roundToInt(), (g * 255).roundToInt(), (b * 255).roundToInt())

private class PlSpring(var x: Double) { var v = 0.0; var target = x
    fun step(h: Double, w: Double, z: Double) { val a = -w * w * (x - target) - 2 * z * w * v; v += a * h; x += v * h } }
private class PlLayout(val W: Double, val H: Double) {
    val cardW = W * 0.70; val cardH = cardW * 1.15; val spacing = cardW + W * 0.055; val slotX = W * 0.525; val slotY = H * 0.47
    val radius = cardW * 0.088; val peekOut = W * 0.092; val tabW = cardW * 0.55; val tabH = cardH * 0.70
    fun keyX(k: Int) = if (k == 0) W * 0.5 else W * (0.17 + 0.33 * ((9 - k) % 3))
    fun keyY(k: Int) = if (k == 0) H * (0.335 + 3 * 0.128) else H * (0.335 + 0.128 * ((9 - k) / 3))
}

// —— 模拟：脚本自动演示 / 手动 ——
private class PeelSim(val onTick: () -> Unit, val onSnap: () -> Unit, val onOpen: () -> Unit) {
    var L = PlLayout(393.0, 852.0)
    private val script = listOf(0.45 to "p1", 1.05 to "p2", 1.65 to "p1", 2.25 to "p0", 2.90 to "open", 3.55 to "k8", 3.80 to "k2", 4.05 to "k7", 4.30 to "k9", 4.62 to "close")
    val page = PlSpring(0.0); val peek = PlSpring(1.0); val open = PlSpring(0.0)
    val keyTimes = DoubleArray(10) { -100.0 }; var typed = ""; var now = 0.0
    private var last = -1.0; private var autoStart = -1.0; private var auto = true; private var evIndex = 0; private var lastLoopT = 0.0
    private var touching = false; private var dragPage = false; private var dragOpen = false; private var startP = 0.0; private var lastTouch = 0.0; private var returning = false
    private var x0 = 0.0; private var y0 = 0.0; private var vx = 0.0; private var vy = 0.0; private var lx = 0.0; private var ly = 0.0; private var lt = 0.0
    private val isOpenT get() = open.target > 0.5
    private fun press(k: Int) { keyTimes[k] = now; if (typed.length >= 16) typed = ""; typed += k }
    private fun fire(e: String) { when { e.startsWith("p") -> page.target = e.substring(1).toDouble(); e == "open" -> open.target = 1.0; e == "close" -> open.target = 0.0; else -> press(e.substring(1).toInt()) } }
    fun step(t: Double) {
        now = t; if (last < 0) { last = t; autoStart = t + 0.85 }
        var dt = min(t - last, 0.05); last = t
        if (auto && t >= autoStart) {
            val loopT = (t - autoStart) % PL_LOOP
            if (loopT < lastLoopT) { evIndex = 0; typed = "" }
            lastLoopT = loopT
            while (evIndex < script.size && script[evIndex].first <= loopT) { fire(script[evIndex].second); evIndex++ }
        } else if (!auto && !touching) {
            if (!returning && t - lastTouch > 3.2) { returning = true; page.target = 0.0; open.target = 0.0 }
            if (returning && abs(page.x) < 0.003 && abs(page.v) < 0.01 && abs(open.x) < 0.003 && abs(open.v) < 0.01 && abs(peek.x - 1) < 0.01) {
                auto = true; returning = false; autoStart = t; evIndex = 0; lastLoopT = 0.0; typed = ""
            }
        }
        peek.target = if (dragPage || abs(page.x - page.target) > 0.10) 0.0 else 1.0
        while (dt > 1e-6) {
            val h = min(1.0 / 240, dt)
            if (!dragPage) page.step(h, 13.5, 0.66)
            if (peek.target > 0.5) peek.step(h, 17.0, 0.42) else peek.step(h, 26.0, 0.9)
            if (!dragOpen) { if (open.target > 0.5) open.step(h, 11.5, 0.74) else open.step(h, 13.5, 0.64) }
            dt -= h
        }
    }
    private fun rubber(d: Double) = 0.45 * (1 - exp(-d * 1.6))
    fun down(x: Double, y: Double, t: Double) { touching = true; auto = false; returning = false; dragPage = false; dragOpen = false; startP = page.x; lastTouch = now; x0 = x; y0 = y; lx = x; ly = y; lt = t; vx = 0.0; vy = 0.0 }
    fun move(x: Double, y: Double, t: Double) {
        if (!touching) return; lastTouch = now
        if (t > lt) { vx = vx * 0.5 + (x - lx) / (t - lt) * 0.5; vy = vy * 0.5 + (y - ly) / (t - lt) * 0.5; lx = x; ly = y; lt = t }
        val tw = x - x0; val th = y - y0
        if (isOpenT || dragOpen) {
            if (dragOpen || (th > 12 && abs(th) > abs(tw))) { dragOpen = true; open.x = 1 - max(0.0, th - 12) / (L.H * 0.62); open.v = 0.0 }
        } else if (open.x < 0.3) {
            if (dragPage || abs(tw) > 8) {
                dragPage = true; var p = startP - tw / L.spacing; val maxP = (PL_CARDS.size - 1).toDouble()
                if (p < 0) p = -rubber(-p); if (p > maxP) p = maxP + rubber(p - maxP)
                page.v = 0.0; page.x = p
            }
        }
    }
    fun up(x: Double, y: Double, t: Double) {
        if (!touching) return; touching = false; lastTouch = now
        if (t - lt > 0.08) { vx = 0.0; vy = 0.0 }   // 停住再松手：没有惯性
        val maxP = (PL_CARDS.size - 1).toDouble(); val tw = x - x0
        if (dragOpen) { dragOpen = false; val closing = open.x < 0.72 || vy > 500; open.target = if (closing) 0.0 else 1.0; open.v = -vy / (L.H * 0.62); if (closing) onOpen(); return }
        if (dragPage) {
            dragPage = false; val base = startP.roundToInt().toDouble(); val proj = startP - (tw + vx * 0.25) / L.spacing
            val tg = proj.roundToInt().toDouble().coerceIn(base - 1, base + 1).coerceIn(0.0, maxP)
            if (tg != base) onSnap(); page.target = tg; page.v = -vx / L.spacing; return
        }
        if (isOpenT) {   // 点数字 / 点上下空白收起
            var best = -1; var bestD = 1e9
            for (k in 0..9) { val d = hypot(L.keyX(k) - x, L.keyY(k) - y); if (d < bestD) { bestD = d; best = k } }
            if (bestD < L.W * 0.15) { press(best); onTick() } else if (y < L.H * 0.13 || y > L.H * 0.88) { open.target = 0.0; onOpen() }
        } else {
            val cur = page.target; val cardLeft = L.slotX - L.cardW / 2; val cardRight = L.slotX + L.cardW / 2
            if (x > cardRight + 4) { if (cur < maxP) onSnap(); page.target = min(cur + 1, maxP) }
            else if (x < cardLeft - L.peekOut - 6) { if (cur > 0) onSnap(); page.target = max(cur - 1, 0.0) }
            else { open.target = 1.0; onOpen() }
        }
    }
}

private class PeelPainter {
    private val f = APaint(APaint.ANTI_ALIAS_FLAG); private val tp = APaint(APaint.ANTI_ALIAS_FLAG).apply { textAlign = APaint.Align.CENTER }
    private val mono = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL); private val monoBold = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    private val cam = ACamera(); private val m = AMatrix()
    private fun F(v: Double) = v.toFloat()
    private fun text(c: ACanvas, s: String, x: Double, y: Double, size: Double, face: Typeface, color: Int, align: APaint.Align, vAlign: Int) {
        tp.textSize = F(size); tp.typeface = face; tp.color = color; tp.textAlign = align; val fm = tp.fontMetrics
        val by = when (vAlign) { 0 -> y - fm.ascent; 2 -> y - fm.descent; else -> y - (fm.ascent + fm.descent) / 2 }   // 0 顶 / 1 中 / 2 底
        c.drawText(s, F(x), F(by), tp)
    }
    private fun keypad(c: ACanvas, S: PeelSim, L: PlLayout, bright: Double) {
        val W = L.W; val H = L.H; val fg = 0.38 + 0.62 * bright; val empty = S.typed.isEmpty()
        val title = if (empty) "输入卡号" else S.typed.chunked(4).joinToString(" ")
        text(c, title, W * 0.5, H * 0.215, W * (if (empty) 0.040 else 0.052), if (empty) Typeface.DEFAULT else mono, plRGB(1.0, 1.0, 1.0, (if (empty) 0.72 else 1.0) * fg), APaint.Align.CENTER, 1)
        val prog = min(S.typed.length, 16) / 16.0   // 输入进度细线
        f.color = plRGB(1.0, 1.0, 1.0, 0.10 * fg); c.drawRoundRect(RectF(F(W * 0.28), F(H * 0.252 - 1), F(W * 0.72), F(H * 0.252 + 1)), 1f, 1f, f)
        if (prog > 0) { f.color = plRGB(0.933, 0.510, 0.220, 0.95 * fg); c.drawRoundRect(RectF(F(W * 0.28), F(H * 0.252 - 1), F(W * 0.28 + W * 0.44 * prog), F(H * 0.252 + 1)), 1f, 1f, f) }
        for (k in 0..9) {
            val x = L.keyX(k); val y = L.keyY(k); val age = S.now - S.keyTimes[k]; val pulse = if (age < 0) 0.0 else exp(-age * 5.5); val ring = if (age < 0) 0.0 else min(age * 3.2, 1.0)
            if (pulse > 0.003) { f.color = plRGB(1.0, 1.0, 1.0, 0.16 * pulse); c.drawCircle(F(x), F(y), F(W * 0.105 * (0.72 + 0.42 * ring)), f) }
            val sc = 1 - 0.20 * exp(-max(age, 0.0) * 11) + 0.10 * pulse
            c.save(); c.scale(F(sc), F(sc), F(x), F(y)); text(c, "$k", x, y, W * 0.078, mono, plRGB(1.0, 1.0, 1.0, fg), APaint.Align.CENTER, 1); c.restore()
        }
    }
    /** 一张卡：先按速度挤扁，再绕 y 轴倾斜（带透视，透视距离 = 卡片长边 / 0.55） */
    private fun card(c: ACanvas, L: PlLayout, i: Int, cx: Double, active: Double, squish: Double, tilt: Double) {
        val cd = PL_CARDS[i]; val mm = 0.26 + 0.74 * active
        cam.save(); cam.setLocation(0f, 0f, F(-max(L.cardW, L.cardH) / 0.55 / 72)); cam.rotateY(F(-tilt)); cam.getMatrix(m); cam.restore()
        m.preScale(F(squish), F(1 - (1 - squish) * 0.4)); m.postTranslate(F(cx), F(L.slotY))
        c.save(); c.concat(m)
        val w2 = L.cardW / 2; val h2 = L.cardH / 2
        f.color = plRGB(1 + (cd.r - 1) * mm, 1 + (cd.g - 1) * mm, 1 + (cd.b - 1) * mm)
        if (active > 0.01) f.setShadowLayer(8f, 0f, 10f, plRGB(cd.r, cd.g, cd.b, 0.22 * active))
        c.drawRoundRect(RectF(F(-w2), F(-h2), F(w2), F(h2)), F(L.radius), F(L.radius), f); f.clearShadowLayer()
        text(c, "**** **** **** ${cd.num}", w2 - L.cardW * 0.11, -h2 + L.cardH * 0.075, L.W * 0.031, monoBold, plRGB(1.0, 1.0, 1.0, 0.95), APaint.Align.RIGHT, 0)
        text(c, cd.bal, -w2 + L.cardW * 0.11, h2 - L.cardH * 0.075, L.W * 0.049, monoBold, android.graphics.Color.WHITE, APaint.Align.LEFT, 2)
        c.restore()
    }
    fun draw(c: ACanvas, S: PeelSim) {
        val L = S.L; val W = L.W; val H = L.H; val p = S.page.x; val pv = S.page.v; val o = S.open.x; val peek = S.peek.x
        val tilt = (-pv * 3.4).coerceIn(-12.0, 12.0); val squish = 1 - 0.035 * min(abs(pv) / 5, 1.0); val slide = o * W * 1.02; val cardsOpacity = 1 - plSmooth(0.25, 1.0, o)
        f.color = android.graphics.Color.WHITE; c.drawRect(0f, 0f, F(W), F(H), f)
        // 抽屉：从当前卡片背后的小标签，长到铺满整屏
        val n = p.roundToInt().coerceIn(0, PL_CARDS.size - 1); val cardLeft = L.slotX + (n - p) * L.spacing - L.cardW / 2
        val tabLeft = cardLeft + plLerp(L.cardW * 0.07, -L.peekOut, peek); val tabTop = L.slotY - L.tabH / 2; val bleed = 3.0
        val rx = plLerp(tabLeft, -bleed, o); val ry = plLerp(tabTop, -bleed, o); val rw = max(8.0, plLerp(L.tabW, W + bleed * 2, o)); val rh = max(8.0, plLerp(L.tabH, H + bleed * 2, o))
        val rr = plLerp(L.radius, 0.0, plSmooth(0.0, 0.92, o)); val contentScale = min(1.0, rw / W); val contentOpacity = plSmooth(0.30, 0.80, o); val bright = plSmooth(0.80, 1.0, o)
        val drawer = RectF(F(rx), F(ry), F(rx + rw), F(ry + rh))
        f.color = plRGB(0.027, 0.012, 0.200); c.drawRoundRect(drawer, F(rr), F(rr), f)
        if (contentOpacity > 0.003) {
            c.save(); c.clipPath(android.graphics.Path().apply { addRoundRect(drawer, F(rr), F(rr), android.graphics.Path.Direction.CW) })
            c.saveLayerAlpha(drawer, (contentOpacity * 255).roundToInt()); c.translate(F(rx + rw / 2), F(ry + rh / 2)); c.scale(F(contentScale), F(contentScale)); c.translate(F(-W / 2), F(-H / 2))
            keypad(c, S, L, bright); c.restore(); c.restore()
        }
        if (cardsOpacity > 0.003) {   // 卡片
            c.saveLayerAlpha(null, (cardsOpacity * 255).roundToInt())
            for (i in PL_CARDS.indices) { val d = i - p; card(c, L, i, L.slotX + d * L.spacing + slide, 1 - min(1.0, abs(d)), squish, tilt) }
            c.restore()
        }
    }
}

/** 色块卡片滑切 + 数字键盘抽屉：左右滑切卡片，点卡片弹出数字键盘，往下拉收起；铺满全屏用 */
@Composable
fun CardPeelSwitch(modifier: Modifier = Modifier) {
    val view = LocalView.current
    val sim = remember {
        PeelSim(onTick = { view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) }, onSnap = { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) },
            onOpen = { view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY) })
    }
    val painter = remember { PeelPainter() }
    var frameT by remember { mutableDoubleStateOf(-1.0) }
    LaunchedEffect(Unit) { while (true) withFrameNanos { frameT = it / 1e9 } }
    val now = { System.nanoTime() / 1e9 }
    Canvas(modifier.fillMaxSize().background(Color.White).pointerInput(Unit) {
        awaitEachGesture {
            val d = awaitFirstDown(); sim.down(d.position.x / density.toDouble(), d.position.y / density.toDouble(), now()); var last = d.position
            while (true) { val ch = awaitPointerEvent().changes.first(); last = ch.position; ch.consume(); if (!ch.pressed) break; sim.move(last.x / density.toDouble(), last.y / density.toDouble(), now()) }
            sim.up(last.x / density.toDouble(), last.y / density.toDouble(), now())
        }
    }) {
        val t = frameT; if (t < 0) return@Canvas
        sim.L = PlLayout(size.width / density.toDouble(), size.height / density.toDouble()); sim.step(t)
        drawIntoCanvas { cv -> val n = cv.nativeCanvas; n.save(); n.scale(density, density); painter.draw(n, sim); n.restore() }
    }
}
