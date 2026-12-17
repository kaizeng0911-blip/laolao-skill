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

// Lucian UX/UI Prompt #461 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#461
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

// 登机牌：手指在卡上按住移动，卡片像拿在手里一样倾斜，一道全息光泽滑过；把右边的座位存根往外拖就能撕下来，拖回去又能装上。
// 正式用时把航班信息换成你的数据
private val BpInk = Color(0xFF16151B)
private val BpInk2 = Color(0xFF57535F)
private val BpInk3 = Color(0xFF8E8A97)
private val BpAccent = Color(0xFF6A57F2)

// 票的形状：齿孔那一边上下各挖一个半径 9 的半圆
private class BpTicket(private val notchRight: Boolean) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = 16f * density.density; val n = 9f * density.density
        val body = Path().apply {
            addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, 0f, size.width, size.height,
                topLeftCornerRadius = androidx.compose.ui.geometry.CornerRadius(if (notchRight) r else 0f),
                bottomLeftCornerRadius = androidx.compose.ui.geometry.CornerRadius(if (notchRight) r else 0f),
                topRightCornerRadius = androidx.compose.ui.geometry.CornerRadius(if (notchRight) 0f else r),
                bottomRightCornerRadius = androidx.compose.ui.geometry.CornerRadius(if (notchRight) 0f else r)))
        }
        val x = if (notchRight) size.width else 0f
        val holes = Path().apply {
            addOval(androidx.compose.ui.geometry.Rect(Offset(x, 0f), n)); addOval(androidx.compose.ui.geometry.Rect(Offset(x, size.height), n))
        }
        return Outline.Generic(Path().apply { op(body, holes, PathOperation.Difference) })
    }
}

