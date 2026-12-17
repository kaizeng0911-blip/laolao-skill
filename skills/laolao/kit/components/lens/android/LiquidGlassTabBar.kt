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
import android.graphics.BitmapShader
import android.graphics.Canvas as ACanvas
import android.graphics.LinearGradient
import android.graphics.Paint as APaint
import android.graphics.Path as APath
import android.graphics.RectF
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// 液态玻璃底栏：整块画面是一个 AGSL 着色器（安卓 13 / API 33 起），和 iOS 版同一套折射、色散、放大；
// 更早的系统退成普通的半透明底栏。弹簧、时序照搬参考实现，文字换成中文
private const val LN_LOOP = 5.5
private val LnTabTitles = listOf("首页", "收件箱", "通知", "应用")
private val LnTileNames = listOf("剪辑", "裁剪", "增强", "文字", "音频", "变速", "复制", "撤销", "分享", "保存", "删除")
private fun lnC01(v: Double) = v.coerceIn(0.0, 1.0)
private fun lnSmooth(v: Double): Double { val t = lnC01(v); return t * t * (3 - 2 * t) }
private fun lnHex(h: Int, a: Double = 1.0) = android.graphics.Color.argb((a * 255).roundToInt(), (h shr 16) and 255, (h shr 8) and 255, h and 255)

private class LnLayout(val W: Double, val H: Double) {
    val s = min(W / 393, H / 852); val bh = 54 * s; val m = 15 * s; val plusR = bh / 2
    val plusX = W - m - bh / 2; val plusY = H - m - bh / 2
    val barX = m; val barW = plusX - plusR - 9 * s - m; val barY = H - m - bh
    val tabPad = 5 * s; val tabW = (barW - 2 * tabPad) / 4; val rowH = 56 * s; val panelTopPad = 14 * s; val panelH = panelTopPad + rowH * 3 + 2 * s
    val pfY = barY + bh - panelH; val pageK = W / 324   // 内容页按 324 宽设计，铺满屏宽
    fun tabX(i: Double) = barX + tabPad + tabW * (i + 0.5)
    fun tabIndex(x: Double) = (x - barX - tabPad) / tabW - 0.5
    fun tile(i: Int): Pair<Double, Double> { val padX = 7 * s; val colW = (barW - 2 * padX) / 4; return Pair(barX + padX + colW * (i % 4 + 0.5), pfY + panelTopPad + rowH * (i / 4) + 17 * s) }
}

// —— 引擎：弹簧（刚度 k、阻尼 c，按 1/240 秒细分）+ 自动脚本 + 触摸 ——
private class LnSpring(var x: Double, var k: Double, var c: Double) { var v = 0.0; var target = x }
private class LnEngine(val haptic: (String) -> Unit) {
    val sel = LnSpring(0.0, 230.0, 22.0); val lift = LnSpring(0.0, 340.0, 27.0); val open = LnSpring(0.0, 150.0, 15.0); val plusPress = LnSpring(0.0, 520.0, 30.0)
    val titleT = LnSpring(1.0, 130.0, 23.0); val tilePress = List(11) { LnSpring(0.0, 420.0, 30.0) }
    var selected = 0; var titleFrom = 0; var titleTo = 0; var isOpen = false; var clock = 0.0
    private var auto = true; private var cycle = 0.0; private var nextEvent = 0; private var autoDragging = false; private var last = -1.0
    private var touching = false; private var mode = -1; private var lastUser = -1000.0   // mode：-1 无，100 底栏，101 加号，102 外面，0..10 工具
    private val events = listOf(0.30 to 1, 1.66 to 2, 2.12 to 3, 2.30 to 4, 2.70 to 5, 2.88 to 4, 3.16 to 6, 3.28 to 7, 4.42 to 6, 4.54 to 8)
    private fun dragPos(p: Double) = if (p < 1.12) 3 * lnSmooth((p - 0.46) / 0.58) else 3 - lnSmooth((p - 1.16) / 0.36)
    fun select(i: Int) { selected = i; sel.target = i.toDouble(); if (titleTo != i) { titleFrom = titleTo; titleTo = i; titleT.x = 0.0; titleT.v = 0.0; titleT.target = 1.0 } }
    fun setOpen(o: Boolean) { isOpen = o; open.target = if (o) 1.0 else 0.0; open.c = if (o) 14.5 else 19.0 }
    private fun fire(code: Int) {
        when (code) {
            1 -> { autoDragging = true; lift.target = 1.0; sel.k = 420.0; sel.c = 30.0 }          // 手指按在「首页」→ 放大镜抬起
            2 -> { autoDragging = false; lift.target = 0.0; sel.k = 230.0; sel.c = 22.0; select(2) }   // 在「通知」松手
            3 -> { lift.target = 0.6; select(3) }
            4 -> { lift.target = 0.0 }
            5 -> { lift.target = 0.6; select(0) }
            6 -> { plusPress.target = 1.0 }
            7 -> { plusPress.target = 0.0; setOpen(true) }
            else -> { plusPress.target = 0.0; setOpen(false) }
        }
    }
    fun update(now: Double) {
        if (last < 0) { last = now; return }
        var dt = now - last; last = now; if (dt <= 0) return; dt = min(dt, 0.1); clock += dt
        if (!auto && !touching && now - lastUser > 3.5) {   // 闲置 3.5 秒后接着演示
            auto = true; cycle = -0.9; nextEvent = 0; autoDragging = false; lift.target = 0.0; plusPress.target = 0.0; sel.k = 230.0; sel.c = 22.0; select(0); setOpen(false)
        }
        if (auto) {
            cycle += dt
            if (cycle >= LN_LOOP) { while (nextEvent < events.size) fire(events[nextEvent++].second); cycle -= LN_LOOP; nextEvent = 0 }
            while (nextEvent < events.size && events[nextEvent].first <= cycle) fire(events[nextEvent++].second)
            if (autoDragging) sel.target = dragPos(cycle)
        }
        val n = max(1, ceil(dt * 240).toInt()); val h = dt / n; val all = listOf(sel, lift, open, plusPress, titleT) + tilePress
        repeat(n) { for (s in all) { val a = -s.k * (s.x - s.target) - s.c * s.v; s.v += a * h; s.x += s.v * h } }
    }
    private fun stopAuto() { if (auto) { auto = false; autoDragging = false; lift.target = 0.0; plusPress.target = 0.0; sel.k = 230.0; sel.c = 22.0; sel.target = selected.toDouble() } }
    fun down(x: Double, y: Double, L: LnLayout) {
        stopAuto(); touching = true
        if (hypot(x - L.plusX, y - L.plusY) < L.plusR + 10 * L.s) { mode = 101; plusPress.target = 1.0; return }
        if (isOpen) {
            if (x >= L.barX && x <= L.barX + L.barW && y >= L.pfY && y <= L.pfY + L.panelH) {
                var best = -1; var bd = 30 * L.s
                for (i in 0 until 11) { val (cx, cy) = L.tile(i); val d = hypot(x - cx, y - (cy + 6 * L.s)); if (d < bd) { bd = d; best = i } }
                mode = best; if (best >= 0) tilePress[best].target = 1.0
            } else mode = 102
            return
        }
        if (x > L.barX - 8 * L.s && x < L.barX + L.barW + 8 * L.s && y > L.barY - 12 * L.s && y < L.barY + L.bh + 12 * L.s) {
            mode = 100; lift.target = 1.0; sel.k = 420.0; sel.c = 30.0; sel.target = L.tabIndex(x).coerceIn(0.0, 3.0); haptic("lift")
        } else mode = -1
    }
    fun move(x: Double, L: LnLayout) { if (mode == 100) sel.target = L.tabIndex(x).coerceIn(-0.12, 3.12) }
    fun up(now: Double) {
        touching = false; lastUser = now
        when (mode) {
            100 -> { lift.target = 0.0; sel.k = 230.0; sel.c = 22.0; val i = sel.target.roundToInt().coerceIn(0, 3); if (i != selected) haptic("select"); select(i) }
            101 -> { plusPress.target = 0.0; setOpen(!isOpen); haptic("plus") }
            102 -> setOpen(false)
            in 0..10 -> { tilePress[mode].target = 0.0; setOpen(false); haptic("tile") }
        }
        mode = -1
    }
}

