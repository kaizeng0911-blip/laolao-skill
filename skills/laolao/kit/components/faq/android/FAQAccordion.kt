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

// Lucian UX/UI Prompt #424 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#424
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription

// FAQ 折叠问答：点问题，答案顺滑展开，加号的竖线转着躺平变成减号；一次只开一个
private val FaqItems = listOf(
    "可以免费试用吗？" to "可以，所有功能都能免费用 14 天，不用绑定银行卡。",
    "随时能退订吗？" to "在「设置」里一键退订，已经付过的时间照常用到期。",
    "能和家人一起用吗？" to "家庭版最多 6 个人共用，每个人的进度分开记。",
    "我的数据安全吗？" to "所有数据都加密保存，每天自动备份一次。"
)
private val FaqInk = Color(0xFF16151B)
private val FaqLine = Color(0x1716151B)
private val FaqSoft = Color(0xFFF5F3EF)
private val FaqOpenEase = CubicBezierEasing(0.25f, 1f, 0.35f, 1f)

@Composable
fun FAQAccordion() {
    val view = LocalView.current
    var open by remember { mutableIntStateOf(-1) }
    Column(
        Modifier.width(300.dp)
            .shadow(10.dp, RoundedCornerShape(20.dp), ambientColor = Color(0x24281E50), spotColor = Color(0x4D281E50))
            .clip(RoundedCornerShape(20.dp)).background(Color.White)
            .border(1.dp, FaqLine, RoundedCornerShape(20.dp))
            .padding(6.dp)
    ) {
        FaqItems.forEachIndexed { i, (q, a) ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(FaqLine))
            val isOpen = open == i
            Row(
                Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(14.dp))
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)   // 原版没有震动，这里开合时轻轻点一下
                        open = if (isOpen) -1 else i
                    }
                    .semantics { stateDescription = if (isOpen) "已展开" else "已收起" }
                    .padding(start = 14.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(q, color = FaqInk, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(12.dp))
                FaqPlusMinus(isOpen)
            }
            AnimatedVisibility(
                visible = isOpen,
                enter = expandVertically(tween(450, easing = FaqOpenEase)) + fadeIn(tween(350, delayMillis = 100)),
                exit = shrinkVertically(tween(450, easing = FaqOpenEase)) + fadeOut(tween(200))
            ) {
                Text(a, color = Color(0xFF57535F), fontSize = 12.sp, lineHeight = 19.sp,
                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 46.dp, bottom = 14.dp))
            }
        }
    }
}

// 加号 → 减号：竖的那条带弹性从 90° 转到 180°，跟横线叠在一起
@Composable
private fun FaqPlusMinus(isOpen: Boolean) {
    val rot by animateFloatAsState(if (isOpen) 180f else 90f, tween(550, easing = CubicBezierEasing(0.3f, 1.6f, 0.5f, 1f)), label = "pm")
    val bg by animateColorAsState(if (isOpen) FaqInk else FaqSoft, tween(300), label = "bg")
    val fg by animateColorAsState(if (isOpen) Color.White else FaqInk, tween(300), label = "fg")
    Box(Modifier.size(26.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Box(Modifier.size(10.dp, 1.75.dp).clip(RoundedCornerShape(1.dp)).background(fg))
        Box(Modifier.size(10.dp, 1.75.dp).graphicsLayer { rotationZ = rot }.clip(RoundedCornerShape(1.dp)).background(fg))
    }
}
