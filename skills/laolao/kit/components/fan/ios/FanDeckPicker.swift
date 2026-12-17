import SwiftUI

// 需要 iOS 17 及以上
import UIKit

/// 扑克牌弧形扇面抽牌：一排卡背摆在大弧上，正中那张抬起来，左右两侧让出一个缺口
/// 没人碰时按 5.5 秒一轮自动来回；拖动转扇面，甩一下顺着滑，点一张牌就选它
struct FanDeckPicker: View {
    var autoplay = true            // 关掉后只响应手势；打开时停手 2.4 秒恢复自动
    @State private var deck = FanDeck()
    @GestureState private var touching = false

    var body: some View {
        TimelineView(.animation) { tl in
            Canvas(opaque: true, rendersAsynchronously: false) { gc, size in
                deck.configure(size)
                deck.tick(tl.date.timeIntervalSinceReferenceDate, autoplay: autoplay)
                deck.arrange(size)
                deck.paint(&gc, size)
            }
        }
        .contentShape(Rectangle())
        .gesture(
            DragGesture(minimumDistance: 0)
                .updating($touching) { _, state, _ in state = true }
                .onChanged { v in deck.dragChanged(v.translation, velocityX: v.velocity.width) }
                .onEnded { v in   // 点别的牌会把它翻到正中；点正中那张它跳一下
                    deck.dragEnded(translation: v.translation, predicted: v.predictedEndTranslation,
                                   velocityX: v.velocity.width, location: v.location)
                }
        )
        // 手势被系统打断时 onEnded 不会来，这里补一次收尾，牌不会卡在半路
        .onChange(of: touching) { _, on in if !on { deck.dragCancelled() } }
    }
}

private func rgb(_ hex: UInt32, _ a: CGFloat = 1) -> UIColor {
    UIColor(red: CGFloat((hex >> 16) & 0xFF) / 255, green: CGFloat((hex >> 8) & 0xFF) / 255, blue: CGFloat(hex & 0xFF) / 255, alpha: a)
}

private func smoothstep(_ a: Double, _ b: Double, _ x: Double) -> Double {
    let t = min(1, max(0, (x - a) / (b - a))); return t * t * (3 - 2 * t)
}

private func smoother(_ u: Double) -> Double {
    let t = min(1, max(0, u)); return t * t * t * (t * (6 * t - 15) + 10)
}

final class FanDeck {
    static let count = 24
    private let stepAngle = 0.100, part = 1.0, period = 5.5
    // 自动节奏：(开始秒, 时长, 从第几张, 到第几张)，6 → 13 → 8 → 7 → 6
    private let keys: [(Double, Double, Double, Double)] = [(0.30, 1.20, 6, 13), (2.15, 0.95, 13, 8), (3.50, 0.50, 8, 7), (4.45, 0.50, 7, 6)]

    private var pos = 6.0, vel = 0.0, target = 6.0
    private var lift = (0..<FanDeck.count).map { FanDeck.bump(abs(Double($0) - 6)) }
    private var liftV = [Double](repeating: 0, count: FanDeck.count)
    private var userMode = false, dragging = false, dragFrom = 0.0
    private var now = 0.0, lastTime: Double?, autoStart = 0.0, lastTouch = -100.0
    private var cards: [Image] = [], builtW: CGFloat = 0
    private var cardW: CGFloat = 0, cardH: CGFloat = 0, pad: CGFloat = 0, spacing = 46.0
    private var placed: [(i: Int, p: CGPoint, ang: Double, s: Double)] = []
    private var selected = 6, previous = 6, changedAt = -10.0, dir = 1.0
    private let haptic = UISelectionFeedbackGenerator()

    static func bump(_ d: Double) -> Double { 1 - smoothstep(0.18, 1.0, d) }
    private func rubber(_ x: Double) -> Double { 1.6 * (1 - 1 / (x * 0.55 / 1.6 + 1)) }

    private func autoTarget(_ t: Double) -> Double {
        var tt = t.truncatingRemainder(dividingBy: period); if tt < 0 { tt += period }
        var p = 6.0
        for (start, dur, a, b) in keys where tt >= start { p = a + (b - a) * smoother((tt - start) / dur) }
        return p
    }

