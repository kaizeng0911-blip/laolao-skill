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

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotateRad
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh

private const val DECK_N = 24

/** 扑克牌弧形扇面抽牌：一排卡背摆在大弧上，正中那张抬起来；拖动转扇面，点一张牌就选它 */
@Composable
fun FanDeckPicker(modifier: Modifier = Modifier, autoplay: Boolean = true) {
    val view = LocalView.current
    val measurer = rememberTextMeasurer()
    val deck = remember { FanDeck(autoplay) { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) } }
    var frame by remember { mutableLongStateOf(0L) }
    var cards by remember { mutableStateOf<List<ImageBitmap>>(emptyList()) }

    LaunchedEffect(Unit) { while (true) withFrameNanos { t -> deck.tick(t / 1e9); frame = t } }

    Canvas(
        modifier.fillMaxSize()
            .onSizeChanged { sz ->
                if (sz.width > 0 && deck.configure(sz.width.toFloat(), sz.height.toFloat()))
                    cards = (0 until DECK_N).map { FanCardArt.make(it * 7 + 3, deck.cardW, deck.cardH, deck.pad) }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val tracker = VelocityTracker().apply { addPosition(down.uptimeMillis, down.position) }
                    var total = Offset.Zero
                    var ended = false
                    deck.dragStart()
                    try {
                        while (true) {
                            val ch = awaitPointerEvent().changes.first()
                            if (!ch.pressed) break
                            total += ch.positionChange()
                            tracker.addPosition(ch.uptimeMillis, ch.position)
                            deck.dragMove(total.x, tracker.calculateVelocity().x)
                            ch.consume()
                        }
                        // 点别的牌会把它翻到正中；点正中那张它跳一下
                        deck.dragEnd(total, down.position + total, tracker.calculateVelocity().x); ended = true
                    } finally {
                        if (!ended) deck.dragCancel()   // 手势被打断时也收尾，牌不会卡在半路
                    }
                }
            }
    ) {
        if (frame < 0) return@Canvas   // 读一次 frame，让画布每帧刷新
        deck.paint(this, cards, measurer)
    }
}

private fun smoothstep(a: Double, b: Double, x: Double): Double { val t = ((x - a) / (b - a)).coerceIn(0.0, 1.0); return t * t * (3 - 2 * t) }
private fun smoother(u: Double): Double { val t = u.coerceIn(0.0, 1.0); return t * t * t * (t * (6 * t - 15) + 10) }
private fun bump(d: Double) = 1 - smoothstep(0.18, 1.0, d)
private fun rubber(x: Double) = 1.6 * (1 - 1 / (x * 0.55 / 1.6 + 1))

private class FanDeck(val autoplay: Boolean, val onSelect: () -> Unit) {
    var cardW = 0f; var cardH = 0f; var pad = 0f
    private var w = 0f; private var h = 0f; private var r = 0f; private var cx = 0f; private var cy = 0f; private var spacing = 46f
    private var pos = 6.0; private var vel = 0.0; private var target = 6.0; private var dragFrom = 6.0
    private var userMode = !autoplay; private var dragging = false
    private val lift = DoubleArray(DECK_N) { bump(abs(it - 6.0)) }; private val liftV = DoubleArray(DECK_N)
    private var now = 0.0; private var lastTime = -1.0; private var autoStart = 0.0; private var lastTouch = -100.0
    private var selected = 6; private var previous = 6; private var changedAt = -10.0; private var dir = 1f

    // 自动节奏：(开始秒, 时长, 从第几张, 到第几张)，6 → 13 → 8 → 7 → 6，5.5 秒一轮
    private val keys = listOf(doubleArrayOf(0.30, 1.20, 6.0, 13.0), doubleArrayOf(2.15, 0.95, 13.0, 8.0),
        doubleArrayOf(3.50, 0.50, 8.0, 7.0), doubleArrayOf(4.45, 0.50, 7.0, 6.0))

