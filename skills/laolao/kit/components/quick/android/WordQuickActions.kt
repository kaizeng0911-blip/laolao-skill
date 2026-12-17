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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Brush
import kotlin.math.abs
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive

private val QaLift = spring<Float>(dampingRatio = 0.82f, stiffness = 246.7f)     // response 0.40
private val QaPop = spring<Float>(dampingRatio = 0.80f, stiffness = 304.6f)      // response 0.36
private val QaSettle = spring<Float>(dampingRatio = 0.86f, stiffness = 223.8f)   // response 0.42
private val QaGlide = spring<Float>(dampingRatio = 0.90f, stiffness = 146.0f)    // response 0.52
private val QaTap = spring<Float>(dampingRatio = 0.80f, stiffness = 685.4f)      // response 0.24
private val QaAmber = Color(0xFFFFB01F)
private val QaGreen = Color(0xFF10B981)
private val QaWords = listOf(Triple("serendipity", "今天", "意外发现的美好"), Triple("resilient", "周四", "能很快恢复的"), Triple("meticulous", "周一", "一丝不苟的"))

private fun qaRowMidY(i: Int) = 78f + i * 64f + 30f
private fun qaPillMidY(i: Int) = 78f + i * 64f - 10f - 26f
private fun qaBtnMidX(a: Int) = 175f - 200.5f / 2 + 4 + 22 + a * 48f + (if (a == 3) 4.5f else 0f)

