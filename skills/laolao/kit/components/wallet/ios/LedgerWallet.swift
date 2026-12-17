import SwiftUI

// 需要 iOS 17 及以上
import UIKit

/// 账本卡包（记账 app 例子）：几张账户卡叠在一起，往下拉会像扇子一样弹开；点一张卡，它升到顶上，其他卡沉下去，底部滑出「最近账单」
/// 点左上角 × 或再点这张卡收回；选中后往下拖也能收回。没人碰时 5.5 秒演示一轮
struct LedgerWallet: View {
    var autoplay = true
    @State private var model = LedgerWalletModel()

    var body: some View {
        GeometryReader { geo in
            TimelineView(.animation) { ctx in
                let _ = model.layout(size: geo.size, top: max(geo.safeAreaInsets.top, 20))
                let _ = model.step(now: ctx.date.timeIntervalSinceReferenceDate, autoplay: autoplay)
                scene(model)
            }
        }
    }

    @ViewBuilder
    private func scene(_ m: LedgerWalletModel) -> some View {
        let p = m.sheet, pc = min(1, max(0, p))
        ZStack(alignment: .topLeading) {
            LinearGradient(colors: [Color(red: 0.925, green: 0.925, blue: 0.94), Color(red: 0.885, green: 0.89, blue: 0.91)],
                           startPoint: .top, endPoint: .bottom)
            Canvas { g, size in   // 卡堆下面一层很淡的彩色光
                let d = min(size.width, size.height) * 0.9
                for (i, c) in [LedgerSkin.all[0].c0, LedgerSkin.all[3].c0, LedgerSkin.all[1].c1].enumerated() {
                    let ctr = CGPoint(x: size.width * (0.2 + 0.3 * CGFloat(i)), y: size.height * 0.86)
                    g.fill(Path(ellipseIn: CGRect(x: ctr.x - d / 2, y: ctr.y - d / 2, width: d, height: d)),
                           with: .radialGradient(Gradient(colors: [c.opacity(0.22), c.opacity(0)]), center: ctr, startRadius: 0, endRadius: d / 2))
                }
            }
            .opacity(Double(1 - pc))

            LedgerBills(tint: LedgerSkin.all[m.lastSelected].tint, progress: pc)
                .frame(width: m.W, height: max(100, m.H - m.sheetTop + 60), alignment: .top)
                .offset(y: m.sheetTop + (1 - p) * (m.H - m.sheetTop + 40))

            ForEach(0..<m.n, id: \.self) { i in
                let tilt = min(16, max(-16, -m.ys[i].v * 0.011))   // 卡片移动越快，绕横轴倾斜越多
                LedgerCard(skin: LedgerSkin.all[i], tilt: tilt)
                    .frame(width: m.cardW, height: m.cardH)
                    .scaleEffect(m.scales[i].x)
                    .rotation3DEffect(.degrees(Double(tilt)), axis: (x: 1, y: 0, z: 0), anchor: .center, perspective: 0.55)
                    .shadow(color: .black.opacity(0.22), radius: 9, x: 0, y: -3)
                    .offset(x: 16, y: m.ys[i].x)
            }

            LedgerHeader(progress: pc)
                .frame(width: m.W - 32, height: 40)
                .offset(x: 16, y: m.top + 4 + min(400, max(-20, m.pull)) * 0.12 * (1 - pc))

            Circle()   // 演示时的「手指」
                .fill(.white.opacity(0.55))
                .overlay(Circle().stroke(.black.opacity(0.28), lineWidth: 1.5))
                .frame(width: 38, height: 38)
                .scaleEffect(m.dotScale).opacity(Double(m.dotAlpha))
                .offset(x: m.dot.x - 19, y: m.dot.y - 19)
                .allowsHitTesting(false)
        }
        .frame(width: m.W, height: m.H, alignment: .topLeading)
        .clipped()
        .contentShape(Rectangle())
        .gesture(
            DragGesture(minimumDistance: 0, coordinateSpace: .local)
                .onChanged { g in
                    let now = Date().timeIntervalSinceReferenceDate
                    if hypot(g.translation.width, g.translation.height) > 9 { m.userDrag(g.translation.height, now: now) } else { m.userTouch(now: now) }
                }
                .onEnded { g in m.userEnd(start: g.startLocation, translation: g.translation, now: Date().timeIntervalSinceReferenceDate) }
        )
    }
}