// —— 贴图：用 android.graphics 画好（和 iOS 版同样的内容页、图标、工具格）——
private val LnVivid = listOf(intArrayOf(0xFF8A3D, 0xFF2D78), intArrayOf(0x12C2A9, 0x1E5BFF), intArrayOf(0xFFD23D, 0xFF6A1A), intArrayOf(0x7B3DFF, 0x19B5FF),
    intArrayOf(0xFF4D6D, 0xA5179E), intArrayOf(0x3DDC84, 0x0A7F6B), intArrayOf(0x1B2A8A, 0x19B5FF), intArrayOf(0xFFB347, 0xFF4E62))
private class LnArt {
    val f = APaint(APaint.ANTI_ALIAS_FLAG); val l = APaint(APaint.ANTI_ALIAS_FLAG).apply { style = APaint.Style.STROKE; strokeCap = APaint.Cap.ROUND; strokeJoin = APaint.Join.ROUND }
    val t = APaint(APaint.ANTI_ALIAS_FLAG)
    fun tx(c: ACanvas, s: String, x: Float, y: Float, size: Float, bold: Boolean, color: Int, align: APaint.Align = APaint.Align.LEFT) {
        t.textSize = size; t.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT; t.color = color; t.textAlign = align; c.drawText(s, x, y - t.fontMetrics.ascent, t)
    }
    fun grad(c: ACanvas, r: RectF, cols: IntArray) { f.shader = LinearGradient(r.left, r.top, r.right, r.bottom, cols.map { lnHex(it) }.toIntArray(), null, Shader.TileMode.CLAMP); c.drawRect(r, f); f.shader = null }
    fun clipRR(c: ACanvas, r: RectF, rad: Float) { c.clipPath(APath().apply { addRoundRect(r, rad, rad, APath.Direction.CW) }) }
    fun card(c: ACanvas, r: RectF, rad: Float, cols: IntArray, motif: Int, title: String? = null, sub: String? = null) {
        c.save(); clipRR(c, r, rad); grad(c, r, cols); c.translate(r.left, r.top); val w = r.width(); val h = r.height()
        when (motif) {
            0 -> { f.color = lnHex(0xFFF3B0, 0.95); c.drawCircle(w * 0.60f + h * 0.22f, h * 0.36f, h * 0.22f, f)
                intArrayOf(0x7A1FA2, 0x4A148C, 0x2A0845).forEachIndexed { k, hc -> val p = APath(); p.moveTo(0f, h); var x = 0f
                    while (x <= w + 4) { p.lineTo(x, h * (0.56f + 0.13f * k) + sin(x * 0.034f + k * 1.9f) * h * 0.075f); x += 4 }; p.lineTo(w, h); p.close(); f.color = lnHex(hc, 0.55 + 0.15 * k); c.drawPath(p, f) } }
            1 -> { l.color = lnHex(0xFFFFFF, 0.62); l.strokeWidth = h * 0.04f; for (k in 1..7) c.drawCircle(w * 0.70f, h * 0.34f, k * h * 0.115f, l) }
            2 -> { c.save(); c.rotate(-35.5f); f.color = lnHex(0xFFFFFF, 0.30); var x = -w * 1.5f; while (x < w * 2) { c.drawRect(x, -w, x + 10, w * 2 + h, f); x += 23 }; c.restore() }
            3 -> { f.color = lnHex(0xFFFFFF, 0.85); var gy = 12f; var row = 0; while (gy < h * 0.62f) { var gx = 12f + (if (row % 2 == 0) 0 else 8); while (gx < w - 6) { c.drawCircle(gx, gy, 2.4f, f); gx += 16 }; gy += 14; row++ }
                f.color = lnHex(0xFFE680); c.drawCircle(w * 0.74f + h * 0.2f, h * 0.36f, h * 0.2f, f) }
            4 -> { f.color = lnHex(0xE8FF6A, 0.95); c.drawCircle(w * 0.06f + h * 0.26f, h * 0.32f, h * 0.26f, f); f.color = lnHex(0xFFFFFF, 0.55); c.drawCircle(w * 0.56f + h * 0.18f, h * 0.28f, h * 0.18f, f)
                f.color = lnHex(0x053B2C, 0.60); c.drawCircle(w * 0.36f + h * 0.31f, h * 0.75f, h * 0.31f, f) }
            else -> { l.color = lnHex(0xFFFFFF, 0.68); l.strokeWidth = 3.6f; for (k in 0 until 6) { val p = APath(); var x = -4f; var first = true
                while (x <= w + 4) { val y = h * (0.14f + 0.115f * k) + sin(x * 0.085f + k * 1.1f) * 6.5f; if (first) p.moveTo(x, y) else p.lineTo(x, y); first = false; x += 3 }; c.drawPath(p, l) } }
        }
        if (title != null) { if (sub != null) { tx(c, title, 13f, h - 43, 15.5f, true, -1); tx(c, sub, 13f, h - 23, 11f, false, lnHex(0xFFFFFF, 0.88)) } else tx(c, title, 13f, h - 30, 15f, true, -1) }
        c.restore()
    }
    // 一页内容（逻辑尺寸 324 × 960）
    fun page(c: ACanvas, page: Int) {
        val ink = lnHex(0x111114); val gray = lnHex(0x6B6B76)
        f.color = lnHex(0xF2F2F5); c.drawRect(0f, 0f, 324f, 960f, f)
        when (page) {
            0 -> { tx(c, "早上好", 18f, 212f, 23f, true, ink); tx(c, "今天给你挑的", 18f, 242f, 13f, false, gray)
                card(c, RectF(16f, 270f, 308f, 436f), 26f, intArrayOf(0xFFB03D, 0xFF3D77, 0x7B3DFF), 0, "海边的早晨", "12 张照片  ·  今天更新")
                card(c, RectF(16f, 448f, 156f, 576f), 24f, LnVivid[1], 1, "潮汐池"); card(c, RectF(168f, 448f, 308f, 576f), 24f, LnVivid[2], 2, "柠檬实验室")
                card(c, RectF(16f, 588f, 308f, 708f), 26f, LnVivid[6], 3, "夜骑", "环线 8.4 公里  ·  42 分钟")
                card(c, RectF(16f, 720f, 156f, 870f), 24f, LnVivid[4], 5, "花开"); card(c, RectF(168f, 720f, 308f, 870f), 24f, LnVivid[5], 4, "蕨类小径"); card(c, RectF(16f, 882f, 308f, 1002f), 26f, LnVivid[7], 2) }
            1 -> { tx(c, "收件箱", 18f, 212f, 23f, true, ink); tx(c, "6 个未读对话", 18f, 242f, 13f, false, gray)
                val names = listOf("林米拉", "工作室笔记", "朴西奥", "周末小队", "昆艾达", "印刷店", "伊藤六月", "登山俱乐部", "诺尔")
                val lines = listOf("发给你新的配色了", "第三版草稿可以看了", "周五的午饭还约吗？", "徒步的打包清单", "很喜欢上一组照片", "你的订单已发货", "落地了给我打电话", "六点日出集合", "谢谢你的反馈")
                for (i in 0 until 9) { val y = 272f + i * 82; val cols = LnVivid[(i * 3 + 1) % LnVivid.size]; val r = RectF(16f, y, 308f, y + 72)
                    c.save(); clipRR(c, r, 22f); f.color = -1; c.drawRect(r, f); f.color = lnHex(cols[0], 0.20); c.drawRect(r, f); grad(c, RectF(232f, y, 308f, y + 72), cols)
                    f.color = lnHex(0xFFFFFF, 0.35); c.drawCircle(270f, y + 36, 20f, f); c.restore()
                    c.save(); c.clipPath(APath().apply { addCircle(50f, y + 36, 22f, APath.Direction.CW) }); grad(c, RectF(28f, y + 14, 72f, y + 58), cols); c.restore()
                    tx(c, names[i].take(1), 50f, y + 24, 19f, true, -1, APaint.Align.CENTER); tx(c, names[i], 84f, y + 16, 15f, true, ink); tx(c, lines[i], 84f, y + 38, 12f, false, gray) } }
            2 -> { tx(c, "最近", 18f, 212f, 23f, true, ink); tx(c, "昨天以来的全部动态", 18f, 242f, 13f, false, gray)
                val syms = listOf("♥", "★", "⚡", "❦", "✹", "☾", "●", "✦")
                val ts = listOf("你的帖子收到新的赞", "本周精选来了", "充电完成", "浇花提醒", "连续 14 天", "准备睡觉的时间到了", "喝水目标达成", "三条新建议")
                val ss = listOf("2 分钟前", "18 分钟前", "1 小时前", "2 小时前", "今天 9:20", "今天 8:05", "昨天", "昨天")
                for (i in 0 until 8) { val y = 272f + i * 88; val r = RectF(16f, y, 308f, y + 78)
                    c.save(); clipRR(c, r, 24f); grad(c, r, LnVivid[(i * 5 + 3) % LnVivid.size]); f.color = lnHex(0xFFFFFF, 0.16); c.drawCircle(277f, y + 31, 65f, f)
                    f.color = lnHex(0xFFFFFF, 0.28); c.drawCircle(52f, y + 39, 24f, f); c.restore()
                    tx(c, syms[i], 52f, y + 27, 20f, true, -1, APaint.Align.CENTER); tx(c, ts[i], 88f, y + 18, 15f, true, -1); tx(c, ss[i], 88f, y + 41, 12f, false, lnHex(0xFFFFFF, 0.88)) } }
            else -> { tx(c, "应用库", 18f, 212f, 23f, true, ink); tx(c, "18 个工具，按常用排序", 18f, 242f, 13f, false, gray)
                val names = listOf("相机", "地图", "音乐", "图书", "画板", "游戏", "天气", "骑行", "咖啡", "浏览", "笔记", "照片", "时钟", "礼物", "旅行", "花园", "收藏", "能量")
                for (i in 0 until 18) { val x = 16f + (i % 3) * 102; val y = 272f + (i / 3) * 120; val r = RectF(x, y, x + 88, y + 88)
                    c.save(); clipRR(c, r, 24f); grad(c, r, LnVivid[(i * 3 + i / 3) % LnVivid.size]); f.color = lnHex(0xFFFFFF, 0.18); c.drawOval(RectF(x - 20, y - 40, x + 90, y + 40), f); c.restore()
                    tx(c, names[i].take(1), x + 44, y + 28, 30f, true, -1, APaint.Align.CENTER); tx(c, names[i], x + 44, y + 94, 12f, true, ink, APaint.Align.CENTER) } }
        }
    }
    // 简单的线条图标（黑色，着色器只取透明度）
    fun glyph(c: ACanvas, name: String, x: Float, y: Float, size: Float) {
        c.save(); c.translate(x, y); val k = size / 20; c.scale(k, k); l.color = android.graphics.Color.BLACK; l.strokeWidth = 1.9f; f.color = android.graphics.Color.BLACK
        fun P(vararg pts: Float, close: Boolean = false) { val p = APath(); p.moveTo(pts[0], pts[1]); var i = 2; while (i < pts.size) { p.lineTo(pts[i], pts[i + 1]); i += 2 }; if (close) p.close(); c.drawPath(p, l) }
        when (name) {
            "house" -> { P(-8f, -1f, 0f, -8f, 8f, -1f); P(-6f, -3f, -6f, 7f, 6f, 7f, 6f, -3f) }
            "tray" -> { c.drawRoundRect(RectF(-8f, -6f, 8f, 7f), 3f, 3f, l); P(-8f, 1f, -3f, 1f, -2f, 3.5f, 2f, 3.5f, 3f, 1f, 8f, 1f) }
            "bell" -> { val p = APath(); p.moveTo(-6.5f, 4f); p.quadTo(-5f, 2f, -5.5f, -2f); p.quadTo(-5f, -7.5f, 0f, -7.5f); p.quadTo(5f, -7.5f, 5.5f, -2f); p.quadTo(5f, 2f, 6.5f, 4f); p.close(); c.drawPath(p, l); P(-2f, 7f, 2f, 7f) }
            "stack" -> { P(0f, -8f, 8f, -4f, 0f, 0f, -8f, -4f, close = true); P(-8f, 0f, 0f, 4f, 8f, 0f); P(-8f, 4f, 0f, 8f, 8f, 4f) }
            "plus" -> { l.strokeWidth = 2.3f; P(-7f, 0f, 7f, 0f); P(0f, -7f, 0f, 7f) }
            "scissors" -> { c.drawCircle(-4f, 5f, 2.6f, l); c.drawCircle(4f, 5f, 2.6f, l); P(-2.5f, 3f, 5f, -7f); P(2.5f, 3f, -5f, -7f) }
            "crop" -> { P(-5f, -8f, -5f, 5f, 8f, 5f); P(-8f, -5f, 5f, -5f, 5f, 8f) }
            "wand" -> { P(-7f, 7f, 4f, -4f); P(5f, -8f, 5f, -5f); P(8f, -5f, 5f, -5f) }
            "text" -> { P(-6f, -6f, 6f, -6f); P(0f, -6f, 0f, 7f) }
            "music" -> { P(-3f, 5f, -3f, -6f, 6f, -8f, 6f, 3f); c.drawCircle(-5f, 5f, 2.2f, f); c.drawCircle(4f, 3f, 2.2f, f) }
            "hare" -> { c.drawOval(RectF(-5f, -1f, 7f, 7f), l); P(-2f, -1f, -4f, -8f); P(1f, -1f, 1f, -8f) }
            "dup" -> { c.drawRoundRect(RectF(-7f, -4f, 3f, 6f), 2f, 2f, l); c.drawRoundRect(RectF(-3f, -8f, 7f, 2f), 2f, 2f, l) }
            "undo" -> { c.drawArc(RectF(-5f, -5f, 7f, 7f), -162f, 270f, false, l); P(-8f, -5f, -5f, 0f, 0f, -3f) }
            "share" -> { P(0f, 3f, 0f, -8f); P(-3.5f, -4.5f, 0f, -8f, 3.5f, -4.5f); P(-4f, -1f, -7f, -1f, -7f, 8f, 7f, 8f, 7f, -1f, 4f, -1f) }
            "bookmark" -> P(-5f, -8f, 5f, -8f, 5f, 8f, 0f, 4f, -5f, 8f, close = true)
            else -> { P(-7f, -5f, 7f, -5f); P(-2f, -8f, 2f, -8f); P(-5f, -5f, -4f, 8f, 4f, 8f, 5f, -5f) }
        }
        c.restore()
    }
}
private val LnTabIcons = listOf("house", "tray", "bell", "stack")
private val LnTileIcons = listOf("scissors", "crop", "wand", "text", "music", "hare", "dup", "undo", "share", "bookmark", "trash")
// 在 pw × ph 像素里画逻辑尺寸 w × h 的内容
private fun lnBitmap(w: Double, h: Double, pw: Int, ph: Int, draw: (ACanvas) -> Unit): Bitmap {
    val b = Bitmap.createBitmap(max(1, pw), max(1, ph), Bitmap.Config.ARGB_8888); val c = ACanvas(b); c.scale((pw / w).toFloat(), (ph / h).toFloat()); draw(c); return b
}

