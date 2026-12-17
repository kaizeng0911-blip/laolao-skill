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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.pow

private class LedgerSkin(val kind: String, val name: String, val amount: String, val c0: Color, val c1: Color, val orb: Color, val tint: Color, val glyph: Int)

private val LedgerSkins = listOf(
    LedgerSkin("日常", "生活开销", "¥ 2,486.30", Color(0xFF8FE6AD), Color(0xFF149E8F), Color(0xFFD9FFCC), Color(0xFF1AA88F), 0),
    LedgerSkin("旅行", "旅行基金", "¥ 8,600.00", Color(0xFF260F5C), Color(0xFF9E6BF2), Color(0xFFF299F2), Color(0xFF7347D1), 1),
    LedgerSkin("零钱", "零钱包", "¥ 326.80", Color(0xFF0F0F14), Color(0xFF383847), Color(0xFF8C94B3), Color(0xFF292933), 2),
    LedgerSkin("人情", "人情往来", "¥ 1,200.00", Color(0xFFFFA857), Color(0xFFED4075), Color(0xFFFFEB9E), Color(0xFFF06166), 3),
    LedgerSkin("储蓄", "存钱计划", "¥ 23,500.00", Color(0xFF1A3085), Color(0xFF80ADF5), Color(0xFFCCE6FF), Color(0xFF335CC7), 4)
)

private val LedgerBills = listOf(
    listOf("餐", "午饭 · 街角面馆", "今天 12:18", "−32.00"), listOf("行", "地铁通勤", "今天 08:41", "−6.00"),
    listOf("购", "超市采购", "昨天 19:05", "−186.40"), listOf("薪", "工资到账", "周五 10:00", "+12,800.00"),
    listOf("娱", "电影票", "周四 20:30", "−78.00"), listOf("医", "药店", "周三 18:12", "−45.50"), listOf("书", "周末书店", "周二 15:03", "−112.00")
)

/** 物理和演示脚本（单位 dp）：每张卡一根弹簧，越下面的卡越「懒」，拉动时像扇子一样张开 */
private class LedgerModel(val autoplay: Boolean, val onPick: () -> Unit) {
    val n = LedgerSkins.size
    val ys = FloatArray(n); val vs = FloatArray(n); val sc = FloatArray(n) { 1f }; val sv = FloatArray(n)
    var sheet = 0f; var sheetV = 0f
    var w = 0f; var h = 0f; val top = 20f
    var selected: Int? = null; var lastSelected = 1; var pull = 0f
    var auto = autoplay; var script = 0.0; var lastT = -1.0; var idleAt = 0.0; var didReset = false; var ready = false
    var dotX = 0f; var dotY = 0f; var dotA = 0f; var dotS = 1f

    val cardW get() = w - 32
    val cardH get() = Math.round(cardW * 0.62f).toFloat()
    val selY get() = top + 54
    val sheetTop get() = selY + cardH + 22
    fun baseY(i: Int) = top + 56 + i * 58f   // 叠着时每张露出 58

    fun target(i: Int): Float {
        val s = selected
        if (s != null) return if (i == s) selY + maxOf(0f, pull) * 0.6f else h + 30 + (if (i < s) i else i - 1) * 26f
        return baseY(i) + pull * (if (pull >= 0) 0.25f + 0.2f * i else 0.12f + 0.06f * i)
    }
    fun layout(width: Float, height: Float) { w = width; h = height; if (!ready) { ready = true; for (i in 0 until n) ys[i] = target(i) } }
    fun select(i: Int, byUser: Boolean = false) { selected = i; lastSelected = i; pull = 0f; sv[i] -= 1.6f; if (byUser) onPick() }
    fun deselect() { selected?.let { sv[it] -= 0.9f }; selected = null; pull = 0f }
    fun hit(x: Float, y: Float): Int? {
        if (x <= 16 || x >= w - 16) return null
        for (i in n - 1 downTo 0) if (y >= ys[i] && y <= ys[i] + cardH) return i
        return null
    }
    fun touch(now: Double) { if (auto) { auto = false; dotA = 0f; pull = 0f }; idleAt = now; didReset = false }
    fun drag(ty: Float, now: Double) { touch(now); val lim = 260f; pull = (if (ty >= 0) 1 else -1) * lim * (1 - 1 / (abs(ty) / lim * 0.9f + 1)) }
    fun end(sx: Float, sy: Float, tx: Float, ty: Float, now: Double) {
        touch(now)
        if (hypot(tx, ty) < 9) {
            if (selected != null) { if ((sy < top + 50 && sx < 70) || hit(sx, sy) == selected) deselect() }
            else hit(sx, sy)?.let { select(it, true) }
        } else if (selected != null && ty > 70) deselect()
        pull = 0f
    }

