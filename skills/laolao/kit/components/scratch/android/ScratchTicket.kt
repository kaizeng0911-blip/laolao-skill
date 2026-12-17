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

// Lucian UX/UI Prompt #320 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#320
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.gestures.detectDragGestures
import kotlin.math.hypot

// 刮刮卡。正式用时把 prizes 换成你的奖品（第三项 true 表示中奖），结果最好由服务端决定
@Composable
fun ScratchTicket(prizes: List<Triple<String, String, Boolean>> = listOf(Triple("一等奖", "限定主题皮肤", true), Triple("没中奖", "下次再来", false), Triple("二等奖", "单词贴纸一套", true), Triple("幸运奖", "闪光徽章一枚", true))) {
    val view = LocalView.current
    val density = LocalDensity.current.density
    val measurer = rememberTextMeasurer()
    var pi by remember { mutableStateOf(0) }
    val strokes = remember { mutableStateListOf<Path>() }
    var version by remember { mutableStateOf(0) }       // 擦过以后让画布重画
    val cleared = remember { mutableStateMapOf<Int, Boolean>() }
    var done by remember { mutableStateOf(false) }
    val cols = 30; val rows = 19; val W = 240f; val H = 150f
    val p = prizes[pi % prizes.size]
    val foilA by animateFloatAsState(if (done) 0f else 1f, tween(500), label = "f")
    val pop by animateFloatAsState(if (done) 1f else 0.4f, if (done) tween(600, easing = CubicBezierEasing(0.3f, 1.8f, 0.5f, 1f)) else snap(), label = "p")

    fun reveal() {
        if (done) return
        done = true
        if (p.third) view.performHapticFeedback(HapticFeedbackConstants.CONFIRM) else view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)   // 原版没有震动，这里中奖时“确认”震，没中轻震
    }
    fun mark(x: Float, y: Float) {
        val r = 13f; val cw = W / cols; val ch = H / rows
        for (c in ((x - r) / cw).toInt().coerceIn(0, cols - 1)..((x + r) / cw).toInt().coerceIn(0, cols - 1))
            for (rr in ((y - r) / ch).toInt().coerceIn(0, rows - 1)..((y + r) / ch).toInt().coerceIn(0, rows - 1))
                if (hypot((c + 0.5f) * cw - x, (rr + 0.5f) * ch - y) < r) cleared[rr * cols + c] = true
        if (cleared.size % 6 == 0) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)   // 刮的时候沙沙地轻震
        if (cleared.size.toFloat() / (cols * rows) > 0.55f) reveal()
    }

    Box(Modifier.size(340.dp).clip(RoundedCornerShape(30.dp)).background(Brush.radialGradient(listOf(Color(0xFFFFF3BF), Color(0xFFFFD8A8))))) {
        Box(Modifier.padding(start = 30.dp, top = 44.dp).size(280.dp, 230.dp).shadow(14.dp, RoundedCornerShape(20.dp)).clip(RoundedCornerShape(20.dp)).background(Color.White)) {
            Box(Modifier.fillMaxWidth().height(44.dp).background(Color(0xFFFD7E14)), contentAlignment = Alignment.Center) {
                Text("幸运刮刮卡", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black, letterSpacing = 1.1.sp)
            }
            Box(Modifier.padding(start = 20.dp, top = 60.dp).size(W.dp, H.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFFFF9DB)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(p.first, color = Color(0xFFE8590C), fontSize = 34.sp, fontWeight = FontWeight.Black, modifier = Modifier.graphicsLayer { scaleX = pop; scaleY = pop })
                    Text(p.second, color = Color(0xFF3B2A12), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                // 涂层：先画银色，再用 BlendMode.Clear 按手指走过的路径擦掉（要放在离屏图层里才擦得透）
                androidx.compose.foundation.Canvas(Modifier.matchParentSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen; alpha = foilA }
                    .pointerInput(pi) {
                        detectDragGestures(onDragStart = { o -> if (!done) { strokes.add(Path().apply { moveTo(o.x, o.y); lineTo(o.x + 0.1f, o.y) }); version++; mark(o.x / density, o.y / density) } }) { ch, _ ->
                            if (done) return@detectDragGestures
                            strokes.lastOrNull()?.lineTo(ch.position.x, ch.position.y); version++
                            mark(ch.position.x / density, ch.position.y / density)
                        }
                    }) {
                    version
                    drawRect(Brush.linearGradient(0f to Color(0xFFCED4DA), 0.45f to Color(0xFFF1F3F5), 0.55f to Color(0xFFADB5BD), 1f to Color(0xFFDEE2E6), start = Offset.Zero, end = Offset(size.width, size.height)))
                    var k = -size.height
                    while (k < size.width) { drawLine(Color(0x59868E96), Offset(k, 0f), Offset(k + size.height, size.height), 1f); k += 9f * density }
                    val t = measurer.measure("刮这里", TextStyle(color = Color(0xFF868E96), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold))
                    drawText(t, topLeft = Offset((size.width - t.size.width) / 2, (size.height - t.size.height) / 2))
                    strokes.forEach { drawPath(it, Color.Black, style = Stroke(26f * density, cap = StrokeCap.Round, join = StrokeJoin.Round), blendMode = BlendMode.Clear) }
                }
            }
        }
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 30.dp, end = 30.dp, bottom = 22.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("已刮 ${if (done) 100 else cleared.size * 100 / (cols * rows)}%", color = Color(0xFF8A5A1E), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Box(Modifier.clip(CircleShape).background(Color(0xFF3B2A12)).clickable { pi++; strokes.clear(); cleared.clear(); done = false; version++ }.padding(horizontal = 14.dp, vertical = 7.dp)) {
                Text("换一张", color = Color(0xFFFFF3BF), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

// 用法：ScratchTicket()
