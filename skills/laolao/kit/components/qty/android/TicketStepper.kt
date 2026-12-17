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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.text.TextStyle
import kotlin.math.abs
import kotlinx.coroutines.isActive

private val StepInk = Color(0xFF141518)
private val StepLilac = Color(0xFFEDE5FF)
private val StepViolet = Color(0xFF7C3AED)
private val StepPurple = Color(0xFFA855F7)
private val StepFuchsia = Color(0xFFD946EF)
private val StepDeep = Color(0xFF5B21B6)
private val StepSettle = spring<Float>(dampingRatio = 0.80f, stiffness = 246.7f)   // response 0.40
private val StepRoll = spring<Float>(dampingRatio = 0.82f, stiffness = 273.4f)     // response 0.38
private const val STEP_PRICE = 68

/** 一个字的滚动：t 追着 target 走，「还差多少」就是这次换字的进度，连点很快也不会乱 */
@Composable
private fun StepRollSlot(ch: String, dir: Float, dist: Float, delayMs: Long, style: TextStyle) {
    var old by remember { mutableStateOf<String?>(null) }
    var cur by remember { mutableStateOf(ch) }
    var target by remember { mutableFloatStateOf(0f) }
    val t = remember { Animatable(0f) }
    LaunchedEffect(ch) {
        if (ch != cur) { old = cur; cur = ch; target += 1; kotlinx.coroutines.delay(delayMs); t.animateTo(target, StepRoll) }
    }
    val p = maxOf(0f, t.value - (target - 1)); val c = minOf(1f, p)
    Box(contentAlignment = Alignment.Center) {
        old?.let {   // 旧字往反方向滚出去：缩小、变模糊
            Text(it, Modifier.graphicsLayer { val s = 1 - 0.26f * c; scaleX = s; scaleY = s; alpha = maxOf(0f, 1 - 1.9f * c); translationY = (-dir * dist * p).dp.toPx() }
                .blur((2.4f * c).dp), style = style)
        }
        // 新字从变化方向滚进来：放大、去模糊
        Text(cur, Modifier.graphicsLayer { val s = 0.74f + 0.26f * c; scaleX = s; scaleY = s; alpha = minOf(1f, 1.7f * c); translationY = (dir * dist * (1 - p)).dp.toPx() }
            .blur((2.4f * (1 - c)).dp), style = style)
    }
}

