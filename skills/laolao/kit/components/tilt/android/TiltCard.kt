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

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.TextStyle

// 卡片悬停倾斜：手指按住拖，卡片朝手指那一侧压下去，手指处有一团柔光；松手后用 1 秒慢慢放平。
// 最多倾斜 12°，按下时轻震一下。注意：Compose 的 rotationY 和网页 / iOS 方向相反，所以左右倾这里取了负号
private const val TILT_MAX = 12f
private val TiltEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Composable
fun TiltCard() {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val rx = remember { Animatable(0f) }
    val ry = remember { Animatable(0f) }
    val gx = remember { Animatable(0.5f) }
    val gy = remember { Animatable(0.5f) }
    val lit = remember { Animatable(0f) }

    fun aim(p: Offset, w: Float, h: Float) {
        val px = (p.x / w).coerceIn(0f, 1f); val py = (p.y / h).coerceIn(0f, 1f)
        val follow = tween<Float>(400, easing = TiltEase)
        scope.launch { rx.animateTo((0.5f - py) * 2 * TILT_MAX, follow) }
        scope.launch { ry.animateTo(-(px - 0.5f) * 2 * TILT_MAX, follow) }
        scope.launch { gx.animateTo(px, follow) }
        scope.launch { gy.animateTo(py, follow) }
    }
    fun settle() {
        val back = tween<Float>(1000, easing = TiltEase)
        scope.launch { rx.animateTo(0f, back) }
        scope.launch { ry.animateTo(0f, back) }
        scope.launch { lit.animateTo(0f, tween(300, easing = TiltEase)) }
    }

    // 外层不动，当作平的触摸区域
    Box(
        Modifier
            .size(200.dp, 272.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    scope.launch { lit.animateTo(0.32f, tween(300, easing = TiltEase)) }
                    aim(down.position, size.width.toFloat(), size.height.toFloat())
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull() ?: break
                        if (!change.pressed) break
                        aim(change.position, size.width.toFloat(), size.height.toFloat())
                        change.consume()
                    }
                    settle()
                }
            }
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationX = rx.value
                    rotationY = ry.value
                    cameraDistance = 13.9f * density   // ≈ 网页里 perspective: 1000px
                }
                .shadow(20.dp, RoundedCornerShape(12.dp), ambientColor = Color(0xFF24177E), spotColor = Color(0xFF24177E))
                .clip(RoundedCornerShape(12.dp))
        ) {
            TiltCardFace()
            // 柔光：三层同心的白色径向渐变，用 screen 叠加
            Canvas(Modifier.matchParentSize()) {
                val c = Offset(gx.value * size.width, gy.value * size.height)
                val a = lit.value
                if (a > 0.001f) {
                    listOf(
                        95.dp.toPx() to listOf(0f to Color.White.copy(0.48f), 0.52f to Color.White.copy(0.06f), 0.84f to Color.Transparent),
                        200.dp.toPx() to listOf(0f to Color.White.copy(0.22f), 0.58f to Color.White.copy(0.04f), 0.78f to Color.Transparent),
                        360.dp.toPx() to listOf(0f to Color.White.copy(0.10f), 0.88f to Color.Transparent),
                    ).forEach { (r, stops) ->
                        drawRect(Brush.radialGradient(*stops.toTypedArray(), center = c, radius = r), alpha = a, blendMode = BlendMode.Screen)
                    }
                }
            }
        }
    }
}

// 卡面：例子是一张课程封面（渐变天空 + 太阳 + 两层山），换成自己的内容就行
@Composable
private fun TiltCardFace() {
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(Color(0xFF1F3FD1), Color(0xFF6A4FE8), Color(0xFFE77FC0))))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            drawCircle(Color(0xFFFFD7A8), radius = w * 0.155f, center = Offset(w * 0.69f, h * 0.28f))
            fun hill(p: List<Float>, color: Color, alpha: Float) {
                val path = Path().apply {
                    moveTo(0f, h * p[0])
                    cubicTo(w * 0.18f, h * p[1], w * 0.32f, h * p[2], w * 0.47f, h * p[3])
                    quadraticBezierTo(w * 0.77f, h * p[4], w, h * p[5])
                    lineTo(w, h); lineTo(0f, h); close()
                }
                drawPath(path, color, alpha = alpha)
            }
            hill(listOf(0.653f, 0.56f, 0.573f, 0.633f, 0.533f, 0.593f), Color(0xFF5236C9), 0.75f)
            hill(listOf(0.753f, 0.687f, 0.713f, 0.76f, 0.693f, 0.727f), Color(0xFF24177E), 1f)
        }
        Column(Modifier.align(Alignment.BottomStart).padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val sub = TextStyle(color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Text("本周精选", style = sub)
            Text("慢下来的 30 天", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Text("12 个练习 · 每天 5 分钟", style = sub)
        }
    }
}
