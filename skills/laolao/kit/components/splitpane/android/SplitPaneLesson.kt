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

// Lucian UX/UI Prompt #101 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#101
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily

// 可拖分栏。左边放课文，右边放配图
@Composable
fun SplitPaneLesson() {
    val view = LocalView.current
    val density = LocalDensity.current.density
    var split by remember { mutableStateOf(42f) }
    var dragging by remember { mutableStateOf(false) }
    var widthPx by remember { mutableStateOf(1) }
    val accent = Color(0xFF7C63E6)
    fun set(x: Float) {
        val nv = x.coerceIn(25f, 65f)
        if ((nv == 25f || nv == 65f) && nv != split) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)   // 原版没有震动，这里拖到两头轻震
        split = nv
    }
    val grip by animateDpAsState(if (dragging) 50.dp else 34.dp, spring(dampingRatio = 0.6f), label = "g")
    Row(Modifier.size(360.dp, 240.dp).clip(RoundedCornerShape(18.dp)).background(Color.White).onSizeChanged { widthPx = it.width }) {
        val total = widthPx - 24 * density
        Column(Modifier.width(with(LocalDensity.current) { (total * split / 100).toDp() }).fillMaxHeight().background(Color(0xFFF6F4FB)).padding(horizontal = 14.dp, vertical = 22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("LESSON 3", color = accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
            Text("Sunset", color = Color(0xFF1F1B2E), fontSize = 22.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold)
            Text("The sky turns orange.\n天空变成了橙色。", color = Color(0xFF3D3850), fontSize = 12.5.sp, lineHeight = 20.sp)
            Text("Birds fly home.\n鸟儿飞回家。", color = Color(0xFF3D3850), fontSize = 12.5.sp, lineHeight = 20.sp)
        }
        Box(Modifier.width(24.dp).fillMaxHeight().background(Color(0xFFEEEBF5))
            .pointerInput(Unit) {
                detectDragGestures(onDragStart = { dragging = true }, onDragEnd = { dragging = false }, onDragCancel = { dragging = false }) { c, _ ->
                    val x = c.position.x + total * split / 100   // 分隔条左边缘在整行里的位置 + 手指在条里的位置
                    set(x / total * 100)
                }
            }, contentAlignment = Alignment.Center) {
            Box(Modifier.size(4.dp, grip).clip(CircleShape).background(if (dragging) accent else Color(0xFFB8B0D6)))
        }
        Box(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 14.dp, vertical = 22.dp)) {
            Box(Modifier.fillMaxWidth().height(176.dp).clip(RoundedCornerShape(topStart = 90.dp, topEnd = 90.dp, bottomStart = 6.dp, bottomEnd = 6.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFFFC98A), Color(0xFFF08A6B), Color(0xFF9A82F5))))) {
                Box(Modifier.align(Alignment.Center).offset(y = 14.dp).size(96.dp).clip(CircleShape).background(Color(0xFFFFE7A8)))
                Box(Modifier.align(Alignment.BottomCenter).offset(y = 30.dp).fillMaxWidth(1.2f).height(70.dp).clip(RoundedCornerShape(50)).background(Color(0xFF5B4B9A)))
            }
        }
    }
}

// 用法：SplitPaneLesson()