struct LedgerSkin {
    let kind: String, name: String, amount: String
    let c0: Color, c1: Color, orb: Color, tint: Color
    let glyph: Int

    static let all: [LedgerSkin] = [
        LedgerSkin(kind: "日常", name: "生活开销", amount: "¥ 2,486.30",
                   c0: Color(red: 0.56, green: 0.90, blue: 0.68), c1: Color(red: 0.08, green: 0.62, blue: 0.56),
                   orb: Color(red: 0.85, green: 1.0, blue: 0.80), tint: Color(red: 0.10, green: 0.66, blue: 0.56), glyph: 0),
        LedgerSkin(kind: "旅行", name: "旅行基金", amount: "¥ 8,600.00",
                   c0: Color(red: 0.15, green: 0.06, blue: 0.36), c1: Color(red: 0.62, green: 0.42, blue: 0.95),
                   orb: Color(red: 0.95, green: 0.60, blue: 0.95), tint: Color(red: 0.45, green: 0.28, blue: 0.82), glyph: 1),
        LedgerSkin(kind: "零钱", name: "零钱包", amount: "¥ 326.80",
                   c0: Color(red: 0.06, green: 0.06, blue: 0.08), c1: Color(red: 0.22, green: 0.22, blue: 0.28),
                   orb: Color(red: 0.55, green: 0.58, blue: 0.70), tint: Color(red: 0.16, green: 0.16, blue: 0.20), glyph: 2),
        LedgerSkin(kind: "人情", name: "人情往来", amount: "¥ 1,200.00",
                   c0: Color(red: 1.00, green: 0.66, blue: 0.34), c1: Color(red: 0.93, green: 0.25, blue: 0.46),
                   orb: Color(red: 1.0, green: 0.92, blue: 0.62), tint: Color(red: 0.94, green: 0.38, blue: 0.40), glyph: 3),
        LedgerSkin(kind: "储蓄", name: "存钱计划", amount: "¥ 23,500.00",
                   c0: Color(red: 0.10, green: 0.19, blue: 0.52), c1: Color(red: 0.50, green: 0.68, blue: 0.96),
                   orb: Color(red: 0.80, green: 0.90, blue: 1.0), tint: Color(red: 0.20, green: 0.36, blue: 0.78), glyph: 4)
    ]
}

struct LedgerSpring {
    var x: CGFloat = 0, v: CGFloat = 0
    mutating func step(to t: CGFloat, k: CGFloat, c: CGFloat, dt: CGFloat) {
        v += (-k * (x - t) - c * v) * dt
        x += v * dt
    }
}

/// 物理和演示脚本：每张卡一根弹簧，越下面的卡越「懒」，拉动时像扇子一样张开
final class LedgerWalletModel {
    let n = LedgerSkin.all.count
    var ys: [LedgerSpring]
    var scales: [LedgerSpring]
    var sheet: CGFloat = 0, sheetV: CGFloat = 0
    var W: CGFloat = 0, H: CGFloat = 0, top: CGFloat = 20
    var selected: Int? = nil
    var lastSelected = 1
    var pull: CGFloat = 0
    private var auto = true, script: Double = 0, lastTime: Double? = nil
    private var idleAt: Double = 0, didReset = false, ready = false
    var dot: CGPoint = .zero, dotAlpha: CGFloat = 0, dotScale: CGFloat = 1
    private let haptic = UIImpactFeedbackGenerator(style: .light)

