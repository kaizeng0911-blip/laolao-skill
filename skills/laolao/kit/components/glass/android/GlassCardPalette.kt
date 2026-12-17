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

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin

// 四套卡面（颜色照搬参考实现）：四个色斑依次是左上、中间、右上、左下
private class GlassSkin(val c: List<Long>, val seed: Float, val last4: Double, val balance: Double, val tier: String)
private val GlassSkins = listOf(
    GlassSkin(listOf(0x1E8C88L, 0xC6D062L, 0xE2A47CL, 0x2A7F6EL), 0.0f, 4808.0, 1046.20, "金卡"),
    GlassSkin(listOf(0x8DF2D3L, 0xE6F3ECL, 0xB7A6CCL, 0xD24C9CL), 1.9f, 8308.0, 2196.29, "珍珠卡"),
    GlassSkin(listOf(0x8FB8FAL, 0x8A66F2L, 0x58F6E8L, 0xF54FB2L), 3.7f, 4289.0, 9454.00, "银卡"),
    GlassSkin(listOf(0xF6CDD6L, 0xDD4A72L, 0xF9B894L, 0xD9C2F0L), 5.3f, 6120.0, 5730.85, "玫瑰卡"),
)
private fun glassRgb(v: Long) = floatArrayOf(((v shr 16) and 255) / 255f, ((v shr 8) and 255) / 255f, (v and 255) / 255f)
private fun glassColor(v: Long, a: Float = 1f) = Color(0xFF000000L or v).copy(alpha = a)
private fun glassSmoother(x: Double): Double { val t = x.coerceIn(0.0, 1.0); return t * t * t * (t * (t * 6 - 15) + 10) }
private fun glassMoney(v: Double): String {
    val (i, d) = String.format(java.util.Locale.US, "%.2f", v).split(".")
    return "¥" + i.reversed().chunked(3).joinToString(",").reversed() + "." + d
}
private fun glassNow() = System.nanoTime() / 1e9

// 时钟 + 倾斜弹簧（刚度 150、阻尼 13，按 1/240 秒细分）
private class GlassModel(val autoplay: Boolean) {
    data class Phase(val from: Int, val to: Int, val raw: Double)
    private class Manual(val from: Int, val to: Int, val start: Double, val until: Double)
    companion object { const val SEG = 1.375; const val LEAD = 0.38; const val TRANS = 0.92; const val LOOP = SEG * 4 }

    val t0 = glassNow()
    private var base = t0
    private var cur = 0
    private var manual: Manual? = null
    private var last = t0
    val tilt = DoubleArray(2); private val vel = DoubleArray(2); val target = DoubleArray(2)

    fun phase(now: Double): Phase {
        manual?.let { m ->
            if (now < m.until) return Phase(m.from, m.to, minOf(1.0, (now - m.start) / TRANS))
            base = m.until - m.to * SEG; cur = m.to; manual = null
        }
        if (!autoplay) return Phase(cur, cur, 1.0)
        val tau = maxOf(0.0, now - base); val k = floor(tau / SEG).toInt(); val local = tau - k * SEG
        return Phase(k % 4, (k + 1) % 4, ((local - LEAD) / TRANS).coerceIn(0.0, 1.0))
    }

    /** 换到第 idx 套，3 秒内不自动换；卡片顺势晃一下 */
    fun select(idx: Int, now: Double = glassNow()): Boolean {
        val p = phase(now); val shown = if (p.raw > 0.5) p.to else p.from
        if (idx == shown) return false
        manual = Manual(shown, idx, now, now + 3.0)
        vel[0] += 2.4; vel[1] -= 1.0
        return true
    }
    fun next(now: Double = glassNow()): Boolean { val p = phase(now); return select(((if (p.raw > 0.5) p.to else p.from) + 1) % 4, now) }

    fun step(now: Double) {
        var dt = now - last; last = now
        if (dt <= 0) return
        dt = minOf(dt, 1.0 / 20)
        val n = maxOf(1, ceil(dt * 240).toInt()); val h = dt / n
        repeat(n) { for (a in 0..1) { val acc = (target[a] - tilt[a]) * 150 - vel[a] * 13; vel[a] += acc * h; tilt[a] += vel[a] * h } }
    }

