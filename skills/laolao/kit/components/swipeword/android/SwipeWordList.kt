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

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Star
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt

// 左滑单词条：往左滑露出「收藏」「斩」两个按钮（各宽 80）；松手滑过 80 就停在打开的位置，不到就弹回。
// 拉过两个按钮之后阻力变大（0.55）；手指一口气滑过整行 60%，「斩」撑满整行并震一下，松手就斩掉（已掌握）
private val SwBg = Color(0xFF18181B)
private val SwRow = Color(0xFF27272A)
private val SwDrawer = Color(0xFF3F3F46)
private val SwAction = Color(0xFFE5484D)
private val SwInk = Color(0xFFF5F5F5)

private data class SwWord(val id: Int, val word: String, val phonetic: String, val meaning: String)

@Composable
fun SwipeWordList() {
    val words = remember {
        mutableStateListOf(
            SwWord(0, "abandon", "/əˈbændən/", "v. 放弃；抛弃"), SwWord(1, "meticulous", "/məˈtɪkjələs/", "adj. 一丝不苟的"),
            SwWord(2, "resilient", "/rɪˈzɪliənt/", "adj. 有韧性的"), SwWord(3, "ubiquitous", "/juːˈbɪkwɪtəs/", "adj. 无处不在的"),
            SwWord(4, "procrastinate", "/proʊˈkræstɪneɪt/", "v. 拖延")
        )
    }
    val starred = remember { mutableStateListOf<Int>() }
    var openId by remember { mutableStateOf<Int?>(null) }
    Column(Modifier.fillMaxSize().background(SwBg).padding(16.dp)) {
        Text("今日新词 ${words.size}", color = SwInk.copy(alpha = 0.55f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 4.dp, bottom = 12.dp))
        words.forEach { w ->
            key(w.id) {
                SwipeWordRow(
                    w, w.id in starred, open = openId == w.id,
                    onOpen = { openId = if (it) w.id else null },
                    onStar = { if (w.id in starred) starred.remove(w.id) else starred.add(w.id) },
                    onCut = { words.remove(w) }
                )
            }
        }
        if (words.isEmpty()) Text("都斩完了", color = SwInk.copy(alpha = 0.45f), fontSize = 13.sp,
            modifier = Modifier.fillMaxWidth().padding(top = 28.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
private fun SwipeWordRow(w: SwWord, starred: Boolean, open: Boolean, onOpen: (Boolean) -> Unit, onStar: () -> Unit, onCut: () -> Unit) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    val x = remember { Animatable(0f) }
    var raw by remember { mutableFloatStateOf(0f) }      // 手指实际走的距离（没有阻力）
    var width by remember { mutableIntStateOf(1) }
    var armed by remember { mutableStateOf(false) }
    var gone by remember { mutableStateOf(false) }
    val openPx = 160f * density
    val snap = spring<Float>(dampingRatio = 0.6f, stiffness = 500f)    // 带一点回弹（≈ snapBounce 0.2）

    LaunchedEffect(open) { if (!open && x.value != 0f && !armed) x.animateTo(0f, snap) }

    fun cut() {
        armed = true
        scope.launch {
            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            x.animateTo(-width.toFloat(), tween(200, easing = FastOutLinearInEasing))
            gone = true; delay(200); onCut()
        }
    }

    Box(
        Modifier
            .fillMaxWidth()
            .animateContentSize(tween(200))
            .height(if (gone) 0.dp else 64.dp)
            .padding(bottom = if (gone) 0.dp else 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(SwDrawer)
            .onSizeChanged { width = it.width }
    ) {
        // 下面那层：两个按钮
        Row(Modifier.matchParentSize(), horizontalArrangement = Arrangement.End) {
            if (!armed) SwAction(Icons.Rounded.Star, if (starred) "取消收藏" else "收藏", SwDrawer, 80.dp) {
                onStar(); view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); onOpen(false)
            }
            val cutW = with(androidx.compose.ui.platform.LocalDensity.current) {
                maxOf(80f * density, -x.value - if (armed) 0f else 80f * density).toDp()
            }
            SwAction(Icons.Rounded.Check, "斩", SwAction, cutW) { cut() }
        }
        // 上面那层：单词
        Row(
            Modifier
                .matchParentSize()
                .offset { IntOffset(x.value.roundToInt(), 0) }
                .clip(RoundedCornerShape(16.dp))
                .background(SwRow)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { raw = x.value },
                        onDragEnd = {
                            if (armed) cut()
                            else scope.launch {
                                val toOpen = -x.value > 80f * density
                                x.animateTo(if (toOpen) -openPx else 0f, snap); onOpen(toOpen)
                            }
                        },
                        onDragCancel = { scope.launch { x.animateTo(0f, snap) }; onOpen(false) }
                    ) { change, dx ->
                        change.consume()
                        raw = minOf(0f, raw + dx)
                        var nx = raw
                        if (-nx > openPx) nx = -(openPx + (-nx - openPx) * 0.55f)     // 拉过两个按钮之后阻力变大
                        val a = -raw > width * 0.6f
                        if (a != armed) { armed = a; if (a) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                        scope.launch { x.snapTo(nx) }
                    }
                }
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(w.word, color = SwInk, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(w.phonetic, color = SwInk.copy(alpha = 0.45f), fontSize = 11.sp)
            }
            Spacer(Modifier.weight(1f))
            Text(w.meaning, color = SwInk.copy(alpha = 0.7f), fontSize = 13.sp, maxLines = 1)
            if (starred) Icon(Icons.Rounded.Star, null, tint = Color(0xFFFACC15), modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun SwAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, color: Color, width: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    Column(
        Modifier.width(width).fillMaxHeight().background(color).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