    init() {
        ys = Array(repeating: LedgerSpring(), count: LedgerSkin.all.count)
        scales = Array(repeating: LedgerSpring(x: 1, v: 0), count: LedgerSkin.all.count)
    }

    var cardW: CGFloat { W - 32 }
    var cardH: CGFloat { (cardW * 0.62).rounded() }
    var selY: CGFloat { top + 54 }
    var sheetTop: CGFloat { selY + cardH + 22 }
    func baseY(_ i: Int) -> CGFloat { top + 56 + CGFloat(i) * 58 }   // 叠着时每张露出 58

    func target(_ i: Int) -> CGFloat {
        if let s = selected {
            if i == s { return selY + max(0, pull) * 0.6 }
            return H + 30 + CGFloat(i < s ? i : i - 1) * 26   // 其他卡沉到下面
        }
        let f: CGFloat = pull >= 0 ? 0.25 + 0.2 * CGFloat(i) : 0.12 + 0.06 * CGFloat(i)
        return baseY(i) + pull * f
    }

    func layout(size: CGSize, top t: CGFloat) {
        W = size.width; H = size.height; top = t
        if !ready { ready = true; for i in 0..<n { ys[i].x = target(i) } }
    }

    private func select(_ i: Int, byUser: Bool = false) {
        selected = i; lastSelected = i; pull = 0
        scales[i].v -= 1.6
        if byUser { haptic.impactOccurred() }
    }
    private func deselect() {
        if let s = selected { scales[s].v -= 0.9 }
        selected = nil; pull = 0
    }
    private func hit(_ p: CGPoint) -> Int? {
        guard p.x > 16, p.x < W - 16 else { return nil }
        for i in stride(from: n - 1, through: 0, by: -1) where p.y >= ys[i].x && p.y <= ys[i].x + cardH { return i }
        return nil
    }

    // MARK: 手势
    func userTouch(now: Double) {
        if auto { auto = false; dotAlpha = 0; pull = 0 }
        idleAt = now; didReset = false
    }
    func userDrag(_ h: CGFloat, now: Double) {
        userTouch(now: now)
        let lim: CGFloat = 260
        pull = (h >= 0 ? 1 : -1) * lim * (1 - 1 / (abs(h) / lim * 0.9 + 1))   // 橡皮筋
    }
    func userEnd(start: CGPoint, translation t: CGSize, now: Double) {
        userTouch(now: now)
        if hypot(t.width, t.height) < 9 {
            if selected != nil {
                let onClose = start.y < top + 50 && start.x < 70
                if onClose || hit(start) == selected { deselect() }
            } else if let i = hit(start) {
                select(i, byUser: true)
            }
        } else if selected != nil, t.height > 70 {
            deselect()
        }
        pull = 0
    }

    // MARK: 演示脚本（5.5 秒一轮）
    private func crossed(_ t: Double, _ a: Double, _ b: Double) -> Bool { a < t && b >= t }

    private func tap(_ t: Double, _ s: Double, _ a: Double, _ b: Double, _ at: CGPoint, _ act: () -> Void) {
        if s >= t - 0.16 && s < t + 0.2 {
            dot = at
            let d = s - t
            if d < 0 { dotAlpha = CGFloat(min(1, max(0, (d + 0.16) / 0.1))); dotScale = 1.25 - 0.4 * CGFloat((d + 0.16) / 0.16) }
            else { dotAlpha = CGFloat(min(1, max(0, 1 - d / 0.2))); dotScale = 0.85 + CGFloat(d) * 3 }
        }
        if crossed(t, a, b) { act() }
    }

