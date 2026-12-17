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

// Lucian UX/UI Prompt #223 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#223
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex

// 滚动叠卡。正式用时把 cards 换成你的内容
data class SsCard(val num: String, val title: String, val text: String, val colors: List<Color>)

val SsSamples = listOf(
    SsCard("01", "挑一本词书", "从生活常用词开始，一天只学 10 个。", listOf(Color(0xFF9A82F5), Color(0xFF6C8BFA))),
    SsCard("02", "看图记单词", "每个单词配一张图，看一眼就想起来。", listOf(Color(0xFFF76707), Color(0xFFF59F00))),
    SsCard("03", "大声读出来", "跟着标准发音读，读对了会夸你。", listOf(Color(0xFF0CA678), Color(0xFF15AABF))),
    SsCard("04", "每天来复习", "快忘的单词会自动排到前面。", listOf(Color(0xFFE64980), Color(0xFFBE4BDB)))
)

@Composable
fun StickyCardStack(cards: List<SsCard> = SsSamples) {
    val view = LocalView.current
    val density = LocalDensity.current.density
    val scroll = rememberScrollState()
    val cardH = 330f; val gap = 24f; val head = 22f + 44f
    val off = scroll.value / density
    val covered = ((off + 6f) / (cardH + gap)).toInt()
    LaunchedEffect(covered) { if (scroll.isScrollInProgress) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }   // 原版没有震动，这里每盖上一张卡轻震一下

    Box(Modifier.size(300.dp, 500.dp).clip(RoundedCornerShape(30.dp)).background(Color(0xFFF5F3EF))) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 30.dp)) {
            Text("怎么学", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color(0xFF16151B), modifier = Modifier.padding(start = 4.dp, bottom = 14.dp))
            Box(Modifier.fillMaxWidth().height((cards.size * (cardH + gap)).dp)) {
                cards.forEachIndexed { i, c ->
                    val natural = i * (cardH + gap)
                    val y = maxOf(natural, off + 14f + i * 12f - head)
                    var depth = 0f
                    for (j in i + 1 until cards.size) {
                        val pos = j * (cardH + gap) - off + head
                        depth += (1f - (pos - (14f + j * 12f)) / 330f).coerceIn(0f, 1f)
                    }
                    Box(Modifier.offset { IntOffset(0, (y * density).toInt()) }.zIndex(i.toFloat())
                        .graphicsLayer { scaleX = 1f - depth * 0.06f; scaleY = scaleX; transformOrigin = TransformOrigin(0.5f, 0f) }
                        .fillMaxWidth().height(cardH.dp).shadow(12.dp, RoundedCornerShape(24.dp)).clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(c.colors))) {
                        Box(Modifier.align(Alignment.TopEnd).padding(18.dp).size(90.dp).graphicsLayer { rotationZ = 12f }.clip(RoundedCornerShape(26.dp)).background(Color.White.copy(alpha = 0.18f))) {
                            Box(Modifier.padding(22.dp).fillMaxSize().clip(CircleShape).background(Color.White.copy(alpha = 0.35f)))
                        }
                        Column(Modifier.fillMaxSize().padding(20.dp)) {
                            Text(c.num, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace)
                            Spacer(Modifier.weight(1f))
                            Text(c.title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black)
                            Text(c.text, color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
                        }
                        Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = depth * 0.18f)))
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.height(44.dp).clip(CircleShape).background(Brush.horizontalGradient(listOf(Color(0xFFA897FF), Color(0xFF7FB2FF), Color(0xFF5FD3BA)))).clickable {}.padding(horizontal = 22.dp), contentAlignment = Alignment.Center) {
                    Text("开始学习", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

// 用法：StickyCardStack()