    /// 卡宽 = min(宽, 高×0.62)×0.32；尺寸变了才重画卡背
    func configure(_ size: CGSize) {
        let w = (min(size.width, size.height * 0.62) * 0.32).rounded()
        guard abs(w - builtW) >= 0.5 || cards.isEmpty, w > 0 else { return }
        builtW = w; cardW = w; cardH = (w * 1.25).rounded(); pad = (w * 0.11).rounded()
        cards = (0..<FanDeck.count).map { Image(uiImage: FanCardArt.make(seed: $0 * 7 + 3, w: cardW, h: cardH, pad: pad)) }
    }

    func tick(_ time: Double, autoplay: Bool) {
        now = time
        guard let last = lastTime else { lastTime = time; autoStart = time; userMode = !autoplay; return }
        lastTime = time
        let dt = min(0.05, max(0, time - last)); if dt <= 0 { return }
        // 停手 2.4 秒、牌也停稳了，才回到自动；自动节奏沿着原来的时钟继续
        if autoplay, userMode, !dragging, time - lastTouch > 2.4, abs(pos - target) < 0.004, abs(vel) < 0.02 { userMode = false }
        if !userMode { target = autoTarget(time - autoStart) }
        if !dragging {
            let k = userMode ? 150.0 : 210.0, c = userMode ? 19.0 : 22.5, h = dt / 4
            for _ in 0..<4 { vel += (-k * (pos - target) - c * vel) * h; pos += vel * h }
        }
        // 滑得快时抬起的牌压低一点，停下再弹上来
        let calm = 1 - 0.28 * smoothstep(2, 12, abs(vel)), h = dt / 3
        for i in 0..<FanDeck.count {
            let tg = FanDeck.bump(abs(Double(i) - pos)) * calm
            if abs(tg - lift[i]) < 1e-5, abs(liftV[i]) < 1e-5 { lift[i] = tg; liftV[i] = 0; continue }
            for _ in 0..<3 { liftV[i] += (-320 * (lift[i] - tg) - 19 * liftV[i]) * h; lift[i] += liftV[i] * h }
        }
        let s = min(FanDeck.count - 1, max(0, Int(pos.rounded())))
        if s != selected {
            dir = s > selected ? 1 : -1; previous = selected; selected = s; changedAt = time
            if userMode { haptic.selectionChanged() }
        }
    }

    func arrange(_ size: CGSize) {
        let R = Double(cardW) / 0.32 * 1.25, cx = Double(size.width) / 2, cy = Double(size.height) * 0.64 + R
        spacing = R * stepAngle
        placed.removeAll(keepingCapacity: true)
        for i in 0..<FanDeck.count {
            let d = Double(i) - pos, ang = (d + part * tanh(2.5 * d)) * stepAngle   // 两翼张开，中间留出 V 形缺口
            if abs(ang) > 0.80 { continue }
            let r = R + Double(cardH) * 0.47 * lift[i]
            placed.append((i, CGPoint(x: cx + r * sin(ang), y: cy - r * cos(ang)), ang, 1 + 0.03 * max(0, lift[i])))
        }
        // 从外往里叠：每张压住外侧的邻居，中间那张在最上面
        placed.sort { abs(Double($0.i) - pos) > abs(Double($1.i) - pos) }
    }

