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

// Lucian UX/UI Prompt #428 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#428
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType

// 信封留言表单：发送后整张表单折成信封，封盖合上、盖一枚爱心火漆，信封飞走，原地出现「已发送」。
// 空着就发，表单左右晃一下。正式用时把 send 换成你的接口
private val EnvInk = Color(0xFF16151B)
private val EnvDanger = Color(0xFFD93A55)
private val EnvMint = Color(0xFF119C72)
private val EnvPaper = Color(0xFFFFF4E2)

@Composable
fun EnvelopeContactForm(send: suspend (String, String, String) -> Unit = { _, _, _ -> }) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    var stage by remember { mutableIntStateOf(0) }         // 0 表单 1 发送中 2 折起 3 飞走 4 已发送
    var bad by remember { mutableStateOf(setOf<Int>()) }
    val shakeX = remember { Animatable(0f) }
    val folded = stage >= 2
    val w by animateDpAsState(if (folded) 132.dp else 284.dp, tween(550, easing = CubicBezierEasing(0.3f, 1.25f, 0.45f, 1f)), label = "w")
    val r by animateDpAsState(if (folded) 8.dp else 20.dp, tween(450), label = "r")
    val bg by animateColorAsState(if (folded) EnvPaper else Color.White, tween(350), label = "bg")
    val fly by animateFloatAsState(if (stage >= 3) 1f else 0f, if (stage >= 3) tween(800, easing = CubicBezierEasing(0.45f, -0.15f, 0.7f, 0.5f)) else snap(), label = "fly")
    val formA by animateFloatAsState(if (folded) 0f else 1f, tween(200), label = "fa")

    fun submit() {
        if (stage != 0) return
        val b = mutableSetOf<Int>()
        if (name.isBlank()) b += 0
        if (!Regex("""^[^\s@]+@[^\s@]+\.[^\s@]{2,}$""").matches(email.trim())) b += 1
        if (msg.trim().length < 2) b += 2
        bad = b
        if (b.isNotEmpty()) {
            view.performHapticFeedback(HapticFeedbackConstants.REJECT)   // 原版没有震动，这里出错时拒绝震（安卓 11 及以上）
            scope.launch { shakeX.animateTo(0f, keyframes { durationMillis = 420; -5f at 63; 5f at 147; -5f at 231; 5f at 315 }) }
            return
        }
        stage = 1
        scope.launch {
            send(name, email, msg)
            delay(450); stage = 2
            delay(550); view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)   // 火漆盖上时轻震一下
            delay(900); stage = 3
            delay(650); stage = 4
        }
    }

    Box(Modifier.size(320.dp, 340.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier.width(w).then(if (folded) Modifier.height(90.dp) else Modifier)
                .graphicsLayer {
                    translationX = shakeX.value * density + 150f * density * fly
                    translationY = -190f * density * fly
                    rotationZ = -18f * fly
                    val s = 1f - 0.45f * fly; scaleX = s; scaleY = s
                    alpha = 1f - fly
                }
                .shadow(12.dp, RoundedCornerShape(r), ambientColor = Color(0x24281E50), spotColor = Color(0x4D281E50))
                .clip(RoundedCornerShape(r)).background(bg)
        ) {
            if (!folded || formA > 0f) Column(Modifier.padding(16.dp).graphicsLayer { alpha = formA }, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EnvField("名字", name, { name = it; bad = bad - 0 }, "怎么称呼你", 0 in bad, Modifier.weight(1f))
                    EnvField("邮箱", email, { email = it; bad = bad - 1 }, "you@example.com", 1 in bad, Modifier.weight(1f), KeyboardType.Email)
                }
                EnvField("留言", msg, { msg = it; bad = bad - 2 }, "想问什么都可以", 2 in bad, Modifier.fillMaxWidth(), tall = true)
                Box(Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(11.dp)).background(Brush.linearGradient(listOf(Color(0xFFA897FF), Color(0xFF7FB2FF), Color(0xFF5FD3BA)))).clickable { submit() }, contentAlignment = Alignment.Center) {
                    if (stage == 1) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(15.dp))
                    else Text("发送", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                if (bad.isNotEmpty()) Text("有空着的格子，或者邮箱格式不对", color = EnvDanger, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
            if (folded) EnvEnvelope()
        }
        if (stage == 4) EnvSent { name = ""; email = ""; msg = ""; bad = emptySet(); stage = 0 }
    }
}

