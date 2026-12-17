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

// Lucian UX/UI Prompt #340 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#340
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.sin

// 钥匙孔转场。正式用时把 title / subtitle 换成这一课的标题
@Composable
fun KeyholeIntro(title: String = "门后的夜晚", subtitle: String = "第 3 单元 · Night 夜晚的单词") {
    val view = LocalView.current
    val density = LocalDensity.current.density
    val scroll = rememberScrollState()
    val p = if (scroll.maxValue > 0) scroll.value.toFloat() / scroll.maxValue else 0f
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(p > 0.98f) { val inside = p > 0.98f; if (inside && !entered) view.performHapticFeedback(HapticFeedbackConstants.CONFIRM); entered = inside }   // 原版没有震动，这里滑进门里时震一下
    var t by remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) { val t0 = withFrameNanos { it }; while (true) withFrameNanos { t = (it - t0) / 1e9f } }
    val tt = ((p - 0.65f) / 0.35f).coerceAtLeast(0f)

    Box(Modifier.size(340.dp, 330.dp).clip(RoundedCornerShape(28.dp))) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.radialGradient(listOf(Color(0xFF3B2C7A), Color(0xFF0B0B24)), Offset(size.width / 2, size.height), size.width * 0.9f))
            for (k in 0 until 26) {
                val a = 0.25f + 0.75f * (0.5f + 0.5f * sin((t + k * 0.31f) * 3.1416f / 2))
                drawCircle(Color.White.copy(alpha = a), 1.5f * density, Offset(((k * 37 + 11) % 100) / 100f * size.width, ((k * 53 + 7) % 60) / 100f * size.height))
            }
            drawCircle(Color(0xFFFFF3C4), 23 * density, Offset(size.width - 93 * density, 83 * density))
            drawOval(Color(0xFF151135), Offset(-20 * density, size.height - 80 * density), androidx.compose.ui.geometry.Size(size.width + 40 * density, 240 * density))
        }
        Column(Modifier.align(Alignment.TopCenter).padding(top = 120.dp).graphicsLayer { alpha = tt; translationY = (1 - tt) * 20 * density }, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
            Text(subtitle, color = Color.White.copy(alpha = 0.75f), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        }
        // 门：整块木头挖掉钥匙孔，放大 1 + p² × 24 倍
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize().blur((p * 6).dp).graphicsLayer { alpha = 1f - ((p - 0.7f) / 0.3f).coerceIn(0f, 1f) }) {
            val sx = size.width / 340f; val sy = size.height / 330f; val k = 1 + p * p * 24
            val cx = 170f; val cy = 140f; val r = 22 * k; val w1 = 9 * k; val w2 = 20 * k; val h = 52 * k
            val hole = Path().apply {
                addOval(androidx.compose.ui.geometry.Rect((cx - r) * sx, (cy - r) * sy, (cx + r) * sx, (cy + r) * sy))
                moveTo((cx - w1) * sx, (cy + r * 0.6f) * sy); lineTo((cx - w2) * sx, (cy + r * 0.6f + h) * sy); lineTo((cx + w2) * sx, (cy + r * 0.6f + h) * sy); lineTo((cx + w1) * sx, (cy + r * 0.6f) * sy); close()
            }
            clipPath(hole, ClipOp.Difference) { drawRect(Color(0xFF8C5A3C)) }   // 挖掉钥匙孔（圆和梯形重叠处也只挖一次）
        }
        Text("往下滑，从钥匙孔看进去", color = Color(0xFFFFE8CC), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp).graphicsLayer { alpha = (1 - p * 5).coerceAtLeast(0f) })
        // 透明的滚动层：只用来读滚动距离
        Box(Modifier.fillMaxSize().verticalScroll(scroll)) { Spacer(Modifier.height(1000.dp)) }
    }
}

// 用法：KeyholeIntro()
