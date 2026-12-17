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

import android.graphics.Paint as APaint
import android.graphics.Typeface
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

// 圆点团变形：随机布局、时间线、弹簧和 iOS 版一致（同一个 UInt64 xorshift 随机数，三套布局完全一样）
private const val CL_N = 280; private const val CL_SEG = 1.8; private const val CL_HOLD = 0.95; private const val CL_LOOP = CL_SEG * 3

private class ClusterRng(seed: Long) {
    private var s: ULong = (seed.toULong() * 0x9E3779B97F4A7C15uL) or 1uL
    fun next(): Double { s = s xor (s shl 13); s = s xor (s shr 7); s = s xor (s shl 17); return (s % 1_000_003uL).toDouble() / 1_000_003.0 }
    fun range(a: Double, b: Double) = a + (b - a) * next()
}
/** 一个圆点：x、y、半径（圆团半径 = 1），tone = 用这套配色的第几个颜色 */
private class ClDot(val x: Double, val y: Double, val r: Double, val tone: Int)
private fun makeClusterLayout(seed: Long): MutableList<ClDot> {
    val rng = ClusterRng(seed); val targets = ArrayList<Double>()
    repeat(6) { targets.add(rng.range(0.165, 0.215)) }; repeat(16) { targets.add(rng.range(0.085, 0.125)) }
    repeat(40) { targets.add(rng.range(0.042, 0.068)) }; repeat(80) { targets.add(rng.range(0.022, 0.036)) }
    while (targets.size < CL_N) targets.add(rng.range(0.010, 0.019))
    targets.sortDescending()
    val dots = ArrayList<ClDot>(CL_N); val gap = 0.006
    targets.forEachIndexed { i, t ->
        var r = t; var placed = false
        while (!placed) {
            for (k in 0 until 260) {
                val a = rng.range(0.0, 2 * PI); val d = sqrt(rng.next()) * (1 - r); val x = cos(a) * d; val y = sin(a) * d
                if (dots.none { o -> val dx = o.x - x; val dy = o.y - y; val m = o.r + r + gap; dx * dx + dy * dy < m * m }) {
                    val tone = if (i < 22) (i * 5 + (rng.next() * 2).toInt()) % 6 else (rng.next() * 6).toInt() % 6
                    dots.add(ClDot(x, y, r, tone)); placed = true; break
                }
            }
            if (!placed) r *= 0.88
        }
    }
    return dots
}
private class ClusterData {
    val layouts: List<List<ClDot>>; val delays: List<DoubleArray>; val jitter: DoubleArray
    init {
        val ls = mutableListOf(makeClusterLayout(11), makeClusterLayout(47), makeClusterLayout(93)); val rng = ClusterRng(5)
        for (l in ls) {   // 同一档大小内打乱对应关系，让路径更交错
            var i = 0
            while (i < l.size) {
                val j = min(l.size, i + (if (i < 22) 4 else 12))
                for (a in (j - i - 1) downTo 1) { val b = (rng.next() * (a + 1)).toInt() % (a + 1); val tmp = l[i + a]; l[i + a] = l[i + b]; l[i + b] = tmp }
                i = j
            }
        }
        layouts = ls
        delays = (0 until 3).map { k -> val prev = ls[(k + 2) % 3]; DoubleArray(CL_N) { n -> sqrt(prev[n].x * prev[n].x + prev[n].y * prev[n].y) * 0.26 + rng.next() * 0.08 } }
        jitter = DoubleArray(CL_N) { rng.next() }
    }
}
private class ClPalette(val bg: Long, val tones: LongArray, val ink: Long, val name: String)
private val CL_PALS = listOf(
    ClPalette(0xFFF0DC, longArrayOf(0x1B1F3B, 0xFF6B4A, 0xFFFFFF, 0xFFB52E, 0xFF8E72, 0x1B1F3B), 0x1B1F3B, "余烬"),
    ClPalette(0xC7C4D4, longArrayOf(0x4B2A8C, 0x8E5CF5, 0x2B2733, 0xC79BFF, 0x6A3FD0, 0xE9B8FF), 0x2B2733, "暮色"),
    ClPalette(0xE3EDF6, longArrayOf(0xA9C9E8, 0xFBE3A8, 0xF4A6B4, 0xF6CDB0, 0x8C8272, 0xBFDDC8), 0x5A6470, "花瓣"))