private class LnTextures(L: LnLayout, density: Float) {
    private val art = LnArt()
    val pages = (0 until 4).map { i -> lnBitmap(324.0, 960.0, (L.W * density).roundToInt(), (960 * L.pageK * density).roundToInt()) { art.page(it, i) } }
    val blurs = (0 until 4).map { i -> lnBitmap(324.0, 960.0, 96, 284) { art.page(it, i) } }   // 缩得很小的版本，当作模糊取样
    val tab = lnBitmap(L.barW, L.bh, (L.barW * density).roundToInt(), (L.bh * density).roundToInt()) { c -> LnTabIcons.forEachIndexed { i, n -> art.glyph(c, n, (L.tabX(i.toDouble()) - L.barX).toFloat(), (L.bh / 2).toFloat(), (22 * L.s).toFloat()) } }
    val tile = lnBitmap(L.barW, L.panelH, (L.barW * density).roundToInt(), (L.panelH * density).roundToInt()) { c ->
        for (i in 0 until 11) {
            val (tx0, ty0) = L.tile(i); val cx = (tx0 - L.barX).toFloat(); val cy = (ty0 - L.pfY).toFloat(); val s = L.s.toFloat()
            val r = RectF(cx - 20 * s, cy - 17 * s, cx + 20 * s, cy + 17 * s)
            art.f.color = lnHex(0xFFFFFF, 0.40); c.drawRoundRect(r, 11.5f * s, 11.5f * s, art.f)
            art.f.shader = LinearGradient(0f, r.top, 0f, cy, lnHex(0xFFFFFF, 0.55), lnHex(0xFFFFFF, 0.0), Shader.TileMode.CLAMP); c.drawRoundRect(r, 11.5f * s, 11.5f * s, art.f); art.f.shader = null
            art.l.color = lnHex(0xFFFFFF, 0.85); art.l.strokeWidth = 0.8f * s; c.drawRoundRect(RectF(r.left + 0.4f * s, r.top + 0.4f * s, r.right - 0.4f * s, r.bottom - 0.4f * s), 11.1f * s, 11.1f * s, art.l)
            art.glyph(c, LnTileIcons[i], cx, cy, 17 * s); art.tx(c, LnTileNames[i], cx, cy + 20 * s, 7.6f * s, true, lnHex(0x16161C, 0.92), APaint.Align.CENTER)
        }
    }
    val plus = lnBitmap(30.0 * L.s, 30.0 * L.s, (30 * L.s * density).roundToInt(), (30 * L.s * density).roundToInt()) { c -> art.glyph(c, "plus", (15 * L.s).toFloat(), (15 * L.s).toFloat(), (22 * L.s).toFloat()) }
    val title = lnBitmap(220.0 * L.s, 120.0 * L.s, (220 * L.s * density).roundToInt(), (120 * L.s * density).roundToInt()) { c ->
        art.t.textSize = (16 * L.s).toFloat(); art.t.typeface = Typeface.DEFAULT_BOLD; art.t.color = android.graphics.Color.BLACK; art.t.textAlign = APaint.Align.CENTER
        LnTabTitles.forEachIndexed { i, t -> val fm = art.t.fontMetrics; c.drawText(t, (110 * L.s).toFloat(), ((i * 30 + 15) * L.s).toFloat() - (fm.ascent + fm.descent) / 2, art.t) }
    }
}

