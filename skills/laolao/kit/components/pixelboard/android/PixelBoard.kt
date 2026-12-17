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

// Lucian UX/UI Prompt #113 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#113
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.positionChange

// 像素画板。正式用时把 initial 换成你的初始图案（0–63 的格子编号）
@Composable
fun PixelBoard(initial: Set<Int> = setOf(10, 11, 12, 13, 17, 22, 25, 30, 33, 38, 41, 46, 50, 51, 52, 53)) {
    val view = LocalView.current
    val pixels = remember { mutableStateListOf<Int>().apply { addAll(initial) } }
    val accent = Color(0xFF7C63E6)
    fun set(i: Int, draw: Boolean) {
        if (draw == (i in pixels)) return
        if (draw) pixels.add(i) else pixels.remove(i)
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)   // 原版没有震动，这里每改一格轻震一下
    }
    Column(Modifier.width(272.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.Bottom) {
            Text("画一个单词图标", color = Color(0xFF1F1B2E), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.weight(1f))
            Text("${pixels.size} 格", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Box(Modifier.fillMaxWidth().aspectRatio(1f).shadow(12.dp, RoundedCornerShape(6.dp)).clip(RoundedCornerShape(6.dp)).background(Color.White).padding(5.dp)
            .background(Color(0xFFE4E0F0)).padding(2.dp)
            .pointerInput(Unit) {
                val step = size.width / 8f
                fun at(o: Offset): Int? { val c = (o.x / step).toInt(); val r = (o.y / step).toInt(); return if (c in 0..7 && r in 0..7) r * 8 + c else null }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val first = at(down.position) ?: return@awaitEachGesture
                    val draw = first !in pixels   // 第一下决定这一笔是涂还是擦
                    set(first, draw)
                    while (true) {
                        val e = awaitPointerEvent(); val ch = e.changes.firstOrNull() ?: break
                        if (!ch.pressed) break
                        at(ch.position)?.let { set(it, draw) }
                        if (ch.positionChange() != Offset.Zero) ch.consume()
                    }
                }
            }) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                for (r in 0 until 8) Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (c in 0 until 8) {
                        val on = (r * 8 + c) in pixels
                        val s by animateFloatAsState(if (on) 1f else 0.6f, spring(dampingRatio = 0.5f, stiffness = 900f), label = "p")
                        Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(Color.White)) {
                            if (on) Box(Modifier.fillMaxSize().graphicsLayer { scaleX = s; scaleY = s }.background(Brush.linearGradient(listOf(Color(0xFFA897FF), accent))))
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("点格子涂色，按住拖可以连着涂", color = Color(0xFF8A849C), fontSize = 11.sp)
            Spacer(Modifier.weight(1f))
            Text("还原", color = Color(0xFF6A57D6), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.clip(CircleShape).background(Color(0xFFEEEAFB)).clickable { pixels.clear(); pixels.addAll(initial); view.performHapticFeedback(HapticFeedbackConstants.CONFIRM) }.padding(horizontal = 12.dp, vertical = 5.dp))
        }
    }
}

// 用法：PixelBoard()