    /** 总倾斜 = 轻微循环摆动 + 换色时的倾身 + 弹簧 */
    fun totalTilt(now: Double): Pair<Float, Float> {
        val th = (now - t0) / LOOP * 2 * Math.PI
        val kick = sin(glassSmoother(phase(now).raw) * Math.PI)
        return (0.05 * sin(th) + 0.10 * kick + tilt[0]).toFloat() to (0.03 * cos(th) - 0.04 * kick + tilt[1]).toFloat()
    }
}

// 和 iOS 版同一份着色器（AGSL，安卓 13 / API 33 起支持）
private const val GLASS_AGSL = """
uniform float2 size;
uniform float3 a0; uniform float3 a1; uniform float3 a2; uniform float3 a3;
uniform float3 b0; uniform float3 b1; uniform float3 b2; uniform float3 b3;
uniform float4 p;   // theta, progress
uniform float4 q;   // tilt.x, tilt.y, seedA, seedB

float hash21(float2 v) {
    v = fract(v * float2(123.34, 456.21));
    v += dot(v, v + 45.32);
    return fract(v.x * v.y);
}
float blob(float2 d, float k) {
    float2 n = normalize(float2(1.0, -0.42));
    float al = dot(d, n);
    float pr = dot(d, float2(-n.y, n.x));
    return exp(-k * (al * al * 0.42 + pr * pr * 1.75));
}
float3 field(float2 uv, float th, float sd, float2 tilt, float3 c0, float3 c1, float3 c2, float3 c3) {
    float2 w = uv + 0.075 * float2(sin(uv.y * 3.1 + th + sd), cos(uv.x * 2.7 - th + sd * 1.7));
    w += 0.035 * float2(sin(uv.x * 5.3 - 2.0 * th + sd * 0.6), cos(uv.y * 4.7 + 2.0 * th));
    w += tilt * float2(-0.16, 0.12);
    float2 p0 = float2(0.10, 0.16) + 0.17 * float2(cos(th + sd), sin(th + sd));
    float2 p1 = float2(0.60, 0.56) + 0.21 * float2(cos(-th + 1.7 + sd), sin(2.0 * th + 0.6));
    float2 p2 = float2(0.96, 0.12) + 0.16 * float2(sin(th + 3.1), cos(th + 0.9 + sd));
    float2 p3 = float2(0.20, 0.98) + 0.19 * float2(cos(2.0 * th + 2.2), sin(-th + 4.0 + sd));
    float2 p4 = float2(1.02, 0.95) + 0.14 * float2(cos(th + 5.0 + sd), sin(th + 1.1));
    float w0 = blob(w - p0, 5.0);
    float w1 = blob(w - p1, 5.5) * 1.15;
    float w2 = blob(w - p2, 6.0);
    float w3 = blob(w - p3, 5.0);
    float w4 = blob(w - p4, 6.0) * 0.8;
    float3 c = c0 * w0 + c1 * w1 + c2 * w2 + c3 * w3 + mix(c0, c3, 0.35) * w4;
    return c / (w0 + w1 + w2 + w3 + w4 + 0.0001);
}
half4 main(float2 fc) {
    float2 uv = fc / size;
    float th = p.x;
    float pr = p.y;
    float2 tilt = q.xy;
    float3 ca = field(uv, th, q.z, tilt, a0, a1, a2, a3);
    float3 cb = field(uv, th, q.w, tilt, b0, b1, b2, b3);
    float s = uv.x * 0.74 + (1.0 - uv.y) * 0.26;
    s += 0.07 * sin(uv.y * 4.2 + th * 2.0 + 1.3) + 0.04 * sin(uv.x * 7.0 - th);
    s = clamp(s, -0.1, 1.1) / 1.2 + 0.083;
    float e = pr * 1.62;
    float m = 1.0 - smoothstep(e - 0.62, e, s);
    float3 col = mix(ca, cb, m);
    float f = 4.0 * m * (1.0 - m);
    float3 frost = mix(float3(1.0), 0.5 * (ca + cb), 0.18);
    col = mix(col, frost, f * 0.42);
    float band = uv.x * 0.80 + uv.y * 0.36 - 0.52 - tilt.x * 1.6 + tilt.y * 0.5;
    col += exp(-band * band * 7.0) * 0.045;
    col += 0.035 * (1.0 - smoothstep(0.0, 0.6, uv.y));
    float g = hash21(fc) + hash21(fc * 0.5 + 17.0) - 1.0;
    col += g * 0.014;
    return half4(half3(clamp(col, 0.0, 1.0)), 1.0);
}
"""

