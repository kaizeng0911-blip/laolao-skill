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

// Lucian UX/UI Prompt #115 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#115
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity

// 渐变色标。正式用时把 colors 换成你的三个颜色
@Composable
fun GradientStopEditor(colors: List<Color> = listOf(Color(0xFF7FB2FF), Color(0xFFA897FF), Color(0xFF5FD3BA)), onChange: (Int) -> Unit = {}) {
    val view = LocalView.current
    var pos by remember { mutableStateOf(50) }
    var dragging by remember { mutableStateOf(false) }
    var trackW by remember { mutableStateOf(1) }
    val scale by animateFloatAsState(if (dragging) 1.15f else 1f, spring(dampingRatio = 0.55f), label = "s")
    fun set(n: Int) {
        val nv = n.coerceIn(5, 95)
        if (nv != pos && (nv == 50 || nv == 5 || nv == 95)) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)   // 原版没有震动，这里经过正中间和拖到两头时轻震
        pos = nv; onChange(nv)
    }
    val brush = Brush.horizontalGradient(0f to colors[0], pos / 100f to colors[1], 1f to colors[2])
    Column(Modifier.width(300.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.fillMaxWidth().height(150.dp).shadow(14.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(brush).padding(horizontal = 18.dp, vertical = 16.dp), verticalArrangement = Arrangement.Bottom) {
            Text("Aurora", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
            Text("n. 极光", color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Box(Modifier.padding(start = 10.dp, end = 10.dp, top = 16.dp).fillMaxWidth().height(30.dp).clip(CircleShape).background(brush).onSizeChanged { trackW = it.width }
            .pointerInput(Unit) { detectDragGestures(onDragStart = { o -> dragging = true; set((o.x / trackW * 100).roundToInt()) }, onDragEnd = { dragging = false }, onDragCancel = { dragging = false }) { c, _ -> set((c.position.x / trackW * 100).roundToInt()) } },
            contentAlignment = Alignment.CenterStart) {
            Box(Modifier.padding(start = 8.dp).size(14.dp).clip(RoundedCornerShape(4.dp)).background(colors[0]).border(2.dp, Color.White, RoundedCornerShape(4.dp)))
            Box(Modifier.align(Alignment.CenterEnd).padding(end = 8.dp).size(14.dp).clip(RoundedCornerShape(4.dp)).background(colors[2]).border(2.dp, Color.White, RoundedCornerShape(4.dp)))
            val x = with(LocalDensity.current) { (trackW * pos / 100f).toDp() } - 13.dp
            Box(Modifier.offset(x = x).size(26.dp).graphicsLayer { scaleX = scale; scaleY = scale }.shadow(6.dp, CircleShape).clip(CircleShape).background(Color.White).padding(3.dp).clip(CircleShape).background(colors[1]))
        }
        Text("$pos%", color = Color(0xFF6A57D6), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 6.dp))
        Text("拖中间的圆点，改变颜色交汇的位置", color = Color(0xFF8A849C), fontSize = 11.sp, modifier = Modifier.padding(top = 14.dp))
    }
}

// 用法：GradientStopEditor { 保存(it) }