    func paint(_ gc: inout GraphicsContext, _ size: CGSize) {
        gc.fill(Path(CGRect(origin: .zero, size: size)), with: .linearGradient(
            Gradient(colors: [Color(rgb(0x5A3ECF)), Color(rgb(0x4F33BF)), Color(rgb(0x4229A9))]),
            startPoint: CGPoint(x: size.width / 2, y: 0), endPoint: CGPoint(x: size.width / 2, y: size.height)))
        let gc0 = CGPoint(x: size.width / 2, y: size.height * 0.56), gr = size.width * 0.75
        gc.fill(Path(ellipseIn: CGRect(x: gc0.x - gr, y: gc0.y - gr, width: gr * 2, height: gr * 2)),
                with: .radialGradient(Gradient(colors: [Color(rgb(0xB49BFF, 0.22)), .clear]), center: gc0, startRadius: 0, endRadius: gr))

        let iw = cardW + pad * 2, ih = cardH + pad * 2, rect = CGRect(x: -iw / 2, y: -ih / 2, width: iw, height: ih)
        for c in placed where c.i < cards.count {
            var g = gc
            g.translateBy(x: c.p.x, y: c.p.y); g.rotate(by: .radians(c.ang)); g.scaleBy(x: c.s, y: c.s)
            g.draw(cards[c.i], in: rect)
        }

        // 「已选：第 N 张」：只有数字滚动，往大翻从下往上、往小翻从上往下，0.26 秒三次缓出
        let font = Font.system(size: 14, weight: .semibold)
        let pre = gc.resolve(Text("已选：第 ").font(font).foregroundColor(.white))
        let suf = gc.resolve(Text(" 张").font(font).foregroundColor(.white))
        let cur = gc.resolve(Text("\(selected + 1)").font(font.monospacedDigit()).foregroundColor(.white))
        let old = gc.resolve(Text("\(previous + 1)").font(font.monospacedDigit()).foregroundColor(.white))
        let u = min(1, max(0, (now - changedAt) / 0.26)), e = 1 - pow(1 - u, 3)
        let pw = pre.measure(in: size).width, sw = suf.measure(in: size).width
        let cw = cur.measure(in: size).width, ow = old.measure(in: size).width
        let nw = u < 1 ? ow + (cw - ow) * e : cw
        let x0 = (size.width - pw - nw - sw) / 2, y = size.height * 0.135, nx = x0 + pw
        gc.draw(pre, at: CGPoint(x: x0, y: y), anchor: .leading)
        if u < 1 {
            var a = gc; a.opacity = 1 - e
            a.draw(old, at: CGPoint(x: nx, y: y - dir * 9 * e), anchor: .leading)
        }
        var b = gc; b.opacity = e
        b.draw(cur, at: CGPoint(x: nx, y: y + dir * 9 * (1 - e)), anchor: .leading)
        gc.draw(suf, at: CGPoint(x: nx + nw, y: y), anchor: .leading)
    }

    private func hit(_ p: CGPoint) -> Int? {
        for c in placed.reversed() {
            let dx = Double(p.x - c.p.x), dy = Double(p.y - c.p.y), ca = cos(-c.ang), sa = sin(-c.ang)
            if abs((dx * ca - dy * sa) / c.s) <= Double(cardW) / 2, abs((dx * sa + dy * ca) / c.s) <= Double(cardH) / 2 { return c.i }
        }
        return nil
    }

    func dragChanged(_ t: CGSize, velocityX: CGFloat) {
        if !dragging { dragging = true; userMode = true; dragFrom = pos; haptic.prepare() }
        lastTouch = now
        let raw = dragFrom - Double(t.width) / spacing, hi = Double(FanDeck.count - 1)
        pos = raw < 0 ? -rubber(-raw) : raw > hi ? hi + rubber(raw - hi) : raw
        vel = max(-40, min(40, -Double(velocityX) / spacing))   // 拖动中也记下速度，拖得快时抬牌会压低
    }

    func dragCancelled() {
        guard dragging else { return }
        dragging = false; lastTouch = now; vel = 0
        target = min(Double(FanDeck.count - 1), max(0, pos.rounded()))
    }

    func dragEnded(translation: CGSize, predicted: CGSize, velocityX: CGFloat, location: CGPoint) {
        dragging = false; lastTouch = now
        let hi = Double(FanDeck.count - 1)
        if abs(translation.width) < 8, abs(translation.height) < 8 {   // 位移不到 8pt 算点按
            if let i = hit(location) {
                if i == Int(pos.rounded()) { liftV[i] += 5.5 } else { target = Double(i) }   // 点选中的牌：轻轻一跳
            } else {
                target = min(hi, max(0, pos.rounded()))
            }
            vel = 0
            return
        }
        vel = max(-40, min(40, -Double(velocityX) / spacing))
        target = min(hi, max(0, (pos - Double(predicted.width - translation.width) / spacing * 0.75).rounded()))
    }
}

/// 卡背：白边 + 奶油底，随机撒一些界面小元素；连阴影一起提前画成图片，每帧只贴图
private enum FanCardArt {
    static let deep = rgb(0x3B1F9C), vio = rgb(0x7350E6), pink = rgb(0xEC4899), fuch = rgb(0xD946EF)
    static let lilac = rgb(0xD8CCF7), cream = rgb(0xF8F1E6)

