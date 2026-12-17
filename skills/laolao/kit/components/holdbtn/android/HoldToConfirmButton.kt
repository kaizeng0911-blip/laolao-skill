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

// 照 React Bits「HoldButton」移植（MIT 协议）· https://reactbits.dev
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize

// 长按确认按钮。正式用时把 label / doneLabel 换掉，onHold 里做真正的清空
@Composable
fun HoldToConfirmButton(label: String = "按住 2 秒，清空错题本", doneLabel: String = "已清空 ✓", holdMs: Int = 2000, onHold: () -> Unit = {}, onTap: () -> Unit = {}) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    var holding by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val scale by animateFloatAsState(if (holding) 0.97f else 1f, spring(dampingRatio = 0.6f, stiffness = 600f), label = "s")
    val glow = rememberInfiniteTransition(label = "g").animateFloat(0f, 1f, infiniteRepeatable(tween(1100, easing = LinearOutSlowInEasing)), label = "p")
    val wave = rememberInfiniteTransition(label = "w").animateFloat(0f, 1f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "wv")
    val shape = RoundedCornerShape(14.dp)

    fun finish() {
        holding = false; done = true
        onHold()
        view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)   // 灌满确认时“确认”震
        scope.launch { progress.snapTo(1f); delay(1200); done = false; progress.animateTo(0f, tween(200, easing = LinearOutSlowInEasing)) }
    }

    Box(Modifier.fillMaxWidth().height(50.dp).graphicsLayer { scaleX = scale; scaleY = scale }
        .drawBehind {
            if (holding) {   // 光晕：一圈一圈往外扩
                val g = glow.value; val grow = 14.dp.toPx() * g
                drawRoundRect(Color(0xFF7C63E6).copy(alpha = 0.55f * (1 - g)), Offset(-grow, -grow), androidx.compose.ui.geometry.Size(size.width + grow * 2, size.height + grow * 2), androidx.compose.ui.geometry.CornerRadius(14.dp.toPx() + grow), style = Stroke(2.dp.toPx()))
            }
        }
        .clip(shape).background(Color(0xFFEFEBFF)).onSizeChanged { size = it }
        .pointerInput(done) {
            if (done) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown()
                val t0 = System.currentTimeMillis()
                holding = true
                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)   // 原版没有震动，这里按下时轻震
                val job = scope.launch {
                    progress.animateTo(1f, tween(((1f - progress.value) * holdMs).toInt(), easing = LinearEasing))
                    if (holding) finish()
                }
                var drifted = false
                while (true) {
                    val ev = awaitPointerEvent(); val c = ev.changes.first()
                    val p = c.position; val pad = 10.dp.toPx()
                    if (p.x < -pad || p.y < -pad || p.x > size.width + pad || p.y > size.height + pad) { drifted = true; break }   // 滑出 10dp 外算取消
                    if (!c.pressed) break
                }
                if (holding) {
                    job.cancel(); holding = false
                    scope.launch { progress.animateTo(0f, tween(200, easing = LinearOutSlowInEasing)) }
                    if (!drifted && System.currentTimeMillis() - t0 < 250) onTap()
                }
            }
        }) {
        @Composable fun Labels(c: Color) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                AnimatedContent(done, transitionSpec = { (slideInVertically { it / 3 } + fadeIn()) togetherWith (slideOutVertically { -it / 3 } + fadeOut()) }, label = "l") { d ->
                    Text(if (d) doneLabel else label, color = c, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        Labels(Color(0xFF4B3FA8))
        // 灌进来的颜色 + 白字，只露出左边 progress 那一段
        Box(Modifier.fillMaxSize().drawWithContent {
            clipRect(right = size.width * progress.value) { this@drawWithContent.drawContent() }
        }.background(Brush.linearGradient(listOf(Color(0xFFA897FF), Color(0xFF7C63E6), Color(0xFF6C8BFA))))) { Labels(Color.White) }
        // 前沿的波浪：一串半圆，往下流动
        if (holding) androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val x = size.width * progress.value; val step = 15.6f * density; val r = 5.4f * density
            var y = -step + wave.value * step
            while (y < size.height + step) { drawCircle(Color(0xFF7C63E6), r, Offset(x, y)); y += step }
        }
    }
}

// 用法：HoldToConfirmButton(onHold = { 清空错题本() })
