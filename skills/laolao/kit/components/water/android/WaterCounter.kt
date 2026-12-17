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

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

private val WaterBlue = Color(0xFF10A6CF)
private val WaterBack = Color(0xFF5CCCE6)
private val WaterDeep = Color(0xFF0D99C7)
private const val W_LOOP = 16.0 / 3.0; private const val W_DRAIN = 0.8; private const val W_IDLE = 3.2; private const val W_TAIL = 1.1

private class WTap(val t: Double, val x: Double, val dLv: Double, val dV: Double)
private class WScript(val startLv: Double = 1.0, val startV: Double = 1.0, val taps: MutableList<WTap> = mutableListOf(), var drainT: Double? = null) {
    fun withDrain(d: Double) = WScript(startLv, startV, taps, d)
}
private class WSample(var lv: Double = 1.0, var v: Double = 1.0, var energy: Double = 0.0, var press: Double = 0.0)

private fun wSpring(tau: Double, w: Double, z: Double): Double {
    if (tau <= 0) return 0.0
    val wd = w * sqrt(1 - z * z)
    return 1 - exp(-z * w * tau) * (cos(wd * tau) + z * w / wd * sin(wd * tau))
}
private fun wSmooth(u: Double): Double { val x = u.coerceIn(0.0, 1.0); return x * x * x * (x * (x * 6 - 15) + 10) }
private fun wWindow(u: Double) = if (u <= 0 || u >= 1) 0.0 else minOf(u / 0.08, 1.0) * (1 - u) * (1 - u)
private fun wHash(x: Double): Double { val s = sin(x * 127.1 + 311.7) * 43758.5453; return s - floor(s) }
private fun wLevel(lv: Double) = 0.10 + (minOf(lv, 8.0) - 1) * 0.111 + maxOf(0.0, lv - 8) * 0.22   // 1 杯 10%，每杯涨 11.1%

private fun wRaw(s: WScript, t: Double): Pair<Double, Double> {
    var lv = s.startLv; var v = s.startV
    for (tap in s.taps) { val tau = t - tap.t; if (tau <= 0) continue; lv += tap.dLv * wSpring(tau, 9.5, 0.42); v += tap.dV * wSpring(tau, 21.0, 0.62) }
    return lv to v
}
private fun wEvaluate(s: WScript, t: Double): WSample {
    val out = WSample()
    val d = s.drainT
    if (d != null && t >= d) {
        val (l0, v0) = wRaw(s, d); val u = (t - d) / W_DRAIN
        out.lv = l0 + (1 - l0) * wSmooth(u); out.v = v0 + (1 - v0) * wSmooth(u * 1.04)
        if (u < 1) out.energy += sin(Math.PI * u) * 0.9 * minOf(1.0, (l0 - 1) / 3)
    } else { val (lv, v) = wRaw(s, t); out.lv = lv; out.v = v }
    for (tap in s.taps) {
        val tau = t - tap.t
        out.energy += wWindow(tau / 1.25)
        if (tau > 0 && tau < 0.3) { val u = tau / 0.3; out.press = maxOf(out.press, if (u < 0.2) u / 0.2 else 1 - wSmooth((u - 0.2) / 0.8)) }
    }
    return out
}
private val WAuto = WScript(taps = MutableList(7) { k -> WTap(0.35 + 0.48 * k, 0.5, 1.0, 1.0) }, drainT = 4.3)   // 演示：1 → 8 再放水

/** 交互状态（坐标单位是像素；拖动的橡皮筋上限按屏幕密度换算） */
private class WaterModel(val autoplay: Boolean, val density: Float) {
    var manual: WScript? = if (autoplay) null else WScript()
    var target = 1; var lastTap = if (autoplay) -100.0 else 1e9
    var drag: Offset? = null; var dragDown = 0.0
    var relX = 0f; var relT = -100.0; var relPull = 0.0
    fun pull(fingerY: Double, base: Double) = 90 * density * tanh((fingerY - base) / (90 * density))
    private fun mod(a: Double, b: Double) = ((a % b) + b) % b