@Composable
private fun EnvField(label: String, value: String, onChange: (String) -> Unit, hint: String, bad: Boolean, modifier: Modifier, type: KeyboardType = KeyboardType.Text, tall: Boolean = false) {
    var focused by remember { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, color = Color(0xFF57535F), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Box(
            Modifier.fillMaxWidth().height(if (tall) 66.dp else 36.dp).clip(RoundedCornerShape(10.dp))
                .background(if (focused) Color.White else Color(0xFFF5F3EF))
                .border(1.dp, if (bad) EnvDanger else if (focused) Color(0xFF6A57F2) else Color(0x2B16151B), RoundedCornerShape(10.dp))
                .padding(horizontal = 11.dp, vertical = if (tall) 9.dp else 0.dp),
            contentAlignment = if (tall) Alignment.TopStart else Alignment.CenterStart
        ) {
            if (value.isEmpty()) Text(hint, color = Color(0xFF8E8A97), fontSize = 12.5.sp)
            BasicTextField(value, onChange, singleLine = !tall, textStyle = TextStyle(color = EnvInk, fontSize = 12.5.sp),
                keyboardOptions = KeyboardOptions(keyboardType = type),
                modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused })
        }
    }
}

// 信封：两侧和下面三块纸，封盖从翻开 178° 合上，火漆带弹性盖上去
@Composable
private fun EnvEnvelope() {
    val flap = remember { Animatable(178f) }
    val seal = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { delay(550); flap.animateTo(0f, tween(550, easing = CubicBezierEasing(0.3f, 1.3f, 0.5f, 1f))) }
        delay(1000); seal.animateTo(1f, tween(450, easing = CubicBezierEasing(0.3f, 2f, 0.5f, 1f)))
    }
    Box(Modifier.size(132.dp, 90.dp)) {
        androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
            val w = size.width; val h = size.height
            drawPath(Path().apply { moveTo(0f, 0f); lineTo(w * 0.455f, h * 0.533f); lineTo(0f, h); close() }, Color(0xFFF7E6C8))
            drawPath(Path().apply { moveTo(w, 0f); lineTo(w * 0.545f, h * 0.533f); lineTo(w, h); close() }, Color(0xFFF7E6C8))
            drawPath(Path().apply { moveTo(0f, h); lineTo(w / 2, h * 0.467f); lineTo(w, h); close() }, Color(0xFFFBEDD5))
        }
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(56.dp).graphicsLayer {
            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f); rotationX = flap.value; cameraDistance = 6f * density
        }) {
            drawPath(Path().apply { moveTo(0f, 0f); lineTo(size.width / 2, size.height * 0.96f); lineTo(size.width, 0f); close() }, Color(0xFFF1D9AE))
        }
        Icon(Icons.Rounded.Favorite, null, tint = Color.White,
            modifier = Modifier.align(Alignment.Center).offset(y = 4.dp).size(20.dp)
                .graphicsLayer { scaleX = seal.value; scaleY = seal.value; rotationZ = -30f * (1 - seal.value) }
                .clip(CircleShape).background(Color(0xFFE5484D)).padding(4.dp))
    }
}

@Composable
private fun EnvSent(again: () -> Unit) {
    val ring = remember { Animatable(0f) }
    val tick = remember { Animatable(0f) }
    LaunchedEffect(Unit) { launch { delay(100); ring.animateTo(1f, tween(600)) }; delay(550); tick.animateTo(1f, tween(350)) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
            androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
                drawCircle(EnvMint.copy(alpha = 0.14f))
                drawArc(EnvMint, -90f, 360f * ring.value, false, style = androidx.compose.ui.graphics.drawscope.Stroke(2.2f * density))
            }
            Icon(Icons.Rounded.Check, null, tint = EnvMint, modifier = Modifier.size(24.dp).graphicsLayer { alpha = tick.value; scaleX = 0.6f + 0.4f * tick.value; scaleY = 0.6f + 0.4f * tick.value })
        }
        Text("已发送", color = EnvInk, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        Text("一般 1 个工作日内回复你", color = Color(0xFF8E8A97), fontSize = 12.sp)
        Box(Modifier.padding(top = 12.dp).height(32.dp).clip(RoundedCornerShape(9.dp)).background(Color.White)
            .border(1.dp, Color(0x2B16151B), RoundedCornerShape(9.dp)).clickable(onClick = again).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
            Text("再写一封", color = EnvInk, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}
