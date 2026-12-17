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

// Lucian UX/UI Prompt #061 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#061
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import kotlin.math.abs

// 缩略图放大查看。用 SharedTransitionLayout 让同一张图从缩略图长到整张卡片。
// 正式用时把 LbPhoto 换成你的图片（painterResource / AsyncImage），文案换成真实说明
data class LbPhoto(val title: String, val subtitle: String, val colors: List<Color>, val sunLeft: Boolean)

val LbSamples = listOf(
    LbPhoto("城山日出峰", "第 1 天 · 早上", listOf(Color(0xFFFFB547), Color(0xFFFF6B8B), Color(0xFF3B2F9E)), false),
    LbPhoto("挟才海滩", "第 2 天 · 下午", listOf(Color(0xFF7DE3F0), Color(0xFF22C3A6), Color(0xFF0E5E63)), true),
    LbPhoto("山茶花小路", "第 2 天 · 傍晚", listOf(Color(0xFFFF9BA8), Color(0xFFE5484D), Color(0xFF5B1530)), false),
    LbPhoto("汉拿山山脊", "第 3 天 · 清晨", listOf(Color(0xFFB7A4FF), Color(0xFF5B8CFF), Color(0xFF1A1B4A)), false)
)

@Composable
private fun LbArt(p: LbPhoto, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        val w = size.width; val h = size.height
        drawRect(Brush.verticalGradient(0f to p.colors[0], 0.6f to p.colors[1], 1f to p.colors[2]))
        drawCircle(Color.White.copy(alpha = 0.55f), minOf(w, h) * 0.15f, Offset(w * (if (p.sunLeft) 0.27f else 0.7f), h * 0.375f))
        drawPath(Path().apply { moveTo(0f, h * 0.675f); cubicTo(w * 0.23f, h * 0.55f, w * 0.43f, h * 0.625f, w * 0.63f, h * 0.575f); quadraticTo(w * 0.9f, h * 0.525f, w, h * 0.6f); lineTo(w, h); lineTo(0f, h); close() }, p.colors[2].copy(alpha = 0.55f))
        drawPath(Path().apply { moveTo(0f, h * 0.775f); cubicTo(w * 0.27f, h * 0.7f, w * 0.5f, h * 0.8f, w * 0.73f, h * 0.75f); quadraticTo(w * 0.9f, h * 0.725f, w, h * 0.75f); lineTo(w, h); lineTo(0f, h); close() }, p.colors[2].copy(alpha = 0.85f))
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun ThumbnailLightbox(photos: List<LbPhoto> = LbSamples) {
    val view = LocalView.current
    val density = LocalDensity.current.density
    var cur by remember { mutableStateOf<Int?>(null) }
    var zoom by remember { mutableStateOf(1f) }
    var dragX by remember { mutableStateOf(0f) }
    var dragY by remember { mutableStateOf(0f) }
    val morph = tween<androidx.compose.ui.geometry.Rect>(520, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f))
    val back by animateFloatAsState(if (dragY == 0f && dragX == 0f) 0f else 1f, tween(400, easing = CubicBezierEasing(0.34f, 1.4f, 0.64f, 1f)), label = "b")
    val z by animateFloatAsState(zoom, tween(450, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)), label = "z")
    fun tap() = view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)   // 原版没有震动，这里放大和换照片时轻震一下

    SharedTransitionLayout(Modifier.size(340.dp, 480.dp).clip(RoundedCornerShape(30.dp)).background(Color.White)) {
        AnimatedContent(cur, transitionSpec = { fadeIn(tween(450)) togetherWith fadeOut(tween(450)) }, label = "lb") { open ->
            if (open == null) {
                Column {
                    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp), verticalAlignment = Alignment.Bottom) {
                        Text("济州岛 4 日游", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                        Text("${photos.size} 张照片", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8E8A97))
                    }
                    Row(Modifier.padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(listOf(0 to 192, 2 to 92), listOf(1 to 92, 3 to 192)).forEach { col ->
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                col.forEach { (i, h) ->
                                    LbArt(photos[i], Modifier.sharedBounds(rememberSharedContentState("p$i"), this@AnimatedContent, boundsTransform = { _, _ -> morph })
                                        .fillMaxWidth().height(h.dp).clip(RoundedCornerShape(18.dp))
                                        .clickable(onClickLabel = "打开" + photos[i].title) { tap(); zoom = 1f; cur = i })
                                }
                            }
                        }
                    }
                }
            } else {
                val p = photos[open]
                Box(Modifier.fillMaxSize().background(Color(0xFF07070C).copy(alpha = maxOf(0.2f, 1f - maxOf(0f, dragY) / (300f * density))))) {
                    LbArt(p, Modifier.sharedBounds(rememberSharedContentState("p$open"), this@AnimatedContent, boundsTransform = { _, _ -> morph })
                        .fillMaxSize()
                        .offset { IntOffset((dragX * 0.5f * back).toInt(), (maxOf(0f, dragY) * back).toInt()) }
                        .graphicsLayer { scaleX = z * (1f - maxOf(0f, dragY) / (1600f * density)); scaleY = scaleX }
                        .pointerInput(open) {
                            detectTapGestures(onDoubleTap = { zoom = if (zoom > 1f) 1f else 2f })
                        }
                        .pointerInput(open, zoom) {
                            if (zoom > 1f) return@pointerInput
                            detectDragGestures(
                                onDragEnd = {
                                    when {
                                        abs(dragY) > abs(dragX) && dragY > 110f * density -> { cur = null }
                                        abs(dragX) > 70f * density -> { tap(); cur = (open + (if (dragX < 0) 1 else -1) + photos.size) % photos.size }
                                    }
                                    dragX = 0f; dragY = 0f
                                }
                            ) { _, d -> if (abs(dragY) + abs(d.y) > abs(dragX) + abs(d.x)) dragY += d.y else dragX += d.x }
                        })
                    if (zoom > 1f) Text("放大 2 倍", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 16.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.4f)).padding(horizontal = 10.dp, vertical = 5.dp))
                    Box(Modifier.align(Alignment.TopEnd).padding(14.dp).size(42.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.4f)).clickable(onClickLabel = "关闭") { cur = null }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, contentDescription = "关闭", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.Bottom) {
                        Column(Modifier.weight(1f)) {
                            Text(p.subtitle, color = Color.White.copy(alpha = 0.85f), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            Text(p.title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Text("${open + 1} / ${photos.size}", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.35f)).padding(horizontal = 9.dp, vertical = 5.dp))
                    }
                }
            }
        }
    }
}

// 用法：ThumbnailLightbox()   或   ThumbnailLightbox(你的照片)
