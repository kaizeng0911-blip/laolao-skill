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

// Lucian UX/UI Prompt #409 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#409
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt

// 饼干 Cookie 弹窗：点「允许」饼干被咬一口、碎屑滚落，卡片缩成「谢谢你」小药丸飘走；
// 点「仅必要」饼干缩成碎屑，卡片缩成小圆点悄悄收起。之后重新出现（演示用，正式用时改成真的关掉）
private val CkInk = Color(0xFF16151B)
private val CkInk3 = Color(0xFF8E8A97)
private val CkSurface2 = Color(0xFFF5F3EF)
private val CkSpring = CubicBezierEasing(0.34f, 1.45f, 0.64f, 1f)
private val CkPop = CubicBezierEasing(0.3f, 1.6f, 0.5f, 1f)
private val CkChips = listOf(Triple(22f, 22f, 3.2f), Triple(39.5f, 17f, 2.4f), Triple(44f, 36f, 3f), Triple(27f, 40f, 2.9f), Triple(14f, 32f, 1.9f), Triple(35f, 51f, 1.9f), Triple(51f, 25.5f, 1.4f), Triple(33f, 28f, 1.6f))
private val CkBite = listOf(Triple(55f, 9f, 10f), Triple(60.5f, 21f, 7.2f), Triple(45.5f, 3f, 7f))
// [x, y, 大小, 横向位移, 纵向位移, 旋转]
private val CkCrumbs = listOf(listOf(64f, 13f, 10f, 18f, 118f, 230f), listOf(73f, 23f, 8f, 34f, 104f, -180f), listOf(58f, 6f, 9f, -10f, 128f, 260f), listOf(79f, 31f, 7f, 42f, 92f, -140f), listOf(68f, 10f, 8f, 6f, 136f, 200f), listOf(56f, 19f, 7f, -22f, 112f, -230f))

