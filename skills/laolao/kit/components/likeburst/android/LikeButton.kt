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

import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.ui.draw.scale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// 点赞按钮：点一下爱心填满变红、先缩一下再弹回，周围炸开 8 个小点；再点取消。点赞时轻震一下
private val LikeRed = Color(0xFFF40051)
private val LikePop = CubicBezierEasing(0.34f, 1.96f, 0.64f, 1f)
private val LikeEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private class LikeDot(val dx: Float, val dy: Float, val size: Float, val endScale: Float, val durMs: Int, val delayMs: Int) {
    val t = Animatable(0f)
}

@Composable
fun LikeButton() {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var liked by remember { mutableStateOf(false) }
    var count by remember { mutableIntStateOf(128) }
    val pop = remember { Animatable(1f) }
    var dots by remember { mutableStateOf(emptyList<LikeDot>()) }
    val heartColor by animateColorAsState(if (liked) LikeRed else Ink, tween(150, easing = LikeEase), label = "heart")

    fun toggle() {
        liked = !liked
        count += if (liked) 1 else -1
        if (!liked) return
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        scope.launch {
            pop.snapTo(1f)
            pop.animateTo(0.82f, tween(105, easing = LinearOutSlowInEasing))
            pop.animateTo(1f, tween(245, easing = LikePop))
        }
        // 每次都重新随机方向、远近、大小，看起来更自然
        val fresh = List(8) { i ->
            val ang = i / 8f * 2 * PI.toFloat() + Random.nextFloat() * 0.7f - 0.35f
            val dist = 20f * (0.8f + Random.nextFloat() * 0.65f)
            LikeDot(cos(ang) * dist, sin(ang) * dist, 0.7f + Random.nextFloat() * 0.65f, 0.3f + Random.nextFloat() * 0.5f,
                480 + Random.nextInt(200), Random.nextInt(60))
        }
        dots = fresh
        fresh.forEach { d -> scope.launch { d.t.animateTo(1f, tween(d.durMs, d.delayMs, FastOutSlowInEasing)) } }
    }

    Row(
        Modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(Color.White)
            .border(1.dp, Color(0xFFE4E4E9), CircleShape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { toggle() }
            .padding(start = 16.dp, end = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
            Icon(
                if (liked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder, contentDescription = "喜欢",
                tint = heartColor, modifier = Modifier.size(22.dp).scale(pop.value)
            )
            // 8 个小点：前 20% 淡入、飞出 1/4；之后飞到终点边变小、淡出
            Canvas(Modifier.size(22.dp)) {
                val c = center
                dots.forEach { d ->
                    val t = d.t.value
                    if (t <= 0f || t >= 1f) return@forEach
                    val a = (t / 0.2f).coerceAtMost(1f); val b = ((t - 0.2f) / 0.8f).coerceAtLeast(0f)
                    val reach = if (t < 0.2f) 0.25f * a else 0.25f + 0.75f * b
                    val scale = if (t < 0.2f) 0.4f + 0.6f * a else 1f + (d.endScale - 1f) * b
                    val alpha = if (t < 0.2f) a else 1f - b
                    drawCircle(LikeRed, radius = 1.25.dp.toPx() * d.size * scale,
                        center = Offset(c.x + d.dx.dp.toPx() * reach, c.y + d.dy.dp.toPx() * reach), alpha = alpha)
                }
            }
        }
        Text("喜欢", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text("$count", color = Color(0xFF8A8A96), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.widthIn(min = 34.dp))
    }
}
