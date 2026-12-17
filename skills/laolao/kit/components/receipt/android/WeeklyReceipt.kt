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

// Lucian UX/UI Prompt #200 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#200
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle

// 小票下沿的锯齿：底边在 97% 和 100% 之间来回，每 5% 一个齿
private val ReceiptShape = GenericShape { size, _ ->
    moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width, size.height * 0.97f)
    for (k in 19 downTo 0) { lineTo(size.width * k / 20f + size.width / 40f, size.height); lineTo(size.width * k / 20f, size.height * 0.97f) }
    close()
}

// 折叠小票。正式用时把数据换成真实的本周统计
@Composable
fun WeeklyReceipt(total: Int = 86, lines: List<Pair<String, String>> = listOf("NEW WORDS × 40" to "40", "REVIEW × 46" to "46", "LISTENING × 3" to "24 min"), accuracy: String = "92%") {
    val view = LocalView.current
    var open by remember { mutableStateOf(false) }
    val ink = Color(0xFF3D3C31); val dash = Color(0xFF999580)
    val dashed = Modifier.drawBehind {
        val e = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))
        drawLine(dash, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx(), pathEffect = e)
        drawLine(dash, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx(), pathEffect = e)
    }
    Column(Modifier.width(250.dp).shadow(9.dp, ReceiptShape).clip(ReceiptShape).background(Color(0xFFF4EDDA)).padding(start = 25.dp, end = 25.dp, top = 25.dp, bottom = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("This week.", color = ink, fontSize = 29.sp, fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic)
        Spacer(Modifier.height(18.dp))
        Text("本周已学", color = Color(0xFF5D5B4F), fontSize = 11.sp, fontFamily = FontFamily.Monospace, letterSpacing = 1.1.sp)
        Row(verticalAlignment = Alignment.Bottom) { Text("$total", color = ink, fontSize = 34.sp, fontFamily = FontFamily.Serif); Text(" 词", color = ink, fontSize = 12.sp, modifier = Modifier.padding(bottom = 7.dp)) }
        Spacer(Modifier.height(20.dp))
        Box(Modifier.fillMaxWidth().height(32.dp).then(dashed).clickable { open = !open; view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }, contentAlignment = Alignment.Center) {   // 原版没有震动，这里展开 / 折回时轻震一下
            Text(if (open) "收起 ↑" else "明细 ↓", color = Color(0xFF514D3F), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        }
        AnimatedVisibility(open, enter = expandVertically(tween(450, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)), expandFrom = Alignment.Top), exit = shrinkVertically(tween(450, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)), shrinkTowards = Alignment.Top)) {
            Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                lines.forEach { (l, r) -> Row(Modifier.fillMaxWidth()) { Text(l, color = ink, fontSize = 10.sp, fontFamily = FontFamily.Monospace); Spacer(Modifier.weight(1f)); Text(r, color = ink, fontSize = 10.sp, fontFamily = FontFamily.Monospace) } }
                Row(Modifier.fillMaxWidth().drawBehind { drawLine(dash, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))) }.padding(top = 8.dp)) {
                    Text("正确率", color = ink, fontSize = 10.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.weight(1f)); Text(accuracy, color = ink, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
                Text("THANK YOU · 下周见", color = Color(0xFF7A7766), fontSize = 9.sp, fontFamily = FontFamily.Monospace, letterSpacing = 2.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp))
            }
        }
    }
}

// 用法：WeeklyReceipt()
