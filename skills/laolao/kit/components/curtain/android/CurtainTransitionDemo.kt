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

// Lucian UX/UI Prompt #321 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#321
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity

// 幕布转场。正式用时把 pages 换成你的页面
@Composable
fun CurtainTransitionDemo(pages: List<Triple<String, String, String>> = listOf(Triple("单词", "每天十分钟\n记住 10 个新词", "今日任务"), Triple("听力", "跟着对话\n练耳朵", "听力练习"), Triple("我的", "已经连续\n学习 12 天", "学习记录"))) {
    val view = LocalView.current
    val density = LocalDensity.current.density
    val scope = rememberCoroutineScope()
    var current by remember { mutableStateOf(0) }
    var marker by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var revealed by remember { mutableStateOf(true) }
    var label by remember { mutableStateOf("") }
    var labelOn by remember { mutableStateOf(false) }
    val curtain = remember { Animatable(1f) }   // 1 在下面，0 盖住，-1 掀到上面
    val tabs = remember { mutableStateMapOf<Int, androidx.compose.ui.geometry.Rect>() }
    val mkX by animateFloatAsState(tabs[marker]?.left ?: 0f, tween(450, easing = CubicBezierEasing(0.3f, 1.3f, 0.5f, 1f)), label = "x")
    val mkW by animateFloatAsState(tabs[marker]?.width ?: 0f, tween(450, easing = CubicBezierEasing(0.3f, 1.3f, 0.5f, 1f)), label = "w")
    val ink = Color(0xFF22201C); val accent = Color(0xFF7C63E6)
    val art = listOf(listOf(Color(0xFFF1D3B3), Color(0xFFC98F6A)), listOf(Color(0xFFB9D4C8), Color(0xFF4F7F6B)), listOf(Color(0xFFD6D0F0), Color(0xFF7C6FB8)))
    val curtainEase = CubicBezierEasing(0.7f, 0f, 0.2f, 1f)

    fun go(i: Int) {
        if (i == current || busy) return
        busy = true; marker = i; label = pages[i].first
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)   // 原版没有震动，这里点菜单换页时轻震一下
        scope.launch {
            curtain.snapTo(1f)
            launch { delay(250); labelOn = true }
            curtain.animateTo(0f, tween(500, easing = curtainEase))
            delay(20); current = i; revealed = false
            delay(380)
            labelOn = false; revealed = true
            curtain.animateTo(-1f, tween(550, easing = curtainEase))
            busy = false
        }
    }

    @Composable fun Rise(delayMs: Int, content: @Composable () -> Unit) {
        val p by animateFloatAsState(if (revealed) 1f else 0f, if (revealed) tween(700, delayMs, CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)) else snap(), label = "r")
        Box(Modifier.graphicsLayer { alpha = p; translationY = (1 - p) * 18f * density }) { content() }
    }

    Box(Modifier.size(340.dp).clip(RoundedCornerShape(30.dp)).background(Color(0xFFFBF7F2))) {
        Column(Modifier.fillMaxSize().padding(start = 18.dp, end = 18.dp, top = 66.dp, bottom = 18.dp)) {
            Rise(50) { Text(pages[current].third, color = accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp) }
            Rise(120) { Text(pages[current].second, color = ink, fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 6.dp)) }
            Spacer(Modifier.weight(1f))
            Rise(220) { Box(Modifier.fillMaxWidth().height(118.dp).clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(art[current % 3]))) }
        }
        // 幕布
        Box(Modifier.fillMaxSize().graphicsLayer { translationY = curtain.value * size.height * 1.01f }
            .background(Brush.linearGradient(listOf(Color(0xFF9A82F5), Color(0xFF6C8BFA)))), contentAlignment = Alignment.Center) {
            val a by animateFloatAsState(if (labelOn) 1f else 0f, tween(400), label = "l")
            Text(label, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black, modifier = Modifier.graphicsLayer { alpha = a; translationY = (1 - a) * 10f * density })
        }
        // 顶部菜单
        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("姥姥都能学", color = ink, fontSize = 13.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.weight(1f))
            Box(Modifier.clip(CircleShape).background(ink.copy(alpha = 0.06f)).padding(3.dp)) {
                Box(Modifier.graphicsLayer { translationX = mkX }.width(with(LocalDensity.current) { mkW.toDp() }).height(24.dp).clip(CircleShape).background(ink))
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    pages.forEachIndexed { i, p ->
                        val on = i == marker
                        val c by animateColorAsState(if (on) Color(0xFFFBF7F2) else Color(0xFF5E5850), tween(300), label = "c$i")
                        Box(Modifier.height(24.dp).onGloballyPositioned { tabs[i] = it.boundsInParent() }.clip(CircleShape).clickable(onClickLabel = p.first) { go(i) }.padding(horizontal = 11.dp), contentAlignment = Alignment.Center) {
                            Text(p.first, color = c, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

// 用法：CurtainTransitionDemo()
