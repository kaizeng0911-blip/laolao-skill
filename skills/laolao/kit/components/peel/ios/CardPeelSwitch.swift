import SwiftUI

// 需要 iOS 17 及以上
import UIKit

/// 色块卡片滑切 + 数字键盘抽屉（钱包 App 的「我的银行卡」）：四张色块卡片横向弹性滑切，滑得快时卡片倾斜、被挤扁；
/// 卡片背后藏着一条深色抽屉，停稳时从左边探出来；点卡片，抽屉铺满整屏变成输卡号的数字键盘，往下拉收起。
/// 5.5 秒自动循环，一碰就接管，停手 3.2 秒回到自动。颜色、弹簧、布局照搬参考实现，文字和币种换成中文
struct CardPeelSwitch: View {
    @State private var sim = PeelSim()
    @State private var touchActive = false

    var body: some View {
        GeometryReader { geo in
            let L = PeelLayout(W: geo.size.width, H: geo.size.height)
            TimelineView(.animation) { ctx in
                let _ = sim.step(ctx.date.timeIntervalSinceReferenceDate)
                frame(L)
            }
            .contentShape(Rectangle())
            .gesture(
                DragGesture(minimumDistance: 0, coordinateSpace: .local)
                    .onChanged { v in
                        if !touchActive { touchActive = true; sim.touchBegan() }
                        sim.touchMoved(v.translation, L: L)
                    }
                    .onEnded { v in
                        touchActive = false
                        sim.touchEnded(at: v.location, start: v.startLocation,
                                       predicted: v.predictedEndTranslation,
                                       velocity: v.velocity, L: L)
                    }
            )
        }
        .background(Color.white)
    }

    @ViewBuilder
    private func frame(_ L: PeelLayout) -> some View {
        let p = sim.page.x
        let pv = sim.page.v
        let o = sim.open.x
        let oc = peelClamp01(o)
        let peek = sim.peek.x

        // 3D 倾斜 / 挤压随速度
        let tilt = max(-12, min(12, -pv * 3.4))
        let squish = 1 - 0.035 * min(abs(pv) / 5, 1)
        let slide = CGFloat(o) * L.W * 1.02
        let cardsOpacity = 1 - peelSmooth(0.25, 1.0, o)

        // 抽屉矩形
        let n = min(max(Int(p.rounded()), 0), kPeelCards.count - 1)
        let ownerX = L.slotX + CGFloat(Double(n) - p) * L.spacing
        let cardLeft = ownerX - L.cardW / 2
        let tabLeft = cardLeft + peelLerp(L.cardW * 0.07, -L.peekOut, CGFloat(peek))
        let tabTop = L.slotY - L.tabH / 2
        let bleed: CGFloat = 3
        let e = CGFloat(o)
        let rx = peelLerp(tabLeft, -bleed, e)
        let ry = peelLerp(tabTop, -bleed, e)
        let rw = max(8, peelLerp(L.tabW, L.W + bleed * 2, e))
        let rh = max(8, peelLerp(L.tabH, L.H + bleed * 2, e))
        let rr = peelLerp(L.radius, 0, CGFloat(peelSmooth(0.0, 0.92, o)))
        let contentScale = min(1.0, rw / L.W)
        let contentOpacity = peelSmooth(0.30, 0.80, o)
        let bright = peelSmooth(0.80, 1.0, o)

        ZStack(alignment: .topLeading) {
            Color.white

            // drawer
            RoundedRectangle(cornerRadius: rr, style: .continuous)
                .fill(kPeelNavy)
                .frame(width: rw, height: rh)
                .overlay(
                    PeelKeypadView(L: L, sim: sim, bright: bright)
                        .frame(width: L.W, height: L.H)
                        .scaleEffect(contentScale)
                        .opacity(contentOpacity)
                        .frame(width: rw, height: rh)
                        .allowsHitTesting(false)
                )
                .clipShape(RoundedRectangle(cornerRadius: rr, style: .continuous))
                .position(x: rx + rw / 2, y: ry + rh / 2)

            // cards
            ForEach(0..<kPeelCards.count, id: \.self) { i in
                let d = Double(i) - p
                let a = 1 - min(1, abs(d))
                let x = L.slotX + CGFloat(d) * L.spacing + slide
                PeelCardView(info: kPeelCards[i], active: a, L: L)
                    .scaleEffect(x: squish, y: 1 - (1 - squish) * 0.4)
                    .rotation3DEffect(.degrees(tilt), axis: (x: 0, y: 1, z: 0), perspective: 0.55)
                    .position(x: x, y: L.slotY)
                    .opacity(cardsOpacity)
            }
        }
        .frame(width: L.W, height: L.H)
        .clipped()
    }
}

