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

import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.text.style.TextOverflow
import kotlin.math.PI
import kotlin.math.pow

private val Pink = Color(0xFFEC4899)
private val Sub = Color(0xFF5D5D68)
private val Faint = Color(0xFF9A9AA6)
private val ShadowTint = Color(0xFF1B2538)

// SwiftUI 的 spring(response, dampingFraction) 换算成 Compose：stiffness = (2π / response)²
private fun swiftSpring(response: Float, dampingFraction: Float) =
    spring<Float>(dampingRatio = dampingFraction, stiffness = (2 * PI / response).pow(2).toFloat())

private val OpenSpec = swiftSpring(0.42f, 0.84f)
private val CloseSpec = swiftSpring(0.38f, 0.86f)
private val PressSpec = swiftSpring(0.22f, 0.80f)

/** 卡片原地展开：一个进度值 p（0 收起 → 1 展开）驱动所有元素 */
@Composable
fun ExpandCard(modifier: Modifier = Modifier, autoplay: Boolean = false) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    val press = remember { Animatable(1f) }
    var open by remember { mutableStateOf(false) }
    var loopKey by remember { mutableIntStateOf(0) }

    fun toggle() {
        scope.launch {
            launch { press.animateTo(0.972f, PressSpec) }
            delay(120)
            launch { press.animateTo(1f, PressSpec) }
            open = !open
            progress.animateTo(if (open) 1f else 0f, if (open) OpenSpec else CloseSpec)
        }
    }
    fun tap() {
        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        toggle()
        loopKey++
    }

    if (autoplay) {
        LaunchedEffect(loopKey) {
            delay(if (loopKey == 0) 1700 else 3000)
            while (true) {
                val willOpen = !open
                toggle()
                delay(if (willOpen) 2400 else 3100)   // 展开停 2.4 秒，收起停 3.1 秒
            }
        }
    }

    BoxWithConstraints(
        modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { tap() },
        contentAlignment = Alignment.Center
    ) {
        val k = minOf(maxWidth, maxHeight) / 400.dp     // 按 402dp 屏宽设计，等比缩放
        ExpandStage(p = progress.value, k = k, press = press.value, onClose = { tap() })
    }
}