    private fun crossed(t: Double, a: Double, b: Double) = a < t && b >= t
    private fun tap(t: Double, s: Double, a: Double, b: Double, x: Float, y: Float, act: () -> Unit) {
        if (s >= t - 0.16 && s < t + 0.2) {
            dotX = x; dotY = y; val d = s - t
            if (d < 0) { dotA = ((d + 0.16) / 0.1).coerceIn(0.0, 1.0).toFloat(); dotS = (1.25 - 0.4 * ((d + 0.16) / 0.16)).toFloat() }
            else { dotA = (1 - d / 0.2).coerceIn(0.0, 1.0).toFloat(); dotS = (0.85 + d * 3).toFloat() }
        }
        if (crossed(t, a, b)) act()
    }
    private fun run(a: Double, s: Double) {   // 演示脚本：5.5 秒一轮
        if (s >= 0.35 && s < 1.12) {
            val u = ((s - 0.40) / 0.52).coerceIn(0.0, 1.0); val e = 1 - (1 - u).pow(3)
            pull = (165 * e).toFloat(); dotX = w * 0.52f; dotY = baseY(2) + 30 + pull * 0.65f
            dotA = minOf(1.0, (s - 0.35) / 0.08).toFloat(); dotS = 1f
        } else if (crossed(1.12, a, s)) pull = 0f
        if (s >= 1.12 && s < 1.3) { dotA = maxOf(0.0, 1 - (s - 1.12) / 0.14).toFloat(); dotS = (1 + (s - 1.12) * 2).toFloat() }
        tap(1.80, s, a, s, w * 0.46f, baseY(1) + 30) { select(1) }
        tap(3.02, s, a, s, 36f, top + 24) { deselect() }
        tap(3.62, s, a, s, w * 0.58f, baseY(3) + 30) { select(3) }
        tap(4.70, s, a, s, 36f, top + 24) { deselect() }
    }
    fun step(now: Double) {
        if (lastT < 0) { lastT = now; return }
        val raw = (now - lastT).coerceIn(0.0, 0.1); lastT = now
        if (auto) {
            var b = script + raw
            if (b >= 5.5) { run(script, 5.5); b -= 5.5; dotA = 0f; run(-0.0001, b) } else run(script, b)
            script = b
        } else if (autoplay) {   // 停手 3.2 秒收回，4.1 秒后接着演示
            val idle = now - idleAt
            if (idle > 3.2 && !didReset) { didReset = true; deselect() }
            if (idle > 4.1) { auto = true; script = 0.0 }
        }
        val sub = maxOf(1, ceil(raw * 240).toInt()); val dt = (raw / sub).toFloat()
        repeat(sub) {
            for (i in 0 until n) {
                val isSel = selected == i
                val k = if (isSel) 210f else if (selected != null) 150f - i * 8 else 230f - i * 16
                val c = if (isSel) 21f else if (selected != null) 21f else 23f - i * 0.8f
                vs[i] += (-k * (ys[i] - target(i)) - c * vs[i]) * dt; ys[i] += vs[i] * dt
                sv[i] += (-320 * (sc[i] - 1) - 20 * sv[i]) * dt; sc[i] += sv[i] * dt
            }
            sheetV += (-190 * (sheet - (if (selected != null) 1f else 0f)) - 23 * sheetV) * dt; sheet += sheetV * dt
        }
    }
}