// MARK: - Model

private struct PeelCardInfo {
    let color: (Double, Double, Double)
    let number: String
    let balance: String
}

private let kPeelCards: [PeelCardInfo] = [
    PeelCardInfo(color: (0.933, 0.510, 0.220), number: "8279", balance: "¥2750.32"),
    PeelCardInfo(color: (0.376, 0.863, 0.784), number: "4108", balance: "¥4279.91"),
    PeelCardInfo(color: (0.365, 0.498, 0.518), number: "5949", balance: "¥1845.63"),
    PeelCardInfo(color: (0.655, 0.520, 0.600), number: "3360", balance: "¥962.47"),
]

private let kPeelNavy = Color(red: 0.027, green: 0.012, blue: 0.200)

private struct PeelSpring {
    var x: Double
    var v: Double = 0
    var target: Double
    init(_ x: Double) { self.x = x; self.target = x }
    mutating func step(_ h: Double, omega: Double, zeta: Double) {
        let a = -omega * omega * (x - target) - 2 * zeta * omega * v
        v += a * h
        x += v * h
    }
}

private final class PeelSim {
    static let loop: Double = 5.5

    enum Ev { case page(Double), open, close, key(Int) }
    let script: [(Double, Ev)] = [
        (0.45, .page(1)), (1.05, .page(2)), (1.65, .page(1)), (2.25, .page(0)),
        (2.90, .open),
        (3.55, .key(8)), (3.80, .key(2)), (4.05, .key(7)), (4.30, .key(9)),
        (4.62, .close),
    ]

    var page = PeelSpring(0)      // 连续页码
    var peek = PeelSpring(1)      // 抽屉探出量
    var open = PeelSpring(0)      // 抽屉展开量
    var keyTimes = [Double](repeating: -100, count: 10)
    var typed: String = ""

    var now: Double = 0
    private var last: Double = -1
    private var autoStart: Double = -1
    private var auto = true
    private var evIndex = 0
    private var lastLoopT: Double = 0

    // touch
    var touching = false
    var dragPage = false
    var dragOpen = false
    private var startP: Double = 0
    private var lastTouch: Double = 0
    private var returning = false

    var isOpenTarget: Bool { open.target > 0.5 }

    // 原版没有震动：点数字轻点一下，切到另一张卡轻震，打开 / 收起键盘中等力度
    private let tickHaptic = UISelectionFeedbackGenerator()
    private let snapHaptic = UIImpactFeedbackGenerator(style: .light)
    private let openHaptic = UIImpactFeedbackGenerator(style: .medium)

    func step(_ t: Double) {
        now = t
        if last < 0 { last = t; autoStart = t + 0.85 }
        var dt = min(t - last, 0.05)
        last = t

        if auto && t >= autoStart {
            let lt = (t - autoStart).truncatingRemainder(dividingBy: PeelSim.loop)
            if lt < lastLoopT { evIndex = 0; typed = "" }
            lastLoopT = lt
            while evIndex < script.count && script[evIndex].0 <= lt {
                fire(script[evIndex].1)
                evIndex += 1
            }
        } else if !auto && !touching {
            if !returning && t - lastTouch > 3.2 {
                returning = true
                page.target = 0
                open.target = 0
            }
            if returning && abs(page.x) < 0.003 && abs(page.v) < 0.01
                && abs(open.x) < 0.003 && abs(open.v) < 0.01 && abs(peek.x - 1) < 0.01 {
                auto = true; returning = false
                autoStart = t; evIndex = 0; lastLoopT = 0; typed = ""
            }
        }

        let moving = dragPage || abs(page.x - page.target) > 0.10
        peek.target = moving ? 0 : 1

        let h = 1.0 / 240.0
        while dt > 1e-6 {
            let s = min(h, dt)
            if !dragPage { page.step(s, omega: 13.5, zeta: 0.66) }
            peek.step(s, omega: peek.target > 0.5 ? 17 : 26, zeta: peek.target > 0.5 ? 0.42 : 0.9)
            if !dragOpen {
                if open.target > 0.5 { open.step(s, omega: 11.5, zeta: 0.74) }
                else { open.step(s, omega: 13.5, zeta: 0.64) }
            }
            dt -= s
        }
    }