@RequiresApi(33)
private fun DrawScope.drawGlassShader(shader: Any, a: GlassSkin, b: GlassSkin, theta: Float, progress: Float, tilt: Pair<Float, Float>) {
    val s = shader as RuntimeShader
    s.setFloatUniform("size", size.width, size.height)
    for (i in 0..3) {
        val ca = glassRgb(a.c[i]); val cb = glassRgb(b.c[i])
        s.setFloatUniform("a$i", ca[0], ca[1], ca[2]); s.setFloatUniform("b$i", cb[0], cb[1], cb[2])
    }
    s.setFloatUniform("p", theta, progress, size.width / size.height, 0f)
    s.setFloatUniform("q", tilt.first, tilt.second, a.seed, b.seed)
    drawRect(ShaderBrush(s))
}

/** 炫彩卡面：会员卡换卡面。拖动卡片会倾斜，轻点卡片换下一套，点下面的色块换到那一套 */
@Composable
fun GlassCardPalette(modifier: Modifier = Modifier, autoplay: Boolean = true) {
    val view = LocalView.current
    val dn = LocalDensity.current
    val model = remember { GlassModel(autoplay) }
    val shader: Any? = remember { if (Build.VERSION.SDK_INT >= 33) RuntimeShader(GLASS_AGSL) else null }
    var now by remember { mutableDoubleStateOf(glassNow()) }
    LaunchedEffect(Unit) { while (true) withFrameNanos { now = glassNow(); model.step(now) } }

    val ph = model.phase(now)
    val p = glassSmoother(ph.raw)
    val tl = model.totalTilt(now)
    val a = GlassSkins[ph.from]; val b = GlassSkins[ph.to]
    val theta = (((now - model.t0) / GlassModel.LOOP) % 1.0 * 2 * Math.PI).toFloat()
    val np = 1 - (1 - minOf(1.0, ph.raw * 1.7)).pow(3)   // 数字先滚完，颜色后到
    val rp = 1 - (1 - minOf(1.0, ph.raw * 2.6)).pow(3)   // 选中圈在前三分之一就落到位
    val press = sin(minOf(1.0, ph.raw * 3.2) * Math.PI).toFloat()
    val bal = glassMoney(a.balance + (b.balance - a.balance) * np)
    val l4 = Math.round(a.last4 + (b.last4 - a.last4) * np).toString().padStart(4, '0')
    val tier = if (p < 0.5) a.tier else b.tier
    val tierOp = (0.2 + 0.8 * abs(p - 0.5) * 2).toFloat()

    BoxWithConstraints(modifier.fillMaxSize().background(Color.White)) {
        // 参考实现是 min(屏宽 − 44, 420)、高 = 宽 × 0.62；这里再按容器高度收一收，卡片 + 色块整体居中
        val W = maxWidth.value; val H = maxHeight.value
        val w = maxOf(120f, minOf(W - 44f, 420f, (H - 96f) / 0.62f)); val h = w * 0.62f
        val cy = maxOf(8f, (H - (h + 74f)) / 2f) + h / 2f
        fun fsz(f: Float) = with(dn) { (w * f).dp.toSp() }
        val shape = RoundedCornerShape((w * 0.062f).dp)
        val white = TextStyle(color = Color.White, shadow = Shadow(Color.Black.copy(alpha = 0.14f), Offset(0f, with(dn) { 1.dp.toPx() }), with(dn) { 2.dp.toPx() }))

        Box(
            Modifier.offset(((W - w) / 2).dp, (cy - h / 2).dp).size(w.dp, h.dp)
                .graphicsLayer { rotationY = tl.first * 14f; rotationX = -tl.second * 14f; cameraDistance = 2 * w * dn.density }
                .shadow(9.dp, shape, ambientColor = Color.Black.copy(alpha = 0.07f), spotColor = Color.Black.copy(alpha = 0.07f))
                .clip(shape)
                .drawBehind {
                    if (shader != null && Build.VERSION.SDK_INT >= 33) drawGlassShader(shader, a, b, theta, p.toFloat(), tl)
                    else {   // 安卓 13 以下没有 AGSL：用三段渐变代替
                        val mixed = (0..2).map { i -> val x = glassRgb(a.c[i]); val y = glassRgb(b.c[i]); val t = p.toFloat()
                            Color(x[0] + (y[0] - x[0]) * t, x[1] + (y[1] - x[1]) * t, x[2] + (y[2] - x[2]) * t) }
                        drawRect(Brush.linearGradient(mixed))
                    }
                }
                .border(0.8.dp, Color.White.copy(alpha = 0.28f), shape)
                // 拖动 = 倾斜（松手弹回）；轻点 = 换下一套
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(); var dx = 0f; var dy = 0f
                        while (true) {
                            val c = awaitPointerEvent().changes.first()
                            dx = (c.position.x - down.position.x) / dn.density; dy = (c.position.y - down.position.y) / dn.density
                            model.target[0] = (dx / 150.0).coerceIn(-0.9, 0.9); model.target[1] = (dy / 150.0).coerceIn(-0.9, 0.9)
                            c.consume()
                            if (!c.pressed) break
                        }
                        model.target[0] = 0.0; model.target[1] = 0.0
                        if (abs(dx) + abs(dy) < 8 && model.next()) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                }
                .padding(start = (w * 0.062f).dp)
        ) {
            Column(Modifier.fillMaxHeight()) {
                Row(Modifier.padding(top = (h * 0.115f).dp), horizontalArrangement = Arrangement.spacedBy((w * 0.022f).dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("✱✱✱✱  ✱✱✱✱  ✱✱✱✱", style = white, fontSize = fsz(0.028f), fontWeight = FontWeight.Black)
                    Text(l4, style = white, fontSize = fsz(0.043f), fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
                }
                Text("余额", Modifier.padding(top = (h * 0.135f).dp).alpha(0.92f), style = white, fontSize = fsz(0.033f), fontWeight = FontWeight.Medium)
                Text(bal, Modifier.padding(top = (h * 0.005f).dp), style = white, fontSize = fsz(0.074f), fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                Spacer(Modifier.weight(1f))
                Text(tier, Modifier.padding(bottom = (h * 0.095f).dp).alpha(tierOp), style = white, fontSize = fsz(0.030f), fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            }
        }

        // 色块一排：间距 62，选中圈 52
        val k = minOf(1f, (W - 16f) / 248f)
        Box(Modifier.offset((W / 2 - 124).dp, (cy + h / 2 + 46 - 28).dp).size(248.dp, 56.dp).graphicsLayer { scaleX = k; scaleY = k }) {
            for (i in 0..3) {
                val s = if (i == ph.to) 1 - 0.07f * press else 1f
                Canvas(
                    Modifier.offset((9 + 62 * i).dp, 6.dp).size(44.dp).graphicsLayer { scaleX = s; scaleY = s }
                        .clickable(remember { MutableInteractionSource() }, null) { if (model.select(i)) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                ) { drawGlassSwatch(i) }
            }
            val rx = 5 + 62 * (ph.from + (ph.to - ph.from) * rp).toFloat()
            Box(Modifier.offset(rx.dp, 2.dp).size(52.dp).border(1.5.dp, Color(0xFF21262E), CircleShape))
        }
    }
}

// 四个色块的配色照搬参考实现（0 号用自己的三段绿，3 号是中心发散）
private fun DrawScope.drawGlassSwatch(i: Int) {
    val c = GlassSkins[i].c; val w = size.width; val h = size.height
    when (i) {
        0 -> drawCircle(Brush.linearGradient(listOf(glassColor(0x3F8F7EL), glassColor(0x7FAE6EL), glassColor(0x4F9A78L)), Offset.Zero, Offset(w, h)))
        1 -> drawCircle(Brush.linearGradient(listOf(glassColor(c[0]), glassColor(c[1]), glassColor(c[3])), Offset(0f, h * 0.3f), Offset(w, h * 0.7f)))
        2 -> drawCircle(Brush.linearGradient(listOf(glassColor(c[2]), glassColor(c[0]), glassColor(c[1]), glassColor(c[3])), Offset(0f, h * 0.2f), Offset(w, h * 0.8f)))
        else -> {
            drawCircle(glassColor(c[0]))
            drawCircle(Brush.radialGradient(listOf(glassColor(c[1]), glassColor(c[1], 0.6f), glassColor(c[0], 0f)), center, w / 2))
        }
    }
    drawCircle(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.28f), 0.5f to Color.Transparent))
}
