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

// Lucian UX/UI Prompt #462 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#462
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker

// 滑动确认：拖动把手推到底就确认（比如支付）。中途松手会弹回去；推到底轨道缩成「支付成功」药丸。
// 正式用时把 onConfirm 换成你的支付逻辑
private val ScInk = Color(0xFF16151B)
private val ScInk3 = Color(0xFF8E8A97)
private val ScAccent = Color(0xFF6A57F2)
private val ScMint = Color(0xFF119C72)
private val ScBounce = CubicBezierEasing(0.34f, 1.32f, 0.5f, 1f)

@Composable
fun SlideToConfirm(label: String = "向右滑动支付 ¥68", doneLabel: String = "支付成功", onConfirm: () -> Unit = {}) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current.density
    val maxX = 280f - 52f - 8f
    val x = remember { Animatable(0f) }                 // 单位 dp，可以是负数（往左撞墙）
    var done by remember { mutableStateOf(false) }
    val springSpec = spring<Float>(dampingRatio = 15f / (2f * kotlin.math.sqrt(260f)), stiffness = 260f)
    val w by animateDpAsState(if (done) 172.dp else 280.dp, tween(620, easing = ScBounce), label = "w")
    val track by animateColorAsState(if (done) ScMint else Color(0xFFEEECF3), tween(350), label = "tr")
    val okA by animateFloatAsState(if (done) 1f else 0f, tween(450, delayMillis = if (done) 220 else 0, easing = CubicBezierEasing(0.34f, 1.45f, 0.64f, 1f)), label = "ok")
    val shimmer by rememberInfiniteTransition(label = "sh").animateFloat(-1f, 1.6f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "s")

    fun confirm() {
        if (done) return
        scope.launch {
            x.animateTo(maxX, springSpec)
            done = true
            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)   // 原版没有震动，这里完成时确认震（安卓 11 及以上）
            onConfirm()
            x.animateTo(172f - 60f, tween(620, easing = ScBounce))
            delay(2800)
            done = false
            x.animateTo(0f, tween(620, easing = ScBounce))
        }
    }

    val px = x.value.coerceIn(0f, maxX); val p = px / maxX
    val squash = (-x.value / 36f).coerceIn(0f, 0.16f)
    Box(Modifier.width(w).height(60.dp).shadow(if (done) 12.dp else 0.dp, CircleShape, spotColor = ScMint).clip(CircleShape).background(track)) {
        Box(Modifier.width((px + 60f).dp).fillMaxHeight().clip(CircleShape).background(ScAccent.copy(alpha = 0.16f)).graphicsLayer { alpha = if (done) 0f else 1f })
        Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
            style = androidx.compose.ui.text.TextStyle(brush = Brush.linearGradient(listOf(ScInk3, ScInk, ScInk3),
                start = Offset(shimmer * 300f * density - 40f * density, 0f), end = Offset(shimmer * 300f * density + 40f * density, 0f))),
            modifier = Modifier.align(Alignment.Center).padding(start = 52.dp).graphicsLayer { alpha = if (done) 0f else (1f - p * 1.7f).coerceAtLeast(0f); translationX = p * 18f * density })
        Text(doneLabel, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.Center).padding(end = 52.dp).graphicsLayer { alpha = okA.coerceIn(0f, 1f); translationY = 6f * density * (1 - okA) })
        Box(
            Modifier.padding(4.dp).size(52.dp)
                .graphicsLayer { translationX = px * density; transformOrigin = TransformOrigin(0f, 0.5f); scaleX = 1 - squash; scaleY = 1 + squash * 0.5f }
                .shadow(if (done) 0.dp else 8.dp, CircleShape, spotColor = ScAccent)
                .clip(CircleShape).background(if (done) Color.White.copy(alpha = 0.22f) else ScAccent)
                .pointerInput(Unit) {
                    val vt = VelocityTracker()
                    var start = 0f; var raw = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { start = x.value; raw = start; vt.resetTracking() },
                        onDragEnd = {
                            if (done) return@detectHorizontalDragGestures
                            val fling = vt.calculateVelocity().x / density * 0.16f
                            if (x.value + fling >= maxX * 0.9f) confirm()
                            else { view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); scope.launch { x.animateTo(0f, springSpec) } }   // 没推到底弹回去时轻轻一下
                        }
                    ) { change, dx ->
                        if (done) return@detectHorizontalDragGestures
                        vt.addPosition(change.uptimeMillis, change.position)
                        raw += dx / density
                        // 拉过头像橡皮筋：往左只跟 25%，往右只跟 15%
                        val v = if (raw < 0) raw * 0.25f else if (raw > maxX) maxX + (raw - maxX) * 0.15f else raw
                        scope.launch { x.snapTo(v) }
                        if (raw >= maxX) confirm()
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(if (done) Icons.Rounded.Check else Icons.Rounded.KeyboardDoubleArrowRight, null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
    }
}
