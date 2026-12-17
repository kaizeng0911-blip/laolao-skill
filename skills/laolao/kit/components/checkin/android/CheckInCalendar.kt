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

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.isActive

// 颜色、尺寸、弹簧照搬参考实现
private val CalPrimary = Color(0xFF141518)
private val CalSecondary = Color(0x75141518)   // 46%
private val CalTertiary = Color(0x47141518)    // 28%
private val CalHair = Color(0x12141518)        // 7%
private val CalWell = Color(0xFFF4F5F7)
private val CalCanvas = Color(0xFFF5F6F8)
private val CalAccent = Color(0xFFFF5A2D)      // 唯一的饱和色：今天
private val CalSage = Color(0xFF9DB193)
private val CalMist = Color(0xFF9AA9C4)
private val CalClay = Color(0xFFD4A78C)
private fun calSpring(response: Float, damping: Float) = spring<Float>(dampingRatio = damping, stiffness = (2 * PI / response).pow(2).toFloat())
private val CalMorph = calSpring(0.42f, 0.84f)
private val CalTrack = calSpring(0.34f, 0.80f)
private val CalTrail = calSpring(0.44f, 0.80f)
private val CalTap = calSpring(0.30f, 0.70f)
private val CalEaseOut = CubicBezierEasing(0.42f, 0f, 0.58f, 1f).let { CubicBezierEasing(0f, 0f, 0.58f, 1f) }
private val CalGlide = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
private const val SIDE = 352f; private const val PAD = 22f; private const val COL = 44f; private const val ROW = 32f
private const val FOLD = 26f; private const val WEEK_INSET = 4f; private const val GRID_TOP = 108f
private const val MONTH_H = 160f; private const val WEEK_H = 40f; private const val GAP = 10f; private const val BOTTOM = 20f
private const val ENTRY = 54f; private const val SEG_W = 124f; private const val CANON = 18

// 打卡数据（换成自己的打卡记录）：过去 = 打卡时间，以后 = 提醒时间
private class CalEntry(val title: String, val detail: String, val time: String, val tone: Color, val done: Boolean = true)
private const val CAL_DAYS = 30
private const val CAL_TODAY = 19
private val CalWeekdays = listOf("日", "一", "二", "三", "四", "五", "六")
private fun calRow(d: Int) = (d - 1) / 7   // 2026 年 11 月 1 日是周日，所以 序号 = 日 − 1
private fun calCol(d: Int) = (d - 1) % 7
private val CalLog: Map<Int, List<CalEntry>> = mapOf(
    3 to listOf(CalEntry("早起", "已打卡 · 连续 3 天", "6:50", CalClay)),
    5 to listOf(CalEntry("夜跑 3 公里", "已打卡 · 用时 19 分钟", "20:15", CalClay)),
    9 to listOf(CalEntry("背单词 30 个", "已打卡 · 正确率 92%", "7:40", CalSage), CalEntry("读书 20 页", "已打卡 · 《小王子》", "22:10", CalMist)),
    12 to listOf(CalEntry("喝水 8 杯", "已打卡 · 8/8 杯", "21:30", CalMist)),
    14 to listOf(CalEntry("冥想 10 分钟", "已打卡 · 睡前", "23:00", CalSage)),
    16 to listOf(CalEntry("背单词 30 个", "已打卡 · 正确率 88%", "7:35", CalSage), CalEntry("夜跑 3 公里", "已打卡 · 用时 18 分钟", "20:40", CalClay)),
    17 to listOf(CalEntry("背单词 30 个", "已打卡 · 连续 8 天", "7:45", CalSage), CalEntry("喝水 8 杯", "已打卡 · 8/8 杯", "21:20", CalMist)),
    18 to listOf(CalEntry("背单词 30 个", "已打卡 · 连续 9 天", "7:42", CalSage), CalEntry("夜跑 3 公里", "已打卡 · 用时 18 分钟", "20:30", CalClay), CalEntry("喝水 8 杯", "已打卡 · 8/8 杯", "21:05", CalMist)),
    19 to listOf(CalEntry("背单词 30 个", "已打卡 · 连续 10 天", "7:38", CalSage), CalEntry("喝水 8 杯", "还差 3 杯 · 5/8", "待打卡", CalMist, false)),
    20 to listOf(CalEntry("夜跑 3 公里", "待打卡 · 河边一圈", "20:30", CalClay, false), CalEntry("读书 20 页", "待打卡 · 《小王子》", "22:00", CalMist, false)),
    23 to listOf(CalEntry("早起", "待打卡 · 闹钟 6:40", "6:40", CalClay, false)),
    24 to listOf(CalEntry("冥想 10 分钟", "待打卡 · 睡前", "23:00", CalSage, false)),
    26 to listOf(CalEntry("背单词 30 个", "待打卡 · 第 17 天", "7:40", CalSage, false), CalEntry("喝水 8 杯", "待打卡 · 每 2 小时提醒", "9:00", CalMist, false), CalEntry("夜跑 3 公里", "待打卡 · 河边一圈", "20:30", CalClay, false)),
    29 to listOf(CalEntry("读书 20 页", "待打卡 · 周末多读一点", "10:00", CalMist, false)),
)
private fun calCaption(d: Int): String {
    val es = CalLog[d].orEmpty(); val n = es.size
    val tail = if (n == 0) "没有打卡" else if (d > CAL_TODAY) "$n 项待打卡" else "打卡 ${es.count { it.done }}/$n"
    return "周${CalWeekdays[calCol(d)]} $d 日 · $tail"
}
// 展开时按 32 排开；收起时以选中那周为准按 26 叠起来
private fun calRowY(r: Int, expanded: Boolean, sel: Int) = if (expanded) r * ROW else WEEK_INSET + (r - calRow(sel)) * FOLD

