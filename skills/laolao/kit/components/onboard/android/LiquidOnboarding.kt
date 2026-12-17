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

// Lucian UX/UI Prompt #383 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#383
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

// 液态波浪引导页。正式用时把 ObPage 换成你的引导内容，onFinish 里进入首页
data class ObPage(val title: String, val body: String, val color: Color, val shapes: List<List<Int>>, val square: Boolean)

val ObSamples = listOf(
    ObPage("每天十分钟", "每天背 10 个单词，慢慢来就好。", Color(0xFF7C63E6), listOf(listOf(60, 60, 50, 50), listOf(20, 30, 24, 24), listOf(118, 110, 30, 30)), false),
    ObPage("看得见进步", "学过多少单词、对了几道题，一眼就能看到。", Color(0xFF0C8599), listOf(listOf(20, 100, 26, 50), listOf(56, 70, 26, 80), listOf(92, 40, 26, 110), listOf(128, 86, 26, 64)), true),
    ObPage("和家人一起学", "和孙子孙女比一比，互相加油打气。", Color(0xFFE8590C), listOf(listOf(30, 50, 60, 60), listOf(80, 50, 60, 60), listOf(62, 112, 46, 46)), false)
)

@Composable
fun LiquidOnboarding(pages: List<ObPage> = ObSamples, onFinish: () -> Unit = {}) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current.density
    var cur by remember { mutableStateOf(0) }
    var next by remember { mutableStateOf(0) }
    var shown by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    val wave = remember { Animatable(0f) }
    val springy = CubicBezierEasing(0.34f, 1.45f, 0.64f, 1f)

    fun go(n: Int) {
        if (busy || n == cur) return
        busy = true; next = n; shown = false
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)   // 原版没有震动，这里翻页时轻震一下
        scope.launch {
            wave.snapTo(0f)
            wave.animateTo(1f, tween(1100, easing = LinearEasing))   // 缓动在下面画浪的时候算
            cur = n; wave.snapTo(0f); shown = true; busy = false
        }
    }

    Box(Modifier.size(300.dp, 500.dp).clip(RoundedCornerShape(36.dp)).background(pages[cur].color)) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val k = wave.value
            if (k <= 0f) return@Canvas
            val sx = size.width / 300f; val sy = size.height / 500f
            val e = if (k < 0.5f) 2 * k * k else 1 - (-2 * k + 2).pow(2) / 2
            val y = 520f - e * 600f; val amp = 26f * sin(k * PI.toFloat())
            val p = Path().apply {
                moveTo(0f, 520f * sy)
                var x = 0f
                while (x <= 300f) { lineTo(x * sx, (y + sin(x / 38f + k * 9f) * amp + sin(x / 17f - k * 6f) * amp * 0.35f) * sy); x += 10f }
                lineTo(300f * sx, 520f * sy); close()
            }
            drawPath(p, pages[next].color)
        }
        Column(Modifier.fillMaxSize().padding(top = 70.dp, start = 26.dp, end = 26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            listOf(0, 60, 120).forEachIndexed { idx, delayMs ->
                val a by animateFloatAsState(if (shown) 1f else 0f, if (shown) tween(450, delayMs) else tween(300), label = "a$idx")
                val dy by animateFloatAsState(if (shown) 0f else -20f, if (shown) tween(700, delayMs, springy) else tween(300), label = "y$idx")
                val m = Modifier.graphicsLayer { alpha = a; translationY = dy * density }
                when (idx) {
                    0 -> Box(m.size(170.dp)) {
                        pages[cur].shapes.forEachIndexed { k, s ->
                            Box(Modifier.offset(s[0].dp, s[1].dp).size(s[2].dp, s[3].dp)
                                .clip(if (pages[cur].square) RoundedCornerShape(10.dp) else CircleShape).background(Color.White.copy(alpha = 0.9f * (1f - k * 0.2f))))
                        }
                    }
                    1 -> Text(pages[cur].title, m.padding(top = 30.dp), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
                    else -> Text(pages[cur].body, m.padding(top = 10.dp), color = Color.White.copy(alpha = 0.85f), fontSize = 14.5.sp, lineHeight = 23.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
        }
        Text("跳过", Modifier.align(Alignment.TopEnd).padding(18.dp).clickable { go(pages.size - 1) }, color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 26.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                pages.indices.forEach { i ->
                    val w by animateDpAsState(if (i == cur) 24.dp else 8.dp, tween(450, easing = springy), label = "d$i")
                    Box(Modifier.size(w, 8.dp).clip(CircleShape).background(Color.White.copy(alpha = if (i == cur) 1f else 0.4f)))
                }
            }
            val last = cur == pages.size - 1
            Box(Modifier.height(46.dp).clip(CircleShape).background(Color.White).clickable { if (last) onFinish() else go(cur + 1) }.padding(horizontal = 22.dp), contentAlignment = Alignment.Center) {
                Text(if (last) "开始学习" else "下一步", color = pages[cur].color, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

// 用法：LiquidOnboarding { 进入首页() }
