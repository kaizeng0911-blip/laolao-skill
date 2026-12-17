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

// Lucian UX/UI Prompt #180 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#180
import androidx.compose.foundation.border
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontFamily

// 盖章打卡。正式用时把 steps 换成你的三项任务
@Composable
fun StampCheckIn(steps: List<Pair<String, String>> = listOf("背单词" to "单词", "练听力" to "听力", "做复习" to "复习")) {
    val view = LocalView.current
    var done by remember { mutableStateOf(1) }
    val ink = Color(0xFF6A57D6); val muted = Color(0xFF8A849C)
    val labels = listOf("完成听力，盖章", "完成复习，盖章", "三项都完成了 · 重来")
    Box {
        Box(Modifier.matchParentSize().offset(5.dp, 5.dp).background(Color(0xFFE2DCF7), RoundedCornerShape(4.dp)))
        Column(Modifier.width(320.dp).background(Color.White, RoundedCornerShape(4.dp)).border(1.dp, Color(0xFFE4E0F0), RoundedCornerShape(4.dp)).padding(start = 19.dp, end = 19.dp, top = 22.dp, bottom = 20.dp)) {
            Text("12 月 14 日", color = muted, fontSize = 10.sp, fontFamily = FontFamily.Monospace, letterSpacing = 1.2.sp)
            Text("今日学习打卡", color = Color(0xFF1F1B2E), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 4.dp))
            Row(Modifier.fillMaxWidth().padding(vertical = 22.dp)) {
                steps.forEachIndexed { i, (name, seal) ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(name, color = muted, fontSize = 11.sp)
                        Spacer(Modifier.height(10.dp))
                        StampSeal(seal, i < done, ink)
                    }
                }
            }
            val last = done == 3
            Box(Modifier.align(Alignment.CenterHorizontally).widthIn(min = 150.dp).height(38.dp).clip(RoundedCornerShape(10.dp))
                .background(if (last) Brush.linearGradient(listOf(Color(0xFFEEEAFB), Color(0xFFEEEAFB))) else Brush.linearGradient(listOf(Color(0xFF9A82F5), Color(0xFF7C63E6))))
                .clickable {
                    done = if (done == 3) 1 else done + 1
                    view.performHapticFeedback(if (done == 3) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY)   // 原版没有震动，这里盖章时“咚”一下
                }.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                Text(labels[done - 1], color = if (last) ink else Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

// 一个章位：盖上时从 1.35 倍、斜 25°、透明 0.2，0.45 秒落到斜 12°
@Composable
private fun StampSeal(text: String, on: Boolean, ink: Color) {
    val land = remember { Animatable(1f) }
    LaunchedEffect(on) { if (on) { land.snapTo(0f); land.animateTo(1f, tween(450, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f))) } }
    val k = if (on) land.value else 1f
    Box(Modifier.size(54.dp).graphicsLayer {
        rotationZ = if (on) -25f + 13f * k else 0f
        val s = if (on) 1.35f - 0.35f * k else 1f; scaleX = s; scaleY = s
        alpha = if (on) 0.2f + 0.8f * k else 1f
    }, contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
            if (on) drawCircle(ink.copy(alpha = 0.09f))
            drawCircle(if (on) ink else Color(0xFFD9D4E8), style = Stroke(2.dp.toPx(), pathEffect = if (on) null else PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))))
        }
        Text(if (on) "$text✓" else text, color = if (on) ink else Color(0xFFB5AFC6), fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)
    }
}

// 用法：StampCheckIn()
