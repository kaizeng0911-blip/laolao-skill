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

// 照 React Bits「HoloCard」移植（MIT 协议）· https://reactbits.dev
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.hypot
import kotlin.math.sin

// 全息单词闪卡。正式用时把 word / meaning 等换成词库里的数据
@Composable
fun HoloWordCard(
    word: String = "serendipity", phonetic: String = "/ˌserənˈdɪpəti/  n.",
    meaning: String = "意外发现好东西的运气；机缘巧合",
    example: String = "It was pure serendipity that we met.", exampleZh: String = "我们能遇见，纯属机缘巧合。"
) {
    val view = LocalView.current
    val density = LocalDensity.current.density
    var pointer by remember { mutableStateOf<Offset?>(null) }   // 0–1
    var flipped by remember { mutableStateOf(false) }
    var t by remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) { val t0 = withFrameNanos { it }; while (true) withFrameNanos { t = (it - t0) / 1e9f } }
    val maxTilt = 14f
    val p = pointer
    val tx by animateFloatAsState(p?.let { (0.5f - it.y) * 2 * maxTilt } ?: (sin(t * 0.7f) * maxTilt * 0.28f), spring(dampingRatio = 16f / (2 * kotlin.math.sqrt(150f)), stiffness = 150f), label = "tx")
    val ty by animateFloatAsState(p?.let { (it.x - 0.5f) * 2 * maxTilt } ?: (sin(t * 0.53f + 1.2f) * maxTilt * 0.4f), spring(dampingRatio = 16f / (2 * kotlin.math.sqrt(150f)), stiffness = 150f), label = "ty")
    val lx by animateFloatAsState(p?.x ?: (0.5f + sin(t * 0.41f) * 0.42f), spring(dampingRatio = 1f, stiffness = 220f), label = "lx")
    val ly by animateFloatAsState(p?.y ?: (0.38f + sin(t * 0.33f + 0.6f) * 0.3f), spring(dampingRatio = 1f, stiffness = 220f), label = "ly")
    val lift by animateFloatAsState(if (p != null) 1.04f else 1f, spring(dampingRatio = 0.84f, stiffness = 320f), label = "lift")
    val turn by animateFloatAsState(if (flipped) 180f else 0f, spring(dampingRatio = 20f / (2 * kotlin.math.sqrt(170f)), stiffness = 170f), label = "turn")
    val showBack = kotlin.math.cos(Math.toRadians((ty + turn).toDouble())) < 0
    val shape = RoundedCornerShape(16.dp)

    Box(Modifier.size(250.dp, 349.dp)
        .pointerInput(Unit) {
            awaitPointerEventScope {
                var downAt: Offset? = null
                while (true) {
                    val ev = awaitPointerEvent(); val c = ev.changes.first()
                    when (ev.type) {
                        PointerEventType.Press -> downAt = c.position
                        PointerEventType.Release -> {
                            val d = downAt; downAt = null; pointer = null
                            if (d != null && hypot(c.position.x - d.x, c.position.y - d.y) < 8 * density) { flipped = !flipped; view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) }   // 原版没有震动，这里翻面时轻震一下
                            continue
                        }
                        PointerEventType.Exit -> { pointer = null; continue }
                    }
                    pointer = Offset((c.position.x / size.width).coerceIn(0f, 1f), (c.position.y / size.height).coerceIn(0f, 1f))
                }
            }
        }) {
        // 影子
        Box(Modifier.matchParentSize().padding(start = 20.dp, end = 20.dp, top = 34.dp).graphicsLayer { translationX = -ty * 0.7f * density; translationY = (12f + tx * 0.7f) * density }
            .shadow(26.dp, shape, ambientColor = Color(0x61322478), spotColor = Color(0x61322478)))
        Box(Modifier.matchParentSize().graphicsLayer {
            scaleX = lift; scaleY = lift; rotationX = tx; rotationY = ty + turn; cameraDistance = 11f * density
        }.clip(shape)) {
            if (!showBack) {
                Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF8E7BF7), Color(0xFF6C8BFA), Color(0xFF3FB8A0)))).padding(20.dp)) {
                    Column(Modifier.fillMaxSize()) {
                        Row(Modifier.fillMaxWidth()) {
                            Text("稀有单词卡", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold); Spacer(Modifier.weight(1f))
                            Text("No. 0712", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Text("★★★★★", color = Color(0xFFFFE27A), fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
                        Spacer(Modifier.weight(1f))
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xEBFFFFFF)).padding(16.dp)) {
                            Text(word, color = Color(0xFF2A2350), fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                            Text(phonetic, color = Color(0xFF6E6880), fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                            Text("点一下翻到背面看释义", color = Color(0xFF7C63E6), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
                        }
                        Spacer(Modifier.weight(1f))
                        Text("六级 · 已收集 12 / 60", color = Color(0xD9FFFFFF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                // 全息箔片 + 星星 + 高光，按光源位置画
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                    val W = size.width; val H = size.height
                    drawRect(Brush.linearGradient(listOf(Color.Red, Color(0xFFFF9800), Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color(0xFF9C27B0), Color.Red),
                        Offset((lx - 0.9f) * W, (ly - 0.9f) * H), Offset((lx + 0.9f) * W, (ly + 0.9f) * H)), alpha = 0.3f, blendMode = BlendMode.ColorDodge)
                    for (k in 0 until 46) {
                        val x = ((k * 97) % 100) / 100f; val y = ((k * 61 + 17) % 100) / 100f
                        val a = (1f - hypot(x - lx, y - ly) * 2.2f).coerceAtLeast(0f); if (a < 0.02f) continue
                        val r = (2.5f + (k % 4) * 1.5f) * density; val c = Color.hsv(((x + y + lx) % 1f) * 360f, 0.5f, 1f).copy(alpha = a)
                        drawLine(c, Offset(x * W - r, y * H), Offset(x * W + r, y * H), 1.2f * density, blendMode = BlendMode.Screen)
                        drawLine(c, Offset(x * W, y * H - r), Offset(x * W, y * H + r), 1.2f * density, blendMode = BlendMode.Screen)
                    }
                    drawRect(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.55f), Color.Transparent), Offset(lx * W, ly * H), 170 * density), blendMode = BlendMode.Overlay)
                }
            } else {
                Column(Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }.background(Brush.linearGradient(listOf(Color.White, Color(0xFFF1EEFF)))).padding(horizontal = 22.dp, vertical = 26.dp)) {
                    Text("释义", color = Color(0xFF9A95A8), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    Text(meaning, color = Color(0xFF2A2350), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 6.dp))
                    Text("例句", color = Color(0xFF9A95A8), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 14.dp))
                    Text(example, color = Color(0xFF3D3850), fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
                    Text(exampleZh, color = Color(0xFF8A8498), fontSize = 12.5.sp)
                    Spacer(Modifier.weight(1f))
                    Text("再点一下翻回正面", color = Color(0xFFA6A0B5), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// 用法：HoloWordCard()
