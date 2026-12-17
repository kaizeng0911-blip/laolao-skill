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

// Lucian UX/UI Prompt #311 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#311
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput

// 活动弹窗：三张横幅自动轮播、也能拖；点「今天不再显示」弹窗缩进右下角的礼物按钮，旁边冒出「明天见～」，点礼物按钮能再看一次。
// 正式用时把 hiddenToday 存进 DataStore / SharedPreferences，今天已经关过就不再弹
private val EpInk = Color(0xFF16151B)
private val EpInk2 = Color(0xFF57535F)
private data class EpBanner(val tag: String, val title: String, val sub: String, val a: Color, val b: Color)
private val EpBanners = listOf(
    EpBanner("年终大促", "全场低至 3 折", "12 月 12 日 – 12 月 18 日", Color(0xFFF97316), Color(0xFFE11D48)),
    EpBanner("新人首单", "85 折券 + 包邮", "注册就能领", Color(0xFF6366F1), Color(0xFFA855F7)),
    EpBanner("App 专享", "每天上午 10 点秒杀", "打开提醒，别错过", Color(0xFF0EA5E9), Color(0xFF14B8A6))
)

@Composable
fun EventPopup(hiddenToday: Boolean = false, onHideToday: () -> Unit = {}, page: @Composable () -> Unit) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var off by remember { mutableStateOf(hiddenToday) }
    var cur by remember { mutableIntStateOf(0) }
    var bye by remember { mutableStateOf(false) }
    val slide = remember { Animatable(0f) }          // 当前横幅位置（单位：张）
    val appear = remember { Animatable(0f) }
    val fly by animateFloatAsState(if (off) 1f else 0f, tween(550, easing = CubicBezierEasing(0.6f, 0f, 0.3f, 1f)), label = "fly")
    val gift by animateFloatAsState(if (off) 1f else 0f, tween(450, delayMillis = if (off) 450 else 0, easing = CubicBezierEasing(0.3f, 1.7f, 0.5f, 1f)), label = "gift")
    val byeA by animateFloatAsState(if (bye) 1f else 0f, tween(400), label = "bye")
    val slideSpec = tween<Float>(500, easing = CubicBezierEasing(0.3f, 1f, 0.3f, 1f))
    LaunchedEffect(Unit) { delay(300); appear.animateTo(1f, tween(550, easing = CubicBezierEasing(0.3f, 1.4f, 0.5f, 1f))) }
    LaunchedEffect(off, cur) {   // 每 2.8 秒自己换一张
        if (off) return@LaunchedEffect
        delay(2800); cur = (cur + 1) % EpBanners.size; slide.animateTo(cur.toFloat(), slideSpec)
    }
    fun hide(today: Boolean) {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)   // 原版没有震动，这里收起时轻震一下
        off = true
        if (today) { onHideToday(); scope.launch { delay(520); bye = true; delay(2200); bye = false } }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = maxWidth - 52.dp
        page()
        Box(Modifier.fillMaxSize().background(Color(0xFF0A0A14).copy(alpha = 0.45f * (1 - fly))))
        Column(
            Modifier.padding(top = 66.dp).align(Alignment.TopCenter).width(w)
                .graphicsLayer {
                    val s = (0.9f + 0.1f * appear.value) * (1 - 0.92f * fly); scaleX = s; scaleY = s
                    translationY = 40f * density * (1 - appear.value) + fly * (this@BoxWithConstraints.maxHeight.toPx() / 2 - 108f * density)
                    translationX = fly * (this@BoxWithConstraints.maxWidth.toPx() / 2 - 42f * density)
                    alpha = appear.value.coerceIn(0f, 1f) * (1 - fly)
                }
                .shadow(30.dp, RoundedCornerShape(22.dp)).clip(RoundedCornerShape(22.dp)).background(Color.White)
        ) {
            Box(Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .pointerInput(Unit) {
                    var dx = 0f
                    detectHorizontalDragGestures(onDragStart = { dx = 0f }, onDragEnd = {
                        val n = EpBanners.size
                        cur = if (dx < -40f * density) (cur + 1) % n else if (dx > 40f * density) (cur - 1 + n) % n else cur
                        scope.launch { slide.animateTo(cur.toFloat(), slideSpec) }
                    }) { ch, d -> ch.consume(); dx += d; scope.launch { slide.snapTo(cur - dx / size.width) } }
                }) {
                EpBanners.forEachIndexed { i, b ->
                    Box(Modifier.fillMaxSize().graphicsLayer { translationX = (i - slide.value) * size.width }.background(Brush.linearGradient(listOf(b.a, b.b)))) {
                        Box(Modifier.align(Alignment.BottomEnd).offset(x = 30.dp, y = (-40).dp).size(150.dp).graphicsLayer { rotationZ = 18f }.clip(RoundedCornerShape(40.dp)).background(Color.White.copy(alpha = 0.18f)))
                        Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 26.dp)) {
                            Text(b.tag, color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.44.sp)
                            Text(b.title, color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black, lineHeight = 32.sp, modifier = Modifier.padding(top = 6.dp))
                            Spacer(Modifier.weight(1f))
                            Text(b.sub, color = Color.White.copy(alpha = 0.9f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    EpBanners.indices.forEach { i ->
                        val dw by animateDpAsState(if (i == cur) 18.dp else 6.dp, tween(300), label = "d$i")
                        Box(Modifier.size(dw, 6.dp).clip(CircleShape).background(Color.White.copy(alpha = if (i == cur) 1f else 0.5f)))
                    }
                }
                Text("${cur + 1} / ${EpBanners.size}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.3f)).padding(horizontal = 8.dp, vertical = 3.dp))
            }
            HorizontalDivider(color = Color(0x1716151B))
            Row(Modifier.height(46.dp)) {
                Box(Modifier.weight(1f).fillMaxHeight().clickable(enabled = !off) { hide(true) }, contentAlignment = Alignment.Center) { Text("今天不再显示", color = EpInk2, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold) }
                VerticalDivider(color = Color(0x1716151B))
                Box(Modifier.weight(1f).fillMaxHeight().clickable(enabled = !off) { hide(false) }, contentAlignment = Alignment.Center) { Text("关闭", color = EpInk, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold) }
            }
        }
        Row(Modifier.align(Alignment.BottomEnd).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("明天见～", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.graphicsLayer { alpha = byeA; translationX = 8f * density * (1 - byeA) }.clip(RoundedCornerShape(10.dp)).background(EpInk).padding(horizontal = 11.dp, vertical = 7.dp))
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(52.dp).graphicsLayer { scaleX = gift; scaleY = gift }.shadow(12.dp, CircleShape, spotColor = Color(0xFFF43F5E))
                .clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFFF43F5E), Color(0xFFF97316))))
                .clickable(enabled = off) { view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); off = false; bye = false },
                contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.CardGiftcard, contentDescription = "再看一次活动", tint = Color.White, modifier = Modifier.size(24.dp))
            }
        }
    }
}
