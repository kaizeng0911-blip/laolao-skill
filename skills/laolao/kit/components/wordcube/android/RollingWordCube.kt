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

// Lucian UX/UI Prompt #338 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#338
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.abs

// 滚动词块。正式用时把 words / descs 换成你的关键词和说明
@Composable
fun RollingWordCube(
    words: List<String> = listOf("Brave", "Bloom", "Wander", "Gentle"),
    descs: List<String> = listOf("adj. 勇敢的 · Be brave and try again.", "v. 开花；绽放 · Flowers bloom in spring.", "v. 闲逛；漫步 · We wander around the old town.", "adj. 温柔的 · She has a gentle voice.")
) {
    val view = LocalView.current
    val density = LocalDensity.current.density
    var turns by remember { mutableStateOf(0) }
    var hold by remember { mutableStateOf(false) }
    val idx = ((turns % 4) + 4) % 4
    val rot by animateFloatAsState(turns * 90f, tween(900, easing = CubicBezierEasing(0.5f, -0.25f, 0.3f, 1.3f)), label = "r")
    val bar = remember { Animatable(0f) }
    LaunchedEffect(turns, hold) {
        if (hold) return@LaunchedEffect
        bar.animateTo(1f, tween(((1f - bar.value) * 2600).toInt(), easing = LinearEasing))
        bar.snapTo(0f); turns += 1
    }
    fun go(step: Int) { if (step == 0) return; view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); turns += step }   // 原版没有震动，这里手动切换时轻震一下
    val face1 = Brush.horizontalGradient(listOf(Color(0xFFA897FF), Color(0xFF7FB2FF), Color(0xFF5FD3BA)))
    val face2 = Brush.horizontalGradient(listOf(Color(0xFFFFB37B), Color(0xFFFF8FA3)))

    Column(Modifier.size(340.dp, 282.dp).clip(RoundedCornerShape(28.dp)).background(Color.White).padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 18.dp)) {
        Text("今天的 4 个单词", color = Color(0xFF8E8A97), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(Modifier.padding(top = 22.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).height(72.dp).pointerInput(Unit) { detectTapGestures(onPress = { hold = true; tryAwaitRelease(); hold = false }) }) {
                for (k in 0 until 4) {
                    val rel = rot - k * 90f                                      // 这一面相对正面转了多少度
                    val norm = ((rel % 360f) + 360f) % 360f
                    if (norm < 90f || norm > 270f) {
                        Box(Modifier.fillMaxSize().graphicsLayer {
                            rotationX = -rel; cameraDistance = 8f * density
                            // 绕方块中心（往里 36）转：先往里推 36，转完再拉出来
                            translationY = -kotlin.math.sin(Math.toRadians(rel.toDouble())).toFloat() * 36f * density
                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                        }.clip(RoundedCornerShape(16.dp)).background(if (k % 2 == 0) face1 else face2)
                            .background(Color.Black.copy(alpha = if (k == idx) 0f else 0.45f)).padding(horizontal = 18.dp), contentAlignment = Alignment.CenterStart) {
                            Text(words[k], color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(Icons.Rounded.KeyboardArrowUp to -1, Icons.Rounded.KeyboardArrowDown to 1).forEach { (ic, d) ->
                    Box(Modifier.size(36.dp, 33.dp).clip(RoundedCornerShape(11.dp)).background(Color(0xFFF5F3EF)).clickable(onClickLabel = if (d < 0) "上一个词" else "下一个词") { go(d) }, contentAlignment = Alignment.Center) {
                        Icon(ic, contentDescription = null, tint = Color(0xFF16151B), modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        AnimatedContent(turns, Modifier.padding(top = 18.dp).height(48.dp), transitionSpec = {
            (slideInVertically(tween(700, easing = CubicBezierEasing(0.34f, 1.45f, 0.64f, 1f))) { it } + fadeIn(tween(400))) togetherWith (slideOutVertically(tween(700)) { -it } + fadeOut(tween(400)))
        }, label = "d") { t ->
            Text(descs[((t % 4) + 4) % 4], color = Color(0xFF57535F), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 24.sp)
        }
        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in 0 until 4) {
                    val s by animateFloatAsState(if (i == idx) 1.3f else 1f, tween(400, easing = CubicBezierEasing(0.34f, 1.45f, 0.64f, 1f)), label = "s$i")
                    Box(Modifier.size(26.dp).clickable(onClickLabel = words[i]) { go(i - idx) }, contentAlignment = Alignment.Center) {
                        Box(Modifier.size(8.dp).graphicsLayer { scaleX = s; scaleY = s }.clip(CircleShape).background(if (i == idx) Color(0xFF16151B) else Color(0x2B16151B)))
                    }
                }
            }
            Box(Modifier.weight(1f).height(3.dp).clip(CircleShape).background(Color(0x1716151B))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(bar.value).background(Color(0xFF8B7BF5)))
            }
        }
    }
}

// 用法：RollingWordCube()
