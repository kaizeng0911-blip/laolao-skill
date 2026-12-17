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

// Lucian UX/UI Prompt #013 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#013
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import kotlin.math.abs
// 弹力开关：点一下或拖动滑块。正式用时把 checked 存进你的设置，文案换成真实的
@Composable
fun StretchySwitch(checked: Boolean, onChange: (Boolean) -> Unit, title: String = "每日学习提醒", offText: String = "不会提醒你背单词", onText: String = "每天晚上 8 点提醒你") {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var stretch by remember { mutableStateOf(false) }
    var dragX by remember { mutableStateOf<Float?>(null) }
    val density = LocalDensity.current.density
    val springy = CubicBezierEasing(0.34f, 1.45f, 0.64f, 1f)
    fun set(v: Boolean) {
        onChange(v)
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)   // 原版没有震动，这里切换时轻震一下
        stretch = true
        scope.launch { delay(170); stretch = false }
    }
    val target = dragX ?: if (checked) (if (stretch) 48f else 72f) else 8f
    val left by animateFloatAsState(target, if (dragX != null) snap() else tween(500, easing = springy), label = "l")
    val w by animateFloatAsState(if (dragX != null) 60f + minOf(18f, abs(dragX!! - (if (checked) 72f else 8f)) * 0.25f) else if (stretch) 84f else 60f, tween(if (stretch) 180 else 320), label = "w")
    val onA by animateFloatAsState(if (checked) 1f else 0f, tween(450), label = "on")
    val xGone by animateFloatAsState(if (checked) 1f else 0f, tween(300, delayMillis = if (checked) 0 else 100), label = "x")
    val vDraw by animateFloatAsState(if (checked) 1f else 0f, tween(350, delayMillis = if (checked) 180 else 0), label = "v")
    val sub by animateFloatAsState(if (checked) 1f else 0f, tween(500, easing = springy), label = "s")

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(22.dp)) {
        Box(Modifier.size(140.dp, 76.dp).clip(CircleShape).background(Color(0xFFEAE7E1))
            .semantics { role = Role.Switch; stateDescription = if (checked) "开" else "关"; contentDescription = title }
            .pointerInput(checked) {
                detectHorizontalDragGestures(
                    onDragStart = { dragX = if (checked) 72f else 8f },
                    onDragEnd = { val x = dragX ?: 8f; dragX = null; set(x > 40f) },
                    onDragCancel = { dragX = null }
                ) { _, d -> dragX = ((dragX ?: 8f) + d / density).coerceIn(8f, 72f) }
            }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { set(!checked) }) {
            Box(Modifier.matchParentSize().graphicsLayer { alpha = onA }.background(Brush.linearGradient(listOf(Color(0xFF2FD8A8), Color(0xFF14B8A6), Color(0xFF0EA5E9)))))
            Box(Modifier.offset(x = left.dp, y = 8.dp).size(w.dp, 60.dp).shadow(8.dp, CircleShape).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.Canvas(Modifier.size(24.dp)) {
                    val s = size.width / 24f
                    val grey = Color(0xFFA3A0AA); val teal = Color(0xFF14B8A6)
                    // ✕：两笔一起往回擦
                    val k = 1f - xGone
                    if (k > 0f) {
                        drawLine(grey, Offset(7.5f * s, 7.5f * s), Offset((7.5f + 9f * k) * s, (7.5f + 9f * k) * s), 3f * s, androidx.compose.ui.graphics.StrokeCap.Round)
                        drawLine(grey, Offset(16.5f * s, 7.5f * s), Offset((16.5f - 9f * k) * s, (7.5f + 9f * k) * s), 3f * s, androidx.compose.ui.graphics.StrokeCap.Round)
                    }
                    // ✓：先画短的一笔，再画长的一笔
                    if (vDraw > 0f) {
                        val a = (vDraw / 0.35f).coerceAtMost(1f); val b = ((vDraw - 0.35f) / 0.65f).coerceIn(0f, 1f)
                        drawLine(teal, Offset(5.5f * s, 12.5f * s), Offset((5.5f + 4.5f * a) * s, (12.5f + 4.5f * a) * s), 3f * s, androidx.compose.ui.graphics.StrokeCap.Round)
                        if (b > 0f) drawLine(teal, Offset(10f * s, 17f * s), Offset((10f + 8.5f * b) * s, (17f - 9f * b) * s), 3f * s, androidx.compose.ui.graphics.StrokeCap.Round)
                    }
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF16151B))
            Box(Modifier.height(20.dp).clipToBounds(), contentAlignment = Alignment.Center) {
                Text(offText, fontSize = 14.sp, color = Color(0xFF8E8A97), modifier = Modifier.graphicsLayer { translationY = -20f * density * sub; alpha = 1f - sub })
                Text(onText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF119C72), modifier = Modifier.graphicsLayer { translationY = 20f * density * (1f - sub); alpha = sub })
            }
        }
    }
}

// 用法：var on by remember { mutableStateOf(false) };  StretchySwitch(on, { on = it })