private const val LN_AGSL = """

uniform float4 uView;
uniform float4 uScreen;
uniform float4 uPanel;
uniform float4 uPanelP;
uniform float4 uBar;
uniform float4 uPlus;
uniform float4 uLens;
uniform float4 uLensP;
uniform float4 uFeed;
uniform float4 uTitle;
uniform float4 uPfull;
uniform float4 uTileG;
uniform float4 uMisc;
uniform float4 uTp0;
uniform float4 uTp1;
uniform float4 uTp2;
uniform float2 szPage;
uniform float2 szBlur;
uniform float2 szTab;
uniform float2 szTile;
uniform float2 szPlus;
uniform float2 szTitle;  // 各张贴图的像素尺寸
uniform shader tFa;
uniform shader tFb;
uniform shader tFaB;
uniform shader tFbB;
uniform shader tTab;
uniform shader tTile;
uniform shader tPlus;
uniform shader tTitle;
// AGSL 没有 mipmap：模糊取样改用缩小过的小图
float sdRR(float2 p, float2 c, float2 hs, float r) { r = min(r, min(hs.x, hs.y)); float2 q = abs(p - c) - hs + r; return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r; }
float aa(float d, float px) { return clamp(0.5 - d * px, 0.0, 1.0); }
float3 feedAt(float2 p, float lod) {
  float2 smin = uScreen.xy - uScreen.zw; float2 sz = float2(uScreen.z * 2.0, uFeed.w);
  float x = (p.x - smin.x) / sz.x;
  float2 ub = float2(x, (p.y - smin.y + uFeed.y) / sz.y), ua = float2(x, (p.y - smin.y + uFeed.x) / sz.y);
  // lod 0 用清晰图；要模糊时用小图的 mipmap（小图每点约 0.65 像素，所以少偏 1.6 级）
  float3 c = lod < 0.5 ? float4(tFb.eval(clamp(ub, 0.0, 1.0) * szPage)).rgb : float4(tFbB.eval(clamp(ub, 0.0, 1.0) * szBlur)).rgb;
  if (uFeed.z < 0.999) { float3 c0 = lod < 0.5 ? float4(tFa.eval(clamp(ua, 0.0, 1.0) * szPage)).rgb : float4(tFaB.eval(clamp(ua, 0.0, 1.0) * szBlur)).rgb; c = mix(c0, c, uFeed.z); }
  return c;
}
float3 feedBlur(float2 p, float r) {
  float lod = log2(max(1.0, r * uView.z * 0.9)); float k = r * 0.8;
  float3 c = feedAt(p, lod) * 0.28;
  c += feedAt(p + float2(k, k * 0.45), lod) * 0.18; c += feedAt(p + float2(-k * 0.45, k), lod) * 0.18;
  c += feedAt(p + float2(-k, -k * 0.45), lod) * 0.18; c += feedAt(p + float2(k * 0.45, -k), lod) * 0.18;
  return c;
}
float sdGlass(float2 p) { return min(sdRR(p, uPanel.xy, uPanel.zw, uPanelP.x), length(p - uPlus.xy) - uPlus.z); }
float tilePress(int idx) {
  if (idx == 0) return uTp0.x; if (idx == 1) return uTp0.y; if (idx == 2) return uTp0.z; if (idx == 3) return uTp0.w;
  if (idx == 4) return uTp1.x; if (idx == 5) return uTp1.y; if (idx == 6) return uTp1.z; if (idx == 7) return uTp1.w;
  if (idx == 8) return uTp2.x; if (idx == 9) return uTp2.y; return uTp2.z;
}
// 内容 + 会折射的玻璃板（底栏 / 抽屉 / 加号）+ 印在玻璃上的图标
float3 layer1(float2 p, bool chroma) {
  float s = uView.w, px = uView.z;
  float d = sdGlass(p);
  float3 outc = float3(0.0);
  if (d > -1.0) {
    outc = feedAt(p, 0.0);
    float ds = sdGlass(p - float2(0.0, 8.0 * s)); float sh = 1.0 - smoothstep(-8.0 * s, 24.0 * s, ds);
    outc *= 1.0 - (0.26 + 0.08 * uPanelP.z) * sh * sh;
    outc *= 1.0 - 0.12 * (1.0 - smoothstep(0.0, 2.5 * s, d));
  }
  if (d >= 1.0) return outc;
  float2 e = float2(0.75, 0.0);
  float2 n = float2(sdGlass(p + e.xy) - sdGlass(p - e.xy), sdGlass(p + e.yx) - sdGlass(p - e.yx));
  float nl = length(n); n = nl > 1e-4 ? n / nl : float2(0.0, -1.0);
  float oc = uPanelP.z, bev = 17.0 * s, x = 1.0 - clamp(-d / bev, 0.0, 1.0), f = x * x, K = 17.0 * s, r = (1.5 + 2.6 * oc) * s;
  float3 g;
  if (chroma) { g.r = feedBlur(p - n * f * K * 0.82, r).r; g.g = feedBlur(p - n * f * K, r).g; g.b = feedBlur(p - n * f * K * 1.18, r).b; }
  else g = feedBlur(p - n * f * K, r);
  g = mix(g, float3(1.0), 0.10 + 0.20 * oc);
  g += 0.16 * x * x * clamp(-n.y, 0.0, 1.0);
  g *= 1.0 - 0.14 * x * x * x * clamp(n.y, 0.0, 1.0);
  float rim = smoothstep(-1.7 * s, -0.3 * s, d), spec = pow(abs(dot(n, normalize(float2(-0.55, -0.83)))), 2.5);
  g += rim * (0.20 + 0.75 * spec);
  float rim2 = smoothstep(-4.5 * s, -1.2 * s, d) * (1.0 - rim); g += rim2 * 0.10 * spec;
  g = clamp(g, 0.0, 1.0);
  float tabA = uPanelP.w; float3 ink = float3(0.067, 0.067, 0.078);
  float rest = uLensP.z * tabA;
  if (rest > 0.01) {
    float dp = sdRR(p, uLens.xy, uLens.zw, 999.0); float a = aa(dp, px) * rest;
    g = mix(g, float3(0.07, 0.08, 0.11), 0.05 * a); g = mix(g, float3(1.0), 0.34 * a); g += smoothstep(-1.3 * s, -0.2 * s, dp) * a * 0.25; g = min(g, float3(1.0));
  }
  if (tabA > 0.01) {
    float tabW = (uBar.z - 2.0 * uMisc.w) / 4.0;
    float i = clamp(floor((p.x - uBar.x - uMisc.w) / tabW), 0.0, 3.0);
    float2 ci = float2(uBar.x + uMisc.w + tabW * (i + 0.5), uBar.y + uBar.w * 0.5);
    float near = clamp(1.0 - abs(uLensP.w - i), 0.0, 1.0); float k = uMisc.x * (1.0 + 0.06 * near);
    float2 q = ci + (p - ci) / k; float2 uv = (q - uBar.xy) / uBar.zw;
    if (abs(q.x - ci.x) < tabW * 0.5 && uv.y > 0.0 && uv.y < 1.0) {
      float lod = log2(max(1.0, uMisc.y * px * 0.6));
      float a = float4(tTab.eval(clamp(uv, 0.0, 1.0) * szTab)).a * tabA * (0.82 + 0.18 * near); g = mix(g, ink, a);
    }
  }
  float o = uPanelP.y;
  if (o > 0.02) {
    float dpn = sdRR(p, uPanel.xy, uPanel.zw, uPanelP.x); float2 lp = p - uPfull.xy;
    float colf = floor((lp.x - uTileG.x) / uTileG.y), rowf = floor((lp.y - uTileG.z + 3.0 * s) / uTileG.w);
    if (dpn < 0.0 && colf >= 0.0 && colf <= 3.0 && rowf >= 0.0 && rowf <= 2.0) {
      int idx = int(rowf) * 4 + int(colf);
      if (idx < 11) {
        float dl = ((2.0 - rowf) * 0.5 + (3.0 - colf) * 0.25) / 1.75; float local = clamp((o - dl * 0.34) / 0.66, 0.0, 1.25);
        float press = tilePress(idx); float l1 = min(local, 1.0); float sc = (0.5 + 0.5 * local) * (1.0 - 0.1 * press);
        float2 c0 = uPfull.xy + float2(uTileG.x + uTileG.y * (colf + 0.5), uTileG.z + uTileG.w * rowf + 17.0 * s);
        float2 q = c0 + (p - c0 - float2(0.0, (1.0 - l1) * 14.0 * s)) / sc;
        float2 cmin = uPfull.xy + float2(uTileG.x + uTileG.y * colf, uTileG.z + uTileG.w * rowf - 3.0 * s);
        if (q.x > cmin.x && q.x < cmin.x + uTileG.y && q.y > cmin.y && q.y < cmin.y + uTileG.w) {
          float lod = log2(max(1.0, (1.0 - l1) * 7.0 * s * px * 0.6));
          float4 t = float4(tTile.eval(clamp((q - uPfull.xy) / uPfull.zw, 0.0, 1.0) * szTile)); float a = min(1.0, local * 1.2);
          g = g * (1.0 - t.a * a) + t.rgb * a;
        }
      }
    }
  }
  float2 lp2 = p - uPlus.xy; float pp = uMisc.z;
  if (length(lp2) < uPlus.z) g = mix(g, float3(0.07, 0.08, 0.11), 0.08 * pp);
  float cr = cos(uPlus.w), sr = sin(uPlus.w);
  float2 q2 = float2(lp2.x * cr + lp2.y * sr, -lp2.x * sr + lp2.y * cr) / (1.0 - 0.1 * pp); float hb = 15.0 * s;
  if (abs(q2.x) < hb && abs(q2.y) < hb) { float a = float4(tPlus.eval(clamp(q2 / (2.0 * hb) + 0.5, 0.0, 1.0) * szPlus)).a; g = mix(g, ink, a); }
  return mix(outc, g, aa(d, px));
}
float titleA(float2 p, float row, float dy, float blurPt) {
  float s = uView.w; float2 l = float2(p.x - uScreen.x, p.y - (uTitle.w + dy)); float2 hsz = float2(110.0 * s, 15.0 * s);
  if (abs(l.x) >= hsz.x || abs(l.y) >= hsz.y) return 0.0;
  float2 uv = float2(l.x / (2.0 * hsz.x) + 0.5, (row + l.y / (2.0 * hsz.y) + 0.5) / 4.0);
  return float4(tTitle.eval(clamp(uv, 0.0, 1.0) * szTitle)).a;
}
half4 main(float2 fragCoord) {
  float px = uView.z, s = uView.w;
  float2 p = fragCoord / px;
  float3 sc = layer1(p, true);
  // 抬起的放大镜
  float la = min(uLensP.x, 1.0);
  if (la > 0.01) {
    float dl = sdRR(p, uLens.xy, uLens.zw, 999.0), dls = sdRR(p - float2(0.0, 7.0 * s), uLens.xy, uLens.zw, 999.0);
    float sh = 1.0 - smoothstep(-9.0 * s, 17.0 * s, dls); float3 base = sc * (1.0 - 0.30 * la * sh * sh);
    if (dl < 1.0) {
      float2 e = float2(0.75, 0.0);
      float2 n = float2(sdRR(p + e.xy, uLens.xy, uLens.zw, 999.0) - sdRR(p - e.xy, uLens.xy, uLens.zw, 999.0), sdRR(p + e.yx, uLens.xy, uLens.zw, 999.0) - sdRR(p - e.yx, uLens.xy, uLens.zw, 999.0));
      float nl = length(n); n = nl > 1e-4 ? n / nl : float2(0.0, -1.0);
      float bev = uLens.w * 0.80, x = 1.0 - clamp(-dl / bev, 0.0, 1.0), f = x * x * x, K = uLens.w * 0.80 * la;
      float2 q0 = uLens.xy + (p - uLens.xy) / uLensP.y;
      float3 g; g.r = layer1(q0 - n * f * K * 0.76, false).r; g.g = layer1(q0 - n * f * K, false).g; g.b = layer1(q0 - n * f * K * 1.24, false).b;
      g = mix(g, float3(1.0), 0.04); g += 0.20 * x * x * clamp(-n.y, 0.0, 1.0); g *= 1.0 - 0.20 * x * x * x * clamp(n.y, 0.0, 1.0);
      float rim = smoothstep(-1.9 * s, -0.35 * s, dl), spec = pow(abs(dot(n, normalize(float2(-0.55, -0.83)))), 2.0);
      g += rim * (0.26 + 0.74 * spec); float rim2 = smoothstep(-6.0 * s, -1.6 * s, dl) * (1.0 - rim); g += rim2 * 0.16 * spec;
      g = clamp(g, 0.0, 1.0);
      sc = mix(base, mix(sc, g, la), aa(dl, px));
    } else sc = base;
  }
  // 顶部导航渐隐 + 标题
  float nav = 1.0 - smoothstep(116.0 * s, 150.0 * s, p.y); sc = mix(sc, float3(0.949, 0.949, 0.961), nav);
  float T = clamp(uTitle.z, 0.0, 1.0); float ta = 0.0;
  if (T < 0.995) ta = titleA(p, uTitle.x, -7.0 * T * s, 5.0 * T * s) * (1.0 - smoothstep(0.0, 1.0, T * 1.6));
  float tb = titleA(p, uTitle.y, 7.0 * (1.0 - T) * s, 5.0 * (1.0 - T) * s) * smoothstep(0.0, 1.0, T * 1.3 - 0.15);
  sc = mix(sc, float3(0.067, 0.067, 0.078), clamp(ta + tb, 0.0, 1.0));
  return half4(half3(sc), 1.0);
}
"""