/** 打卡周月日历：一周的那一行原地展开成整月，下面的打卡记录收成一条；点「周 / 月」或竖着划都能切换 */
@Composable
fun CheckInCalendar(modifier: Modifier = Modifier, autoplay: Boolean = true) {
    val view = LocalView.current
    var expanded by remember { mutableStateOf(false) }
    var selected by remember { mutableIntStateOf(CANON) }
    var holdUntil by remember { mutableLongStateOf(0L) }
    val gridH = remember { Animatable(WEEK_H) }
    val rowY = remember { List(5) { r -> Animatable(calRowY(r, false, CANON)) } }
    val rowA = remember { List(5) { r -> Animatable(if (r == calRow(CANON)) 1f else 0f) } }
    val selX = { (calCol(selected) + 0.5f) * COL }
    val selY = { calRowY(calRow(selected), expanded, selected) + ROW / 2 }
    val dx = remember { Animatable(selX()) }; val dy = remember { Animatable(selY()) }
    val rx = remember { Animatable(selX()) }; val ry = remember { Animatable(selY()) }
    val thumb = remember { Animatable(0f) }
    val listOff = remember { Animatable(6f) }; val restA = remember { Animatable(1f) }; val badge = remember { Animatable(0f) }
    val tx = remember { Animatable(299f) }; val ty = remember { Animatable(39f) }
    val tVis = remember { Animatable(0f) }; val tDown = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    // 每一行：离选中那行越远晚 0.016 秒
    fun CoroutineScope.layoutRows(opening: Boolean) {
        val wr = calRow(selected)
        for (r in 0 until 5) {
            launch { kotlinx.coroutines.delay(16L * abs(r - wr)); rowY[r].animateTo(calRowY(r, expanded, selected), CalMorph) }
            val vis = expanded || r == wr
            launch { if (opening) { kotlinx.coroutines.delay(30); rowA[r].animateTo(if (vis) 1f else 0f, tween(260, easing = CalEaseOut)) } else rowA[r].animateTo(if (vis) 1f else 0f, tween(120, easing = CalEaseOut)) }
        }
    }
    LaunchedEffect(expanded) {
        launch { gridH.animateTo(if (expanded) MONTH_H else WEEK_H, CalMorph) }
        layoutRows(expanded)
        launch { dy.animateTo(selY(), CalMorph) }; launch { ry.animateTo(selY(), CalMorph) }
        launch { thumb.animateTo(if (expanded) 1f else 0f, CalMorph) }
        launch { listOff.animateTo(if (expanded) 0f else 6f, CalMorph) }
        launch { restA.animateTo(if (expanded) 0f else 1f, CalMorph) }
        launch { badge.animateTo(if (expanded) 1f else 0f, CalMorph) }
    }
    // 黑圆点用利落的弹簧追过去，细圈软一点、晚半拍到
    LaunchedEffect(selected) {
        if (!expanded) layoutRows(false)
        launch { dx.animateTo(selX(), CalTrack) }; launch { dy.animateTo(selY(), CalTrack) }
        launch { rx.animateTo(selX(), CalTrail) }; launch { ry.animateTo(selY(), CalTrail) }
    }

    val held = { System.currentTimeMillis() < holdUntil }
    fun hold() { holdUntil = System.currentTimeMillis() + 6000; scope.launch { tVis.snapTo(0f); tDown.snapTo(0f) } }
    fun userSelect(d: Int) { hold(); if (d != selected) { selected = d; view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) } }
    fun userExpand(v: Boolean) { hold(); if (v != expanded) { expanded = v; view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) } }

    // 自动演示：手指点「月」→ 26 日 → 18 日 →「周」，一轮 5.5 秒；用户碰过就停 6 秒
    LaunchedEffect(autoplay) {
        if (!autoplay) return@LaunchedEffect
        suspend fun tap(x: Float, y: Float, travel: Int, action: () -> Unit): Boolean {
            if (held()) return false
            if (tVis.targetValue > 0.5f) {
                launch { tx.animateTo(x, tween(travel, easing = CalGlide)) }; launch { ty.animateTo(y, tween(travel, easing = CalGlide)) }
                kotlinx.coroutines.delay(travel + 120L)
            } else {
                tx.snapTo(x); ty.snapTo(y); launch { tVis.animateTo(1f, tween(180, easing = CalEaseOut)) }
                kotlinx.coroutines.delay(300)
            }
            if (held()) return false
            launch { tDown.animateTo(1f, tween(90, easing = CalEaseOut)) }
            kotlinx.coroutines.delay(90)
            if (held()) return false
            action()
            launch { tDown.animateTo(0f, CalTap) }
            return true
        }
        fun dayPoint(d: Int) = Pair(PAD + (calCol(d) + 0.5f) * COL, GRID_TOP + (calRow(d) + 0.5f) * ROW)
        kotlinx.coroutines.delay(1150)
        while (isActive) {
            if (held()) { kotlinx.coroutines.delay(400); continue }
            val started = System.currentTimeMillis()
            if (expanded || selected != CANON) { expanded = false; selected = CANON; kotlinx.coroutines.delay(900); continue }
            run script@{
                if (!tap(SIDE - PAD - SEG_W * 0.25f, 39f, 0) { expanded = true }) return@script
                kotlinx.coroutines.delay(320)
                val (x26, y26) = dayPoint(26)
                if (!tap(x26, y26, 360) { selected = 26 }) return@script
                kotlinx.coroutines.delay(300)
                val (x18, y18) = dayPoint(18)
                if (!tap(x18, y18, 320) { selected = 18 }) return@script
                kotlinx.coroutines.delay(260)
                if (!tap(SIDE - PAD - SEG_W * 0.75f, 39f, 380) { expanded = false }) return@script
                kotlinx.coroutines.delay(260)
                launch { tVis.animateTo(0f, tween(200, easing = CalEaseOut)) }
            }
            val rest = 5500 - (System.currentTimeMillis() - started)
            if (rest > 0) kotlinx.coroutines.delay(rest)
        }
    }

    BoxWithConstraints(modifier.fillMaxSize().background(CalCanvas), contentAlignment = Alignment.Center) {
        val k = minOf(maxWidth, maxHeight).value / 393f   // 卡片按 352 设计，参考实现在 393 宽的屏上居中
        Box(
            Modifier.requiredSize(SIDE.dp).graphicsLayer { scaleX = k; scaleY = k }
                .shadow(30.dp, RoundedCornerShape(36.dp), ambientColor = CalHair, spotColor = CalHair)
                .clip(RoundedCornerShape(36.dp)).background(Color.White)
                .border(0.5.dp, CalHair, RoundedCornerShape(36.dp))
                // 竖着划：往下展开成整月，往上收回一周
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false); var last = down.position
                        while (true) { val c = awaitPointerEvent().changes.first(); last = c.position; if (!c.pressed) break }
                        val ddx = (last.x - down.position.x) / density; val ddy = (last.y - down.position.y) / density
                        if (abs(ddx) + abs(ddy) >= 14 && abs(ddy) > 24 && abs(ddy) > abs(ddx)) userExpand(ddy > 0)
                    }
                }
        ) {
            // 标题 + 周 / 月切换
            Row(Modifier.padding(start = PAD.dp, end = PAD.dp, top = 19.dp).fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("11 月打卡", fontSize = 28.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.6).sp, color = CalPrimary)
                    Crossfade(selected, animationSpec = tween(220), label = "cap") { d -> Text(calCaption(d), fontSize = 13.5.sp, color = CalSecondary, maxLines = 1) }
                }
                Spacer(Modifier.weight(1f))
                Box(Modifier.padding(top = 5.dp).size(SEG_W.dp, 30.dp).background(Color(0xFFF1F2F4), CircleShape)) {
                    Box(Modifier.offset(x = (2.5f + 59.5f * thumb.value).dp, y = 2.5.dp).size(59.dp, 25.dp)
                        .shadow(1.5.dp, CircleShape, ambientColor = Color(0x1A141518), spotColor = Color(0x1A141518)).background(Color.White, CircleShape))
                    Row {
                        listOf("周" to false, "月" to true).forEach { (t, v) ->
                            val a = if (v) 0.46f + 0.54f * thumb.value else 1f - 0.54f * thumb.value
                            Text(t, Modifier.size((SEG_W / 2).dp, 30.dp).wrapContentHeight().clickable(remember { MutableInteractionSource() }, null) { userExpand(v) },
                                fontSize = 12.5.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, color = CalPrimary.copy(alpha = a))
                        }
                    }
                }
            }
            // 星期
            Row(Modifier.offset(PAD.dp, 86.dp)) {
                CalWeekdays.forEachIndexed { c, w ->
                    val col by animateColorAsState(if (c == calCol(selected)) CalPrimary else CalTertiary, tween(140, easing = CalEaseOut), label = "wd$c")
                    Text(w, Modifier.size(COL.dp, 16.dp), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, color = col)
                }
            }
            // 月份格子：外面多留 5，收起时只露出选中那一行
            Box(Modifier.offset((PAD - 5).dp, (GRID_TOP - 5).dp).size(318.dp, (gridH.value + 10).dp).clipToBounds()) {
                Box(Modifier.offset(5.dp, 5.dp).requiredSize(308.dp, MONTH_H.dp)) {
                    Box(Modifier.offset((rx.value - 18).dp, (ry.value - 18).dp).size(36.dp).border(1.dp, Color(0x29141518), CircleShape))
                    Box(Modifier.offset((dx.value - 15).dp, (dy.value - 15).dp).size(30.dp).background(CalPrimary, CircleShape))
                    CalNumerals(rowY, rowA, inverted = false, expanded = expanded, selected = selected) { userSelect(it) }
                    // 白色数字只透过移动中的黑圆点露出来，所以圆点还在飞的时候不会出现白底白字
                    Box(Modifier.offset((dx.value - 15).dp, (dy.value - 15).dp).size(30.dp).clip(CircleShape)) {
                        Box(Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).offset((15 - dx.value).dp, (15 - dy.value).dp)) {
                            CalNumerals(rowY, rowA, inverted = true, expanded = expanded, selected = selected) {}
                        }
                    }
                }
            }
            // 打卡记录：换天时旧的淡出、新的晚一点淡入
            val wellTop = GRID_TOP + gridH.value + GAP
            Box(Modifier.offset(PAD.dp, wellTop.dp).size(308.dp, (SIDE - BOTTOM - wellTop).dp).clip(RoundedCornerShape(18.dp)).background(CalWell)) {
                AnimatedContent(selected, transitionSpec = { fadeIn(tween(220, 70, CalEaseOut)) togetherWith fadeOut(tween(110, easing = CalEaseOut)) }, label = "log") { d ->
                    val es = CalLog[d].orEmpty()
                    Box(Modifier.requiredWidth(308.dp).wrapContentHeight(Alignment.Top, unbounded = true)) {
                        if (es.isEmpty()) Text("这天没有打卡", Modifier.offset(y = listOff.value.dp).size(308.dp, ENTRY.dp).wrapContentHeight(),
                            fontSize = 14.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, color = CalTertiary)
                        es.take(3).forEachIndexed { i, e ->
                            CalEntryRow(e, if (i == 0) es.size - 1 else 0, badge.value, i > 0,
                                Modifier.offset(y = (listOff.value + i * ENTRY).dp).alpha(if (i == 0) 1f else restA.value))
                        }
                    }
                }
            }
            // 演示用的手指
            Box(Modifier.offset((tx.value - 12).dp, (ty.value - 12).dp).size(24.dp)
                .graphicsLayer { alpha = tVis.value; val s = 1 - 0.2f * tDown.value; scaleX = s; scaleY = s }
                .shadow(2.dp, CircleShape).background(Color.White.copy(alpha = 0.22f), CircleShape)
                .border(2.dp, Color.White.copy(alpha = 0.95f), CircleShape).border(0.75.dp, Color(0x6B141518), CircleShape))
        }
    }
}

