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

// Lucian UX/UI Prompt #379 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#379
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

// 连胜火焰。正式用时把 streak / done 换成真实的连续天数和本周已打卡天数
private class SfLayer(val w: Float, val h: Float, val ph: Float, val sw: Float, val colors: List<Color>)
private val SfPro = listOf(0.05f to 0.6f, 0.19f to 0.96f, 0.37f to 1f, 0.55f to 0.8f, 0.71f to 0.52f, 0.85f to 0.26f)
private val SfLayers = listOf(
    SfLayer(40f, 126f, 0f, 1f, listOf(Color(0xFFD9262B), Color(0xFFF5462A), Color(0xFFFF7A1A))),
    SfLayer(28f, 88f, 1.7f, 0.8f, listOf(Color(0xFFFF8A1F), Color(0xFFFFC24A))),
    SfLayer(15f, 48f, 3.1f, 0.55f, listOf(Color(0xFFFFE27A), Color(0xFFFFFBEA)))
)

private fun sfOutline(L: SfLayer, t: Float, flare: Float, sx: Float, sy: Float): Path {
    val cx = 60f; val base = 138f
    val w = L.w * (1 + flare * 0.08f); val h = L.h * (1 + flare * 0.2f)
    fun swing(f: Float) = (sin(t * 1.7f + L.ph) * 0.6f + sin(t * 2.9f + L.ph * 2) * 0.4f) * h * 0.13f * L.sw * f.pow(1.5f)
    val right = mutableListOf<Offset>(); val left = mutableListOf<Offset>()
    SfPro.forEach { (f, k) ->
        val y = base - f * h; val x = k * w; val s0 = swing(f)
        right.add(Offset(cx + x + s0 + sin(t * 6.1f + f * 7 + L.ph) * w * 0.07f * f, y))
        left.add(0, Offset(cx - x + s0 - sin(t * 5.3f + f * 6 + L.ph + 2) * w * 0.07f * f, y))
    }
    val tip = Offset(cx + swing(1f) + sin(t * 4.3f + L.ph) * w * 0.12f, base - h * (1 + sin(t * 5.2f + L.ph) * 0.035f))
    val P = listOf(Offset(cx, base)) + right + listOf(tip, tip) + left
    val n = P.size
    return Path().apply {
        moveTo(P[0].x * sx, P[0].y * sy)
        for (i in 0 until n) {
            val a = P[(i - 1 + n) % n]; val b = P[i]; val c = P[(i + 1) % n]; val e = P[(i + 2) % n]
            cubicTo((b.x + (c.x - a.x) / 6) * sx, (b.y + (c.y - a.y) / 6) * sy, (c.x - (e.x - b.x) / 6) * sx, (c.y - (e.y - b.y) / 6) * sy, c.x * sx, c.y * sy)
        }
        close()
    }
}

