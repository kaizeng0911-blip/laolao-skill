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

// Lucian UX/UI Prompt #422 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#422
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.material.icons.rounded.Star
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.zIndex
import kotlin.math.abs

// 单词卡片堆：最上面一张单词卡，后面叠两张。每隔几秒最上面那张歪一下飞走，下一张弹上来，熟练度星星一颗颗亮起；
// 也能直接拖着划走（跟手倾斜，后面那张跟着往前凑）。手指按着时暂停自动翻
private data class VsCard(val word: String, val phonetic: String, val meaning: String, val example: String, val tag: String, val color: Color, val level: Int)
private val VsCards = listOf(
    VsCard("serendipity", "/ˌserənˈdɪpəti/", "n. 意外发现美好事物的运气", "Meeting you was pure serendipity.", "名词", Color(0xFF7B61FF), 2),
    VsCard("resilient", "/rɪˈzɪliənt/", "adj. 有韧性的；能很快恢复的", "Kids are more resilient than we think.", "形容词", Color(0xFF0EA5E9), 4),
    VsCard("procrastinate", "/proʊˈkræstɪneɪt/", "v. 拖延", "Don't procrastinate — start today.", "动词", Color(0xFFF97316), 3),
    VsCard("ubiquitous", "/juːˈbɪkwɪtəs/", "adj. 无处不在的", "Phones are ubiquitous now.", "形容词", Color(0xFF14B8A6), 5)
)
private val VsSpring = CubicBezierEasing(0.3f, 1.35f, 0.5f, 1f)
private val VsDepth = listOf(Triple(0f, 1f, 1f), Triple(12f, 0.94f, 1f), Triple(24f, 0.88f, 1f), Triple(24f, 0.86f, 0f))

@Composable
fun VocabCardStack() {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val order = remember { mutableStateListOf(*VsCards.indices.toList().toTypedArray()) }
    val dx = remember { Animatable(0f) }
    val dy = remember { Animatable(0f) }
    val fly = remember { Animatable(0f) }      // 0 → 1：最上面那张飞出去
    var flyDir by remember { mutableFloatStateOf(-1f) }
    var flyingIdx by remember { mutableIntStateOf(-1) }
    var holding by remember { mutableStateOf(false) }
    var litIdx by remember { mutableIntStateOf(order.first()) }
    val density = androidx.compose.ui.platform.LocalDensity.current.density

    fun next(dir: Float, byUser: Boolean) {
        if (flyingIdx >= 0) return
        if (byUser) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        flyDir = dir; flyingIdx = order.first()
        scope.launch {
            fly.snapTo(0f)
            launch { fly.animateTo(1f, tween(500, easing = CubicBezierEasing(0.4f, 0.1f, 0.6f, 1f))) }
            order.add(order.removeAt(0)); litIdx = order.first()
            delay(460)
            flyingIdx = -1; fly.snapTo(0f); dx.snapTo(0f); dy.snapTo(0f)
        }
    }
    LaunchedEffect(holding) {      // 每 3.2 秒自动翻一张；按着时暂停
        while (!holding) { delay(3200); if (!holding) next(-1f, false) }
    }

    Box(
        Modifier.size(268.dp, 200.dp)
            .pointerInput(Unit) {
                var vx = 0f; var last = 0L
                detectDragGestures(
                    onDragStart = { holding = true },
                    onDragEnd = {
                        holding = false
                        if (abs(dx.value) > 80f * density || abs(vx) > 0.6f * density) next(if (dx.value < 0) -1f else 1f, true)
                        else scope.launch { launch { dx.animateTo(0f, tween(600, easing = VsSpring)) }; dy.animateTo(0f, tween(600, easing = VsSpring)) }
                    },
                    onDragCancel = { holding = false; scope.launch { dx.snapTo(0f); dy.snapTo(0f) } }
                ) { change, d ->
                    val now = change.uptimeMillis; if (last > 0) vx = d.x / (now - last).coerceAtLeast(1); last = now
                    scope.launch { dx.snapTo(dx.value + d.x); dy.snapTo(dy.value + d.y * 0.25f) }
                }
            },
        contentAlignment = Alignment.TopCenter
    ) {
        // 飞出去的那张已经排到最后面了，但飞的这 0.46 秒里还要画在最上面
        val drawList = order.mapIndexed { d, idx -> d to idx }.reversed()
        drawList.forEach { (d, idx) ->
            key(idx) {
                val isFly = idx == flyingIdx
                val isTop = d == 0 && !isFly
                val p = VsDepth[if (isFly) 0 else minOf(d, 3)]
                val pull = (abs(dx.value) / (140f * density)).coerceAtMost(1f)
                val targetDy by animateFloatAsState(if (d == 1) p.first - 12f * pull else p.first, tween(600, easing = VsSpring), label = "dy")
                val targetS by animateFloatAsState(if (d == 1) p.second + 0.06f * pull else p.second, tween(600, easing = VsSpring), label = "s")
                val alpha by animateFloatAsState(if (isFly) 1f - fly.value else p.third, tween(400), label = "a")
                val card = VsCards[idx]
                Column(
                    Modifier
                        .size(268.dp, 176.dp)
                        .zIndex(if (isFly) 12f else 10f - d)
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0.5f, 1f)
                            scaleX = targetS; scaleY = targetS
                            translationX = if (isFly) dx.value + flyDir * size.width * 1.3f * fly.value else if (isTop) dx.value else 0f
                            translationY = (targetDy + if (isFly) -14f * fly.value else 0f) * density + if (isTop || isFly) dy.value else 0f
                            rotationZ = if (isFly) flyDir * 14f * fly.value + dx.value / density / 18f * (1 - fly.value) else if (isTop) dx.value / density / 18f else 0f
                            this.alpha = alpha
                        }
                        .shadow(12.dp, RoundedCornerShape(20.dp), ambientColor = Color(0x4D281E50), spotColor = Color(0x4D281E50))
                        .clip(RoundedCornerShape(20.dp)).background(Color.White)
                        .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 16.dp)
                        .alpha(if (d == 0 || isFly) 1f else 0.35f)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(card.tag, color = card.color, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.clip(CircleShape).background(card.color.copy(alpha = 0.12f)).padding(horizontal = 8.dp, vertical = 3.dp))
                        Spacer(Modifier.weight(1f))
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            repeat(5) { k ->
                                val on = litIdx == idx && k < card.level
                                val s by animateFloatAsState(if (on) 1f else 0f, tween(500, delayMillis = if (on) 180 + k * 80 else 0, easing = CubicBezierEasing(0.3f, 1.7f, 0.5f, 1f)), label = "star")
                                Box(Modifier.size(14.dp)) {
                                    Icon(Icons.Rounded.Star, null, tint = Color(0xFFEAE7E1), modifier = Modifier.matchParentSize())
                                    Icon(Icons.Rounded.Star, null, tint = Color(0xFFF5B83D), modifier = Modifier.matchParentSize().graphicsLayer { scaleX = s; scaleY = s; rotationZ = -40f * (1 - s); this.alpha = s.coerceIn(0f, 1f) })
                                }
                            }
                        }
                    }
                    Text(card.word, color = Color(0xFF16151B), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 12.dp))
                    Text(card.phonetic, color = Color(0xFF8E8A97), fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                    Text(card.meaning, color = Color(0xFF16151B), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
                    Spacer(Modifier.weight(1f))
                    Text(card.example, color = Color(0xFF57535F), fontSize = 11.5.sp)
                }
            }
        }
    }
}
