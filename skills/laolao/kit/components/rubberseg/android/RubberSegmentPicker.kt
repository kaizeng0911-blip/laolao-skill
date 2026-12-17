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

// 照 React Bits「RubberSegment」移植（MIT 协议）· https://reactbits.dev
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.abs

// 橡皮筋分段选择。正式用时把 items 换成你的选项
@Composable
fun RubberSegmentPicker(items: List<String> = listOf("全部", "新词", "复习", "生词本"), initial: Int = 0, onSelect: (Int) -> Unit = {}) {
    val view = LocalView.current
    val density = LocalDensity.current.density
    val scope = rememberCoroutineScope()
    var sel by remember { mutableStateOf(initial) }
    var width by remember { mutableStateOf(0f) }
    val edgeL = remember { Animatable(0f) }
    val edgeR = remember { Animatable(0f) }
    var held by remember { mutableStateOf(false) }
    var gen by remember { mutableStateOf(0) }
    val slotW = width / items.size
    fun slot(i: Int) = i * slotW to (i + 1) * slotW
    val easeOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
    // 弹簧：Motion 的 duration/bounce 换算成刚度和阻尼比
    fun spring(duration: Float, bounce: Float) = spring<Float>(dampingRatio = 1f - bounce, stiffness = (2 * Math.PI / duration * 1.05).let { (it * it).toFloat() })

    fun commit(i: Int) { if (i != sel) { sel = i; onSelect(i); view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) } }   // 原版没有震动，这里选中新的一段时轻震一下
    fun land(i: Int, v: Float?, flick: Boolean, squash: Boolean) {
        val (bl, br) = slot(i); val g = ++gen
        val dir = if ((bl + br) / 2 >= (edgeL.value + edgeR.value) / 2) 1 else -1
        val lead = if (dir > 0) edgeR else edgeL; val leadTo = if (dir > 0) br else bl
        val trail = if (dir > 0) edgeL else edgeR; val trailTo = if (dir > 0) bl else br
        scope.launch { lead.animateTo(leadTo, spring(if (flick) 0.4f else 0.3f, if (flick) 0.2f else 0f), v ?: lead.velocity) }
        scope.launch {
            trail.animateTo(trailTo + if (squash) dir * 3f * density else 0f, spring(0.3f, 0f), v ?: trail.velocity)
            if (squash && gen == g) trail.animateTo(trailTo, spring(0.16f, 0f))
        }
    }
    fun go(i: Int) {
        if (i == sel) return
        val (al, ar) = slot(sel); val (bl, br) = slot(i)
        commit(i); val g = ++gen
        scope.launch { launch { edgeL.animateTo(minOf(al, bl), tween(190, easing = easeOut)) }; launch { edgeR.animateTo(maxOf(ar, br), tween(190, easing = easeOut)) } }
        scope.launch { delay(150); if (gen == g) land(i, null, false, true) }
    }

    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFEEEBF8)).padding(3.dp)
        .onSizeChanged { width = it.width.toFloat(); val (l, r) = slot(sel); scope.launch { edgeL.snapTo(l); edgeR.snapTo(r) } }
        .pointerInput(items.size) {
            awaitEachGesture {
                val down = awaitFirstDown(); val x0 = down.position.x
                val onThumb = x0 >= edgeL.value && x0 <= edgeR.value
                val tracker = VelocityTracker(); tracker.addPosition(down.uptimeMillis, down.position)
                var live = false; var offset = 0f; var w = 0f; var lastX = x0
                while (true) {
                    val ev = awaitPointerEvent(); val c = ev.changes.first()
                    if (!c.pressed) break
                    tracker.addPosition(c.uptimeMillis, c.position); lastX = c.position.x
                    if (!onThumb) continue
                    if (!live) { if (abs(lastX - x0) < 4 * density) continue; live = true; held = true; offset = lastX - edgeL.value; w = edgeR.value - edgeL.value; gen++ }
                    c.consume()
                    val l = lastX - offset; val maxL = width - w
                    fun rubber(o: Float) = o * w * 0.55f / (w + 0.55f * abs(o))
                    scope.launch {
                        when {
                            l < 0 -> { edgeL.snapTo(0f); edgeR.snapTo(w - rubber(-l)) }
                            l > maxL -> { edgeR.snapTo(width); edgeL.snapTo(maxL + rubber(l - maxL)) }
                            else -> { edgeL.snapTo(l); edgeR.snapTo(l + w) }
                        }
                    }
                }
                held = false
                if (!live) {
                    if (abs(lastX - x0) <= 10 * density) go((x0 / slotW).toInt().coerceIn(0, items.size - 1))   // 轻点
                } else {
                    val v = tracker.calculateVelocity().x.coerceIn(-2000f * density, 2000f * density)
                    val flick = abs(v) > 110 * density
                    val d = 1 - 0.1 * Math.pow(0.05, 0.75)
                    var to = (((edgeL.value + edgeR.value) / 2 + (v / 1000 * d / (1 - d)).toFloat()) / slotW).toInt().coerceIn(0, items.size - 1)
                    if (flick && to == sel) to = (to + if (v > 0) 1 else -1).coerceIn(0, items.size - 1)
                    commit(to); land(to, v, flick, flick)
                }
            }
        }) {
        @Composable fun Row(color: Color) {
            Row(Modifier.fillMaxWidth()) {
                items.forEachIndexed { i, t ->
                    Box(Modifier.weight(1f).height(36.dp).semantics { role = Role.RadioButton; selected = i == sel }, contentAlignment = Alignment.Center) {
                        Text(t, color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Row(Color(0xFF7A748A))
        // 滑块：白底深色字，只画 [edgeL, edgeR] 那一段
        Box(Modifier.fillMaxWidth().drawWithContent {
            val r = 9.dp.toPx()
            clipPath(Path().apply { addRoundRect(RoundRect(edgeL.value, 0f, edgeR.value, size.height, CornerRadius(r))) }) {
                drawRoundRect(Color.White, cornerRadius = CornerRadius(r))
                this@drawWithContent.drawContent()
            }
        }) { Row(Color(0xFF4B3FA8)) }
    }
}

// 用法：RubberSegmentPicker { 筛选(it) }