    private func fire(_ e: Ev) {
        switch e {
        case .page(let p): page.target = p
        case .open: open.target = 1
        case .close: open.target = 0
        case .key(let k): press(k)
        }
    }

    func press(_ k: Int) {
        keyTimes[k] = now
        if typed.count >= 16 { typed = "" }
        typed.append(String(k))
    }

    // MARK: touch handling

    func touchBegan() {
        touching = true
        auto = false
        returning = false
        dragPage = false
        dragOpen = false
        startP = page.x
        lastTouch = now
    }

    func touchMoved(_ tr: CGSize, L: PeelLayout) {
        lastTouch = now
        if isOpenTarget || dragOpen {
            if dragOpen || (tr.height > 12 && abs(tr.height) > abs(tr.width)) {
                dragOpen = true
                open.x = 1 - max(0, Double(tr.height) - 12) / Double(L.H * 0.62)
                open.v = 0
            }
        } else if open.x < 0.3 {
            if dragPage || abs(tr.width) > 8 {
                dragPage = true
                var p = startP - Double(tr.width) / Double(L.spacing)
                let maxP = Double(kPeelCards.count - 1)
                if p < 0 { p = -rubber(-p) }
                if p > maxP { p = maxP + rubber(p - maxP) }
                page.v = 0
                page.x = p
            }
        }
    }

    private func rubber(_ d: Double) -> Double { 0.45 * (1 - exp(-d * 1.6)) }

    func touchEnded(at loc: CGPoint, start: CGPoint, predicted: CGSize, velocity: CGSize, L: PeelLayout) {
        touching = false
        lastTouch = now
        let maxP = Double(kPeelCards.count - 1)
        if dragOpen {
            dragOpen = false
            let closing = open.x < 0.72 || velocity.height > 500
            open.target = closing ? 0 : 1
            open.v = -Double(velocity.height) / Double(L.H * 0.62)
            if closing { openHaptic.impactOccurred() }
            return
        }
        if dragPage {
            dragPage = false
            let base = startP.rounded()
            let proj = startP - Double(predicted.width) / Double(L.spacing)
            var t = proj.rounded()
            t = min(max(t, base - 1), base + 1)
            page.target = min(max(t, 0), maxP)
            if page.target != base { snapHaptic.impactOccurred() }
            page.v = -Double(velocity.width) / Double(L.spacing)
            return
        }
        // tap
        if isOpenTarget {
            var best = -1
            var bestD = CGFloat.greatestFiniteMagnitude
            for k in 0...9 {
                let c = L.keyCenter(k)
                let d = hypot(c.x - loc.x, c.y - loc.y)
                if d < bestD { bestD = d; best = k }
            }
            if bestD < L.W * 0.15 { press(best); tickHaptic.selectionChanged() }
            else if loc.y < L.H * 0.13 || loc.y > L.H * 0.88 { open.target = 0; openHaptic.impactOccurred() }
        } else {
            let cur = page.target
            let cardLeft = L.slotX - L.cardW / 2
            let cardRight = L.slotX + L.cardW / 2
            if loc.x > cardRight + 4 { if cur < maxP { snapHaptic.impactOccurred() }; page.target = min(cur + 1, maxP) }
            else if loc.x < cardLeft - L.peekOut - 6 { if cur > 0 { snapHaptic.impactOccurred() }; page.target = max(cur - 1, 0) }
            else { open.target = 1; openHaptic.impactOccurred() }
        }
    }
}

// MARK: - PeelLayout

private struct PeelLayout {
    let W: CGFloat
    let H: CGFloat
    var cardW: CGFloat { W * 0.70 }
    var cardH: CGFloat { cardW * 1.15 }
    var spacing: CGFloat { cardW + W * 0.055 }
    var slotX: CGFloat { W * 0.525 }
    var slotY: CGFloat { H * 0.47 }
    var radius: CGFloat { cardW * 0.088 }
    var peekOut: CGFloat { W * 0.092 }
    var tabW: CGFloat { cardW * 0.55 }
    var tabH: CGFloat { cardH * 0.70 }

    func keyCenter(_ k: Int) -> CGPoint {
        if k == 0 { return CGPoint(x: W * 0.5, y: H * (0.335 + 3 * 0.128)) }
        let row = (9 - k) / 3
        let col = (9 - k) % 3
        return CGPoint(x: W * (0.17 + 0.33 * CGFloat(col)), y: H * (0.335 + 0.128 * CGFloat(row)))
    }
}