@Composable
fun BoardingPassCard(flight: String = "LL 2618", from: Pair<String, String> = "PVG" to "上海浦东", to: Pair<String, String> = "SYX" to "三亚凤凰",
                     date: String = "12.28", boards: String = "09:40", gate: String = "12", seat: String = "14A") {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val follow = spring<Float>(dampingRatio = 15f / (2f * kotlin.math.sqrt(110f)), stiffness = 110f)
    val settle = spring<Float>(dampingRatio = 14f / (2f * kotlin.math.sqrt(240f)), stiffness = 240f)
    val tx = remember { Animatable(0f) }; val ty = remember { Animatable(0f) }
    val sx = remember { Animatable(0f) }; val sy = remember { Animatable(0f) }; val sr = remember { Animatable(0f) }
    val body = remember { Animatable(0f) }
    var torn by remember { mutableStateOf(false) }

    fun setTorn(on: Boolean) {
        if (on && !torn) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)   // 原版没有震动，这里撕开时震一下
        torn = on
        scope.launch { sx.animateTo(if (on) 14f else 0f, settle) }
        scope.launch { sy.animateTo(if (on) 16f else 0f, settle) }
        scope.launch { sr.animateTo(if (on) -4f else 0f, settle) }
        scope.launch { body.animateTo(if (on) -9f else 0f, spring(dampingRatio = 13f / (2f * kotlin.math.sqrt(170f)), stiffness = 170f)) }
    }

    Row(
        Modifier.size(288.dp, 148.dp)
            .graphicsLayer { translationX = body.value * density; rotationX = -ty.value * 9f; rotationY = tx.value * 12f; cameraDistance = 12f * density }
            .shadow(14.dp, RoundedCornerShape(16.dp), spotColor = Color(0x24281E50))
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    fun aim(p: Offset) { scope.launch { tx.animateTo(((p.x - size.width / 2f) / (size.width / 2f)).coerceIn(-1f, 1f), follow) }; scope.launch { ty.animateTo(((p.y - size.height / 2f) / (size.height / 2f)).coerceIn(-1f, 1f), follow) } }
                    aim(down.position)
                    while (true) {
                        val ev = awaitPointerEvent()
                        val c = ev.changes.firstOrNull() ?: break
                        if (!c.pressed) break
                        aim(c.position)
                    }
                    scope.launch { tx.animateTo(0f, follow) }; scope.launch { ty.animateTo(0f, follow) }
                }
            }
    ) {
        Box(Modifier.width(202.dp).fillMaxHeight().clip(BpTicket(true)).background(Color.White)) {
            Column(Modifier.padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 13.dp)) {
                Row(Modifier.height(20.dp).graphicsLayer { translationX = tx.value * 1.5f * density; translationY = ty.value * 1.05f * density }, verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(20.dp).clip(RoundedCornerShape(6.dp)).background(Brush.sweepGradient(listOf(Color(0xFFB7A4FF), Color(0xFF7DD3FC), Color(0xFF86EFAC), Color(0xFFFDE68A), Color(0xFFF9A8D4), Color(0xFFB7A4FF)))), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Flight, null, tint = Color(0xFF2C2470), modifier = Modifier.size(13.dp).graphicsLayer { rotationZ = 90f })
                    }
                    Spacer(Modifier.width(7.dp))
                    Text("登机牌", color = BpInk3, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Spacer(Modifier.weight(1f))
                    Text(flight, color = BpInk2, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Row(Modifier.padding(top = 13.dp).graphicsLayer { translationX = tx.value * 3.5f * density; translationY = ty.value * 2.45f * density }, verticalAlignment = Alignment.Bottom) {
                    BpPort(from.first, from.second, Alignment.Start)
                    Box(Modifier.weight(1f).height(30.dp).padding(horizontal = 6.dp)) {
                        androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
                            val p = Path().apply { moveTo(size.width * 0.05f, size.height * 0.9f); cubicTo(size.width * 0.23f, size.height * 0.2f, size.width * 0.77f, size.height * 0.2f, size.width * 0.95f, size.height * 0.9f) }
                            drawPath(p, BpInk.copy(alpha = 0.17f), style = Stroke(1.4f * density, cap = androidx.compose.ui.graphics.StrokeCap.Round, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(2.5f * density, 3.5f * density))))
                        }
                        Icon(Icons.Rounded.Flight, null, tint = BpAccent, modifier = Modifier.align(Alignment.TopCenter).offset(y = (-1).dp).size(18.dp)
                            .graphicsLayer { translationX = tx.value * 7f * density; rotationZ = 90f + tx.value * 9f })
                    }
                    BpPort(to.first, to.second, Alignment.End)
                }
                Row(Modifier.padding(top = 16.dp).graphicsLayer { translationX = tx.value * 2f * density; translationY = ty.value * 1.4f * density }, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    BpField("日期", date); BpField("登机", boards); BpField("登机口", gate)
                }
            }
            BpSheen(tx.value, 0f)
        }
        Box(
            Modifier.width(86.dp).fillMaxHeight()
                .graphicsLayer { translationX = sx.value * density; translationY = sy.value * density; rotationZ = sr.value; transformOrigin = TransformOrigin(0f, 1f) }
                .clip(BpTicket(false)).background(Color(0xFFF3F1FF))
                .pointerInput(Unit) {
                    var ox = 0f; var oy = 0f; var was = false; var free = false
                    detectDragGestures(
                        onDragStart = { ox = 0f; oy = 0f; was = torn; free = torn },
                        onDragEnd = { if (!free) setTorn(false) else if (was && kotlin.math.hypot(sx.value, sy.value) < 34f) setTorn(false) else setTorn(true) }
                    ) { ch, d ->
                        ch.consume(); ox += d.x / density; oy += d.y / density
                        if (!free) {
                            val pull = maxOf(0f, ox * 0.8f + oy * 0.6f)
                            if (pull > 50f) { free = true; if (!torn) { view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); torn = true; scope.launch { body.animateTo(-9f) } } }
                            else scope.launch { sx.snapTo(maxOf(-3f, ox * 0.1f)); sy.snapTo(oy * 0.06f); sr.snapTo(minOf(14f, pull * 0.24f)) }
                        }
                        if (free) scope.launch { sx.snapTo((if (was) 14f else 0f) + ox); sy.snapTo((if (was) 16f else 0f) + oy); sr.snapTo((if (was) -4f else 4f) + ox * 0.03f) }
                    }
                }
        ) {
            androidx.compose.foundation.Canvas(Modifier.width(2.dp).fillMaxHeight().padding(vertical = 12.dp)) {
                var y = 0f; while (y < size.height) { drawCircle(BpInk.copy(alpha = 0.17f), 1f * density, Offset(size.width / 2, y)); y += 6f * density }
            }
            Column(Modifier.fillMaxSize().padding(start = 4.dp, top = 16.dp, bottom = 13.dp).graphicsLayer { translationX = tx.value * 2.5f * density; translationY = ty.value * 1.75f * density }, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("座位", color = BpInk3, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                Text(seat, color = BpAccent, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 2.dp))
                Text(flight, color = BpInk2, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.4.sp, modifier = Modifier.padding(top = 3.dp))
                Spacer(Modifier.weight(1f))
                androidx.compose.foundation.Canvas(Modifier.size(58.dp, 30.dp)) {   // 条形码：固定种子画一排粗细不同的竖条
                    var x = 0f; var s = 7; val k = size.width / 58f
                    while (x < 57f) { s = (s * 37 + 11) % 101; val w = if (s % 3 == 0) 2.2f else if (s % 5 == 0) 1.6f else 1f; if (x + w > 58f) break
                        drawRect(BpInk.copy(alpha = 0.82f), Offset(x * k, 0f), Size(w * k, size.height)); x += w + if (s % 2 == 1) 1.4f else 2f }
                }
            }
            BpSheen(tx.value, -202f)
        }
    }
}

@Composable
private fun BpPort(code: String, city: String, align: Alignment.Horizontal) {
    Column(horizontalAlignment = align) {
        Text(code, color = BpInk, fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 28.sp)
        Text(city, color = BpInk3, fontSize = 10.5.sp, modifier = Modifier.padding(top = 5.dp))
    }
}

@Composable
private fun BpField(k: String, v: String) {
    Column { Text(k, color = BpInk3, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold); Text(v, color = BpInk, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 2.dp)) }
}

// 全息光泽：一条斜着的彩色光带，随倾斜滑过
@Composable
private fun BpSheen(tilt: Float, shift: Float) {
    val a by animateFloatAsState(if (tilt != 0f) 1f else 0f, tween(450), label = "hot")
    androidx.compose.foundation.Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = a }) {
        val x0 = (-tilt * 150f - 144f + shift) * density; val w = 576f * density
        drawRect(Brush.horizontalGradient(0.3f to Color.Transparent, 0.4f to Color(0x21FF96E1), 0.47f to Color(0x2B96C8FF), 0.54f to Color(0x2196F5D7), 0.63f to Color.Transparent, startX = x0, endX = x0 + w))
    }
}
