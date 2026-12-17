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

// 照 React Bits「GooeyNav」移植（MIT 协议）· https://reactbits.dev
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// 黏液导航栏。正式用时把 items 换成真实的标签，onChange 里切换页面
// 图标 MenuBook / Headphones / Mic 在 material-icons-extended 里，要加这个依赖（或换成自己的图标）
private class GnDrop(var x: Float, var y: Float, val mass: Float, val size: Float, val source: Int, var index: Int, val leave: Long, val tint: Int) {
    var vx = 0f; var vy = 0f; var given = 0f; var emerged = 0f; var absorbed = 0f; var state = 0   // 0 等待 1 飞 2 被吸收
    var start = 0L; var duration = 0f; var path = FloatArray(8)
}
private class GnPill { var mass = 0f; var scale = 0f; var velocity = 0f; var outgoing = 0f }

@Composable
fun GooeyNavBar(items: List<Pair<String, ImageVector>> = listOf("单词" to Icons.Rounded.MenuBook, "听力" to Icons.Rounded.Headphones, "口语" to Icons.Rounded.Mic, "我的" to Icons.Rounded.Person), onChange: (Int) -> Unit = {}) {
    val view = LocalView.current
    val density = LocalDensity.current.density
    var current by remember { mutableStateOf(0) }
    val rects = remember { mutableStateMapOf<Int, Rect>() }
    val pills = remember { mutableMapOf(0 to GnPill().apply { mass = 1f; scale = 1f }) }
    val drops = remember { mutableListOf<GnDrop>() }
    var frame by remember { mutableStateOf(0L) }
    val pillColor = Color(0xFF7C63E6)
    val tints = listOf(Color(0xFFA897FF), Color(0xFF7FB2FF), Color(0xFF5FD3BA))
    val h = 38f * density

    fun shape(i: Int, amount: Float): Rect? {
        val r = rects[i] ?: return null
        if (amount <= 0.002f) return null
        val hh = r.height * minOf(1.08f, 0.42f + 0.58f * sqrt(maxOf(0f, amount)))
        val w = maxOf(hh, r.width * maxOf(0f, amount).pow(0.75f))
        return Rect(r.center.x - w / 2, r.center.y - hh / 2, r.center.x + w / 2, r.center.y + hh / 2)
    }
    fun plan(d: GnDrop, now: Long, fresh: Boolean) {
        val r = rects[d.index] ?: return
        val ex = r.center.x + (Random.nextFloat() - 0.5f) * r.width * 0.45f; val ey = r.center.y + (Random.nextFloat() - 0.5f) * r.height * 0.2f
        val dur = maxOf(0.15f, 0.6f * (0.62f + Random.nextFloat() * 0.32f) + (Random.nextFloat() - 0.5f) * 0.3f * 0.6f)
        val out = Random.nextFloat() * 6.2832f; val into = Random.nextFloat() * 6.2832f
        val reach = 56f * density; val burst = reach * (0.7f + Random.nextFloat() * 0.6f); val swing = reach * (0.55f + Random.nextFloat() * 0.55f); val carry = minOf(dur / 3, 0.12f)
        d.start = now; d.duration = dur
        d.path = floatArrayOf(d.x, d.y, if (fresh) d.x + cos(out) * burst * 1.6f else d.x + d.vx * carry, if (fresh) d.y + sin(out) * burst * 1.6f else d.y + d.vy * carry,
            ex + cos(into) * swing * 1.5f, ey + sin(into) * swing * 1.5f, ex, ey)
    }
    fun go(i: Int) {
        val now = System.nanoTime()
        pills.getOrPut(i) { GnPill() }
        drops.forEach { d -> d.index = i; if (d.state != 0) { d.state = 1; plan(d, now, false) } }
        pills.filterKeys { it != i }.forEach { (from, src) ->
            val r = rects[from] ?: return@forEach
            val avail = src.mass - src.outgoing
            if (avail <= 0.002f) return@forEach
            val count = minOf(32 - drops.size, maxOf(1, (15 * avail).roundToInt()))
            repeat(count) {
                val m = avail / count; src.outgoing += m
                drops += GnDrop(r.center.x + (Random.nextFloat() - 0.5f) * r.width * 0.6f, r.center.y + (Random.nextFloat() - 0.5f) * r.height * 0.3f,
                    m, 0.8f + Random.nextFloat() * 0.4f, from, i, now + (Random.nextFloat() * 96e6f).toLong(), Random.nextInt(3))
            }
        }
    }
    // 每帧推进：照网页版 frame()
    LaunchedEffect(Unit) {
        var last = System.nanoTime()
        while (true) withFrameNanos { now ->
            val dt = minOf(0.05f, (now - last) / 1e9f); last = now
            val it = drops.listIterator(drops.size)
            while (it.hasPrevious()) {
                val d = it.previous()
                if (d.state == 0) { if (now < d.leave) continue; d.state = 1; plan(d, now, true) }
                if (d.state == 1) {
                    d.emerged = minOf(1f, d.emerged + dt / 0.09f)
                    pills[d.source]?.let { s -> if (d.given < d.mass) { val st = minOf(d.mass * (dt / 0.09f), d.mass - d.given); s.mass = maxOf(0f, s.mass - st); s.outgoing = maxOf(0f, s.outgoing - st); d.given += st } }
                    val t = ((now - d.start) / 1e9f / d.duration).coerceIn(0f, 1f)
                    val e = if (t < 0.5f) 4 * t * t * t else 1 - (-2 * t + 2).pow(3) / 2
                    val u = 1 - e; val p = d.path
                    val x = u * u * u * p[0] + 3 * u * u * e * p[2] + 3 * u * e * e * p[4] + e * e * e * p[6]
                    val y = u * u * u * p[1] + 3 * u * u * e * p[3] + 3 * u * e * e * p[5] + e * e * e * p[7]
                    if (dt > 0) { d.vx = (x - d.x) / dt; d.vy = (y - d.y) / dt }
                    d.x = x; d.y = y
                    if (t >= 1) d.state = 2
                }
                if (d.state == 2) {
                    val st = minOf(1 - d.absorbed, dt / 0.12f); d.absorbed += st; d.vx *= 0.8f; d.vy *= 0.8f
                    val host = pills.getOrPut(d.index) { GnPill() }; host.mass = minOf(1f, host.mass + d.mass * st)
                    if (d.absorbed >= 1) it.remove()
                }
            }
            val zeta = 1 - 0.72f * 0.5f; val omega = 26f
            val steps = maxOf(1, kotlin.math.ceil(dt / (1f / 240f)).toInt()); val hs = dt / steps
            pills.entries.removeAll { (i, s) ->
                repeat(steps) { s.velocity += (omega * omega * (s.mass - s.scale) - 2 * zeta * omega * s.velocity) * hs; s.scale += s.velocity * hs }
                i != current && s.mass <= 0.002f && s.outgoing <= 0.002f && kotlin.math.abs(s.scale) < 0.004f
            }
            frame = now
        }
    }

    // 黏液：模糊后用颜色矩阵把透明度拉陡（×20 − 9），挨得近的形状就连成一片。安卓 12 以下没有 RenderEffect，就不融合
    val goo = if (Build.VERSION.SDK_INT >= 31) RenderEffect.createColorFilterEffect(
        ColorMatrixColorFilter(ColorMatrix(floatArrayOf(1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 20f, -9f * 255f))),
        RenderEffect.createBlurEffect(6f * density, 6f * density, Shader.TileMode.DECAL)).asComposeRenderEffect() else null

    Box(Modifier.shadow(18.dp, CircleShape, ambientColor = Color(0x553C288C), spotColor = Color(0x553C288C)).clip(CircleShape).background(Color(0xC7FFFFFF)).border(1.dp, Color(0x12000000), CircleShape).padding(6.dp)) {
        androidx.compose.foundation.Canvas(Modifier.matchParentSize().graphicsLayer { renderEffect = goo }) {
            frame
            pills.forEach { (i, s) -> shape(i, s.scale)?.let { r -> drawRoundRect(pillColor, r.topLeft, r.size, CornerRadius(r.height / 2)) } }
            drops.forEach { d ->
                if (d.state == 0) return@forEach
                val rad = 0.26f * h * d.size * minOf(d.emerged, 1 - d.absorbed)
                if (rad > 0.05f) drawCircle(if (d.state == 1) tints[d.tint] else pillColor, rad, Offset(d.x, d.y))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            items.forEachIndexed { i, (label, icon) ->
                val on = i == current
                val ink by animateColorAsState(if (on) Color.White else Color(0x9E27272A), tween(250), label = "c$i")
                Row(Modifier.height(38.dp).clip(CircleShape).onGloballyPositioned { rects[i] = it.boundsInParent() }
                    .clickable(onClickLabel = label) {
                        if (i != current) { current = i; go(i); onChange(i); view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) }   // 原版没有震动，这里切换标签时轻震一下
                    }.padding(horizontal = 15.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(17.dp))
                    Text(label, color = ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// 用法：GooeyNavBar { 切换到第 it 页() }
