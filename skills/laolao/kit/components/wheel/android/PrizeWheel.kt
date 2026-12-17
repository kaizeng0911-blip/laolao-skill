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

// Lucian UX/UI Prompt #331 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#331
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sign

// 转盘抽奖。正式用时把 segs 换成你的奖品，结果最好由服务端决定
@Composable
fun PrizeWheel(segs: List<String> = listOf("主题", "没中", "贴纸", "书签", "没中", "徽章", "词书", "再来")) {
    val colors = listOf(Color(0xFFFF6B6B), Color(0xFF495057), Color(0xFFFCC419), Color(0xFF51CF66), Color(0xFF868E96), Color(0xFF4DABF7), Color(0xFFF783AC), Color(0xFF9775FA))
    val view = LocalView.current
    val density = LocalDensity.current.density
    val measurer = rememberTextMeasurer()
    val n = segs.size
    var ang by remember { mutableStateOf(0f) }
    var vel by remember { mutableStateOf(0f) }
    var flap by remember { mutableStateOf(0f) }
    var spinning by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var lastSeg by remember { mutableStateOf(0) }
    var result by remember { mutableStateOf<Int?>(null) }
    val hist = remember { ArrayDeque<Pair<Long, Float>>() }

    fun under(): Int { val a = ((-ang % 360f) + 360f) % 360f; return (a / (360f / n)).toInt() % n }
    fun checkSeg() {
        val seg = floor(ang / (360f / n)).toInt()
        if (seg != lastSeg) {
            flap = (-(if (vel == 0f) 1f else sign(vel)) * minOf(28f, 8f + abs(vel) / 40f)).coerceIn(-28f, 28f)
            lastSeg = seg
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)   // 原版没有震动，这里指针每拨过一格轻震一下
        }
    }
    fun start(v: Float) { result = null; vel = v; spinning = true }

    LaunchedEffect(spinning) {
        var last = withFrameNanos { it }
        while (spinning || abs(flap) > 0.3f) {
            withFrameNanos { t ->
                val dt = ((t - last) / 1e9f).coerceIn(0f, 0.033f); last = t
                if (spinning && !dragging) {
                    vel *= 0.42f.pow(dt)
                    if (abs(vel) < 260f) vel -= sign(vel) * 60f * dt
                    ang += vel * dt
                }
                checkSeg()
                flap *= 0.0005f.pow(dt)
                if (spinning && !dragging && abs(vel) < 6f) {
                    spinning = false; vel = 0f; result = under()
                    view.performHapticFeedback(if (segs[result!!] == "没中") HapticFeedbackConstants.KEYBOARD_TAP else HapticFeedbackConstants.CONFIRM)
                }
            }
        }
    }

    Box(Modifier.size(340.dp).clip(RoundedCornerShape(30.dp)).background(Brush.radialGradient(listOf(Color(0xFF7C63E6), Color(0xFF3F2C8F))))) {
        androidx.compose.foundation.Canvas(Modifier.align(Alignment.TopCenter).padding(top = 40.dp).size(240.dp)
            .semantics { contentDescription = "抽奖转盘" }
            .pointerInput(Unit) {
                var la = 0f
                fun angAt(o: Offset) = (atan2(o.y - size.height / 2f, o.x - size.width / 2f) * 180f / PI).toFloat()
                detectDragGestures(
                    onDragStart = { o -> dragging = true; spinning = false; vel = 0f; result = null; la = angAt(o); hist.clear(); hist.addLast(System.nanoTime() to ang) },
                    onDragEnd = {
                        dragging = false
                        val now = System.nanoTime()
                        val ref = hist.lastOrNull { now - it.first >= 120_000_000L } ?: hist.firstOrNull()
                        if (ref != null) {
                            val v = (ang - ref.second) / maxOf(0.05f, (now - ref.first) / 1e9f)
                            if (abs(v) > 120f) start((v * 1.3f).coerceIn(-1800f, 1800f))
                        }
                    }
                ) { ch, _ ->
                    val a = angAt(ch.position); var d = a - la; if (d > 180f) d -= 360f; if (d < -180f) d += 360f
                    la = a; ang += d
                    hist.addLast(System.nanoTime() to ang); if (hist.size > 40) hist.removeFirst()
                    checkSeg()
                }
            }) {
            val c = Offset(size.width / 2, size.height / 2); val R = size.width / 2 * 112f / 120f
            rotate(ang, c) {
                for (i in 0 until n) {
                    val a0 = i * 360f / n - 90f
                    val col = colors[i % colors.size]
                    val dim = result != null && result != i
                    drawArc(if (dim) col.copy(red = col.red * 0.75f, green = col.green * 0.75f, blue = col.blue * 0.75f) else col, a0, 360f / n, true, Offset(c.x - R, c.y - R), androidx.compose.ui.geometry.Size(R * 2, R * 2))
                    drawArc(Color.White, a0, 360f / n, true, Offset(c.x - R, c.y - R), androidx.compose.ui.geometry.Size(R * 2, R * 2), style = Stroke(2f * density))
                    rotate(a0 + 180f / n + 90f, c) {
                        val t = measurer.measure(segs[i], TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black))
                        drawText(t, topLeft = Offset(c.x - t.size.width / 2, c.y - 74f * density - t.size.height / 2))
                    }
                    val ad = a0 * PI.toFloat() / 180f
                    drawCircle(Color(0xFFFFF3BF), 3f * density, Offset(c.x + cos(ad) * (R - 6f * density), c.y + sin(ad) * (R - 6f * density)))
                }
                drawCircle(Color(0xFFFFD43B), R + 4f * density, c, style = Stroke(8f * density))
                drawCircle(Color.White, 22f * density, c)
                drawCircle(Color(0xFFFCC419), 12f * density, c)
            }
        }
        androidx.compose.foundation.Canvas(Modifier.align(Alignment.TopCenter).padding(top = 26.dp).size(26.dp, 36.dp)
            .graphicsLayer { rotationZ = flap; transformOrigin = TransformOrigin(0.5f, 8f / 36f) }) {
            val sx = size.width / 26f; val sy = size.height / 36f
            drawCircle(Color(0xFFF8F9FA), 7f * sx, Offset(13f * sx, 8f * sy))
            drawPath(Path().apply { moveTo(5f * sx, 10f * sy); lineTo(13f * sx, 34f * sy); lineTo(21f * sx, 10f * sy); close() }, Color(0xFFF8F9FA))
            drawCircle(Color(0xFFFA5252), 3f * sx, Offset(13f * sx, 8f * sy))
        }
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.clip(CircleShape).background(Color(0xFFFCC419)).clickable { if (!spinning) start(900f + (0..500).random()) }.padding(horizontal = 20.dp, vertical = 9.dp)) {
                Text("转一下", color = Color(0xFF3F2C8F), fontSize = 13.sp, fontWeight = FontWeight.Black)
            }
            val a by animateFloatAsState(if (result == null) 0f else 1f, tween(300), label = "r")
            Text(result?.let { "结果：" + segs[it] } ?: "", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.widthIn(min = 96.dp).graphicsLayer { alpha = a; translationY = (1f - a) * 6f * density })
        }
    }
}

// 用法：PrizeWheel()