@Composable
private fun CalNumerals(rowY: List<Animatable<Float, AnimationVector1D>>, rowA: List<Animatable<Float, AnimationVector1D>>, inverted: Boolean, expanded: Boolean, selected: Int, onSelect: (Int) -> Unit) {
    Box(Modifier.requiredSize(308.dp, MONTH_H.dp)) {
        for (r in 0 until 5) {
            val visible = expanded || r == calRow(selected)
            Row(Modifier.offset(y = rowY[r].value.dp).alpha(rowA[r].value)) {
                for (c in 0 until 7) {
                    val i = r * 7 + c; val inMonth = i < CAL_DAYS; val day = if (inMonth) i + 1 else i - CAL_DAYS + 1; val today = inMonth && day == CAL_TODAY
                    Box(Modifier.size(COL.dp, ROW.dp).then(if (!inverted && inMonth && visible) Modifier.clickable(remember { MutableInteractionSource() }, null) { onSelect(day) } else Modifier),
                        contentAlignment = Alignment.Center) {
                        Text("$day", fontSize = 15.sp, fontWeight = if (today) FontWeight.SemiBold else FontWeight.Medium, letterSpacing = (-0.2).sp,
                            color = if (inverted) Color.White else if (!inMonth) Color(0x33141518) else if (today) CalAccent else CalPrimary)
                        // 有打卡的日子下面一个小点
                        if (!inverted && inMonth && CalLog.containsKey(day))
                            Box(Modifier.offset(y = 12.dp).size(3.dp).background(if (today) CalAccent.copy(alpha = 0.7f) else Color(0x3D141518), CircleShape))
                    }
                }
            }
        }
    }
}

@Composable
private fun CalEntryRow(e: CalEntry, more: Int, badge: Float, sep: Boolean, modifier: Modifier) {
    Box(modifier.size(308.dp, ENTRY.dp)) {
        if (sep) Box(Modifier.padding(start = 31.dp, end = 14.dp).fillMaxWidth().height(0.5.dp).background(CalHair))
        Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.padding(end = 14.dp).size(3.dp, 28.dp).background(e.tone.copy(alpha = if (e.done) 1f else 0.35f), CircleShape))   // 还没打卡的颜色条淡一些
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(e.title, fontSize = 15.sp, fontWeight = FontWeight.Medium, letterSpacing = (-0.25).sp, color = CalPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(e.detail, fontSize = 12.5.sp, color = CalSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (more > 0 && badge > 0.01f)
                Text("+$more", Modifier.padding(start = 8.dp, end = 9.dp).graphicsLayer { alpha = badge; val s = 0.8f + 0.2f * badge; scaleX = s; scaleY = s }
                    .height(20.dp).background(Color(0x0F141518), CircleShape).padding(horizontal = 7.dp).wrapContentHeight(),
                    fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = CalSecondary)
            Text(e.time, Modifier.padding(start = 8.dp), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = CalSecondary)
        }
    }
}