    private fun autoTarget(t: Double): Double {
        val tt = ((t % 5.5) + 5.5) % 5.5; var p = 6.0
        for (k in keys) if (tt >= k[0]) p = k[2] + (k[3] - k[2]) * smoother((tt - k[0]) / k[1])
        return p
    }

    /** 卡宽 = min(宽, 高×0.62)×0.32；返回 true 表示卡宽变了，要重画卡背 */
    fun configure(width: Float, height: Float): Boolean {
        w = width; h = height
        val newW = Math.round(minOf(w, h * 0.62f) * 0.32f).toFloat()
        r = (newW / 0.32f) * 1.25f; cx = w / 2; cy = h * 0.64f + r; spacing = r * 0.100f
        if (newW == cardW) return false
        cardW = newW; cardH = Math.round(newW * 1.25f).toFloat(); pad = Math.round(newW * 0.11f).toFloat()
        return true
    }

    fun tick(t: Double) {
        now = t
        if (lastTime < 0) { lastTime = t; autoStart = t; return }
        val dt = minOf(0.05, maxOf(0.0, t - lastTime)); lastTime = t
        if (dt <= 0) return
        // 停手 2.4 秒、牌也停稳了，才回到自动；自动节奏沿着原来的时钟继续
        if (autoplay && userMode && !dragging && t - lastTouch > 2.4 && abs(pos - target) < 0.004 && abs(vel) < 0.02) userMode = false
        if (!userMode) target = autoTarget(t - autoStart)
        if (!dragging) {
            val k = if (userMode) 150.0 else 210.0; val c = if (userMode) 19.0 else 22.5; val s = dt / 4
            repeat(4) { vel += (-k * (pos - target) - c * vel) * s; pos += vel * s }
        }
        val calm = 1 - 0.28 * smoothstep(2.0, 12.0, abs(vel)); val s = dt / 3   // 滑得快时抬牌压低一点
        for (i in 0 until DECK_N) {
            val tg = bump(abs(i - pos)) * calm
            if (abs(tg - lift[i]) < 1e-5 && abs(liftV[i]) < 1e-5) { lift[i] = tg; liftV[i] = 0.0; continue }
            repeat(3) { liftV[i] += (-320 * (lift[i] - tg) - 19 * liftV[i]) * s; lift[i] += liftV[i] * s }
        }
        val sel = Math.round(pos).toInt().coerceIn(0, DECK_N - 1)
        if (sel != selected) {
            dir = if (sel > selected) 1f else -1f; previous = selected; selected = sel; changedAt = t
            if (userMode) onSelect()
        }
    }

    private class Placed(val i: Int, val x: Float, val y: Float, val ang: Float, val s: Float)

    // 从外往里叠：每张压住外侧的邻居，中间那张在最上面
    private fun placed(): List<Placed> = (0 until DECK_N).mapNotNull { i ->
        val d = i - pos; val ang = (d + tanh(2.5 * d)) * 0.100   // 两翼张开，中间留出 V 形缺口
        if (abs(ang) > 0.80) null else {
            val rr = r + cardH * 0.47f * lift[i].toFloat()
            Placed(i, cx + rr * sin(ang).toFloat(), cy - rr * cos(ang).toFloat(), ang.toFloat(), 1f + 0.03f * maxOf(0.0, lift[i]).toFloat())
        }
    }.sortedByDescending { abs(it.i - pos) }

