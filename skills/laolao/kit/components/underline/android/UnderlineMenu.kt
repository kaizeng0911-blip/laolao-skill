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

// Lucian UX/UI Prompt #373 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#373
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect

// 五种下划线。正式用时把 links 换成你的菜单
@Composable
fun UnderlineMenu(links: List<Pair<String, String>> = listOf("首页" to "从左划过", "单词" to "中间展开", "听力" to "变成波浪", "口语" to "两条交叉", "我的" to "圆点拉长"), onSelect: (Int) -> Unit = {}) {
    val view = LocalView.current
    var on by remember { mutableStateOf(-1) }
    val c = Color(0xFF7C63E6); val pink = Color(0xFFF06595)
    val flow = rememberInfiniteTransition(label = "f").animateFloat(0f, 1f, infiniteRepeatable(tween(1000, easing = LinearEasing)), label = "p")
    Column(Modifier.width(340.dp).clip(RoundedCornerShape(30.dp)).background(Color(0xFFFFFDF7)).padding(horizontal = 28.dp, vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("菜单", color = Color(0xFFA19D92), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.7.sp)
        links.forEachIndexed { i, (t, hint) ->
            val active = on == i
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Box(Modifier.clickable { on = i; onSelect(i); view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }.padding(top = 4.dp, bottom = 8.dp)) {   // 原版没有震动，这里选中时轻震
                    Text(t, color = Color(0xFF1C1A2E), fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                    val k = when (i % 5) { 0 -> tween<Float>(350, easing = CubicBezierEasing(0.6f, 0f, 0.2f, 1f)); 1 -> tween(400, easing = CubicBezierEasing(0.3f, 1.4f, 0.5f, 1f)); 3 -> tween(450, easing = CubicBezierEasing(0.6f, 0f, 0.2f, 1f)); else -> tween(500, easing = CubicBezierEasing(0.3f, 1.6f, 0.5f, 1f)) }
                    val p by animateFloatAsState(if (active) 1f else 0f, k, label = "u$i")
                    androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
                        val y = size.height + 2.dp.toPx() - 8.dp.toPx() + 6.dp.toPx(); val w = size.width; val th = 3.dp.toPx()
                        when (i % 5) {
                            0 -> { val l = if (active) 0f else w * (1 - p); drawLine(c, Offset(l, y), Offset(l + w * p, y), th, StrokeCap.Round) }   // 进来从左、出去往右
                            1 -> drawLine(c, Offset(w / 2 * (1 - p), y), Offset(w / 2 * (1 + p), y), th, StrokeCap.Round)
                            2 -> if (!active) drawLine(c, Offset(0f, y), Offset(w, y), th) else {
                                val path = Path(); val wl = 20.dp.toPx(); val a = 6.dp.toPx(); var x = -wl * flow.value
                                path.moveTo(x, y)
                                while (x < w + wl) { path.quadraticTo(x + wl / 4, y - a, x + wl / 2, y); path.quadraticTo(x + wl * 3 / 4, y + a, x + wl, y); x += wl }
                                clipRect { drawPath(path, c, style = Stroke(2.6f * density, cap = StrokeCap.Round)) }
                            }
                            3 -> { drawLine(pink, Offset(w * (1 - p), y - 4.dp.toPx()), Offset(w, y - 4.dp.toPx()), 2.dp.toPx()); drawLine(c, Offset(0f, y), Offset(w * p, y), 2.dp.toPx()) }
                            else -> { val d = 6.dp.toPx(); drawRoundRect(c, Offset(0f, y - d / 2), androidx.compose.ui.geometry.Size(d + (w - d) * p, d), androidx.compose.ui.geometry.CornerRadius(d / 2)) }
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(hint, color = Color(0xFFB5B1A6), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 14.dp))
            }
        }
    }
}

// 用法：UnderlineMenu { 跳转(it) }
