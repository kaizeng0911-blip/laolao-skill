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

// Lucian UX/UI Prompt #443 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#443
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.zIndex

// 支付方式选择：银行卡、微信支付、支付宝、Apple Pay 四张单选卡片。
// 选中时只有一个选中框，像弹簧一样滑到那张卡上，圆圈里的小白点「啵」地弹出来
private data class PayMethod(val id: String, val name: String, val badge: String, val color: Color, val ink: Color)
private val PayMethods = listOf(
    PayMethod("card", "银行卡", "", Color(0xFFF5F3EF), Color(0xFF57535F)),
    PayMethod("wechat", "微信支付", "微信", Color(0xFF07C160), Color.White),
    PayMethod("alipay", "支付宝", "支付宝", Color(0xFF1677FF), Color.White),
    PayMethod("applepay", "Apple Pay", "Pay", Color(0xFF111111), Color.White)
)
private val PayInk = Color(0xFF16151B)
private val PayAccent = Color(0xFF6A57F2)

@Composable
fun PaymentMethodPicker(selected: String, onSelect: (String) -> Unit) {
    val view = LocalView.current
    val tops = remember { mutableStateMapOf<String, Float>() }
    val ringY by animateFloatAsState(tops[selected] ?: 0f, tween(550, easing = CubicBezierEasing(0.3f, 1.45f, 0.5f, 1f)), label = "ring")
    Box(Modifier.width(276.dp)) {
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PayMethods.forEach { m ->
                val on = selected == m.id
                val src = remember { MutableInteractionSource() }
                val pressed by src.collectIsPressedAsState()
                val k by animateFloatAsState(if (pressed) 0.97f else 1f,
                    if (pressed) tween(100) else tween(450, easing = CubicBezierEasing(0.34f, 1.7f, 0.5f, 1f)), label = "k")
                Row(
                    Modifier.fillMaxWidth().height(54.dp)
                        .onGloballyPositioned { tops[m.id] = it.positionInParent().y }
                        .graphicsLayer { scaleX = k; scaleY = k }
                        .shadow(4.dp, RoundedCornerShape(15.dp), ambientColor = Color(0x1F281E50), spotColor = Color(0x33281E50))
                        .clip(RoundedCornerShape(15.dp)).background(Color.White)
                        .border(1.dp, PayInk.copy(alpha = 0.17f), RoundedCornerShape(15.dp))
                        .selectable(on, interactionSource = src, indication = null, role = Role.RadioButton) {
                            if (!on) { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); onSelect(m.id) }   // 原版没有震动，这里换选项时轻震一下
                        }
                        .padding(start = 12.dp, end = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(46.dp, 30.dp).clip(RoundedCornerShape(8.dp)).background(m.color), contentAlignment = Alignment.Center) {
                        if (m.badge.isEmpty()) Icon(Icons.Rounded.CreditCard, null, tint = m.ink, modifier = Modifier.size(20.dp))
                        else Text(m.badge, color = m.ink, fontSize = if (m.badge.length > 2) 10.5.sp else 11.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(m.name, color = PayInk, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    PayRadio(on)
                }
            }
        }
        // 选中框只有一个，滑到选中的那张卡上
        // 外面 6 像素淡紫光圈，所以框比卡片大一圈、往外挪 6
        Box(
            Modifier.zIndex(2f).offset((-6).dp, (-6).dp).width(288.dp).height(66.dp)
                .graphicsLayer { translationY = ringY }
                .border(6.dp, PayAccent.copy(alpha = 0.12f), RoundedCornerShape(21.dp))
                .padding(6.dp)
                .border(1.75.dp, PayAccent, RoundedCornerShape(15.dp))
        )
    }
}

// 单选圆圈：选中时变紫，小白点带弹性弹出来
@Composable
private fun PayRadio(on: Boolean) {
    val bg by animateColorAsState(if (on) PayAccent else Color.Transparent, tween(200), label = "bg")
    val dot by animateFloatAsState(if (on) 1f else 0f,
        if (on) tween(550, delayMillis = 80, easing = CubicBezierEasing(0.3f, 1.9f, 0.5f, 1f)) else tween(200), label = "dot")
    Box(Modifier.size(22.dp).clip(CircleShape).background(bg)
        .border(1.75.dp, if (on) PayAccent else PayInk.copy(alpha = 0.17f), CircleShape), contentAlignment = Alignment.Center) {
        Box(Modifier.size(9.dp).graphicsLayer { scaleX = dot; scaleY = dot }.clip(CircleShape).background(Color.White))
    }
}