@RequiresApi(33)
private class LnShader {
    val sh = RuntimeShader(LN_AGSL)
    private fun bs(b: Bitmap) = BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { filterMode = BitmapShader.FILTER_MODE_LINEAR }
    fun bind(T: LnTextures) {
        sh.setInputShader("tTab", bs(T.tab)); sh.setInputShader("tTile", bs(T.tile)); sh.setInputShader("tPlus", bs(T.plus)); sh.setInputShader("tTitle", bs(T.title))
        sh.setFloatUniform("szPage", T.pages[0].width.toFloat(), T.pages[0].height.toFloat()); sh.setFloatUniform("szBlur", T.blurs[0].width.toFloat(), T.blurs[0].height.toFloat())
        sh.setFloatUniform("szTab", T.tab.width.toFloat(), T.tab.height.toFloat()); sh.setFloatUniform("szTile", T.tile.width.toFloat(), T.tile.height.toFloat())
        sh.setFloatUniform("szPlus", T.plus.width.toFloat(), T.plus.height.toFloat()); sh.setFloatUniform("szTitle", T.title.width.toFloat(), T.title.height.toFloat())
    }
    fun update(T: LnTextures, L: LnLayout, e: LnEngine, px: Float) {
        val s = L.s; val o = e.open.x; val oc = lnC01(o); val lift = e.lift.x.coerceIn(0.0, 1.15); val bh = L.bh
        // 玻璃板：底栏 ↔ 抽屉
        val hgt = max(bh * 0.86, bh + (L.panelH - bh) * o); val squash = min(0.0, o) * 10 * s; val grow = lift * 1.6 * s; val wob = (e.open.v / 9).coerceIn(-1.5, 1.5) * 2.2 * s
        val dx1 = -grow + squash; val dy1 = -grow * 0.6
        val pX = L.barX + dx1 - wob; val pW = L.barW - 2 * dx1 + 2 * wob; val pY = L.barY + bh - hgt + dy1; val pH = hgt - 2 * dy1
        val rad = min(pH / 2, bh / 2 + (31 * s - bh / 2) * lnSmooth(oc * 1.8))
        // 放大镜 / 选中胶囊：速度越快拉得越长
        val vel = e.sel.v; val stretch = 1 + min(0.5, abs(vel) * 0.055); val squashY = 1 - min(0.14, abs(vel) * 0.014)
        val lw = (L.tabW - 4 * s) * (1 + 0.34 * lift) * stretch; val lh = (bh - 11 * s) * (1 + 0.52 * lift) * squashY
        val lead = (vel * 0.02).coerceIn(-1.0, 1.0) * 3 * s; val lx = L.tabX(e.sel.x) + lead; val ly = L.barY + bh / 2 - lift * 1.5 * s
        val pp = e.plusPress.x; val pr = L.plusR * (1 - 0.11 * pp) * (1 + (e.open.v / 12).coerceIn(-0.6, 0.6) * 0.05)
        val drift = 88 * s * 0.5 * (1 - cos(2 * PI * e.clock / LN_LOOP)); val T0 = lnC01(e.titleT.x); val Ts = lnSmooth(T0 * 1.25)
        fun u(n: String, a: Double, b: Double, c: Double, d: Double) = sh.setFloatUniform(n, a.toFloat(), b.toFloat(), c.toFloat(), d.toFloat())
        val padX = 7 * s; val tp = { i: Int -> e.tilePress[i].x }
        u("uView", L.W, L.H, px.toDouble(), s); u("uScreen", L.W / 2, L.H / 2, L.W / 2, L.H / 2); u("uPanel", pX + pW / 2, pY + pH / 2, pW / 2, pH / 2); u("uPanelP", rad, o, oc, 1 - lnSmooth(o * 2.6))
        u("uBar", L.barX, L.barY, L.barW, bh); u("uPlus", L.plusX, L.plusY, pr, PI * 0.75 * o); u("uLens", lx, ly, lw / 2, lh / 2); u("uLensP", lift, 1 + 0.30 * lift, max(0.0, 1 - lift), e.sel.x)
        u("uFeed", drift - T0 * 16 * s, drift + (1 - T0) * 16 * s, Ts, 960 * L.pageK); u("uTitle", e.titleFrom.toDouble(), e.titleTo.toDouble(), T0, max(150 * s, 96 * s))
        u("uPfull", L.barX, L.pfY, L.barW, L.panelH); u("uTileG", padX, (L.barW - 2 * padX) / 4, L.panelTopPad, L.rowH); u("uMisc", 1 - 0.18 * oc, oc * 7 * s, pp, L.tabPad)
        u("uTp0", tp(0), tp(1), tp(2), tp(3)); u("uTp1", tp(4), tp(5), tp(6), tp(7)); u("uTp2", tp(8), tp(9), tp(10), 0.0)
        val a = e.titleFrom.coerceIn(0, 3); val b = e.titleTo.coerceIn(0, 3)
        sh.setInputShader("tFa", bs(T.pages[a])); sh.setInputShader("tFb", bs(T.pages[b])); sh.setInputShader("tFaB", bs(T.blurs[a])); sh.setInputShader("tFbB", bs(T.blurs[b]))
    }
}

