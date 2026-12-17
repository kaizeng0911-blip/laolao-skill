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

// Lucian UX/UI Prompt #219 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#219
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity

// 圆形扩散深色模式：点右上角的太阳，深色页面从按钮位置画圆扩散盖满整页；再点从同一个地方收回去。
// 正式用时把 dark 存进你的主题设置，content 传你的真实页面（它会被画两份：一份浅色、一份深色）
private class RevealCircle(val c: Offset, val r: Float) : androidx.compose.ui.graphics.Shape {
    override fun createOutline(size: androidx.compose.ui.geometry.Size, layoutDirection: androidx.compose.ui.unit.LayoutDirection, density: androidx.compose.ui.unit.Density) =
        androidx.compose.ui.graphics.Outline.Generic(Path().apply { addOval(Rect(c, r)) })
}

@Composable
fun CircularThemeReveal(dark: Boolean, onToggle: (Boolean) -> Unit, content: @Composable (isDark: Boolean, toggle: (Offset) -> Unit) -> Unit) {
    val view = LocalView.current
    var center by remember { mutableStateOf(Offset.Zero) }
    val r by animateFloatAsState(if (dark) 520f else 0f, tween(700, easing = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)), label = "r")
    val density = LocalDensity.current.density
    val toggle: (Offset) -> Unit = { p ->
        center = p
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)   // 原版没有震动，这里切换时轻震一下
        onToggle(!dark)
    }
    Box {
        Box(Modifier.graphicsLayer { alpha = 1f }) { content(false, toggle) }
        if (r > 0.5f) Box(Modifier.clip(RevealCircle(center, r * density))) { content(true, toggle) }
    }
}

// 例子：学习小结页面
@Composable
fun RevealDemoPage(isDark: Boolean, toggle: (Offset) -> Unit) {
    val bg = if (isDark) Color(0xFF0D0E14) else Color(0xFFF7F7FA)
    val fg = if (isDark) Color(0xFFECEDF5) else Color(0xFF14151A)
    val card = if (isDark) Color(0xFF171925) else Color.White
    val mut = if (isDark) Color(0xFF8C90A6) else Color(0xFF7A7D8C)
    val ln = if (isDark) Color(0xFF262938) else Color(0xFFE7E8EE)
    val ac = if (isDark) Color(0xFFA5B4FC) else Color(0xFF4F46E5)
    var btn by remember { mutableStateOf(Rect.Zero) }
    val d = LocalDensity.current.density
    Column(Modifier.size(340.dp).background(bg).padding(horizontal = 16.dp, vertical = 14.dp)) {
        Row(Modifier.height(32.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(14.dp).clip(CircleShape).background(ac))
            Text("姥姥都能学", color = fg, fontSize = 13.sp, fontWeight = FontWeight.Black, modifier = Modifier.offset(x = (-6).dp))
            Spacer(Modifier.weight(1f))
            Text("首页", color = mut, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("报告", color = mut, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Box(Modifier.size(32.dp).onGloballyPositioned { btn = it.boundsInParent() }.clip(RoundedCornerShape(10.dp)).background(card)
                .border(1.dp, ln, RoundedCornerShape(10.dp)).clickable { toggle(Offset(btn.center.x + 16f * d, btn.center.y + 14f * d))   // 加上页面的内边距，换算成整页坐标 }, contentAlignment = Alignment.Center) {
                Icon(if (isDark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode, contentDescription = if (isDark) "切换到浅色模式" else "切换到深色模式", tint = fg,
                    modifier = Modifier.size(16.dp).graphicsLayer { rotationZ = if (isDark) -90f else 0f })
            }
        }
        Text("12 月学习小结", color = fg, fontSize = 20.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 16.dp, bottom = 10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("学习天数" to "18 天", "背过单词" to "1,206", "正确率" to "92%").forEach { (k, v) ->
                Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(card).border(1.dp, ln, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 9.dp)) {
                    Text(k, color = mut, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
                    Text(v, color = fg, fontSize = 15.sp, fontWeight = FontWeight.Black)
                }
            }
        }
        Column(Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(card).border(1.dp, ln, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text("每周学习分钟", color = mut, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
            androidx.compose.foundation.Canvas(Modifier.padding(top = 4.dp).fillMaxWidth().height(112.dp)) {
                val sx = size.width / 280f; val sy = size.height / 112f
                fun line() = Path().apply { moveTo(0f, 84f * sy); cubicTo(30f * sx, 70f * sy, 50f * sx, 92f * sy, 80f * sx, 66f * sy); cubicTo(110f * sx, 40f * sy, 130f * sx, 40f * sy, 160f * sx, 54f * sy); cubicTo(190f * sx, 68f * sy, 220f * sx, 20f * sy, 280f * sx, 26f * sy) }
                drawPath(line().apply { lineTo(280f * sx, 112f * sy); lineTo(0f, 112f * sy); close() }, Brush.verticalGradient(listOf(ac.copy(alpha = 0.35f), ac.copy(alpha = 0f))))
                drawPath(line(), ac, style = Stroke(2.5f * density))
            }
        }
    }
}

// 用法：
// var dark by remember { mutableStateOf(false) }
// Box(Modifier.clip(RoundedCornerShape(30.dp))) { CircularThemeReveal(dark, { dark = it }) { isDark, toggle -> RevealDemoPage(isDark, toggle) } }
