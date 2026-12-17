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

// Lucian UX/UI Prompt #448 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#448
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.togetherWith
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath

// 语言选择：点地球仪按钮弹出五种语言（每种用它自己的文字写），选一个地球仪转一下、按钮上的字换成新语言。
// 正式用时把 selected 存进你的语言设置
private val LpInk = Color(0xFF16151B)
private val LpInk3 = Color(0xFF8E8A97)
private val LpAccent = Color(0xFF6A57F2)
private val LpSpring = CubicBezierEasing(0.34f, 1.45f, 0.64f, 1f)
private val LpLangs = listOf("ZH" to "简体中文", "EN" to "English", "JA" to "日本語", "KO" to "한국어", "ES" to "Español")

@Composable
fun LanguagePicker(selected: String, onSelect: (String) -> Unit) {
    val view = LocalView.current
    var open by remember { mutableStateOf(false) }
    val roll = remember { Animatable(0f) }
    val tilt = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val chevron by animateFloatAsState(if (open) 180f else 0f, tween(400, easing = LpSpring), label = "cv")
    val name = LpLangs.firstOrNull { it.first == selected }?.second ?: LpLangs[0].second

    Column(Modifier.height(262.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            Modifier.height(44.dp).shadow(8.dp, CircleShape, spotColor = Color(0x4D281E50)).clip(CircleShape).background(Color.White)
                .border(1.dp, Color(0x2B16151B), CircleShape).clickable { open = !open }
                .padding(start = 10.dp, end = 12.dp).animateContentSize(tween(450, easing = LpSpring)),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            androidx.compose.foundation.Canvas(Modifier.size(22.dp).graphicsLayer { rotationZ = -24f * tilt.value; val s = 1f + 0.12f * tilt.value; scaleX = s; scaleY = s }) {
                val s = size.width / 22f
                val st = Stroke(1.6f * s, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                drawCircle(LpAccent, 8.6f * s, style = st)
                val clip = Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset(11f * s, 11f * s), 8.6f * s)) }
                clipPath(clip) {
                    val dx = roll.value * s
                    var x = -13f
                    while (x <= 27f) {
                        for (d in listOf(-4.2f, 4.2f)) drawPath(Path().apply { moveTo((x + dx) * s, 2.4f * s); cubicTo((x + d + dx) * s, 5f * s, (x + d + dx) * s, 17f * s, (x + dx) * s, 19.6f * s) }, LpAccent, style = st)
                        x += 8f
                    }
                    drawLine(LpAccent, Offset(2.6f * s, 8.2f * s), Offset(19.4f * s, 8.2f * s), 1.6f * s)
                    drawLine(LpAccent, Offset(2.6f * s, 13.8f * s), Offset(19.4f * s, 13.8f * s), 1.6f * s)
                }
            }
            AnimatedContent(name, transitionSpec = {
                (slideInVertically(tween(450, easing = LpSpring)) { it / 2 } + fadeIn(tween(200))) togetherWith (slideOutVertically(tween(400)) { -it / 2 } + fadeOut(tween(200)))
            }, label = "name") { Text(it, color = LpInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
            Icon(Icons.Rounded.KeyboardArrowDown, null, tint = LpInk3, modifier = Modifier.size(16.dp).graphicsLayer { rotationZ = chevron })
        }
        Spacer(Modifier.height(10.dp))
        AnimatedVisibility(open,
            enter = scaleIn(tween(550, easing = LpSpring), initialScale = 0.3f, transformOrigin = TransformOrigin(0.5f, -0.15f)) + fadeIn(tween(150)),
            exit = scaleOut(tween(250), targetScale = 0.3f, transformOrigin = TransformOrigin(0.5f, -0.15f)) + fadeOut(tween(180))) {
            Column(Modifier.width(212.dp).shadow(18.dp, RoundedCornerShape(16.dp), spotColor = Color(0x4D281E50)).clip(RoundedCornerShape(16.dp)).background(Color.White).padding(6.dp)) {
                LpLangs.forEachIndexed { i, (code, label) ->
                    val shown = remember { Animatable(0f) }
                    LaunchedEffect(Unit) { delay(60L + i * 30L); shown.animateTo(1f, tween(350, easing = LpSpring)) }
                    val on = code == selected
                    Row(
                        Modifier.fillMaxWidth().height(38.dp).graphicsLayer { alpha = shown.value.coerceIn(0f, 1f); translationY = -6f * density * (1 - shown.value) }
                            .clip(RoundedCornerShape(10.dp)).clickable {
                                open = false
                                if (!on) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)   // 原版没有震动，这里选中新语言时轻震一下
                                    onSelect(code)
                                    scope.launch { roll.snapTo(-16f); roll.animateTo(0f, tween(900, easing = CubicBezierEasing(0.3f, 0.7f, 0.2f, 1f))) }
                                    scope.launch { tilt.animateTo(1f, tween(270)); tilt.animateTo(0f, tween(630, easing = LpSpring)) }
                                }
                            }.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(label, color = LpInk, fontSize = 14.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.weight(1f))
                        Text(code, color = LpInk3, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.44.sp)
                        Icon(Icons.Rounded.Check, null, tint = LpAccent, modifier = Modifier.size(16.dp).graphicsLayer { alpha = if (on) 1f else 0f })
                    }
                }
            }
        }
    }
}