    private func runScript(_ a: Double, _ b: Double) {
        let s = b
        if s >= 0.35 && s < 1.12 {   // 先往下拉一把
            let u = min(1, max(0, (s - 0.40) / 0.52)), e = 1 - pow(1 - u, 3)
            pull = 165 * CGFloat(e)
            dot = CGPoint(x: W * 0.52, y: baseY(2) + 30 + pull * 0.65)
            dotAlpha = CGFloat(min(1, (s - 0.35) / 0.08)); dotScale = 1
        } else if crossed(1.12, a, b) {
            pull = 0
        }
        if s >= 1.12 && s < 1.3 { dotAlpha = CGFloat(max(0, 1 - (s - 1.12) / 0.14)); dotScale = 1 + CGFloat((s - 1.12) * 2) }
        tap(1.80, s, a, b, CGPoint(x: W * 0.46, y: baseY(1) + 30)) { select(1) }
        tap(3.02, s, a, b, CGPoint(x: 36, y: top + 24)) { deselect() }
        tap(3.62, s, a, b, CGPoint(x: W * 0.58, y: baseY(3) + 30)) { select(3) }
        tap(4.70, s, a, b, CGPoint(x: 36, y: top + 24)) { deselect() }
    }

    func step(now: Double, autoplay: Bool) {
        guard let last = lastTime else { lastTime = now; auto = autoplay; return }
        let raw = max(0, min(0.1, now - last))
        lastTime = now
        if auto {
            var b = script + raw
            if b >= 5.5 { runScript(script, 5.5); b -= 5.5; dotAlpha = 0; runScript(-0.0001, b) } else { runScript(script, b) }
            script = b
        } else if autoplay {   // 停手 3.2 秒收回，4.1 秒后接着演示
            let idle = now - idleAt
            if idle > 3.2 && !didReset { didReset = true; deselect() }
            if idle > 4.1 { auto = true; script = 0 }
        }
        let sub = max(1, Int((raw * 240).rounded(.up))), dt = CGFloat(raw) / CGFloat(sub)
        for _ in 0..<sub {
            for i in 0..<n {
                let isSel = selected == i
                let k: CGFloat = isSel ? 210 : (selected != nil ? 150 - CGFloat(i) * 8 : 230 - CGFloat(i) * 16)
                let c: CGFloat = isSel ? 21 : (selected != nil ? 21 : 23 - CGFloat(i) * 0.8)
                ys[i].step(to: target(i), k: k, c: c, dt: dt)
                scales[i].step(to: 1, k: 320, c: 20, dt: dt)
            }
            sheetV += (-190 * (sheet - (selected != nil ? 1 : 0)) - 23 * sheetV) * dt
            sheet += sheetV * dt
        }
    }
}

private struct LedgerHeader: View {
    let progress: CGFloat
    var body: some View {
        ZStack {
            HStack(spacing: 10) {
                Text("账本").font(.system(size: 30, weight: .bold, design: .rounded)).foregroundStyle(Color.ink)
                Spacer()
                pill("plus"); pill("magnifyingglass"); pill("ellipsis")
            }
            .opacity(Double(min(1, max(0, 1 - progress * 1.6))))
            .offset(y: -10 * progress)
            HStack { pill("xmark"); Spacer(); pill("chart.bar.fill") }
                .opacity(Double(min(1, max(0, progress * 1.6 - 0.6))))
                .scaleEffect(0.8 + 0.2 * progress)
        }
    }
    private func pill(_ name: String) -> some View {
        Circle().fill(.white).frame(width: 36, height: 36)
            .shadow(color: .black.opacity(0.08), radius: 4, y: 1)
            .overlay(Image(systemName: name).font(.system(size: 14, weight: .semibold)).foregroundStyle(Color.ink.opacity(0.9)))
    }
}