    // 和网页、安卓、小程序同一套随机数，四端图案一样
    struct Rand {
        var s: UInt32
        init(_ seed: Int) { s = UInt32(truncatingIfNeeded: seed) &* 2654435761 &+ 88172645 }
        mutating func next() -> Double { s = s &* 1664525 &+ 1013904223; return Double(s >> 8) / 16777216 }
        mutating func range(_ a: Double, _ b: Double) -> Double { a + (b - a) * next() }
        mutating func int(_ n: Int) -> Int { min(n - 1, Int(next() * Double(n))) }
    }

    static func circle(_ x: CGFloat, _ y: CGFloat, _ r: CGFloat) -> UIBezierPath {
        UIBezierPath(ovalIn: CGRect(x: x - r, y: y - r, width: r * 2, height: r * 2))
    }

    static func pill(_ x: CGFloat, _ y: CGFloat, _ w: CGFloat, _ h: CGFloat, _ r: CGFloat) -> UIBezierPath {
        UIBezierPath(roundedRect: CGRect(x: x, y: y, width: w, height: h), cornerRadius: r)
    }

    static func heart(_ s: CGFloat) -> UIBezierPath {
        func p(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: x * s, y: y * s) }
        let h = UIBezierPath()
        h.move(to: p(0, 0.38))
        h.addCurve(to: p(-0.5, -0.14), controlPoint1: p(-0.06, 0.32), controlPoint2: p(-0.5, 0.08))
        h.addCurve(to: p(-0.22, -0.46), controlPoint1: p(-0.5, -0.34), controlPoint2: p(-0.36, -0.46))
        h.addCurve(to: p(0, -0.31), controlPoint1: p(-0.11, -0.46), controlPoint2: p(-0.03, -0.4))
        h.addCurve(to: p(0.22, -0.46), controlPoint1: p(0.03, -0.4), controlPoint2: p(0.11, -0.46))
        h.addCurve(to: p(0.5, -0.14), controlPoint1: p(0.36, -0.46), controlPoint2: p(0.5, -0.34))
        h.addCurve(to: p(0, 0.38), controlPoint1: p(0.5, 0.08), controlPoint2: p(0.06, 0.32))
        h.close(); return h
    }

    static func sparkle(_ s: CGFloat) -> UIBezierPath {
        let h = s / 2, o = CGPoint.zero, p = UIBezierPath()
        p.move(to: CGPoint(x: 0, y: -h))
        p.addQuadCurve(to: CGPoint(x: h, y: 0), controlPoint: o)
        p.addQuadCurve(to: CGPoint(x: 0, y: h), controlPoint: o)
        p.addQuadCurve(to: CGPoint(x: -h, y: 0), controlPoint: o)
        p.addQuadCurve(to: CGPoint(x: 0, y: -h), controlPoint: o)
        p.close(); return p
    }

    static func motif(_ kind: Double, _ pick: Int, _ s: CGFloat) {
        switch kind {
        case ..<0.26:                                   // 小 app 图标
            let t = s * 0.92
            (pick == 1 ? vio : deep).setFill(); pill(-t / 2, -t / 2, t, t, t * 0.24).fill()
            UIColor.white.setFill()
            switch pick {
            case 0: heart(t * 0.5).fill()
            case 1: sparkle(t * 0.56).fill()
            case 2: circle(0, 0, t * 0.16).fill()
            default:
                pill(-t * 0.22, -t * 0.05, t * 0.44, t * 0.1, t * 0.05).fill()
                pill(-t * 0.05, -t * 0.22, t * 0.1, t * 0.44, t * 0.05).fill()
            }
        case ..<0.44:                                   // 爱心
            (pick == 0 ? fuch : pink).setFill(); heart(s * 0.8).fill()
        case ..<0.58:                                   // 开关：开是紫底圆点在右，关是浅紫圆点在左
            let on = pick < 2, w = s * 0.92, h = w * 0.54
            (on ? vio : lilac).setFill(); pill(-w / 2, -h / 2, w, h, h / 2).fill()
            UIColor.white.setFill(); circle((on ? 1 : -1) * (w / 2 - h / 2), 0, h * 0.36).fill()
        case ..<0.70:                                   // 四角星
            (pick < 2 ? vio : pink).setFill(); sparkle(s * 0.7).fill()
        case ..<0.80:                                   // 加载中的三个点
            for (k, c) in [deep, vio, pink].enumerated() { c.setFill(); circle(CGFloat(k - 1) * s * 0.3, 0, s * 0.1).fill() }
        case ..<0.90:                                   // 单选按钮
            deep.setStroke(); let ring = circle(0, 0, s * 0.3); ring.lineWidth = s * 0.09; ring.stroke()
            pink.setFill(); circle(0, 0, s * 0.14).fill()
        default:                                        // 小按钮
            pink.setFill(); pill(-s * 0.45, -s * 0.18, s * 0.9, s * 0.36, s * 0.18).fill()
            UIColor.white.setFill(); pill(-s * 0.21, -s * 0.035, s * 0.42, s * 0.07, s * 0.035).fill()
        }
    }

    static func make(seed: Int, w: CGFloat, h: CGFloat, pad: CGFloat) -> UIImage {
        let fmt = UIGraphicsImageRendererFormat(); fmt.scale = 3; fmt.opaque = false
        return UIGraphicsImageRenderer(size: CGSize(width: w + pad * 2, height: h + pad * 2), format: fmt).image { rc in
            let c = rc.cgContext
            let r = w * 0.09, b = w * 0.034
            let outer = UIBezierPath(roundedRect: CGRect(x: pad, y: pad, width: w, height: h), cornerRadius: r)
            let shadow = rgb(0x180A46)
            c.saveGState()   // 大范围的柔和投影
            c.setShadow(offset: CGSize(width: 0, height: pad * 0.2), blur: pad * 0.62, color: shadow.withAlphaComponent(0.34).cgColor)
            UIColor.white.setFill(); outer.fill()
            c.restoreGState()
            c.saveGState()   // 贴着边的一圈细影
            c.setShadow(offset: .zero, blur: w * 0.011, color: shadow.withAlphaComponent(0.35).cgColor)
            UIColor.white.setFill(); outer.fill()
            c.restoreGState()

            let inner = CGRect(x: pad + b, y: pad + b, width: w - 2 * b, height: h - 2 * b)
            let innerPath = UIBezierPath(roundedRect: inner, cornerRadius: r - b * 0.55)
            cream.setFill(); innerPath.fill()
            c.saveGState(); innerPath.addClip()
            var rnd = Rand(seed)
            let cell = inner.width / 5, rows = Int(ceil(inner.height / cell)) + 1
            for row in -1..<rows {
                for col in -1...5 {
                    let st: CGFloat = (row & 1) == 0 ? 0 : 0.5
                    let jx = CGFloat(rnd.range(-0.2, 0.2)), jy = CGFloat(rnd.range(-0.2, 0.2))
                    let x = inner.minX + (CGFloat(col) + 0.5 + st + jx) * cell, y = inner.minY + (CGFloat(row) + 0.5 + jy) * cell
                    let kind = rnd.next(), rot = CGFloat(rnd.range(-0.6, 0.6)), sz = cell * CGFloat(rnd.range(0.66, 0.84)), pick = rnd.int(4)
                    c.saveGState(); c.translateBy(x: x, y: y); c.rotate(by: rot)
                    motif(kind, pick, sz)
                    c.restoreGState()
                    if rnd.next() < 0.7 {   // 图案之间的小圆点
                        let side: CGFloat = rnd.next() < 0.5 ? -1 : 1
                        let ox = CGFloat(rnd.range(0.38, 0.6)), oy = CGFloat(rnd.range(0.38, 0.55)), fr = CGFloat(rnd.range(0.035, 0.065))
                        (rnd.next() < 0.5 ? deep : pink).setFill()
                        circle(x + side * ox * cell, y + oy * cell, fr * cell).fill()
                    }
                }
            }
            c.restoreGState()
            deep.withAlphaComponent(0.10).setStroke(); innerPath.lineWidth = w * 0.0045; innerPath.stroke()
        }
    }
}