/** 液态玻璃底栏：按住底栏拖动放大镜、松手切换；点「+」打开工具抽屉，点工具或空白处关上 */
@Composable
fun LiquidGlassTabBar(modifier: Modifier = Modifier) {
    val view = LocalView.current
    val engine = remember { LnEngine { k -> view.performHapticFeedback(if (k == "select") HapticFeedbackConstants.CLOCK_TICK else HapticFeedbackConstants.VIRTUAL_KEY) } }
    var tick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { while (true) withFrameNanos { tick = it; engine.update(it / 1e9) } }
    BoxWithConstraints(modifier.fillMaxSize().background(Color(0xFFF2F2F5))) {
        val L = remember(maxWidth, maxHeight) { LnLayout(maxWidth.value.toDouble(), maxHeight.value.toDouble()) }
        val density = LocalDensity.current.density
        val textures = remember(L) { LnTextures(L, density) }
        val shader = remember(textures) { if (Build.VERSION.SDK_INT >= 33) LnShader().also { it.bind(textures) } else null }
        val t = tick
        Canvas(Modifier.fillMaxSize().pointerInput(L) {
            awaitEachGesture {
                val d = awaitFirstDown(); engine.down(d.position.x / density.toDouble(), d.position.y / density.toDouble(), L)
                while (true) { val ch = awaitPointerEvent().changes.first(); ch.consume(); if (!ch.pressed) break; engine.move(ch.position.x / density.toDouble(), L) }
                engine.up(System.nanoTime() / 1e9)
            }
        }) {
            if (t < 0) return@Canvas
            if (shader != null && Build.VERSION.SDK_INT >= 33) { shader.update(textures, L, engine, density); drawRect(ShaderBrush(shader.sh)) }
            else drawIntoCanvas { cv ->   // 安卓 13 以下：内容页 + 普通的半透明底栏（没有折射）
                val n = cv.nativeCanvas; val p = APaint(APaint.ANTI_ALIAS_FLAG)
                n.drawBitmap(textures.pages[engine.titleTo.coerceIn(0, 3)], null, RectF(0f, 0f, size.width, (960 * L.pageK * density).toFloat()), p)
                n.save(); n.scale(density, density)
                p.color = lnHex(0xFFFFFF, 0.78); n.drawRoundRect(RectF(L.barX.toFloat(), L.barY.toFloat(), (L.barX + L.barW).toFloat(), (L.barY + L.bh).toFloat()), (L.bh / 2).toFloat(), (L.bh / 2).toFloat(), p)
                n.drawCircle(L.plusX.toFloat(), L.plusY.toFloat(), L.plusR.toFloat(), p)
                n.drawBitmap(textures.tab, null, RectF(L.barX.toFloat(), L.barY.toFloat(), (L.barX + L.barW).toFloat(), (L.barY + L.bh).toFloat()), p)
                n.restore()
            }
        }
    }
}