    fun paint(scope: DrawScope, cards: List<ImageBitmap>, measurer: TextMeasurer) = with(scope) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF5A3ECF), Color(0xFF4F33BF), Color(0xFF4229A9))))
        val gc = Offset(w / 2, h * 0.56f); val gr = w * 0.75f
        drawCircle(Brush.radialGradient(listOf(Color(0x38B49BFF), Color.Transparent), center = gc, radius = gr), radius = gr, center = gc)
        if (cards.size == DECK_N) for (p in placed()) {
            translate(p.x, p.y) {
                rotateRad(p.ang, pivot = Offset.Zero) {
                    scale(p.s, pivot = Offset.Zero) {
                        drawImage(cards[p.i], dstOffset = IntOffset((-cardW / 2 - pad).toInt(), (-cardH / 2 - pad).toInt()),
                            dstSize = IntSize((cardW + pad * 2).toInt(), (cardH + pad * 2).toInt()))
                    }
                }
            }
        }
        // 「已选：第 N 张」：只有数字滚动，往大翻从下往上、往小翻从上往下，0.26 秒三次缓出
        val style = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
        val pre = measurer.measure("已选：第 ", style); val suf = measurer.measure(" 张", style)
        val cur = measurer.measure("${selected + 1}", style); val old = measurer.measure("${previous + 1}", style)
        val u = ((now - changedAt) / 0.26).coerceIn(0.0, 1.0); val e = (1 - (1 - u).pow(3)).toFloat()
        val nw = if (u < 1) old.size.width + (cur.size.width - old.size.width) * e else cur.size.width.toFloat()
        val x0 = (w - pre.size.width - nw - suf.size.width) / 2; val y = h * 0.135f - pre.size.height / 2
        val nx = x0 + pre.size.width; val nine = 9.dp.toPx()
        drawText(pre, topLeft = Offset(x0, y))
        if (u < 1) drawText(old, topLeft = Offset(nx, y - dir * nine * e), alpha = 1 - e)
        drawText(cur, topLeft = Offset(nx, y + dir * nine * (1 - e)), alpha = e)
        drawText(suf, topLeft = Offset(nx + nw, y))
    }

    private fun hit(p: Offset): Int? {
        for (c in placed().asReversed()) {
            val dx = p.x - c.x; val dy = p.y - c.y; val ca = cos(-c.ang); val sa = sin(-c.ang)
            if (abs((dx * ca - dy * sa) / c.s) <= cardW / 2 && abs((dx * sa + dy * ca) / c.s) <= cardH / 2) return c.i
        }
        return null
    }

    fun dragStart() { dragging = true; userMode = true; dragFrom = pos; lastTouch = now }

    fun dragMove(tx: Float, vx: Float) {
        lastTouch = now
        val raw = dragFrom - tx / spacing; val hi = (DECK_N - 1).toDouble()
        pos = if (raw < 0) -rubber(-raw) else if (raw > hi) hi + rubber(raw - hi) else raw
        vel = (-vx / spacing).toDouble().coerceIn(-40.0, 40.0)   // 拖动中也记下速度，拖得快时抬牌会压低
    }

    fun dragCancel() {
        if (!dragging) return
        dragging = false; lastTouch = now; vel = 0.0
        target = Math.round(pos).toDouble().coerceIn(0.0, (DECK_N - 1).toDouble())
    }

    fun dragEnd(total: Offset, at: Offset, vx: Float) {
        dragging = false; lastTouch = now
        val hi = (DECK_N - 1).toDouble()
        if (abs(total.x) < 8 && abs(total.y) < 8) {   // 位移不到 8 像素算点按
            val i = hit(at)
            when {
                i != null && i == Math.round(pos).toInt() -> liftV[i] += 5.5   // 点选中的牌：轻轻一跳
                i != null -> target = i.toDouble()
                else -> target = Math.round(pos).toDouble().coerceIn(0.0, hi)
            }
            vel = 0.0; return
        }
        vel = (-vx / spacing).toDouble().coerceIn(-40.0, 40.0)
        // 安卓没有系统给的预测落点，按速度 × 0.25 秒估算
        target = Math.round(pos - (vx * 0.25f) / spacing * 0.75).toDouble().coerceIn(0.0, hi)
    }
}