private fun clC01(x: Double) = x.coerceIn(0.0, 1.0)
private fun clSmooth(x: Double): Double { val t = clC01(x); return t * t * (3 - 2 * t) }
private fun clMix(a: Long, b: Long, t: Double, alpha: Double = 1.0): Color {
    fun ch(v: Long, s: Int) = ((v shr s) and 255).toFloat() / 255f
    val k = t.toFloat(); return Color(ch(a, 16) + (ch(b, 16) - ch(a, 16)) * k, ch(a, 8) + (ch(b, 8) - ch(a, 8)) * k, ch(a, 0) + (ch(b, 0) - ch(a, 0)) * k, clC01(alpha).toFloat())
}

private class ClusterTouch { var x = 0.0; var y = 0.0; var down = false; var start = -100.0; var end = -100.0; val ripples = ArrayList<DoubleArray>() }

/** 圆点团变形：铺满全屏的背景动画；按住推开圆点，点一下有涟漪 */
@Composable
fun CirclePackingMorph(modifier: Modifier = Modifier) {
    val view = LocalView.current
    val data = remember { ClusterData() }
    val touch = remember { ClusterTouch() }
    val label = remember { APaint(APaint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = APaint.Align.CENTER } }
    var frameT by remember { mutableDoubleStateOf(-1.0) }
    val t0 = remember { System.nanoTime() / 1e9 }
    LaunchedEffect(Unit) { while (true) withFrameNanos { frameT = System.nanoTime() / 1e9 } }
    val now = { System.nanoTime() / 1e9 }
    Canvas(modifier.fillMaxSize().pointerInput(Unit) {
        awaitEachGesture {
            val d = awaitFirstDown(); val n = now()
            touch.down = true; touch.start = n; touch.x = d.position.x.toDouble(); touch.y = d.position.y.toDouble()
            touch.ripples.add(doubleArrayOf(touch.x, touch.y, n)); if (touch.ripples.size > 4) touch.ripples.removeAt(0)
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)   // 原版没有震动：手指按下时轻震
            while (true) { val ch = awaitPointerEvent().changes.first(); ch.consume(); touch.x = ch.position.x.toDouble(); touch.y = ch.position.y.toDouble(); if (!ch.pressed) break }
            touch.down = false; touch.end = now()
        }
    }) {
        val nowT = frameT; if (nowT < 0) return@Canvas
        val W = size.width.toDouble(); val H = size.height.toDouble()
        val t = ((nowT - t0 + CL_LOOP - 0.65) % CL_LOOP + CL_LOOP) % CL_LOOP; val seg = floor(t / CL_SEG).toInt() % 3; val u = t - seg * CL_SEG
        val from: Int; val to: Int; val e: Double   // 现在是从 from 布局变到 to 布局，e 是过渡已经进行的秒数
        if (u >= CL_HOLD) { from = seg; to = (seg + 1) % 3; e = u - CL_HOLD } else { from = (seg + 2) % 3; to = seg; e = u + (CL_SEG - CL_HOLD) }
        val A = data.layouts[from]; val B = data.layouts[to]; val pa = CL_PALS[from]; val pb = CL_PALS[to]; val delays = data.delays[to]
        val bgT = clSmooth((e - 0.06) / 0.42)
        drawRect(clMix(pa.bg, pb.bg, bgT))
        val side = min(W, H); val R = side * 0.455 * (1 + 0.012 * sin(2 * PI * t / CL_LOOP * 3)); val cx = W / 2; val cy = H * 0.47
        val touchAmt = if (touch.down) clSmooth((nowT - touch.start) / 0.18) else exp(-(nowT - touch.end) * 6)   // 按住的力度
        val tx = (touch.x - cx) / R; val ty = (touch.y - cy) / R; val w = 2 * PI * t / CL_LOOP
        touch.ripples.removeAll { nowT - it[2] > 1.4 }
        for (i in CL_N - 1 downTo 0) {   // 小的先画，大圆盖在上面
            val a = A[i]; val b = B[i]; val p = (e - delays[i]) / 0.5; val jit = data.jitter[i]
            var s = 0.0; var squeeze = 0.0; var cm = 0.0
            if (p > 0) { s = 1 - exp(-6.2 * p) * cos(8.4 * p); squeeze = sin(PI * clC01(p * 1.25)); cm = clSmooth(p * 1.6) }   // 欠阻尼弹簧
            val dx = b.x - a.x; val dy = b.y - a.y; val arc = sin(PI * clC01(p)) * 0.22 * (jit - 0.5) * 2   // 走弧线
            var x = a.x + dx * s - dy * arc; var y = a.y + dy * s + dx * arc; var r = (a.r + (b.r - a.r) * s) * (1 - 0.3 * squeeze)
            val ph = jit * 2 * PI; x += 0.004 * sin(w * 3 + ph); y += 0.004 * cos(w * 2 + ph * 1.7)
            if (touchAmt > 0.003) {   // 手指推开
                val qx = x - tx; val qy = y - ty; val d2 = qx * qx + qy * qy; val f = touchAmt * 0.2 * exp(-d2 / 0.09); val d = max(sqrt(d2), 0.0001)
                x += qx / d * f; y += qy / d * f; r *= 1 - 0.35 * touchAmt * exp(-d2 / 0.05)
            }
            for (rp in touch.ripples) {   // 点击涟漪
                val age = nowT - rp[2]; val rx = x - (rp[0] - cx) / R; val ry = y - (rp[1] - cy) / R; val d = max(sqrt(rx * rx + ry * ry), 0.0001)
                val k = exp(-((d - age * 2.2) / 0.22).pow(2)) * exp(-age * 2.6); x += rx / d * k * 0.11; y += ry / d * k * 0.11; r *= 1 + 0.35 * k
            }
            drawCircle(clMix(pa.tones[a.tone], pb.tones[b.tone], cm), (max(r, 0.0005) * R).toFloat(), Offset((cx + x * R).toFloat(), (cy + y * R).toFloat()))
        }
        // 底部：三个表示当前配色的小圆点 + 配色名
        val by = H * 0.885; val active = to * bgT + from * (1 - bgT)
        for (k in 0 until 3) {
            var dist = abs(k - active); dist = min(dist, 3 - dist); val on = clC01(1 - dist)
            drawCircle(clMix(pa.ink, pb.ink, bgT, 0.25 + 0.75 * on), (side * (0.008 + 0.006 * on)).toFloat(), Offset((cx + (k - 1) * side * 0.05).toFloat(), by.toFloat()))
        }
        val fs = side * 0.03; val ly = by + side * 0.058
        drawIntoCanvas { cv ->
            label.textSize = fs.toFloat(); label.letterSpacing = 0.28f
            fun txt(s: String, y: Double, a: Double) { if (a < 0.005) return; label.color = clMix(pa.ink, pb.ink, bgT, a).toArgb(); val fm = label.fontMetrics; cv.nativeCanvas.drawText(s, cx.toFloat(), (y - (fm.ascent + fm.descent) / 2).toFloat(), label) }
            txt("配色 · ${pa.name}", ly - side * 0.012 * bgT, 0.7 * (1 - bgT)); txt("配色 · ${pb.name}", ly + side * 0.012 * (1 - bgT), 0.7 * bgT)
        }
    }
}
