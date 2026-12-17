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

// Lucian UX/UI Prompt #342 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#342
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity

// 拆礼物盒。正式用时把 giftTitle / giftValue 换成真实的奖励，onOpen 里去领取
@Composable
fun GiftBoxReveal(giftTitle: String = "送你一份礼物", giftValue: String = "一套新主题", onOpen: () -> Unit = {}) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current.density
    var open by remember { mutableStateOf(false) }
    val ink = Color(0xFF5C1F3A)
    // 每一段按原版的时长和延迟
    val bow by animateFloatAsState(if (open) 1f else 0f, tween(500, easing = CubicBezierEasing(0.5f, 0f, 0.3f, 1f)), label = "bow")
    val ribbon by animateFloatAsState(if (open) 0f else 1f, tween(450, if (open) 150 else 0, CubicBezierEasing(0.6f, 0f, 0.4f, 1f)), label = "rib")
    val lid by animateFloatAsState(if (open) 1f else 0f, tween(if (open) 750 else 600, if (open) 550 else 0, CubicBezierEasing(0.3f, 1.1f, 0.5f, 1f)), label = "lid")
    val lidA by animateFloatAsState(if (open) 0f else 1f, tween(350, if (open) 950 else 0), label = "lidA")
    val gift by animateFloatAsState(if (open) 1f else 0f, if (open) tween(700, 700, CubicBezierEasing(0.3f, 1.5f, 0.5f, 1f)) else tween(300), label = "gift")
    val giftA by animateFloatAsState(if (open) 1f else 0f, tween(300, if (open) 700 else 0), label = "giftA")
    val ray by animateFloatAsState(if (open) 1f else 0f, tween(if (open) 800 else 300, easing = CubicBezierEasing(0.3f, 1.2f, 0.4f, 1f)), label = "ray")
    val again by animateFloatAsState(if (open) 1f else 0f, tween(300, if (open) 1200 else 0), label = "re")
    val spin = rememberInfiniteTransition(label = "spin").animateFloat(0f, 360f, infiniteRepeatable(tween(12000, easing = LinearEasing)), label = "s")

    Box(Modifier.size(340.dp).clip(RoundedCornerShape(30.dp)).background(Brush.radialGradient(listOf(Color(0xFFFFF0F6), Color(0xFFFCC2D7))))) {
        // 光芒
        androidx.compose.foundation.Canvas(Modifier.align(Alignment.Center).offset(y = 0.dp).size(420.dp).graphicsLayer { alpha = ray * 0.85f; scaleX = 0.3f + 0.7f * ray; scaleY = scaleX; rotationZ = 20f * ray + if (open) spin.value else 0f }) {
            val c = Offset(size.width / 2, size.height / 2)
            for (k in 0 until 12) drawArc(Brush.radialGradient(listOf(Color(0xE6FFF3BF), Color.Transparent), c, size.width / 2), k * 30f - 90f, 10f, true)
        }
        // 礼券
        Column(Modifier.align(Alignment.TopCenter).padding(top = 120.dp).graphicsLayer { alpha = giftA; translationY = (80f - 138f * gift) * density; scaleX = 0.6f + 0.4f * gift; scaleY = scaleX }
            .width(150.dp).shadow(14.dp, RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp)).background(Color.White).padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text(giftTitle, color = Color(0xFFC2255C), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
            Text(giftValue, color = ink, fontSize = 20.sp, fontWeight = FontWeight.Black)
        }
        // 盒子
        Box(Modifier.align(Alignment.TopCenter).padding(top = 150.dp).size(170.dp, 150.dp)
            .clickable(onClickLabel = "拆开礼物") {
                if (!open) {
                    open = true; onOpen()
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)   // 原版没有震动，这里解开时轻震
                    scope.launch { delay(700); view.performHapticFeedback(HapticFeedbackConstants.CONFIRM) }   // 礼券弹出来时再震一下
                }
            }) {
            Box(Modifier.padding(start = 8.dp, end = 8.dp, top = 46.dp).fillMaxSize().clip(RoundedCornerShape(8.dp)).background(Brush.horizontalGradient(listOf(Color(0xFFF06595), Color(0xFFE64980))))) {
                Box(Modifier.align(Alignment.TopCenter).width(24.dp).fillMaxHeight().graphicsLayer { scaleY = ribbon; transformOrigin = TransformOrigin(0.5f, 0f) }.background(Color(0xFFFCC419)))
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(10.dp).background(Color.Black.copy(alpha = 0.08f)))
            }
            Box(Modifier.padding(top = 20.dp).fillMaxWidth().height(36.dp)
                .graphicsLayer { alpha = lidA; translationX = -170f * lid * density; translationY = -150f * lid * density; rotationZ = -70f * lid; transformOrigin = TransformOrigin(0.12f, 1f) }) {
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(Brush.horizontalGradient(listOf(Color(0xFFF783AC), Color(0xFFF06595))))) {
                    Box(Modifier.align(Alignment.Center).width(24.dp).fillMaxHeight().graphicsLayer { scaleY = ribbon; transformOrigin = TransformOrigin(0.5f, 1f) }.background(Color(0xFFFFD43B)))
                }
                androidx.compose.foundation.Canvas(Modifier.align(Alignment.TopCenter).offset(y = (-26).dp).size(96.dp, 44.dp)
                    .graphicsLayer { alpha = 1f - bow; scaleX = 1f - 0.8f * bow; scaleY = scaleX; rotationZ = 30f * bow; translationY = -10f * bow * density; transformOrigin = TransformOrigin(0.5f, 0.8f) }) {
                    val sx = size.width / 96f; val sy = size.height / 44f
                    val gold = Color(0xFFFFD43B)
                    listOf(false, true).forEach { flip ->
                        fun X(x: Float) = (if (flip) 96f - x else x) * sx
                        val p = Path().apply { moveTo(48f * sx, 30f * sy); cubicTo(X(30f), 4f * sy, X(6f), 6f * sy, X(10f), 22f * sy); cubicTo(X(13f), 34f * sy, X(34f), 32f * sy, 48f * sx, 30f * sy); close() }
                        drawPath(p, gold); drawPath(p, Color(0xFFE8A400), style = Stroke(2f * density))
                    }
                    drawLine(gold, Offset(44f * sx, 30f * sy), Offset(34f * sx, 44f * sy), 6f * density, StrokeCap.Round)
                    drawLine(gold, Offset(52f * sx, 30f * sy), Offset(62f * sx, 44f * sy), 6f * density, StrokeCap.Round)
                    drawCircle(Color(0xFFFAB005), 7f * sx, Offset(48f * sx, 30f * sy))
                }
            }
        }
        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp).graphicsLayer { alpha = again }.clip(CircleShape).background(ink.copy(alpha = 0.85f))
            .clickable(enabled = open) { open = false; view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) }.padding(horizontal = 14.dp, vertical = 7.dp)) {
            Text("重新包好", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

// 用法：GiftBoxReveal { 领取奖励() }