/** 账本卡包（记账 app 例子）：往下拉卡片会像扇子一样弹开；点一张卡它升到顶上，底部滑出「最近账单」 */
@Composable
fun LedgerWallet(modifier: Modifier = Modifier, autoplay: Boolean = true) {
    val view = LocalView.current
    val density = LocalDensity.current
    val m = remember { LedgerModel(autoplay) { view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY) } }
    var frame by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { while (true) withFrameNanos { t -> m.step(t / 1e9); frame = t } }

    Box(
        modifier.fillMaxSize().clipToBounds()
            .background(Brush.verticalGradient(listOf(Color(0xFFECECF0), Color(0xFFE2E3E8))))
            .onSizeChanged { with(density) { m.layout(it.width.toDp().value, it.height.toDp().value) } }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val sx = down.position.x.toDp().value; val sy = down.position.y.toDp().value
                    var tx = 0f; var ty = 0f
                    m.touch(System.nanoTime() / 1e9)
                    while (true) {
                        val ch = awaitPointerEvent().changes.first()
                        if (!ch.pressed) break
                        tx = (ch.position.x - down.position.x).toDp().value; ty = (ch.position.y - down.position.y).toDp().value
                        if (hypot(tx, ty) > 9) m.drag(ty, System.nanoTime() / 1e9) else m.touch(System.nanoTime() / 1e9)
                        ch.consume()
                    }
                    m.end(sx, sy, tx, ty, System.nanoTime() / 1e9)
                }
            }
    ) {
        if (frame < 0 || m.w <= 0f) return@Box   // 读一次 frame，让画面每帧刷新
        val pc = m.sheet.coerceIn(0f, 1f)
        // 卡堆下面一层很淡的彩色光
        Box(Modifier.fillMaxSize().alpha(1 - pc).background(Brush.radialGradient(listOf(LedgerSkins[0].c0.copy(alpha = 0.22f), Color.Transparent),
            center = Offset(m.w * 0.2f * density.density, m.h * 0.86f * density.density), radius = m.w * 0.45f * density.density)))
        Box(Modifier.fillMaxSize().alpha(1 - pc).background(Brush.radialGradient(listOf(LedgerSkins[1].c1.copy(alpha = 0.22f), Color.Transparent),
            center = Offset(m.w * 0.8f * density.density, m.h * 0.86f * density.density), radius = m.w * 0.45f * density.density)))
        // 账单面板
        LedgerSheet(LedgerSkins[m.lastSelected].tint, pc,
            Modifier.width(m.w.dp).height(maxOf(100f, m.h - m.sheetTop + 60).dp).offset(y = (m.sheetTop + (1 - m.sheet) * (m.h - m.sheetTop + 40)).dp))
        // 卡片
        for (i in 0 until m.n) {
            val tilt = (-m.vs[i] * 0.011f).coerceIn(-16f, 16f)   // 移动越快，绕横轴倾斜越多
            LedgerCardView(LedgerSkins[i], tilt, Modifier.offset(x = 16.dp, y = m.ys[i].dp).width(m.cardW.dp).height(m.cardH.dp)
                .graphicsLayer { scaleX = m.sc[i]; scaleY = m.sc[i]; rotationX = -tilt; cameraDistance = 14f * density.density }
                .shadow(9.dp, RoundedCornerShape(20.dp)))
        }
        // 顶栏
        Box(Modifier.offset(x = 16.dp, y = (m.top + 4 + m.pull.coerceIn(-20f, 400f) * 0.12f * (1 - pc)).dp).width((m.w - 32).dp).height(40.dp)) {
            Row(Modifier.fillMaxSize().alpha((1 - pc * 1.6f).coerceIn(0f, 1f)).offset(y = (-10 * pc).dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("账本", Modifier.weight(1f), fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Ink)
                LedgerPill { Icon(Icons.Rounded.Add, null, Modifier.size(18.dp), tint = Ink) }
                LedgerPill { Icon(Icons.Rounded.Search, null, Modifier.size(18.dp), tint = Ink) }
                LedgerPill { Icon(Icons.Rounded.MoreVert, null, Modifier.size(18.dp), tint = Ink) }
            }
            Row(Modifier.fillMaxSize().alpha((pc * 1.6f - 0.6f).coerceIn(0f, 1f)).graphicsLayer { scaleX = 0.8f + 0.2f * pc; scaleY = scaleX },
                verticalAlignment = Alignment.CenterVertically) {
                LedgerPill { Icon(Icons.Rounded.Close, null, Modifier.size(18.dp), tint = Ink) }
                Spacer(Modifier.weight(1f))
                LedgerPill {
                    Canvas(Modifier.size(16.dp)) {   // 统计图标：三根柱子
                        listOf(0.5f to 0.25f, 0.85f to 0.5f, 0.6f to 0.75f).forEach { (hh, x) ->
                            drawLine(Ink, Offset(size.width * x, size.height * 0.9f), Offset(size.width * x, size.height * (0.9f - hh * 0.8f)), 2.2.dp.toPx(), StrokeCap.Round)
                        }
                    }
                }
            }
        }
        // 演示时的「手指」
        Box(Modifier.offset(x = (m.dotX - 19).dp, y = (m.dotY - 19).dp).size(38.dp).graphicsLayer { scaleX = m.dotS; scaleY = m.dotS; alpha = m.dotA }
            .background(Color.White.copy(alpha = 0.55f), CircleShape).border(1.5.dp, Color.Black.copy(alpha = 0.28f), CircleShape))
    }
}

@Composable
private fun LedgerPill(content: @Composable () -> Unit) {
    Box(Modifier.size(36.dp).shadow(3.dp, CircleShape).background(Color.White, CircleShape), contentAlignment = Alignment.Center) { content() }
}

