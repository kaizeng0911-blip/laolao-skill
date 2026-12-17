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

// Lucian UX/UI Prompt #447 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#447
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role

// 昼夜开关：点一下，太阳滚过去变成带陨石坑的月亮，蓝天染成深蓝夜空，云沉下去、星星落下来一闪一闪。
// 正式用时把 isNight 存进你的主题设置，再切换 MaterialTheme 的配色
private val DnSpring = CubicBezierEasing(0.34f, 1.45f, 0.64f, 1f)
private val DnEase = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

@Composable
fun DayNightToggle(isNight: Boolean, onChange: (Boolean) -> Unit) {
    val view = LocalView.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 0.97f else 1f, tween(450, easing = DnSpring), label = "press")
    val move by animateFloatAsState(if (isNight) 1f else 0f, tween(750, easing = DnSpring), label = "move")
    val night by animateFloatAsState(if (isNight) 1f else 0f, tween(600), label = "night")
    val moon by animateFloatAsState(if (isNight) 1f else 0f, tween(450, delayMillis = 100), label = "moon")
    val cloud by animateFloatAsState(if (isNight) 1f else 0f, tween(600, delayMillis = if (isNight) 0 else 50, easing = DnEase), label = "cloud")
    val stars by animateFloatAsState(if (isNight) 1f else 0f, tween(600, delayMillis = if (isNight) 150 else 0, easing = DnEase), label = "stars")
    val inf = rememberInfiniteTransition(label = "loop")
    val drift by inf.animateFloat(0f, -5f, infiniteRepeatable(tween(7000), RepeatMode.Reverse), label = "drift")
    val tw by inf.animateFloat(1f, 0.45f, infiniteRepeatable(tween(1200), RepeatMode.Reverse), label = "tw")
    val craters = (0..2).map { i ->
        animateFloatAsState(if (isNight) 1f else 0f, tween(500, delayMillis = if (isNight) 250 + i * 60 else 0, easing = DnSpring), label = "c$i").value
    }

    Box(
        Modifier.size(176.dp, 74.dp).graphicsLayer { scaleX = press; scaleY = press }
            .shadow(10.dp, CircleShape, spotColor = Color(0x8C142A5A))
            .clip(CircleShape)
            .toggleable(isNight, src, null, role = Role.Switch) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)   // 原版没有震动，这里切换时轻震一下
                onChange(it)
            }
    ) {
        androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
            val d = density
            drawRect(Brush.verticalGradient(listOf(Color(0xFF3E97EC), Color(0xFF86C8FF))))
            drawRect(Brush.verticalGradient(listOf(Color(0xFF151840), Color(0xFF2C3170))), alpha = night)
            // 星星
            val sy = (-36f * (1 - stars)) * d
            listOf(Triple(14f, 14f, 3.2f), Triple(42f, 10f, 2.6f), Triple(28f, 35f, 2.6f), Triple(60f, 26f, 2f), Triple(7f, 31f, 1.3f), Triple(50f, 42f, 1.1f), Triple(68f, 10f, 1.3f), Triple(36f, 51f, 1f), Triple(76f, 38f, 1f))
                .forEachIndexed { i, (x, y, r) -> drawCircle(Color.White, r * d * (if (i % 2 == 0) tw else 1f), Offset((16f + x) * d, (8f + y) * d + sy), alpha = stars * (if (i % 2 == 0) tw else 1f)) }
            // 光晕
            val cx = (6f + 31f + 102f * move) * d; val cy = 37f * d
            drawCircle(Color.White.copy(alpha = 0.06f), 85f * d, Offset(cx, cy))
            drawCircle(Color.White.copy(alpha = 0.09f), 66f * d, Offset(cx, cy))
            drawCircle(Color.White.copy(alpha = 0.12f), 48f * d, Offset(cx, cy))
            // 云
            val ox = (176f - 136f + 14f + drift) * d; val oy = (74f - 68f + 16f + 56f * cloud) * d
            listOf(Triple(34f, 46f, 18f), Triple(58f, 36f, 20f), Triple(86f, 40f, 18f), Triple(110f, 28f, 21f), Triple(132f, 40f, 18f))
                .forEach { (x, y, r) -> drawCircle(Color(0xFFCFE7FF), r * d, Offset(ox + x * d, oy + y * d)) }
            listOf(Triple(22f, 60f, 16f), Triple(46f, 52f, 18f), Triple(74f, 56f, 18f), Triple(98f, 46f, 19f), Triple(124f, 54f, 19f))
                .forEach { (x, y, r) -> drawCircle(Color.White, r * d, Offset(ox + x * d, oy + y * d)) }
        }
        // 圆钮：太阳 ↔ 月亮
        androidx.compose.foundation.Canvas(Modifier.padding(6.dp).size(62.dp).graphicsLayer { translationX = 102f * move * density; rotationZ = 200f * move }.shadow(4.dp, CircleShape)) {
            val c = Offset(size.width * 0.35f, size.height * 0.3f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE27A), Color(0xFFFFC21F), Color(0xFFF2A900)), c, size.width * 0.65f))
            drawCircle(Brush.radialGradient(listOf(Color(0xFFF4F3FA), Color(0xFFD6D3E6), Color(0xFFB9B5CF)), c, size.width * 0.65f), alpha = moon)
            val s = size.width / 62f
            listOf(Triple(22f, 24f, 6.5f), Triple(40f, 38f, 8f), Triple(39f, 18f, 3.6f)).forEachIndexed { i, (x, y, r) ->
                drawCircle(Color(0xFFA9A4C4), r * s * craters[i], Offset(x * s, y * s), alpha = craters[i].coerceIn(0f, 1f))
            }
        }
    }
}
