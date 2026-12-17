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

// Lucian UX/UI Prompt #435 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#435
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.IntOffset
import kotlin.math.abs
import kotlin.math.roundToInt

// 堆叠提示条：点「保存」从下面弹出提示条、细进度条慢慢缩短；多点几次叠成一摞（最多 3 张）。
// 手指按住这摞提示条就展开成一列、倒计时暂停；往旁边一甩或点 × 关掉；点「撤销」原地变成「已撤销」
private val TsInk = Color(0xFF16151B)
private val TsInk3 = Color(0xFF8E8A97)
private val TsMint = Color(0xFF119C72)
private val TsSpring = CubicBezierEasing(0.3f, 1.42f, 0.52f, 1f)

private class TsItem(val id: Long) {
    var undone by mutableStateOf(false)
    var left by mutableFloatStateOf(4500f)     // 剩下的毫秒
}

@Composable
fun ToastStackDemo() {
    val view = LocalView.current
    val toasts = remember { mutableStateListOf<TsItem>() }
    var open by remember { mutableStateOf(false) }
    var nextId by remember { mutableLongStateOf(0L) }
    Box(Modifier.fillMaxSize().background(Color(0xFFF4F2EE))) {
        Box(
            Modifier.align(Alignment.TopCenter).padding(top = 46.dp).height(40.dp).clip(CircleShape).background(Color.White)
                .border(1.dp, TsInk.copy(alpha = 0.17f), CircleShape)
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    toasts.add(TsItem(nextId++)); if (toasts.size > 3) toasts.removeAt(0)
                }
                .padding(horizontal = 22.dp),
            contentAlignment = Alignment.Center
        ) { Text("保存", color = TsInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }

        // 手机上没有悬停：按住这摞提示条展开、松手收起
        Box(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp).width(296.dp)
                .height(if (open && toasts.size > 1) (toasts.size * 56 + (toasts.size - 1) * 8).dp else 76.dp)
                .pointerInput(Unit) { detectTapGestures(onPress = { open = true; tryAwaitRelease(); open = false }) },
            contentAlignment = Alignment.BottomCenter
        ) {
            toasts.forEachIndexed { k, t ->
                key(t.id) {
                    val i = toasts.size - 1 - k
                    TsRow(t, i, open, onClose = { toasts.remove(t) })
                }
            }
        }
    }
}

@Composable
private fun TsRow(t: TsItem, i: Int, open: Boolean, onClose: () -> Unit) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val enter = remember { Animatable(0f) }
    val dx = remember { Animatable(0f) }
    val y by animateFloatAsState(if (open) -i * 64f else -i * 11f, tween(620, easing = TsSpring), label = "y")
    val s by animateFloatAsState(if (open) 1f else 1f - i * 0.055f, tween(620, easing = TsSpring), label = "s")
    val total = if (t.undone) 2000f else 4500f
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(620, easing = TsSpring)) }
    LaunchedEffect(t.undone) { if (t.undone) t.left = 2000f }
    LaunchedEffect(open, t.undone) {
        while (!open && t.left > 0) { delay(50); t.left -= 50f }
        if (t.left <= 0) onClose()
    }
    Row(
        Modifier
            .fillMaxWidth().height(56.dp)
            .offset { IntOffset(dx.value.roundToInt(), ((y + (1 - enter.value) * 84f) * density).roundToInt()) }
            .graphicsLayer {
                val sc = s * (0.9f + 0.1f * enter.value); scaleX = sc; scaleY = sc
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                alpha = (if (i < 3) 1f else 0f) * enter.value * (1f - (abs(dx.value) / 320f).coerceAtMost(0.65f))
                rotationZ = dx.value / 380f * 6f * if (abs(dx.value) > 200) 1f else 0f
            }
            .zIndex(20f - i)
            .shadow(10.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x4D281E50), spotColor = Color(0x4D281E50))
            .clip(RoundedCornerShape(16.dp)).background(Color.White)
            .pointerInput(Unit) {
                var v = 0f; var last = 0L
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (abs(dx.value) > 80f * density || abs(v) > 0.6f * density) {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            val dir = if ((if (abs(v) > 0.6f * density) v else dx.value) > 0) 1f else -1f
                            scope.launch { dx.animateTo(dir * 380f * density, tween(240, easing = CubicBezierEasing(0.2f, 0.7f, 0.3f, 1f))); onClose() }
                        } else scope.launch { dx.animateTo(0f, tween(620, easing = TsSpring)) }
                    }
                ) { change, d ->
                    val now = change.uptimeMillis; if (last > 0) v = d / (now - last).coerceAtLeast(1); last = now
                    scope.launch { dx.snapTo(dx.value + d) }
                }
            }
            .padding(start = 14.dp, end = 8.dp)
            .alpha(if (!open && i > 0) 0f else 1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Box(Modifier.size(22.dp).clip(CircleShape).background(if (t.undone) Color(0xFFEAE7E1) else TsMint), contentAlignment = Alignment.Center) {
            Icon(if (t.undone) Icons.AutoMirrored.Rounded.Undo else Icons.Rounded.Check, null,
                tint = if (t.undone) Color(0xFF57535F) else Color.White, modifier = Modifier.size(13.dp))
        }
        Text(if (t.undone) "已撤销" else "修改已保存", color = TsInk, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        if (!t.undone) Box(Modifier.height(28.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFFF5F3EF)).clickable { t.undone = true }.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
            Text("撤销", color = TsInk, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        }
        Box(Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).clickable { onClose() }, contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Close, "关闭提示", tint = TsInk3, modifier = Modifier.size(14.dp))
        }
    }
    // 底下的细进度条
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(2.dp)
            .offset { IntOffset(dx.value.roundToInt(), (y * density).roundToInt()) }
            .alpha(if (!open && i > 0) 0f else enter.value)
            .zIndex(21f - i),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(Modifier.fillMaxWidth((t.left / total).coerceIn(0f, 1f)).fillMaxHeight().clip(CircleShape).background((if (t.undone) TsInk3 else TsMint).copy(alpha = 0.75f)))
    }
}