@Composable
private fun ExpandStage(p: Float, k: Float, press: Float, onClose: () -> Unit) {
    fun L(a: Float, b: Float) = (a + (b - a) * p) * k
    val pc = p.coerceIn(0f, 1f)
    val c = L(340f, 362f)
    val inset = L(16f, 6f)
    val coverY = L(80f, 6f)
    val headerO = 1f - minOf(1f, pc / 0.24f)                 // 进度 0–0.24 淡出
    val detailT = ((pc - 0.62f) / 0.34f).coerceIn(0f, 1f)    // 进度 0.62–0.96 淡入
    val panelShape = RoundedCornerShape(L(34f, 38f).dp)
    val coverShape = RoundedCornerShape(L(20f, 32f).dp)

    Box(Modifier.size(c.dp)) {
        // 卡片下面的柔光（blur 需要安卓 12 及以上，低版本会显示成不模糊的淡色块）
        Box(
            Modifier.offset((c * 0.11f).dp, (c * 0.56f).dp)
                .size((c * 0.78f).dp, (c * 0.5f).dp)
                .graphicsLayer { alpha = 0.20f + 0.16f * pc }
                .blur((38 * k).dp)
                .background(Brush.horizontalGradient(listOf(Accent, Pink)), RoundedCornerShape(50))
        )
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer { scaleX = press; scaleY = press }
                .shadow((14 * k).dp, panelShape, ambientColor = ShadowTint.copy(alpha = 0.07f), spotColor = ShadowTint.copy(alpha = 0.12f))
                .clip(panelShape)
                .background(Color.White)
                .border(0.5.dp, Color.Black.copy(alpha = 0.07f), panelShape)
        ) {
            // 收起时的顶部信息
            Row(
                Modifier.offset((24 * k).dp, (18 * k - 8 * k * pc).dp).width((c - 48 * k).dp)
                    .graphicsLayer { alpha = headerO }
                    .blur((2 * (1 - headerO)).dp)
            ) {
                Text("灵感库", fontSize = (12 * k).sp, fontWeight = FontWeight.SemiBold, color = Accent)
                Spacer(Modifier.weight(1f))
                Text("3 分钟看完", fontSize = (12 * k).sp, color = Faint)
            }

            CoverArt(
                Modifier.offset(inset.dp, coverY.dp)
                    .size((c - 2 * inset).dp, L(152f, 182f).dp)
                    .clip(coverShape)
                    .border(0.5.dp, Color.Black.copy(alpha = 0.08f), coverShape)
            )

            Text(
                "Forest 的专注魔法",
                fontSize = (28 * k).sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.6).sp,
                color = Ink, maxLines = 1, softWrap = false,
                modifier = Modifier.offset((24 * k).dp, L(246f, 204f).dp).graphicsLayer {
                    val s = (21 + 7 * p) / 28                     // 字号 21 → 28
                    scaleX = s; scaleY = s
                    transformOrigin = TransformOrigin(0f, 0f)
                }
            )

            Text(
                "一棵会枯掉的树，比任何提醒都管用。拆开看它的页面、节奏和反馈。",
                fontSize = (14 * k).sp, lineHeight = (20 * k).sp, color = Sub,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.offset((24 * k).dp, L(277f, 245f).dp).width((290 * k).dp)
            )

            // 展开后的底部详情
            Row(
                Modifier.offset((24 * k).dp, (c - 64 * k + 6 * k * (1 - detailT)).dp).width((c - 48 * k).dp)
                    .graphicsLayer { alpha = minOf(1f, detailT * 1.6f) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size((28 * k).dp).clip(CircleShape).background(Brush.linearGradient(listOf(Accent, Pink))))
                Spacer(Modifier.width((8 * k).dp))
                Column(Modifier.weight(1f)) {
                    Text("姥姥", fontSize = (13 * k).sp, fontWeight = FontWeight.SemiBold, color = Ink)
                    Text("刚刚更新", fontSize = (11 * k).sp, color = Faint)
                }
                Box(
                    Modifier.graphicsLayer {
                        alpha = minOf(1f, detailT * 3f)
                        val s = 0.88f + 0.12f * detailT
                        scaleX = s; scaleY = s
                        transformOrigin = TransformOrigin(1f, 0.5f)
                    }.height((32 * k).dp).clip(CircleShape).background(Ink).padding(horizontal = (14 * k).dp),
                    contentAlignment = Alignment.Center
                ) { Text("看拆解", fontSize = (13 * k).sp, fontWeight = FontWeight.SemiBold, color = Color.White) }
            }

            Box(
                Modifier.offset((c - inset - 44 * k).dp, (coverY + 12 * k).dp).size((32 * k).dp)
                    .graphicsLayer { alpha = detailT; val s = 0.8f + 0.2f * detailT; scaleX = s; scaleY = s }
                    .clip(CircleShape).background(Color.White.copy(alpha = 0.9f))
                    .clickable(enabled = detailT > 0.5f, onClick = onClose),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.Close, contentDescription = "收起", tint = Ink, modifier = Modifier.size((14 * k).dp)) }
        }
    }
}

/** 封面插画：紫粉天空、太阳、两层山坡和一棵小树 */
@Composable
private fun CoverArt(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        drawRect(Brush.verticalGradient(listOf(Accent, Pink)))
        drawCircle(Color.White.copy(alpha = 0.9f), radius = w * 0.075f, center = Offset(w * 0.72f, h * 0.32f))
        drawPath(Path().apply {
            moveTo(0f, h * 0.71f); quadraticTo(w * 0.36f, h * 0.46f, w, h * 0.62f)
            lineTo(w, h); lineTo(0f, h); close()
        }, Color.White.copy(alpha = 0.22f))
        drawPath(Path().apply {
            moveTo(0f, h * 0.82f); quadraticTo(w * 0.52f, h * 0.62f, w, h * 0.80f)
            lineTo(w, h); lineTo(0f, h); close()
        }, Color.White.copy(alpha = 0.38f))
        drawPath(Path().apply {
            moveTo(w * 0.255f, h * 0.80f); lineTo(w * 0.297f, h * 0.635f); lineTo(w * 0.34f, h * 0.80f); close()
        }, Ink.copy(alpha = 0.55f))
    }
}