@inline(__always) private func peelLerp(_ a: CGFloat, _ b: CGFloat, _ t: CGFloat) -> CGFloat { a + (b - a) * t }
@inline(__always) private func peelClamp01(_ x: Double) -> Double { min(max(x, 0), 1) }
@inline(__always) private func peelSmooth(_ a: Double, _ b: Double, _ x: Double) -> Double {
    let t = peelClamp01((x - a) / (b - a)); return t * t * (3 - 2 * t)
}

// MARK: - Card

private struct PeelCardView: View {
    let info: PeelCardInfo
    let active: Double
    let L: PeelLayout

    var body: some View {
        let m = 0.26 + 0.74 * active
        let c = Color(red: 1 + (info.color.0 - 1) * m,
                      green: 1 + (info.color.1 - 1) * m,
                      blue: 1 + (info.color.2 - 1) * m)
        let base = Color(red: info.color.0, green: info.color.1, blue: info.color.2)
        RoundedRectangle(cornerRadius: L.radius, style: .continuous)
            .fill(c)
            .overlay(alignment: .topTrailing) {
                Text("**** **** **** \(info.number)")
                    .font(.system(size: L.W * 0.031, weight: .bold, design: .monospaced))
                    .foregroundStyle(.white.opacity(0.95))
                    .padding(.top, L.cardH * 0.075)
                    .padding(.trailing, L.cardW * 0.11)
            }
            .overlay(alignment: .bottomLeading) {
                Text(info.balance)
                    .font(.system(size: L.W * 0.049, weight: .bold, design: .monospaced))
                    .foregroundStyle(.white)
                    .padding(.bottom, L.cardH * 0.075)
                    .padding(.leading, L.cardW * 0.11)
            }
            .frame(width: L.cardW, height: L.cardH)
            .shadow(color: base.opacity(0.22 * active), radius: 16, x: 0, y: 10)
    }
}

// MARK: - Keypad

private struct PeelKeypadView: View {
    let L: PeelLayout
    let sim: PeelSim
    let bright: Double

    var titleText: String {
        if sim.typed.isEmpty { return "输入卡号" }
        var out = ""
        for (i, ch) in sim.typed.enumerated() {
            if i > 0 && i % 4 == 0 { out.append(" ") }
            out.append(ch)
        }
        return out
    }

    var body: some View {
        let fg = 0.38 + 0.62 * bright
        ZStack(alignment: .topLeading) {
            Text(titleText)
                .font(.system(size: L.W * (sim.typed.isEmpty ? 0.040 : 0.052),
                              weight: sim.typed.isEmpty ? .regular : .medium, design: sim.typed.isEmpty ? .default : .monospaced))
                .foregroundStyle(.white.opacity((sim.typed.isEmpty ? 0.72 : 1.0) * fg))
                .position(x: L.W * 0.5, y: L.H * 0.215)

            // 输入进度细线
            let prog = CGFloat(min(sim.typed.count, 16)) / 16
            Capsule()
                .fill(.white.opacity(0.10 * fg))
                .frame(width: L.W * 0.44, height: 2)
                .position(x: L.W * 0.5, y: L.H * 0.252)
            Capsule()
                .fill(Color(red: 0.933, green: 0.510, blue: 0.220).opacity(0.95 * fg))
                .frame(width: max(0.001, L.W * 0.44 * prog), height: 2)
                .position(x: L.W * 0.28 + L.W * 0.22 * prog, y: L.H * 0.252)

            ForEach(0..<10, id: \.self) { k in
                let c = L.keyCenter(k)
                let age = sim.now - sim.keyTimes[k]
                let pulse = age < 0 ? 0 : exp(-age * 5.5)
                let ring = age < 0 ? 0 : min(age * 3.2, 1)
                ZStack {
                    Circle()
                        .fill(.white.opacity(0.16 * pulse))
                        .frame(width: L.W * 0.21, height: L.W * 0.21)
                        .scaleEffect(0.72 + 0.42 * ring)
                    Text("\(k)")
                        .font(.system(size: L.W * 0.078, weight: .regular, design: .monospaced))
                        .foregroundStyle(.white.opacity(fg))
                        .scaleEffect(1 - 0.20 * exp(-max(age, 0) * 11) + 0.10 * pulse)
                }
                .position(c)
            }
        }
        .frame(width: L.W, height: L.H, alignment: .topLeading)
    }
}