/** 卡背：白边 + 奶油底，随机撒一些界面小元素；连阴影一起提前画成位图，每帧只贴图 */
private object FanCardArt {
    private val DEEP = 0xFF3B1F9C.toInt(); private val VIO = 0xFF7350E6.toInt(); private val PINK = 0xFFEC4899.toInt()
    private val FUCH = 0xFFD946EF.toInt(); private val LILAC = 0xFFD8CCF7.toInt(); private val CREAM = 0xFFF8F1E6.toInt()
    private const val WHITE = -1

    // 和 iOS、网页、小程序同一套随机数，四端图案一样
    private class Rand(seed: Int) {
        private var s = seed * -1640531535 + 88172645
        fun next(): Double { s = s * 1664525 + 1013904223; return (s ushr 8) / 16777216.0 }
        fun range(a: Double, b: Double) = a + (b - a) * next()
        fun int(n: Int) = minOf(n - 1, (next() * n).toInt())
    }

    private fun circle(c: android.graphics.Canvas, p: Paint, x: Float, y: Float, r: Float) = c.drawCircle(x, y, r, p)
    private fun pill(c: android.graphics.Canvas, p: Paint, x: Float, y: Float, w: Float, h: Float, r: Float) = c.drawRoundRect(x, y, x + w, y + h, r, r, p)

    private fun heart(s: Float) = android.graphics.Path().apply {
        moveTo(0f, 0.38f * s)
        cubicTo(-0.06f * s, 0.32f * s, -0.5f * s, 0.08f * s, -0.5f * s, -0.14f * s)
        cubicTo(-0.5f * s, -0.34f * s, -0.36f * s, -0.46f * s, -0.22f * s, -0.46f * s)
        cubicTo(-0.11f * s, -0.46f * s, -0.03f * s, -0.4f * s, 0f, -0.31f * s)
        cubicTo(0.03f * s, -0.4f * s, 0.11f * s, -0.46f * s, 0.22f * s, -0.46f * s)
        cubicTo(0.36f * s, -0.46f * s, 0.5f * s, -0.34f * s, 0.5f * s, -0.14f * s)
        cubicTo(0.5f * s, 0.08f * s, 0.06f * s, 0.32f * s, 0f, 0.38f * s)
        close()
    }

    private fun sparkle(s: Float) = android.graphics.Path().apply {
        val h = s / 2
        moveTo(0f, -h); quadTo(0f, 0f, h, 0f); quadTo(0f, 0f, 0f, h); quadTo(0f, 0f, -h, 0f); quadTo(0f, 0f, 0f, -h); close()
    }

    private fun motif(c: android.graphics.Canvas, p: Paint, kind: Double, pick: Int, s: Float) {
        p.style = Paint.Style.FILL
        when {
            kind < 0.26 -> {                              // 小 app 图标
                val t = s * 0.92f
                p.color = if (pick == 1) VIO else DEEP; pill(c, p, -t / 2, -t / 2, t, t, t * 0.24f)
                p.color = WHITE
                when (pick) {
                    0 -> c.drawPath(heart(t * 0.5f), p)
                    1 -> c.drawPath(sparkle(t * 0.56f), p)
                    2 -> circle(c, p, 0f, 0f, t * 0.16f)
                    else -> { pill(c, p, -t * 0.22f, -t * 0.05f, t * 0.44f, t * 0.1f, t * 0.05f); pill(c, p, -t * 0.05f, -t * 0.22f, t * 0.1f, t * 0.44f, t * 0.05f) }
                }
            }
            kind < 0.44 -> { p.color = if (pick == 0) FUCH else PINK; c.drawPath(heart(s * 0.8f), p) }   // 爱心
            kind < 0.58 -> {                              // 开关：开是紫底圆点在右，关是浅紫圆点在左
                val on = pick < 2; val w = s * 0.92f; val h = w * 0.54f
                p.color = if (on) VIO else LILAC; pill(c, p, -w / 2, -h / 2, w, h, h / 2)
                p.color = WHITE; circle(c, p, (if (on) 1 else -1) * (w / 2 - h / 2), 0f, h * 0.36f)
            }
            kind < 0.70 -> { p.color = if (pick < 2) VIO else PINK; c.drawPath(sparkle(s * 0.7f), p) }  // 四角星
            kind < 0.80 -> listOf(DEEP, VIO, PINK).forEachIndexed { k, col -> p.color = col; circle(c, p, (k - 1) * s * 0.3f, 0f, s * 0.1f) }  // 加载点
            kind < 0.90 -> {                              // 单选按钮
                p.style = Paint.Style.STROKE; p.strokeWidth = s * 0.09f; p.color = DEEP; circle(c, p, 0f, 0f, s * 0.3f)
                p.style = Paint.Style.FILL; p.color = PINK; circle(c, p, 0f, 0f, s * 0.14f)
            }
            else -> {                                     // 小按钮
                p.color = PINK; pill(c, p, -s * 0.45f, -s * 0.18f, s * 0.9f, s * 0.36f, s * 0.18f)
                p.color = WHITE; pill(c, p, -s * 0.21f, -s * 0.035f, s * 0.42f, s * 0.07f, s * 0.035f)
            }
        }
    }