    fun current(t: Double): Pair<WScript, Double> {
        val m = manual
        if (m != null) {
            val d = m.drainT ?: (lastTap + W_IDLE)
            if (t < d + W_TAIL) return (if (t >= d) m.withDrain(d) else m) to t
            if (!autoplay) { manual = WScript(); target = 1; lastTap = 1e9; return manual!! to t }
            return WAuto to mod(t - (d + W_TAIL), W_LOOP)
        }
        return WAuto to mod(t, W_LOOP)
    }
    fun tap(t: Double, x: Double) {
        manual?.let { m ->
            val d = m.drainT ?: (lastTap + W_IDLE)
            if (t < d) {   // 还没放水：直接再加一杯；满了再点就放水
                if (target >= 9) m.drainT = t else { m.taps.add(WTap(t, x, 1.0, 1.0)); target++ }
                lastTap = t; return
            }
        }
        val (s, tl) = current(t); val st = wEvaluate(s, tl)   // 其他情况：从当前画面接手
        var base = 1
        if (s.drainT == null || tl < s.drainT!!) { base = 1 + s.taps.count { it.t <= tl }; if (manual != null) base = target }
        val next = minOf(base + 1, 9)
        manual = WScript(st.lv, st.v, mutableListOf(WTap(t, x, next - st.lv, next - st.v)))
        target = next; lastTap = t
    }
    fun dragMove(t: Double, p: Offset) { if (drag == null) dragDown = t; drag = p }
    fun dragEnd(t: Double, h: Float) {
        val p = drag ?: return
        val (s, tl) = current(t); val st = wEvaluate(s, tl)
        relPull = pull(p.y.toDouble(), h * (1 - wLevel(st.lv))) * minOf(1.0, (t - dragDown) / 0.18)
        relX = p.x; relT = t; drag = null
    }
}