private struct LedgerCard: View {
    let skin: LedgerSkin, tilt: CGFloat
    var body: some View {
        let shape = RoundedRectangle(cornerRadius: 20, style: .continuous)
        ZStack {
            LinearGradient(colors: [skin.c0, skin.c1], startPoint: .topLeading, endPoint: .bottomTrailing)
            Canvas { g, size in   // 两个装饰圆
                let d = min(size.width, size.height), r1 = d * 1.55
                let c1 = CGPoint(x: size.width * 0.72, y: size.height * 0.30 + r1 / 2)
                g.fill(Path(ellipseIn: CGRect(x: c1.x - r1 / 2, y: c1.y - r1 / 2, width: r1, height: r1)),
                       with: .linearGradient(Gradient(colors: [skin.orb.opacity(0.42), skin.orb.opacity(0.04)]),
                                             startPoint: CGPoint(x: c1.x + r1 / 2, y: c1.y - r1 / 2), endPoint: CGPoint(x: c1.x - r1 / 2, y: c1.y + r1 / 3)))
                let r2 = d * 0.9, c2 = CGPoint(x: size.width * 0.08, y: size.height * 1.05)
                g.fill(Path(ellipseIn: CGRect(x: c2.x - r2 / 2, y: c2.y - r2 / 2, width: r2, height: r2)), with: .color(skin.orb.opacity(0.10)))
            }
            LinearGradient(stops: [.init(color: .white.opacity(0), location: 0), .init(color: .white.opacity(0.22), location: 0.5), .init(color: .white.opacity(0), location: 1)],
                           startPoint: UnitPoint(x: 0.5, y: 0.1 - tilt / 28), endPoint: UnitPoint(x: 0.5, y: 0.7 - tilt / 28))
                .blendMode(.plusLighter)
                .opacity(Double(abs(tilt) / 16) * 0.9 + 0.08)   // 一道跟着倾斜移动的反光
            VStack(alignment: .leading, spacing: 0) {
                HStack {
                    Text(skin.kind).font(.system(size: 13, weight: .heavy, design: .monospaced)).kerning(1.5)
                    Spacer()
                    LedgerGlyph(kind: skin.glyph).frame(width: 30, height: 30)
                }
                .frame(height: 30)
                Spacer()
                Text(skin.name).font(.system(size: 15, weight: .semibold))
                Text(skin.amount).font(.system(size: 15, weight: .medium, design: .monospaced)).opacity(0.85).padding(.top, 4)
            }
            .foregroundStyle(.white)
            .padding(.horizontal, 18).padding(.top, 14).padding(.bottom, 18)
        }
        .clipShape(shape)
        .overlay(shape.strokeBorder(LinearGradient(colors: [.white.opacity(0.55), .white.opacity(0.05)], startPoint: .top, endPoint: .bottom), lineWidth: 1))
    }
}

private struct LedgerGlyph: View {
    let kind: Int
    var body: some View {
        Canvas { g, size in
            let d = min(size.width, size.height), o = CGPoint(x: (size.width - d) / 2, y: (size.height - d) / 2)
            let white = GraphicsContext.Shading.color(.white)
            func pt(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: o.x + x * d, y: o.y + y * d) }
            switch kind {
            case 0:   // 圆环 + 圆点
                g.stroke(Path(ellipseIn: CGRect(x: o.x + d * 0.12, y: o.y + d * 0.12, width: d * 0.76, height: d * 0.76)), with: white, lineWidth: d * 0.11)
                g.fill(Path(ellipseIn: CGRect(x: o.x + d * 0.38, y: o.y + d * 0.38, width: d * 0.24, height: d * 0.24)), with: white)
            case 1:   // 三角
                var p = Path(); p.move(to: pt(0.5, 0.1)); p.addLine(to: pt(0.92, 0.86)); p.addLine(to: pt(0.08, 0.86)); p.closeSubpath()
                g.stroke(p, with: white, style: StrokeStyle(lineWidth: d * 0.11, lineJoin: .round))
            case 2:   // 镂空菱形
                var p = Path()
                p.move(to: pt(0.5, 0.06)); p.addLine(to: pt(0.94, 0.5)); p.addLine(to: pt(0.5, 0.94)); p.addLine(to: pt(0.06, 0.5)); p.closeSubpath()
                p.move(to: pt(0.5, 0.3)); p.addLine(to: pt(0.3, 0.5)); p.addLine(to: pt(0.5, 0.7)); p.addLine(to: pt(0.7, 0.5)); p.closeSubpath()
                g.fill(p, with: white, style: FillStyle(eoFill: true))
            case 3:   // 四根柱子
                for i in 0..<4 {
                    let h = d * (0.35 + 0.18 * CGFloat(i))
                    g.fill(Path(roundedRect: CGRect(x: o.x + d * (0.08 + 0.23 * CGFloat(i)), y: o.y + d * 0.92 - h, width: d * 0.15, height: h), cornerRadius: d * 0.075), with: white)
                }
            default:  // 四个圆点
                for i in 0..<2 { for j in 0..<2 {
                    let s = d * (i == j ? 0.36 : 0.24), c = pt(0.27 + 0.46 * CGFloat(i), 0.27 + 0.46 * CGFloat(j))
                    g.fill(Path(ellipseIn: CGRect(x: c.x - s / 2, y: c.y - s / 2, width: s, height: s)), with: white)
                } }
            }
        }
    }
}