    fun make(seed: Int, w: Float, h: Float, pad: Float): ImageBitmap {
        val bmp = Bitmap.createBitmap(ceil(w + pad * 2).toInt(), ceil(h + pad * 2).toInt(), Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp); c.translate(pad, pad)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val r = w * 0.09f; val b = w * 0.034f; val ir = r - b * 0.55f; val iw = w - 2 * b; val ih = h - 2 * b
        p.color = WHITE
        p.setShadowLayer(pad * 0.47f, 0f, pad * 0.2f, 0x57180A46)       // 大范围的柔和投影
        c.drawRoundRect(0f, 0f, w, h, r, r, p)
        p.setShadowLayer(w * 0.008f, 0f, 0f, 0x59180A46)                // 贴着边的一圈细影
        c.drawRoundRect(0f, 0f, w, h, r, r, p)
        p.clearShadowLayer()
        p.color = CREAM; c.drawRoundRect(b, b, b + iw, b + ih, ir, ir, p)
        c.save()
        c.clipPath(android.graphics.Path().apply { addRoundRect(RectF(b, b, b + iw, b + ih), ir, ir, android.graphics.Path.Direction.CW) })
        val rnd = Rand(seed); val cell = iw / 5; val rows = ceil(ih / cell).toInt() + 1
        for (row in -1 until rows) for (col in -1..5) {
            val st = if (row and 1 == 0) 0f else 0.5f
            val jx = rnd.range(-0.2, 0.2).toFloat(); val jy = rnd.range(-0.2, 0.2).toFloat()
            val x = b + (col + 0.5f + st + jx) * cell; val y = b + (row + 0.5f + jy) * cell
            val kind = rnd.next(); val rot = rnd.range(-0.6, 0.6); val sz = cell * rnd.range(0.66, 0.84).toFloat(); val pick = rnd.int(4)
            c.save(); c.translate(x, y); c.rotate(Math.toDegrees(rot).toFloat())
            motif(c, p, kind, pick, sz)
            c.restore()
            if (rnd.next() < 0.7) {                       // 图案之间的小圆点
                val side = if (rnd.next() < 0.5) -1f else 1f
                val ox = rnd.range(0.38, 0.6).toFloat(); val oy = rnd.range(0.38, 0.55).toFloat(); val fr = rnd.range(0.035, 0.065).toFloat()
                p.style = Paint.Style.FILL; p.color = if (rnd.next() < 0.5) DEEP else PINK
                circle(c, p, x + side * ox * cell, y + oy * cell, fr * cell)
            }
        }
        c.restore()
        p.style = Paint.Style.STROKE; p.strokeWidth = w * 0.0045f; p.color = 0x1A3B1F9C
        c.drawRoundRect(b, b, b + iw, b + ih, ir, ir, p)
        return bmp.asImageBitmap()
    }
}