/** 弹性数量步进器（演出购票例子）：按 − / + 时胶囊往那一侧歪一下；数量和小计像里程表一样滚动 */
@Composable
fun TicketStepper(modifier: Modifier = Modifier, autoplay: Boolean = true) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var qty by remember { mutableIntStateOf(2) }
    var dir by remember { mutableFloatStateOf(1f) }
    var pressed by remember { mutableIntStateOf(0) }
    var lastTouch by remember { mutableLongStateOf(0L) }
    val tilt = remember { Animatable(0f) }
    val pressMinus by animateFloatAsState(if (pressed == -1) 1f else 0f, if (pressed != 0) tween(110, easing = LinearOutSlowInEasing) else StepSettle, label = "pm")
    val pressPlus by animateFloatAsState(if (pressed == 1) 1f else 0f, if (pressed != 0) tween(110, easing = LinearOutSlowInEasing) else StepSettle, label = "pp")

    fun press(side: Int) { pressed = side; scope.launch { tilt.animateTo(side.toFloat(), tween(110, easing = LinearOutSlowInEasing)) } }
    fun release() { pressed = 0; scope.launch { tilt.animateTo(0f, StepSettle) } }
    fun commit(side: Int): Boolean { val n = qty + side; if (n !in 1..8) return false; dir = side.toFloat(); qty = n; return true }

    LaunchedEffect(autoplay) {   // 演示：固定 5.5 秒一轮，用户 3 秒内碰过就跳过
        if (!autoplay) return@LaunchedEffect
        val script = listOf(2.10 to 1, 2.74 to 1, 3.38 to 1, 4.30 to -1, 4.94 to -1, 5.58 to -1)
        val origin = System.currentTimeMillis()
        var cycle = 0
        while (isActive) {
            val base = origin + cycle * 5500L
            for ((at, side) in script) {
                kotlinx.coroutines.delay(maxOf(0L, base + (at * 1000).toLong() - System.currentTimeMillis()))
                if (System.currentTimeMillis() - lastTouch <= 3000) continue
                press(side); kotlinx.coroutines.delay(120); commit(side); release()
            }
            cycle++
            kotlinx.coroutines.delay(maxOf(0L, base + 6700 - System.currentTimeMillis()))
            if (qty != 2 && System.currentTimeMillis() - lastTouch > 3000) { dir = if (qty > 2) -1f else 1f; qty = 2 }
        }
    }

    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val k = minOf(maxWidth, maxHeight).value / 393f   // 卡片按 346 设计，按容器短边缩放
        Column(
            Modifier.requiredSize(346.dp).graphicsLayer { scaleX = k; scaleY = k }
                .shadow(30.dp, RoundedCornerShape(36.dp), ambientColor = StepDeep.copy(alpha = 0.08f), spotColor = StepDeep.copy(alpha = 0.08f))
                .clip(RoundedCornerShape(36.dp))
                .background(Color.White)
                .drawBehind {   // 日期块那边透过来的一点淡紫
                    drawRect(Brush.radialGradient(listOf(StepLilac.copy(alpha = 0.95f), StepLilac.copy(alpha = 0.45f), StepLilac.copy(alpha = 0f)),
                        center = Offset(size.width * 0.10f, size.height * 0.06f), radius = 250.dp.toPx()))
                }
                .border(0.5.dp, StepInk.copy(alpha = 0.07f), RoundedCornerShape(36.dp))
                .padding(26.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.size(60.dp).shadow(12.dp, RoundedCornerShape(17.dp), spotColor = Color(0x6BA78BFA))
                    .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFF6F2FF))), RoundedCornerShape(17.dp)),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("周六", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, color = StepInk.copy(alpha = 0.46f))
                    Text("14", fontSize = 25.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.6).sp, color = StepInk)
                }
                Spacer(Modifier.weight(1f))
                Text("电子票", Modifier.height(26.dp).background(Color.White.copy(alpha = 0.7f), CircleShape).border(0.5.dp, StepInk.copy(alpha = 0.09f), CircleShape)
                    .padding(horizontal = 11.dp).wrapContentHeight(), fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = StepInk.copy(alpha = 0.5f))
            }
            Spacer(Modifier.weight(1f))
            Text("晚场演出", fontSize = 31.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.6).sp, color = StepInk)
            Text("6月14日 · 19:30 · B 厅", Modifier.padding(top = 5.dp), fontSize = 15.5.sp, color = StepInk.copy(alpha = 0.5f))
            Box(Modifier.padding(top = 22.dp).fillMaxWidth().height(1.dp).background(StepInk.copy(alpha = 0.07f)))
            Row(Modifier.padding(top = 18.dp).fillMaxWidth()) {
                Text("普通票", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = StepInk)
                Spacer(Modifier.weight(1f))
                Text("¥$STEP_PRICE / 张", fontSize = 15.sp, color = StepInk.copy(alpha = 0.5f))
            }
            Row(Modifier.padding(top = 20.dp).fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                val t = tilt.value; val a = abs(t)
                // 歪向按的那一侧：外层绕中心转 + 平移，内层以那一侧为轴拉伸
                Row(
                    Modifier.graphicsLayer { translationX = (2.5f * t).dp.toPx(); translationY = (1.2f * a).dp.toPx(); rotationY = 13f * t; rotationZ = 3.2f * t; cameraDistance = 12f * density }
                        .graphicsLayer { transformOrigin = TransformOrigin(if (t >= 0) 0f else 1f, 0.5f); scaleX = 1 + 0.022f * a; scaleY = 1 - 0.012f * a }
                        .shadow(14.dp, CircleShape, ambientColor = StepDeep.copy(alpha = 0.28f), spotColor = StepDeep.copy(alpha = 0.28f))
                        .background(Brush.linearGradient(listOf(StepViolet, StepPurple, StepFuchsia)), CircleShape)
                        .background(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.12f), 0.5f to Color.Transparent), CircleShape)
                        .border(0.5.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                        .padding(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(-1, 1).forEach { side ->
                        if (side == 1) Box(Modifier.size(50.dp, 44.dp), contentAlignment = Alignment.Center) {
                            StepRollSlot("$qty", dir, 19f, 0, TextStyle(fontSize = 23.sp, fontWeight = FontWeight.SemiBold, color = Color.White))
                        }
                        val pv = if (side < 0) pressMinus else pressPlus
                        val atLimit = if (side > 0) qty >= 8 else qty <= 1
                        val iconA by animateFloatAsState(if (atLimit) 0.32f else 0.96f, label = "lim$side")
                        Box(
                            Modifier.size(44.dp).graphicsLayer { val s = 1 - 0.10f * pv; scaleX = s; scaleY = s }
                                .background(Color.White.copy(alpha = 0.12f + 0.16f * pv), CircleShape).border(0.5.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                                .pointerInput(side) {
                                    awaitEachGesture {
                                        awaitFirstDown(); lastTouch = System.currentTimeMillis(); press(side)
                                        while (true) { val ch = awaitPointerEvent().changes.first(); if (!ch.pressed) break }
                                        lastTouch = System.currentTimeMillis()
                                        if (commit(side)) view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                        release()
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(Modifier.size(13.dp)) {   // − / + 符号；到上限 / 下限时变淡
                                val w = 2.2.dp.toPx(); val c = Color.White.copy(alpha = iconA)
                                drawLine(c, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), w, StrokeCap.Round)
                                if (side > 0) drawLine(c, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), w, StrokeCap.Round)
                            }
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Column(Modifier.padding(bottom = 4.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text("小计", fontSize = 13.sp, color = StepInk.copy(alpha = 0.36f))
                    val big = TextStyle(fontSize = 33.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.6).sp, color = StepInk)
                    val digits = (qty * STEP_PRICE).toString()
                    Row(Modifier.animateContentSize(spring(dampingRatio = 0.86f, stiffness = 304.6f)), verticalAlignment = Alignment.Bottom) {
                        Text("¥", style = big)
                        // 从右往左编号，个位始终是同一个格子；越往左的位晚 0.035 秒开始滚
                        digits.forEachIndexed { i, ch ->
                            val fromRight = digits.length - 1 - i
                            key(fromRight) { StepRollSlot(ch.toString(), dir, 17f, 35L * fromRight, big) }
                        }
                        Text(".00", Modifier.padding(start = 1.dp, bottom = 5.dp), fontSize = 19.sp, fontWeight = FontWeight.Medium, color = StepInk.copy(alpha = 0.36f))
                    }
                }
            }
        }
    }
}