/** 喝水打卡（水波计数器）：每点一下喝一杯，数字往上翻、水位涨一格；数字泡在水里变白；满 8 杯再点放水。拖动能拨水面 */
@Composable
fun WaterCounter(modifier: Modifier = Modifier, autoplay: Boolean = true) {
    val view = LocalView.current
    val density = LocalDensity.current.density
    val measurer = rememberTextMeasurer()
    val m = remember { WaterModel(autoplay, density) }
    val start = remember { System.nanoTime() }
    var frame by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { while (true) withFrameNanos { frame = it } }
    fun now() = (System.nanoTime() - start) / 1e9

    Canvas(
        modifier.fillMaxSize().background(Color.White).pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown()
                var moved = false
                while (true) {
                    val ch = awaitPointerEvent().changes.first()
                    if (!ch.pressed) break
                    if (moved || (ch.position - down.position).getDistance() > 10.dp.toPx()) { moved = true; m.dragMove(now(), ch.position) }
                    ch.consume()
                }
                if (moved) m.dragEnd(now(), size.height.toFloat())
                else { m.tap(now(), (down.position.x / size.width).toDouble()); view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY) }
            }
        }
    ) {
        if (frame < 0) return@Canvas   // 读一次 frame，让画面每帧刷新
        val t = now(); val W = size.width.toDouble(); val H = size.height.toDouble(); val dp = density.toDouble()
        val (script, tl) = m.current(t); val st = wEvaluate(script, tl)
        val baseY = H * (1 - wLevel(st.lv))
        val w1 = 2 * Math.PI * 2 * t / W_LOOP; val w2 = 2 * Math.PI * 3 * t / W_LOOP
        val amp = W * (0.024 + 0.020 * minOf(st.energy, 1.5))   // 点完会更晃
        val dragP = m.drag; val dragRamp = minOf(1.0, (t - m.dragDown) / 0.18)
        val relTau = t - m.relT
        val relAmp = if (relTau > 0 && relTau < 2.2) m.relPull * exp(-2.6 * relTau) * cos(11 * relTau) else 0.0
        fun surface(x: Double, phase: Double, k: Double): Double {
            val u = x / W
            var y = baseY + amp * k * (0.72 * sin(2 * Math.PI * u / 1.22 + w1 + phase) + 0.36 * sin(2 * Math.PI * u / 0.68 - w2 + phase * 1.7))
            for (tap in script.taps) {   // 涟漪
                val tau = tl - tap.t; if (tau <= 0 || tau > 1.3) continue
                val dx = u - tap.x; val spread = 0.16 + 0.75 * tau
                y += W * 0.026 * k * wWindow(tau / 1.3) * exp(-(dx * dx) / (spread * spread)) * cos(12 * tau)
            }
            if (dragP != null) { val dx = (x - dragP.x) / (W * 0.24); y += m.pull(dragP.y.toDouble(), baseY) * dragRamp * exp(-dx * dx) * k }
            if (relAmp != 0.0) { val dx = (x - m.relX) / (W * (0.24 + 0.25 * relTau)); y += relAmp * exp(-dx * dx) * k }
            return y
        }
        fun wave(phase: Double, k: Double, lift: Double) = Path().apply {
            moveTo(-2f, (H + 4).toFloat())
            var x = -2.0
            while (x <= W + 4) { lineTo(x.toFloat(), (surface(x, phase, k) - lift).toFloat()); x += 3 * dp }
            lineTo((W + 4).toFloat(), (H + 4).toFloat()); close()
        }
        val front = wave(0.0, 1.0, 0.0)
        val back = wave(2.3, 1.15, W * 0.008 + amp * 0.22)
        // 数字滚轮：当前数和下一个数上下错开，越远越淡越小
        val fs = (W * 0.50).toFloat(); val cy = (H * 0.415).toFloat()
        fun digits(color: Color) {
            val lo = floor(st.v).toInt()
            for (n in listOf(lo, lo + 1)) {
                val d = n - st.v; val a = maxOf(0.0, 1 - abs(d) * 1.45)
                if (a <= 0.01 || n < 0) continue
                val s = (1 - 0.22 * abs(d)).toFloat()
                val layout = measurer.measure("$n", TextStyle(fontSize = fs.toSp(), fontWeight = FontWeight.Black, color = color))
                withTransform({ translate((W / 2).toFloat(), cy + (d * fs * 0.62).toFloat()); scale(s, s, Offset.Zero) }) {
                    drawText(layout, topLeft = Offset(-layout.size.width / 2f, -layout.size.height / 2f), alpha = (a * a * (3 - 2 * a)).toFloat())
                }
            }
        }
        drawRect(Color.White)
        digits(WaterBlue)                                                    // 1. 水面以上：蓝色数字
        drawPath(back, WaterBack.copy(alpha = 0.42f))                        // 2. 后面一层浅色浪
        drawPath(front, Brush.verticalGradient(listOf(WaterBlue, WaterDeep), startY = baseY.toFloat(), endY = H.toFloat()))   // 3. 前面的水
        clipPath(front) {                                                    // 4. 水下：气泡 + 白色数字
            script.taps.forEachIndexed { i, tap ->
                val tau = tl - tap.t; if (tau <= 0 || tau > 1.5) return@forEachIndexed
                for (j in 0 until 5) {
                    val h1 = wHash(i * 7.13 + j * 3.71 + tap.x * 5); val h2 = wHash(i * 1.37 + j * 9.19 + 4.2); val h3 = wHash(j * 5.77 + i * 2.9 + 1.1)
                    val u = (tau - h3 * 0.15) / (0.85 + 0.6 * h2); if (u <= 0 || u >= 1) continue
                    val x = tap.x * W + (h1 - 0.5) * W * 0.5 + sin(tau * 6 + h2 * 9) * 5 * dp
                    val y = H + 12 * dp - (H + 12 * dp - baseY) * (1 - (1 - u) * (1 - u)) * (0.75 + 0.25 * h3)
                    drawCircle(Color.White.copy(alpha = (sin(Math.PI * u) * 0.24).toFloat()), ((2.5 + 5.5 * h2) * dp).toFloat(), Offset(x.toFloat(), y.toFloat()))
                }
            }
            digits(Color.White)
        }
        // 5. 按钮：白色胶囊，按下缩 5%、阴影变淡
        val bw = minOf(W * 0.42, 190 * dp).toFloat(); val bh = bw * 0.215f; val bs = (1 - 0.05 * st.press).toFloat()
        withTransform({ translate((W / 2).toFloat(), (H * 0.868).toFloat()); scale(bs, bs, Offset.Zero) }) {
            drawIntoCanvas { c ->
                val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    setShadowLayer(9 * density, 0f, 3 * density, Color(0xFF004066).copy(alpha = (0.16 * (1 - 0.62 * st.press)).toFloat()).toArgb())
                }
                c.nativeCanvas.drawRoundRect(-bw / 2, -bh / 2, bw / 2, bh / 2, bh / 2, bh / 2, p)
            }
            val label = measurer.measure("喝一杯水", TextStyle(fontSize = (bh * 0.40f).toSp(), fontWeight = FontWeight.ExtraBold, color = Color(0xFF12171F)))
            drawText(label, topLeft = Offset(-label.size.width / 2f, -label.size.height / 2f), alpha = (1 - 0.55 * st.press).toFloat())
        }
    }
}