@Composable
fun CookieConsent(onAllow: () -> Unit = {}, onEssential: () -> Unit = {}) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var phase by remember { mutableStateOf("idle") }     // idle / bite / pill / fly / tiny / dot / tuck
    val bite = remember { Animatable(0f) }
    val fall = remember { Animatable(0f) }
    val enter = remember { Animatable(1f) }
    val wobble = remember { Animatable(0f) }
    val small = phase in listOf("pill", "fly", "dot", "tuck")
    val dot = phase == "dot" || phase == "tuck"
    val cardW by animateDpAsState(if (dot) 40.dp else if (small) 118.dp else 300.dp, tween(600, easing = CkSpring), label = "w")
    val ckScale by animateFloatAsState(if (phase in listOf("tiny", "dot", "tuck")) 0.2f else if (small) 0.24f else 1f, tween(650, easing = CkSpring), label = "s")
    val ckTurn by animateFloatAsState(if (phase in listOf("tiny", "dot", "tuck")) -30f else if (small) -10f else 0f, tween(650, easing = CkSpring), label = "r")
    val ckX by animateDpAsState(if (phase == "pill" || phase == "fly") -cardW / 2 + 24.dp else 0.dp, tween(650, easing = CkSpring), label = "x")
    val ckY by animateDpAsState(if (small) 20.dp else 0.dp, tween(650, easing = CkSpring), label = "y")
    val leave by animateFloatAsState(if (phase == "fly" || phase == "tuck") 1f else 0f,
        if (phase == "fly") tween(700, easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)) else if (phase == "tuck") tween(550, easing = CubicBezierEasing(0.5f, 0f, 0.75f, 0f)) else snap(), label = "leave")

    LaunchedEffect(Unit) {   // 隔一会儿轻轻晃一下
        while (true) { delay(3600); if (phase == "idle") { wobble.animateTo(-5f, tween(220)); wobble.animateTo(0f, spring(0.3f, 300f)) } }
    }
    fun comeBack() = scope.launch {
        phase = "idle"; bite.snapTo(0f); fall.snapTo(0f); enter.snapTo(0f)
        enter.animateTo(1f, tween(700, easing = CkSpring))
    }
    fun allow() {
        if (phase != "idle") return
        onAllow(); view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        phase = "bite"
        scope.launch { bite.animateTo(1f, tween(340, easing = CkPop)) }
        scope.launch { fall.animateTo(1f, tween(1100, easing = LinearEasing)) }
        scope.launch { delay(1250); phase = "pill"; delay(1200); phase = "fly"; delay(700); comeBack() }
    }
    fun essential() {
        if (phase != "idle") return
        onEssential(); view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        phase = "tiny"
        scope.launch { delay(560); phase = "dot"; delay(990); phase = "tuck"; delay(800); comeBack() }
    }

    Box(
        Modifier
            .padding(top = 46.dp)
            .graphicsLayer {
                val e = enter.value
                val l = leave
                translationY = ((1 - e) * 16f + if (phase == "tuck") l * 18f else -l * 30f) * density
                val s = (0.94f + 0.06f * e) * (1f - l * if (phase == "tuck") 0.25f else 0.04f)
                scaleX = s; scaleY = s
                alpha = e.coerceIn(0f, 1f) * (1f - l)
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            Modifier
                .width(cardW)
                .then(if (small) Modifier.height(40.dp) else Modifier)
                .clip(RoundedCornerShape(if (small) 20.dp else 22.dp))
                .background(Color.White),
            contentAlignment = Alignment.CenterStart
        ) {
            if (!small) Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 54.dp, bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("可以用 Cookie 吗？", color = CkInk, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text("只用来让你用得更顺手。", color = CkInk3, fontSize = 12.5.sp, modifier = Modifier.padding(top = 4.dp))
                Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(11.dp)).background(CkSurface2).clickable { essential() }, contentAlignment = Alignment.Center) {
                        Text("仅必要", color = CkInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Box(Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(11.dp)).background(Brush.linearGradient(listOf(Color(0xFFA897FF), Color(0xFF7FB2FF), Color(0xFF5FD3BA)))).clickable { allow() }, contentAlignment = Alignment.Center) {
                        Text("允许", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            if (phase == "pill" || phase == "fly") Text("谢谢你", color = CkInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 42.dp))
        }
        // 饼干和碎屑（同一个 88 × 88 的画布，坐在卡片上沿）
        Canvas(
            Modifier
                .offset { IntOffset(ckX.roundToPx(), (-44).dp.roundToPx() + ckY.roundToPx()) }
                .size(88.dp)
                .graphicsLayer { scaleX = ckScale; scaleY = ckScale; rotationZ = ckTurn + wobble.value }
        ) {
            val k = size.width / 64f
            val b = bite.value
            drawIntoCanvas { c ->
                c.saveLayer(androidx.compose.ui.geometry.Rect(Offset.Zero, size), androidx.compose.ui.graphics.Paint())
                drawCircle(Brush.radialGradient(listOf(Color(0xFFF5CF8E), Color(0xFFE2A95E), Color(0xFFBC7A3A)), Offset(24f * k, 20f * k), 46f * k), 27.2f * k, Offset(32.2f * k, 32.1f * k))
                drawCircle(Color(0x599E5E26), 25.7f * k, Offset(32.2f * k, 32.1f * k), style = Stroke(3f * k))
                CkChips.forEach { (x, y, r) -> drawOval(Color(0xFF4A2817), Offset((x - r) * k, (y - r * 0.85f) * k), Size(r * 2 * k, r * 1.7f * k)) }
                CkBite.forEachIndexed { i, (x, y, r) ->
                    val p = ((b * 1.2f) - i * 0.1f).coerceIn(0f, 1f)
                    drawCircle(Color(0xFFF8DDA6), r * k * p + 1.2f * k * p, Offset(x * k, y * k), style = Stroke(2.4f * k))
                    drawCircle(Color.Black, r * k * p, Offset(x * k, y * k), blendMode = androidx.compose.ui.graphics.BlendMode.Clear)
                }
                c.restore()
            }
            val f = fall.value
            if (f > 0f && f < 1f) CkCrumbs.forEach { p ->
                val e = f * f
                rotate(p[5] * f, Offset((p[0] + p[3] * e) * k * 64f / 88f, (p[1] + p[4] * e) * k * 64f / 88f)) {
                    drawRect(Color(0xFFDFA45B), Offset((p[0] + p[3] * e) * k * 64f / 88f, (p[1] + p[4] * e) * k * 64f / 88f), Size(p[2] * k * 0.7f, p[2] * k * 0.6f), alpha = if (f > 0.86f) (1f - f) / 0.14f else 1f)
                }
            }
        }
    }
}