@Composable
private fun LedgerCardView(skin: LedgerSkin, tilt: Float, modifier: Modifier) {
    Box(modifier.clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(skin.c0, skin.c1)))
        .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.05f))), RoundedCornerShape(20.dp))) {
        Canvas(Modifier.fillMaxSize()) {   // 两个装饰圆 + 跟着倾斜移动的反光
            val d = minOf(size.width, size.height); val r1 = d * 1.55f
            val c1 = Offset(size.width * 0.72f, size.height * 0.30f + r1 / 2)
            drawCircle(Brush.linearGradient(listOf(skin.orb.copy(alpha = 0.42f), skin.orb.copy(alpha = 0.04f)),
                start = Offset(c1.x + r1 / 2, c1.y - r1 / 2), end = Offset(c1.x - r1 / 2, c1.y + r1 / 3)), r1 / 2, c1)
            drawCircle(skin.orb.copy(alpha = 0.10f), d * 0.45f, Offset(size.width * 0.08f, size.height * 1.05f))
            drawRect(Brush.verticalGradient(0f to Color.White.copy(alpha = 0f), 0.5f to Color.White.copy(alpha = 0.22f), 1f to Color.White.copy(alpha = 0f),
                startY = size.height * (0.1f - tilt / 28), endY = size.height * (0.7f - tilt / 28)), alpha = abs(tilt) / 16 * 0.9f + 0.08f)
        }
        Column(Modifier.fillMaxSize().padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 18.dp)) {
            Row(Modifier.height(30.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(skin.kind, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp, fontFamily = FontFamily.Monospace)
                Spacer(Modifier.weight(1f))
                LedgerGlyph(skin.glyph, Modifier.size(30.dp))
            }
            Spacer(Modifier.weight(1f))
            Text(skin.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(skin.amount, Modifier.padding(top = 4.dp).alpha(0.85f), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
private fun LedgerGlyph(kind: Int, modifier: Modifier) {
    Canvas(modifier) {
        val d = minOf(size.width, size.height)
        fun pt(x: Float, y: Float) = Offset(x * d, y * d)
        when (kind) {
            0 -> { drawCircle(Color.White, d * 0.38f, style = Stroke(d * 0.11f)); drawCircle(Color.White, d * 0.12f) }
            1 -> drawPath(Path().apply { moveTo(d * 0.5f, d * 0.1f); lineTo(d * 0.92f, d * 0.86f); lineTo(d * 0.08f, d * 0.86f); close() },
                Color.White, style = Stroke(d * 0.11f, join = androidx.compose.ui.graphics.StrokeJoin.Round))
            2 -> drawPath(Path().apply {
                fillType = PathFillType.EvenOdd
                moveTo(d * 0.5f, d * 0.06f); lineTo(d * 0.94f, d * 0.5f); lineTo(d * 0.5f, d * 0.94f); lineTo(d * 0.06f, d * 0.5f); close()
                moveTo(d * 0.5f, d * 0.3f); lineTo(d * 0.3f, d * 0.5f); lineTo(d * 0.5f, d * 0.7f); lineTo(d * 0.7f, d * 0.5f); close()
            }, Color.White, style = Fill)
            3 -> for (i in 0 until 4) {
                val hh = d * (0.35f + 0.18f * i)
                drawRoundRect(Color.White, pt(0.08f + 0.23f * i, 0f).copy(y = d * 0.92f - hh), Size(d * 0.15f, hh), androidx.compose.ui.geometry.CornerRadius(d * 0.075f))
            }
            else -> for (i in 0..1) for (j in 0..1) drawCircle(Color.White, d * (if (i == j) 0.18f else 0.12f), pt(0.27f + 0.46f * i, 0.27f + 0.46f * j))
        }
    }
}

@Composable
private fun LedgerSheet(tint: Color, progress: Float, modifier: Modifier) {
    Column(modifier.shadow(14.dp, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(Color.White, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
        .padding(horizontal = 20.dp)) {
        Box(Modifier.padding(top = 8.dp).size(38.dp, 5.dp).align(Alignment.CenterHorizontally).background(Color.Black.copy(alpha = 0.14f), CircleShape))
        Text("最近账单", Modifier.padding(top = 14.dp, bottom = 8.dp), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
        LedgerBills.forEachIndexed { i, r ->
            val a = (progress * 1.9f - i * 0.12f).coerceIn(0f, 1f)   // 一行一行依次浮上来
            Row(Modifier.fillMaxWidth().height(58.dp).alpha(a).offset(y = ((1 - a) * 18).dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(40.dp).background(tint.copy(alpha = 0.14f), RoundedCornerShape(11.dp)), contentAlignment = Alignment.Center) {
                    Text(r[0], color = tint, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(r[1], fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink, maxLines = 1)
                    Text(r[2], fontSize = 12.sp, color = Color.Black.copy(alpha = 0.4f))
                }
                Text(r[3], fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace,
                    color = if (r[3].startsWith("+")) Color(0xFF1A9E73) else Ink)
            }
        }
    }
}
