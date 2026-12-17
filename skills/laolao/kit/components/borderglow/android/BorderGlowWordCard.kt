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

// 照 React Bits「BorderGlow」移植（MIT 协议）· https://reactbits.dev
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.PointerEventType
import kotlin.math.abs
import kotlin.math.atan2

// 边框流光单词卡。正式用时把 word / phonetic / meaning / example 换成词库里的数据
@Composable
fun BorderGlowWordCard(
    word: String = "serendipity", phonetic: String = "/ˌserənˈdɪpəti/", pos: String = "n.",
    meaning: String = "意外发现好东西的运气；机缘巧合",
    example: String = "It was pure serendipity that we met.", exampleZh: String = "我们能遇见，纯属机缘巧合。"
) {
    val view = LocalView.current
    val edge = remember { Animatable(0f) }      // 0–1，离边多近
    val angle = remember { Animatable(45f) }    // 0° 朝上，顺时针
    var open by remember { mutableStateOf(false) }
    var lit by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val on = ((edge.value - 0.3f) / 0.7f).coerceIn(0f, 1f)
    val colors = listOf(Color(0xFFA897FF), Color(0xFF7FB2FF), Color(0xFF5FD3BA), Color(0xFF7FB2FF), Color(0xFFA897FF))
    val shape = RoundedCornerShape(28.dp)

    // 挂上来时扫一圈（照原组件的 animated 时间线）
    LaunchedEffect(Unit) {
        angle.snapTo(110f)
        launch { edge.animateTo(1f, tween(500, easing = CubicBezierEasing(0.33f, 1f, 0.68f, 1f))) }
        launch { angle.animateTo(287.5f, tween(1500, easing = CubicBezierEasing(0.32f, 0f, 0.67f, 0f))); angle.animateTo(465f, tween(2250, easing = CubicBezierEasing(0.33f, 1f, 0.68f, 1f))) }
        delay(2500); edge.animateTo(0f, tween(1500, easing = CubicBezierEasing(0.32f, 0f, 0.67f, 0f)))
    }

    fun track(p: Offset, w: Float, h: Float) {
        val dx = p.x - w / 2; val dy = p.y - h / 2
        val kx = if (dx == 0f) Float.POSITIVE_INFINITY else (w / 2) / abs(dx)
        val ky = if (dy == 0f) Float.POSITIVE_INFINITY else (h / 2) / abs(dy)
        val e = (1f / minOf(kx, ky)).coerceIn(0f, 1f)
        var d = Math.toDegrees(atan2(dy, dx).toDouble()).toFloat() + 90f; if (d < 0) d += 360f
        scope.launch { edge.snapTo(e); angle.snapTo(d) }
        val now = e > 0.72f
        if (now && !lit) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)   // 原版没有震动：手指拖到边上、边框刚亮时轻震
        lit = now
    }

    Box(Modifier.width(300.dp)
        // 外圈柔光 + 边框 + 里面透出的颜色，都只画锥形那一段
        .drawWithCache {
            val r = 28.dp.toPx()
            val sweep = Brush.sweepGradient(colors)
            onDrawWithContent {
                drawContent()
                if (on <= 0f) return@onDrawWithContent
                drawContext.canvas.saveLayer(androidx.compose.ui.geometry.Rect(-60f, -60f, size.width + 60f, size.height + 60f), androidx.compose.ui.graphics.Paint())
                for (k in 4 downTo 1) drawRoundRect(colors[k % 3].copy(alpha = 0.12f * on), Offset(-k * 4f, -k * 4f), androidx.compose.ui.geometry.Size(size.width + k * 8f, size.height + k * 8f), CornerRadius(r + k * 4f))
                drawRoundRect(sweep, cornerRadius = CornerRadius(r), alpha = on * 0.18f)
                drawRoundRect(sweep, cornerRadius = CornerRadius(r), style = Stroke(2.dp.toPx()), alpha = on)
                // 锥形遮罩：AngularGradient 的 0° 朝右，所以转 -90°
                rotate(angle.value - 90f) {
                    val s = 25f / 360f
                    drawCircle(Brush.sweepGradient(0f to Color.Black, s to Color.Transparent, 1f - s to Color.Transparent, 1f to Color.Black), radius = size.maxDimension * 2, blendMode = BlendMode.DstIn)
                }
                drawContext.canvas.restore()
            }
        }
        .shadow(16.dp, shape, ambientColor = Color(0x553C288C), spotColor = Color(0x553C288C))
        .clip(shape).background(Color.White)
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val ev = awaitPointerEvent()
                    val p = ev.changes.first()
                    if (ev.type == PointerEventType.Exit || ev.type == PointerEventType.Release) { lit = false; scope.launch { edge.animateTo(0f, tween(400)) } }
                    else track(p.position, size.width.toFloat(), size.height.toFloat())
                }
            }
        }
        .clickable(onClickLabel = if (open) "合上释义" else "看释义") { open = !open; view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) }   // 翻开释义时轻震
        .padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 20.dp)) {
        Column {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("六级", color = Color(0xFF6A57D8), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.clip(CircleShape).background(Color(0xFFEFEBFF)).padding(horizontal = 9.dp, vertical = 3.dp))
                Spacer(Modifier.weight(1f))
                Text("今日第 7 个", color = Color(0xFF9A95A8), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Text(word, color = Color(0xFF1F1B2E), fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.7).sp, modifier = Modifier.padding(top = 16.dp))
            Row(Modifier.padding(top = 6.dp)) {
                Text(phonetic, color = Color(0xFF6E6880), fontSize = 14.sp)
                Text(" $pos", color = Color(0xFF7C63E6), fontSize = 14.sp, fontWeight = FontWeight.Bold, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
            }
            AnimatedVisibility(open, enter = expandVertically(tween(450, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))) + fadeIn(tween(300, 80)), exit = shrinkVertically(tween(450)) + fadeOut(tween(200))) {
                Column {
                    HorizontalDivider(Modifier.padding(top = 16.dp), color = Color(0x1F1F1B2E))
                    Text(meaning, color = Color(0xFF1F1B2E), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 14.dp))
                    Text(example, color = Color(0xFF3D3850), fontSize = 14.sp, modifier = Modifier.padding(top = 10.dp))
                    Text(exampleZh, color = Color(0xFF8A8498), fontSize = 12.5.sp, modifier = Modifier.padding(top = 2.dp))
                }
            }
            Text("点一下看释义", color = Color(0xFFA6A0B5).copy(alpha = if (open) 0f else 1f), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 16.dp))
        }
    }
}

// 用法：BorderGlowWordCard()