/** 一个线条图标（24×24 的 SVG 路径） */
@Composable
private fun QaIcon(paths: List<String>, color: Color, fill: Color? = null, modifier: Modifier = Modifier.size(22.dp)) {
    val parsed = remember(paths) { paths.map { PathParser().parsePathString(it).toPath() } }
    Canvas(modifier) {
        scale(size.width / 24f, pivot = Offset.Zero) {
            parsed.forEach { p ->
                if (fill != null) drawPath(p, fill)
                drawPath(p, color, style = Stroke(1.7f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
            }
        }
    }
}

private val QaPaths = mapOf("known" to listOf("M8.3 12.3l2.6 2.5 4.8-5.2"), "knownOn" to listOf("M8.3 12.3l2.6 2.5 4.8-5.2"), "speak" to listOf("M4.5 9.5h3l4.5-3.8v12.6L7.5 14.5h-3Z", "M15.6 9.2a4 4 0 0 1 0 5.6M18.3 6.6a7.6 7.6 0 0 1 0 10.8"), "star" to listOf("M12 3.8l2.5 5.2 5.6.7-4.1 3.9 1 5.6-5-2.8-5 2.8 1-5.6-4.1-3.9 5.6-.7Z"), "starOn" to listOf("M12 3.8l2.5 5.2 5.6.7-4.1 3.9 1 5.6-5-2.8-5 2.8 1-5.6-4.1-3.9 5.6-.7Z"), "trash" to listOf("M4.5 7h15M9.5 7V4.8h5V7M6.5 7l.9 12.2h9.2L17.5 7M10.2 10.5v5.5M13.8 10.5v5.5"), "plus" to listOf("M12 5.5v13M5.5 12h13"), "badgeKnown" to listOf("M8.3 12.3l2.6 2.5 4.8-5.2"), "badgeStar" to listOf("M12 3.8l2.5 5.2 5.6.7-4.1 3.9 1 5.6-5-2.8-5 2.8 1-5.6-4.1-3.9 5.6-.7Z"))

/** 长按快捷操作（背单词 app 例子）：长按一个单词，它浮起来、其他行变虚，上方弹出一排黑色胶囊按钮 */
@Composable
fun WordQuickActions(modifier: Modifier = Modifier, autoplay: Boolean = true) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var active by remember { mutableStateOf<Int?>(null) }
    var pressed by remember { mutableStateOf<Int?>(null) }
    var host by remember { mutableIntStateOf(1) }
    var hot by remember { mutableStateOf<Int?>(null) }
    val starred = remember { mutableStateListOf<Int>() }
    val known = remember { mutableStateListOf<Int>() }
    val removed = remember { mutableStateListOf<Int>() }
    val tipX = remember { Animatable(304f) }; val tipY = remember { Animatable(262f) }
    val tipOn = remember { Animatable(0f) }; val tipDown = remember { Animatable(0f) }
    var autoJob by remember { mutableStateOf<Job?>(null) }
    var resumeJob by remember { mutableStateOf<Job?>(null) }
    val open = active != null

    fun openRow(i: Int) { host = i; pressed = null; active = i; view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }
    fun close() { if (active != null) { active = null; hot = null } }
    fun closeSoon(ms: Long) { scope.launch { delay(ms); close() } }
    fun perform(a: Int) {
        val i = active ?: return
        when (a) {
            0 -> { if (i in known) known.remove(i) else known.add(i); view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); closeSoon(500) }   // 已掌握
            2 -> { if (i in starred) starred.remove(i) else starred.add(i); view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); closeSoon(600) }   // 收藏
            1 -> closeSoon(120)   // 发音：在这里播放读音
            else -> { close(); scope.launch { delay(100); removed.add(i); delay(1500); removed.remove(i) } }   // 删除（演示 1.6 秒后放回）
        }
    }
    suspend fun playOnce(t0: Long) {   // 演示一轮
        suspend fun at(s: Double) { delay(maxOf(0L, t0 + (s * 1000).toLong() - System.currentTimeMillis())) }
        tipX.snapTo(304f); tipY.snapTo(262f)
        scope.launch { tipOn.animateTo(1f, tween(200)) }
        scope.launch { tipX.animateTo(290f, QaGlide) }; scope.launch { tipY.animateTo(qaRowMidY(1) + 3, QaGlide) }
        at(0.55); scope.launch { tipDown.animateTo(1f, QaTap) }; pressed = 1
        at(0.95); openRow(1)
        at(1.25); scope.launch { tipDown.animateTo(0f, QaTap) }
        at(1.50); scope.launch { tipX.animateTo(qaBtnMidX(2) + 5, QaGlide) }; scope.launch { tipY.animateTo(qaPillMidY(1) + 9, QaGlide) }
        at(2.00); scope.launch { tipDown.animateTo(1f, QaTap) }; hot = 2
        at(2.12); if (1 !in starred) starred.add(1)
        at(2.26); scope.launch { tipDown.animateTo(0f, QaTap) }; hot = null
        at(2.50); scope.launch { tipX.animateTo(268f, QaGlide) }; scope.launch { tipY.animateTo(226f, QaGlide) }; scope.launch { delay(120); tipOn.animateTo(0f, tween(280)) }
        at(2.85); close()
        at(3.65); starred.remove(1)
    }
    fun startAuto(delayMs: Long) {
        autoJob?.cancel()
        autoJob = scope.launch { delay(delayMs); while (isActive) { val t0 = System.currentTimeMillis(); playOnce(t0); delay(maxOf(0L, t0 + 5500 - System.currentTimeMillis())) } }
    }
    fun userTouched() {
        if (!autoplay) return
        autoJob?.cancel(); autoJob = null
        scope.launch { tipOn.animateTo(0f, tween(150)) }; scope.launch { tipDown.animateTo(0f, QaTap) }; hot = null
        resumeJob?.cancel()
        resumeJob = scope.launch { delay(6000); active = null; pressed = null; starred.clear(); known.clear(); startAuto(900) }   // 停手 6 秒后复原再演示
    }
    LaunchedEffect(autoplay) { if (autoplay) startAuto(1500) }

    val rec by animateFloatAsState(if (open) 1f else 0f, if (open) QaLift else QaSettle, label = "recede")
    val cap by animateFloatAsState(if (open) 1f else 0f, if (open) QaPop else tween(130, easing = LinearOutSlowInEasing), label = "capsule")
    val div by animateFloatAsState(if (open) 1f else 0f, if (open) tween(200, delayMillis = 200) else tween(100), label = "divider")
    val btns = remember { List(4) { Animatable(0f) } }
    LaunchedEffect(open) {   // 四个按钮依次晚 0.05 秒弹出
        btns.forEachIndexed { k, b -> launch { if (open) { delay(70L + k * 50L); b.animateTo(1f, QaPop) } else b.animateTo(0f, tween(100)) } }
    }

    BoxWithConstraints(modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { userTouched(); close() } }, contentAlignment = Alignment.Center) {
        val raw = minOf(maxWidth, maxHeight).value * 0.875f / 350f
        val k = if (abs(raw - 1) < 0.03f) 1f else raw
        Box(Modifier.requiredSize(350.dp).graphicsLayer { scaleX = k; scaleY = k }) {
            Box(Modifier.fillMaxSize().shadow(28.dp, RoundedCornerShape(40.dp), ambientColor = Color(0x1A3C1E78), spotColor = Color(0x1A3C1E78))
                .background(Brush.verticalGradient(listOf(Color(0xFFFBFAFF), Color(0xFFF1ECFF))), RoundedCornerShape(40.dp))
                .border(0.5.dp, Color.Black.copy(alpha = 0.07f), RoundedCornerShape(40.dp)))
            Text("生词本", Modifier.offset(28.dp, 24.dp).height(40.dp).blur((2.5f * rec).dp).alpha(1 - 0.66f * rec.coerceIn(0f, 1f)),
                fontSize = 33.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.6).sp, color = Ink)
            Column(Modifier.offset(12.dp, 78.dp).width(326.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                QaWords.forEachIndexed { i, w ->
                    val lifted = active == i; val down = pressed == i && !lifted; val dimmed = open && !lifted
                    val lift by animateFloatAsState(if (lifted) 1f else 0f, if (open) QaLift else QaSettle, label = "lift$i")
                    val dim by animateFloatAsState(if (dimmed) 1f else 0f, if (open) QaLift else QaSettle, label = "dim$i")
                    val press by animateFloatAsState(if (down) 1f else 0f, QaTap, label = "press$i")
                    val gone by animateFloatAsState(if (i in removed) 1f else 0f, if (i in removed) tween(220, easing = LinearOutSlowInEasing) else QaSettle, label = "gone$i")
                    Row(
                        Modifier.fillMaxWidth().height(60.dp).zIndex(if (lifted) 2f else 0f)
                            .graphicsLayer { val s = 1 + 0.035f * lift - 0.025f * press; scaleX = s; scaleY = s; alpha = (1 - 0.66f * dim.coerceIn(0f, 1f)) * (1 - gone) }
                            .blur((2.5f * dim.coerceAtLeast(0f)).dp)
                            .shadow((14 * lift.coerceIn(0f, 1f)).dp, RoundedCornerShape(19.dp), ambientColor = Color(0x29281459), spotColor = Color(0x29281459))
                            .background(Color.White.copy(alpha = lift.coerceIn(0f, 1f)), RoundedCornerShape(19.dp))
                            .background(Ink.copy(alpha = 0.055f * press), RoundedCornerShape(19.dp))
                            .pointerInput(i) {   // 按住 0.32 秒打开；移动超过 24dp 取消
                                awaitEachGesture {
                                    val d = awaitFirstDown(); d.consume()   // 吃掉这次触摸，免得外层把松手当成「点空白处」
                                    userTouched()
                                    if (active != null) { close(); return@awaitEachGesture }
                                    pressed = i
                                    val slop = 24.dp.toPx()
                                    val ended = withTimeoutOrNull(320L) {
                                        var done = false
                                        while (!done) {
                                            val ch = awaitPointerEvent().changes.first(); ch.consume()
                                            if (!ch.pressed || (ch.position - d.position).getDistance() > slop) done = true
                                        }
                                        true
                                    }
                                    if (ended == null) {
                                        userTouched(); openRow(i)
                                        while (true) { val ch = awaitPointerEvent().changes.first(); ch.consume(); if (!ch.pressed) break }
                                    } else pressed = null
                                }
                            }
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(w.first, fontSize = 18.sp, fontWeight = FontWeight.Medium, letterSpacing = (-0.4).sp, color = Ink)
                            Text("${w.second} · ${w.third}", fontSize = 14.5.sp, color = Ink.copy(alpha = 0.48f), maxLines = 1)
                        }
                        AnimatedVisibility(i in known, enter = scaleIn(QaPop, 0.3f) + fadeIn(), exit = scaleOut(QaPop, 0.3f) + fadeOut()) {
                            QaIcon(QaPaths.getValue("badgeKnown"), Color.White, QaGreen, Modifier.size(16.dp))
                        }
                        AnimatedVisibility(i in starred, enter = scaleIn(QaPop, 0.3f) + fadeIn(), exit = scaleOut(QaPop, 0.3f) + fadeOut()) {
                            QaIcon(QaPaths.getValue("star"), Color(0xFFF29100), Color(0xFFF29100), Modifier.size(16.dp))
                        }
                    }
                }
            }
            Row(Modifier.offset(28.dp, 284.dp).width(298.dp).height(42.dp).blur((2.5f * rec).dp).alpha(1 - 0.66f * rec.coerceIn(0f, 1f)),
                verticalAlignment = Alignment.CenterVertically) {
                Text("${QaWords.size} 个单词", fontSize = 15.sp, color = Ink.copy(alpha = 0.46f))
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(42.dp).shadow(4.dp, CircleShape).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                    QaIcon(QaPaths.getValue("plus"), Ink, modifier = Modifier.size(18.dp))
                }
            }
            // 胶囊：从下往上弹出（缩放 0.7 → 1、下移 8 → 0）
            Row(
                Modifier.offset(x = (175f - 100.25f).dp, y = (qaPillMidY(host) - 26f).dp).width(200.5.dp).height(52.dp).zIndex(5f)
                    .graphicsLayer { transformOrigin = TransformOrigin(0.5f, 1f); val s = 0.7f + 0.3f * cap; scaleX = s; scaleY = s; translationY = (8 * (1 - cap)).dp.toPx(); alpha = cap.coerceIn(0f, 1f) }
                    .shadow(18.dp, CircleShape).background(Color(0xFF121317), CircleShape).border(0.5.dp, Color.White.copy(alpha = 0.13f), CircleShape)
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("known", "speak", "star", "trash").forEachIndexed { a, name ->
                    if (a == 3) Box(Modifier.width(0.5.dp).height(18.dp).alpha(div).background(Color.White.copy(alpha = 0.16f)))
                    val lit = (a == 0 && host in known) || (a == 2 && host in starred)
                    val hotV by animateFloatAsState(if (hot == a) 1f else 0f, QaTap, label = "hot$a")
                    Box(
                        Modifier.size(44.dp).graphicsLayer { val s = (0.3f + 0.7f * btns[a].value) * (1 - 0.08f * hotV); scaleX = s; scaleY = s; alpha = btns[a].value.coerceIn(0f, 1f) }
                            .background(Color.White.copy(alpha = 0.16f * hotV), CircleShape)
                            .pointerInput(a) { detectTapGestures(onPress = { userTouched(); hot = a; tryAwaitRelease(); hot = null }, onTap = { perform(a) }) },
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            a == 2 && lit -> QaIcon(QaPaths.getValue("star"), QaAmber, QaAmber)
                            a == 0 && lit -> QaIcon(QaPaths.getValue("knownOn"), Color(0xFF121317), Color.White)
                            else -> QaIcon(QaPaths.getValue(name), Color.White.copy(alpha = 0.94f))
                        }
                    }
                }
            }
            // 演示时的「手指」
            Box(Modifier.offset(x = (tipX.value - 17).dp, y = (tipY.value - 17).dp).size(34.dp).zIndex(6f)
                .graphicsLayer { val s = 1 - 0.12f * tipDown.value; scaleX = s; scaleY = s; alpha = tipOn.value }
                .background(Color.White.copy(alpha = 0.6f), CircleShape).border(1.5.dp, Ink.copy(alpha = 0.32f), CircleShape))
        }
    }
}