private struct LedgerBills: View {
    let tint: Color, progress: CGFloat
    static let rows: [(String, String, String, String)] = [
        ("fork.knife", "午饭 · 街角面馆", "今天 12:18", "−32.00"),
        ("tram.fill", "地铁通勤", "今天 08:41", "−6.00"),
        ("cart.fill", "超市采购", "昨天 19:05", "−186.40"),
        ("banknote.fill", "工资到账", "周五 10:00", "+12,800.00"),
        ("film.fill", "电影票", "周四 20:30", "−78.00"),
        ("cross.case.fill", "药店", "周三 18:12", "−45.50"),
        ("book.closed.fill", "周末书店", "周二 15:03", "−112.00")
    ]
    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Capsule().fill(.black.opacity(0.14)).frame(width: 38, height: 5).frame(maxWidth: .infinity).padding(.top, 8)
            Text("最近账单").font(.system(size: 20, weight: .bold, design: .rounded)).foregroundStyle(Color.ink)
                .padding(.top, 14).padding(.bottom, 8)
            ForEach(0..<Self.rows.count, id: \.self) { i in
                let r = Self.rows[i]
                let a = Double(min(1, max(0, progress * 1.9 - CGFloat(i) * 0.12)))   // 一行一行依次浮上来
                HStack(spacing: 12) {
                    RoundedRectangle(cornerRadius: 11, style: .continuous).fill(tint.opacity(0.14)).frame(width: 40, height: 40)
                        .overlay(Image(systemName: r.0).font(.system(size: 16, weight: .semibold)).foregroundStyle(tint))
                    VStack(alignment: .leading, spacing: 3) {
                        Text(r.1).font(.system(size: 16, weight: .semibold)).foregroundStyle(Color.ink).lineLimit(1)
                        Text(r.2).font(.system(size: 12)).foregroundStyle(.black.opacity(0.4))
                    }
                    Spacer()
                    Text(r.3).font(.system(size: 16, weight: .semibold, design: .monospaced))
                        .foregroundStyle(r.3.hasPrefix("+") ? Color(red: 0.10, green: 0.62, blue: 0.45) : Color.ink)
                }
                .frame(height: 58)
                .overlay(alignment: .bottom) { Rectangle().fill(.black.opacity(0.06)).frame(height: 1).padding(.leading, 52) }
                .opacity(a)
                .offset(y: CGFloat(1 - a) * 18)
            }
            Spacer(minLength: 0)
        }
        .padding(.horizontal, 20)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        .background(RoundedRectangle(cornerRadius: 28, style: .continuous).fill(.white).shadow(color: .black.opacity(0.10), radius: 14, y: -4))
    }
}
