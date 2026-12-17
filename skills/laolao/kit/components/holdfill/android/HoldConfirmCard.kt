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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private enum class HoldPhase { Idle, Charging, Draining, Success }

private object HoldTiming {
    const val HOLD = 1.9        // 按满要多久（秒）
    const val DRAIN = 0.45      // 从满退到空
    const val SUCCESS = 1.45    // 成功状态停多久
    const val LEAD_IN = 0.7     // 演示：每轮先等一下再按
    const val AFTER = 4.5       // 演示：按完这一轮剩下的时间（合计 5.2 秒）
    const val USER_PAUSE = 3.0  // 用户碰过后，演示停多久
}

private val HoldSub = Color(0xFF8A8A96)
private val HoldFaint = Color(0xFFA1A1AB)
private val HoldFuchsia = Color(0xFFD946EF)
private val HoldMint = Color(0xFF34D399)
private val HoldGreen = Color(0xFF10B981)
private val HoldSealInk = Color(0xFF053B26)
private val HoldHeat = listOf(Accent, HoldFuchsia, Color(0xFFEC4899))   // 紫 → 品红 → 粉

/** 长按确认：按住 1.9 秒，颜色像液体一样从左边灌满按钮；中途松手退空，灌满变绿、压扁再弹回来 */
@Composable
fun HoldConfirmCard(modifier: Modifier = Modifier, autoplay: Boolean = true) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var phase by remember { mutableStateOf(HoldPhase.Idle) }
    var anchorAt by remember { mutableLongStateOf(System.nanoTime()) }
    var anchorP by remember { mutableDoubleStateOf(0.0) }
    var token by remember { mutableIntStateOf(0) }
    var touching by remember { mutableStateOf(false) }
    var pauseUntil by remember { mutableLongStateOf(0L) }
    var frameNanos by remember { mutableLongStateOf(System.nanoTime()) }
    val popX = remember { Animatable(1f) }
    val popY = remember { Animatable(1f) }

    fun raw(now: Long): Double {
        val dt = (now - anchorAt) / 1e9
        return when (phase) {
            HoldPhase.Idle -> 0.0
            HoldPhase.Charging -> (anchorP + dt / HoldTiming.HOLD).coerceIn(0.0, 1.0)
            HoldPhase.Draining -> (anchorP - dt / HoldTiming.DRAIN).coerceAtLeast(0.0)
            HoldPhase.Success -> 1.0
        }
    }
    fun complete() {
        anchorP = 1.0; anchorAt = System.nanoTime(); phase = HoldPhase.Success
        if (android.os.Build.VERSION.SDK_INT >= 30) view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        else view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        val mine = ++token
        scope.launch {   // 成功瞬间：横向拉到 1.07、纵向压到 0.88，再弹回来
            launch { popX.animateTo(1.07f, tween(110)); popX.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 438.6f)) }
            launch { popY.animateTo(0.88f, tween(110)); popY.animateTo(1f, spring(dampingRatio = 0.38f, stiffness = 385.6f)) }
        }
        scope.launch {
            delay((HoldTiming.SUCCESS * 1000).toLong())
            if (mine == token && phase == HoldPhase.Success) { anchorP = 0.0; phase = HoldPhase.Idle }
        }
    }
    fun beginCharge() {
        if (phase != HoldPhase.Idle && phase != HoldPhase.Draining) return
        val now = System.nanoTime()
        anchorP = raw(now); anchorAt = now; phase = HoldPhase.Charging
        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        val mine = ++token
        scope.launch {
            delay(((1 - anchorP) * HoldTiming.HOLD * 1000).toLong())
            if (mine == token && phase == HoldPhase.Charging) complete()
        }
    }
    fun releaseCharge() {
        if (phase != HoldPhase.Charging) return
        val now = System.nanoTime()
        anchorP = raw(now); anchorAt = now; phase = HoldPhase.Draining
        val mine = ++token
        scope.launch {
            delay((anchorP * HoldTiming.DRAIN * 1000).toLong() + 20)
            if (mine == token && phase == HoldPhase.Draining) { anchorP = 0.0; phase = HoldPhase.Idle }
        }
    }

    // 灌和退的时候逐帧刷新
    LaunchedEffect(phase) {
        if (phase == HoldPhase.Charging || phase == HoldPhase.Draining) while (true) withFrameNanos { frameNanos = it }
    }
    // 演示：没人碰时每 5.2 秒自己按一次
    LaunchedEffect(autoplay) {
        if (!autoplay) return@LaunchedEffect
        while (true) {
            delay((HoldTiming.LEAD_IN * 1000).toLong())
            if (System.nanoTime() < pauseUntil || phase != HoldPhase.Idle || touching) continue
            beginCharge()
            delay((HoldTiming.AFTER * 1000).toLong())
        }
    }

    val p = raw(System.nanoTime().coerceAtLeast(frameNanos)).let { 0.62 * it + 0.38 * it * it * (3 - 2 * it) }.toFloat()
    val time = ((frameNanos / 1e9) % 600).toFloat()
    val ambient by animateColorAsState(
        when (phase) { HoldPhase.Charging -> HoldFuchsia; HoldPhase.Success -> HoldMint; else -> Color(0xFF5A6078) }, tween(600), label = "ambient")

    BoxWithConstraints(modifier.fillMaxSize().background(Brush.radialGradient(listOf(ambient.copy(alpha = 0.14f), Color.Transparent), radius = 900f)),
        contentAlignment = Alignment.Center) {
        val cardW = minOf(maxWidth * 0.9f, 430.dp)
        Column(
            Modifier.width(cardW).height(352.dp)
                .shadow(24.dp, RoundedCornerShape(30.dp), ambientColor = Color(0x29280F59), spotColor = Color(0x29280F59))
                .background(Color.White, RoundedCornerShape(30.dp))
                .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 20.dp)
        ) {
            HoldHeader(phase)
            Spacer(Modifier.weight(1f))
            HoldDetails(phase)
            Spacer(Modifier.weight(1f))
            HoldCapsule(
                progress = p, time = time, phase = phase, width = cardW - 40.dp, popX = popX.value, popY = popY.value,
                modifier = Modifier.pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown()
                        touching = true; pauseUntil = Long.MAX_VALUE
                        beginCharge()
                        var cancelled = false
                        val slop = 30.dp.toPx()
                        while (true) {
                            val ch = awaitPointerEvent().changes.first()
                            if (!ch.pressed) break
                            val q = ch.position   // 手指移出按钮四周 30dp 以外就算放弃
                            if (!cancelled && (q.x < -slop || q.y < -slop || q.x > size.width + slop || q.y > size.height + slop)) {
                                cancelled = true; releaseCharge()
                            }
                        }
                        touching = false
                        pauseUntil = System.nanoTime() + (HoldTiming.USER_PAUSE * 1e9).toLong()
                        if (!cancelled) releaseCharge()
                    }
                }
            )
            val hint = when (phase) { HoldPhase.Charging -> "中途松手就会取消"; HoldPhase.Success -> "已提交审核 · 随时可以撤回"; else -> "按住 2 秒提交" }
            val hintColor by animateColorAsState(if (phase == HoldPhase.Success) HoldGreen else HoldFaint, tween(250), label = "hint")
            Text(hint, Modifier.fillMaxWidth().padding(top = 13.dp).height(16.dp), color = hintColor, fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

@Composable
private fun HoldHeader(phase: HoldPhase) {
    val ok = phase == HoldPhase.Success
    val tint by animateColorAsState(when (phase) { HoldPhase.Charging -> HoldFuchsia; HoldPhase.Success -> HoldGreen; else -> HoldSub }, tween(280), label = "chip")
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(44.dp).background(Accent.copy(alpha = 0.08f), RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) {
            Crossfade(ok, animationSpec = tween(300), label = "icon") { done ->
                Icon(if (done) Icons.Rounded.CheckCircle else Icons.Rounded.Send, null, Modifier.size(20.dp), tint = if (done) HoldGreen else Accent)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("提交审核", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            Text("提交后要等审核完才能再改", fontSize = 13.sp, color = HoldSub, maxLines = 1)
        }
        Row(
            Modifier.height(26.dp).background(tint.copy(alpha = 0.10f), CircleShape).border(0.75.dp, tint.copy(alpha = 0.24f), CircleShape).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(Modifier.size(6.dp).background(tint, CircleShape))
            Text(when (phase) { HoldPhase.Charging -> "按住中"; HoldPhase.Success -> "已提交"; else -> "待提交" }, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = tint)
        }
    }
}

@Composable
private fun HoldDetails(phase: HoldPhase) {
    val ok = phase == HoldPhase.Success
    val stateColor by animateColorAsState(if (ok) HoldGreen else Ink, tween(300), label = "state")
    Column(Modifier.fillMaxWidth().background(Color(0xFFF7F7F9), RoundedCornerShape(16.dp)).padding(horizontal = 14.dp)) {
        listOf("应用" to "专注森林 1.2.0", "截图" to "8 张", "状态" to (if (ok) "已提交" else "待提交")).forEachIndexed { i, (k, v) ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(0.75.dp).background(Ink.copy(alpha = 0.07f)))
            Row(Modifier.fillMaxWidth().height(38.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(k, fontSize = 13.5.sp, color = HoldSub)
                Spacer(Modifier.weight(1f))
                Text(v, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = if (i == 2) stateColor else Ink)
            }
        }
    }
}

@Composable
private fun HoldCapsule(progress: Float, time: Float, phase: HoldPhase, width: Dp, popX: Float, popY: Float, modifier: Modifier) {
    val sealed = phase == HoldPhase.Success
    val charging = phase == HoldPhase.Charging
    val charge = if (sealed) 0f else progress
    val morph = if (sealed) spring<Float>(dampingRatio = 0.58f, stiffness = 223.8f) else spring(dampingRatio = 0.82f, stiffness = 157.9f)
    val widthK by animateFloatAsState(if (sealed) 0.76f else 1f, morph, label = "w")          // 成功时缩到 76% 宽
    val pressK by animateFloatAsState(if (charging) 0.968f else 1f, morph, label = "press")   // 按住时缩到 0.968
    val sealA by animateFloatAsState(if (sealed) 1f else 0f, if (sealed) tween(120, easing = LinearOutSlowInEasing) else tween(400), label = "seal")
    val idleA by animateFloatAsState(if (phase == HoldPhase.Idle || phase == HoldPhase.Draining) 1f else 0f, tween(180), label = "l0")
    val holdA by animateFloatAsState(if (charging) 1f else 0f, tween(180), label = "l1")
    val doneA by animateFloatAsState(if (sealed) 1f else 0f, tween(180), label = "l2")
    val checkT by animateFloatAsState(if (sealed) 1f else 0f, if (sealed) tween(400, delayMillis = 160, easing = LinearOutSlowInEasing) else tween(150), label = "check")
    val tremA = if (charging) charge.pow(1.6f) * 1.25f else 0f   // 快满时的细微抖动
    val tx = sin(time * 61) * tremA + sin(time * 37) * tremA * 0.4f
    val ty = cos(time * 53) * tremA * 0.55f

    Box(modifier.width(width).height(64.dp).graphicsLayer { scaleX = popX; scaleY = popY }, contentAlignment = Alignment.Center) {
        // 灌进去的部分上方飘着一层暖光（模糊需要安卓 12 及以上，低版本只是一层淡色）
        Box(Modifier.align(Alignment.CenterStart).offset(y = (-9).dp).width(width * charge.coerceAtLeast(0.01f)).height(45.dp)
            .alpha(charge * 0.62f).blur(18.dp).background(Brush.horizontalGradient(HoldHeat), CircleShape))
        Box(Modifier.offset(y = (-4).dp).width(width * 0.6f).height(45.dp).alpha(sealA * 0.42f).blur(22.dp).background(HoldMint, CircleShape))
        Box(
            Modifier.width(width * widthK).height(64.dp)
                .graphicsLayer { val s = (1 - 0.022f * charge) * pressK; scaleX = s; scaleY = s; translationX = tx.dp.toPx(); translationY = ty.dp.toPx() }
                .shadow(if (charging) 4.dp else 10.dp, CircleShape, ambientColor = Color(0x47140A28), spotColor = Color(0x47140A28))
                .clip(CircleShape)
                .border(0.9.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = if (sealed) 0.45f else 0.16f), Color.White.copy(alpha = 0.03f))), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF2B2B35), Ink)))
                if (!sealed) {
                    val heat = Brush.horizontalGradient(HoldHeat, endX = size.width)
                    holdLiquid(size, progress, time * 0.8f + 1.7f, 7.dp.toPx(), 9.dp.toPx())?.let { drawPath(it, heat, alpha = 0.42f) }   // 前面的浅色浪头
                    holdLiquid(size, progress, time, 5.dp.toPx(), 0f)?.let { body ->
                        drawPath(body, heat)
                        clipPath(body) {
                            drawRect(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.30f), 0.48f to Color.White.copy(alpha = 0.04f), 1f to Color.Black.copy(alpha = 0.14f)))
                        }
                    }
                }
                if (sealA > 0f) {
                    drawRect(Brush.verticalGradient(listOf(HoldMint, HoldGreen)), alpha = sealA)
                    drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.28f), Color.Transparent), endY = size.height / 2), alpha = sealA)
                }
            }
            Row(Modifier.alpha(idleA), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Canvas(Modifier.size(16.dp)) {   // 按压图标：一个圈 + 中间一点
                    drawCircle(Color(0xFFF0ABFC), radius = 7.dp.toPx(), style = Stroke(1.8.dp.toPx()))
                    drawCircle(Color(0xFFF0ABFC), radius = 3.2.dp.toPx())
                }
                Text("按住提交审核", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 26.dp).alpha(holdA), verticalAlignment = Alignment.CenterVertically) {
                Text("继续按住", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Text("${(progress * 100).roundToInt()}%", color = Color.White.copy(alpha = 0.9f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
            }
            Row(Modifier.alpha(doneA).graphicsLayer { val s = 0.86f + 0.14f * doneA; scaleX = s; scaleY = s },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Canvas(Modifier.size(20.dp)) {   // 画出来的对勾
                    val path = Path().apply {
                        moveTo(size.width * 0.14f, size.height * 0.54f); lineTo(size.width * 0.40f, size.height * 0.79f); lineTo(size.width * 0.87f, size.height * 0.24f)
                    }
                    val pm = PathMeasure().apply { setPath(path, false) }
                    val part = Path(); pm.getSegment(0f, pm.length * checkT, part, true)
                    drawPath(part, HoldSealInk, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                }
                Text("已提交", color = HoldSealInk, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** 液面：从左边灌到一条会动的波浪线；两头波浪变小，空和满的时候边缘是直的 */
private fun holdLiquid(size: Size, progress: Float, time: Float, amplitude: Float, lead: Float): Path? {
    if (progress <= 0.002f) return null
    if (progress >= 0.998f) return Path().apply { addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height)) }
    val env = minOf(1f, progress * 7) * minOf(1f, (1 - progress) * 9)
    val amp = amplitude * env
    val front = size.width * progress + lead * env
    val pi = Math.PI.toFloat()
    return Path().apply {
        moveTo(0f, 0f)
        for (i in 0..26) {
            val f = i / 26f
            val x = front + sin(f * pi * 2.3f + time * 5.2f) * amp + sin(f * pi * 4.6f - time * 3.4f) * amp * 0.45f + sin(f * pi) * amp * 0.9f
            lineTo(x, size.height * f)
        }
        lineTo(0f, size.height); close()
    }
}