@Composable
fun StreakFlame() {
    val view = LocalView.current
    val density = LocalDensity.current.density
    var streak by remember { mutableStateOf(11) }
    var done by remember { mutableStateOf(3) }
    val flare = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var t by remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) { val t0 = withFrameNanos { it }; while (true) withFrameNanos { t = (it - t0) / 1e9f } }
    val scale by animateFloatAsState(0.8f + done * 0.05f, tween(600, easing = CubicBezierEasing(0.3f, 1.5f, 0.5f, 1f)), label = "s")
    val badge by animateFloatAsState(if (done >= 7) 1f else 0f, tween(450, easing = CubicBezierEasing(0.3f, 1.8f, 0.5f, 1f)), label = "b")
    val days = listOf("一", "二", "三", "四", "五", "六", "日")

    Box(Modifier.size(340.dp).clip(RoundedCornerShape(30.dp)).background(Brush.radialGradient(listOf(Color(0xFF3B1F0E), Color(0xFF170B05))))) {
        Box(Modifier.align(Alignment.TopCenter).padding(top = 60.dp).size(200.dp).graphicsLayer { alpha = 0.4f + done * 0.09f; scaleX = 0.8f + done * 0.06f; scaleY = scaleX }
            .background(Brush.radialGradient(listOf(Color(0x59FF922B), Color.Transparent))))
        androidx.compose.foundation.Canvas(Modifier.align(Alignment.TopCenter).padding(top = 26.dp).size(120.dp, 144.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale; transformOrigin = TransformOrigin(0.5f, 0.96f) }) {
            val sx = size.width / 120f; val sy = size.height / 144f
            SfLayers.forEach { L -> drawPath(sfOutline(L, t, flare.value, sx, sy), Brush.verticalGradient(L.colors, startY = (138f - L.h) * sy, endY = 138f * sy)) }
            val count = minOf(7, 2 + (done * 0.7f + flare.value * 3).roundToInt())
            for (k in 0 until count) {
                val life = 0.9f + (k % 3) * 0.3f; val q = ((t + k * 0.37f) % life) / life
                val x = 60f + sin(k * 2.3f) * 15f + sin(k * 1.7f) * 15f * q + sin(q * 9 + k) * 3f
                drawCircle(Color(0xFFFFD08A).copy(alpha = 1f - q), (1f + (k % 4) * 0.4f) * (1f - q) * sx, Offset(x * sx, (68f - q * 80f) * sy))
            }
        }
        Row(Modifier.align(Alignment.TopCenter).padding(top = 172.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AnimatedContent(streak, transitionSpec = { (slideInVertically(tween(500)) { it } togetherWith slideOutVertically(tween(500)) { -it }) }, label = "n") {
                Text("$it", color = Color(0xFFFFA94D), fontSize = 40.sp, fontWeight = FontWeight.Black)
            }
            Text("天连续学习", color = Color(0xFFFFD8A8), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(bottom = 8.dp))
        }
        Row(Modifier.align(Alignment.TopCenter).padding(top = 232.dp, start = 22.dp, end = 22.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            days.forEachIndexed { i, d ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(d, color = Color(0xFFC9A68A), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    val on = i < done
                    val pop by animateFloatAsState(if (on) 1f else 0.3f, tween(450, easing = CubicBezierEasing(0.3f, 1.8f, 0.5f, 1f)), label = "p$i")
                    Box(Modifier.padding(top = 4.dp).size(30.dp)
                        .then(if (i == done) Modifier.border(2.dp, Color(0xFFFFD8A8), CircleShape) else Modifier), contentAlignment = Alignment.Center) {
                        if (on) Box(Modifier.fillMaxSize().graphicsLayer { scaleX = pop; scaleY = pop }.clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFFFF922B), Color(0xFFF03E3E)))), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        } else androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                            drawCircle(Color(0x59FFD8A8), size.minDimension / 2 - 1f * density, style = Stroke(2f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f * density, 3f * density))))
                        }
                    }
                }
            }
        }
        Text("整周打卡！", color = Color(0xFF3B1F0E), fontSize = 11.sp, fontWeight = FontWeight.Black,
            modifier = Modifier.align(Alignment.TopEnd).padding(18.dp).graphicsLayer { alpha = badge; scaleX = 0.5f + 0.5f * badge; scaleY = scaleX; rotationZ = -10f + 16f * badge }
                .clip(CircleShape).background(Color(0xFFFFD43B)).padding(horizontal = 10.dp, vertical = 5.dp))
        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp).clip(CircleShape).background(Brush.horizontalGradient(listOf(Color(0xFFFF922B), Color(0xFFF03E3E))))
            .clickable {
                if (done >= 7) { done = 0 } else {
                    done++; streak++
                    scope.launch { flare.snapTo(1f); flare.animateTo(0f, tween(830, easing = LinearEasing)) }
                    view.performHapticFeedback(if (done >= 7) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.KEYBOARD_TAP)   // 原版没有震动，这里打卡时震一下，整周打满“确认”震
                }
            }.padding(horizontal = 20.dp, vertical = 9.dp)) {
            Text(if (done >= 7) "开始下一周" else "今天学完了", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black)
        }
    }
}

// 用法：StreakFlame()
