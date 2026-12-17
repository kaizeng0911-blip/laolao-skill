import SwiftUI

// 需要 iOS 17 及以上
/// 喝水打卡（水波计数器）：每点一下喝一杯，数字像滚轮一样往上翻、水位涨一格、点的位置荡开涟漪冒气泡
/// 数字露在水面上是蓝色，泡在水里变白；满 8 杯再点会把水放掉。拖动可以拨动水面，松手会回弹
/// 没人碰时 5.33 秒演示一轮（1 → 8 再放水）；停手 3.2 秒后自动放水
struct WaterCounter: View {
    var autoplay = true
    @StateObject private var model = WaterModel()
    @State private var tapCount = 0

    private let water = Color(red: 0.063, green: 0.651, blue: 0.812)
    private let waterBack = Color(red: 0.36, green: 0.80, blue: 0.90)
    private let waterDeep = Color(red: 0.05, green: 0.60, blue: 0.78)

    var body: some View {
        GeometryReader { geo in
            TimelineView(.animation) { tl in
                let t = model.now(tl.date)
                Canvas(rendersAsynchronously: false) { ctx, size in draw(&ctx, size, t) }
            }
            .background(Color.white)
            .contentShape(Rectangle())
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { g in
                        if hypot(g.translation.width, g.translation.height) > 10 { model.dragMove(model.now(Date()), g.location) }
                    }
                    .onEnded { g in
                        let t = model.now(Date())
                        if model.dragPoint != nil { model.dragEnd(t, height: geo.size.height) }
                        else { model.tap(t, x: g.location.x / max(geo.size.width, 1)); tapCount += 1 }
                    }
            )
        }
        .sensoryFeedback(.impact(weight: .light), trigger: tapCount)
        .onAppear { model.autoplay = autoplay }
    }

    private func draw(_ ctx: inout GraphicsContext, _ size: CGSize, _ t: Double) {
        let W = size.width, H = size.height
        let (script, tl) = model.current(t)
        let st = waterEvaluate(script, tl)
        let baseY = H * (1 - waterLevel(st.lv))
        let w1 = 2 * Double.pi * 2 * t / WaterTime.loop, w2 = 2 * Double.pi * 3 * t / WaterTime.loop
        let amp = W * (0.024 + 0.020 * min(st.energy, 1.5))   // 点完会更晃
        let dragP = model.dragPoint, dragRamp = min(1, (t - model.dragDown) / 0.18)
        let relTau = t - model.releaseTime
        let relAmp = relTau > 0 && relTau < 2.2 ? model.releasePull * exp(-2.6 * relTau) * cos(11 * relTau) : 0

        func surface(_ x: Double, _ phase: Double, _ k: Double) -> Double {
            let u = x / W
            var y = baseY + amp * k * (0.72 * sin(2 * .pi * u / 1.22 + w1 + phase) + 0.36 * sin(2 * .pi * u / 0.68 - w2 + phase * 1.7))
            for tap in script.taps {   // 点的位置荡开一圈涟漪
                let tau = tl - tap.t
                if tau <= 0 || tau > 1.3 { continue }
                let dx = u - tap.x, spread = 0.16 + 0.75 * tau
                y += W * 0.026 * k * waterWindow(tau / 1.3) * exp(-(dx * dx) / (spread * spread)) * cos(12 * tau)
            }
            if let p = dragP { let dx = (x - p.x) / (W * 0.24); y += waterPull(p.y, baseY) * dragRamp * exp(-dx * dx) * k }
            if relAmp != 0 { let dx = (x - model.releasePoint.x) / (W * (0.24 + 0.25 * relTau)); y += relAmp * exp(-dx * dx) * k }
            return y
        }
        func wave(_ phase: Double, _ k: Double, _ lift: Double) -> Path {
            var p = Path()
            p.move(to: CGPoint(x: -2, y: H + 4))
            var x = -2.0
            while x <= W + 4 { p.addLine(to: CGPoint(x: x, y: surface(x, phase, k) - lift)); x += 3 }
            p.addLine(to: CGPoint(x: W + 4, y: H + 4)); p.closeSubpath()
            return p
        }
        let front = wave(0, 1, 0)
        let back = wave(2.3, 1.15, W * 0.008 + amp * 0.22)

        // 数字滚轮：当前数和下一个数上下错开，越远越淡越小
        let fontSize = W * 0.50, cy = H * 0.415
        let font = Font.system(size: fontSize, weight: .black).width(.expanded)
        func digits(_ c: GraphicsContext, _ color: Color) {
            let lo = Int(floor(st.v))
            for n in [lo, lo + 1] {
                let d = Double(n) - st.v, a = max(0, 1 - abs(d) * 1.45)
                if a <= 0.01 || n < 0 { continue }
                var g = c
                g.opacity = a * a * (3 - 2 * a)
                let s = 1 - 0.22 * abs(d)
                g.translateBy(x: W / 2, y: cy + d * fontSize * 0.62)
                g.scaleBy(x: s, y: s)
                g.draw(g.resolve(Text("\(n)").font(font).foregroundColor(color)), at: .zero, anchor: .center)
            }
        }

        digits(ctx, water)                                                   // 1. 水面以上：蓝色数字
        ctx.fill(back, with: .color(waterBack.opacity(0.42)))                // 2. 后面一层浅色浪
        ctx.fill(front, with: .linearGradient(Gradient(colors: [water, waterDeep]),
                                              startPoint: CGPoint(x: 0, y: baseY), endPoint: CGPoint(x: 0, y: H)))   // 3. 前面的水
        var inWater = ctx                                                    // 4. 水下：气泡 + 白色数字
        inWater.clip(to: front)
        for (i, tap) in script.taps.enumerated() {
            let tau = tl - tap.t
            if tau <= 0 || tau > 1.5 { continue }
            for j in 0..<5 {
                let h1 = waterHash(Double(i) * 7.13 + Double(j) * 3.71 + tap.x * 5)
                let h2 = waterHash(Double(i) * 1.37 + Double(j) * 9.19 + 4.2)
                let h3 = waterHash(Double(j) * 5.77 + Double(i) * 2.9 + 1.1)
                let u = (tau - h3 * 0.15) / (0.85 + 0.6 * h2)
                if u <= 0 || u >= 1 { continue }
                let x = tap.x * W + (h1 - 0.5) * W * 0.5 + sin(tau * 6 + h2 * 9) * 5
                let y = H + 12 - (H + 12 - baseY) * (1 - (1 - u) * (1 - u)) * (0.75 + 0.25 * h3)
                let r = 2.5 + 5.5 * h2
                var b = inWater
                b.opacity = sin(.pi * u) * 0.24
                b.fill(Path(ellipseIn: CGRect(x: x - r, y: y - r, width: 2 * r, height: 2 * r)), with: .color(.white))
            }
        }
        digits(inWater, .white)

        // 5. 按钮：白色胶囊，按下缩 5%、阴影变淡
        let bw = min(W * 0.42, 190.0), bh = bw * 0.215, bs = 1 - 0.05 * st.press
        var bc = ctx
        bc.translateBy(x: W / 2, y: H * 0.868); bc.scaleBy(x: bs, y: bs)
        let cap = Path(roundedRect: CGRect(x: -bw / 2, y: -bh / 2, width: bw, height: bh), cornerRadius: bh / 2, style: .continuous)
        var sh = bc
        sh.opacity = 1 - 0.62 * st.press
        sh.addFilter(.shadow(color: Color(red: 0.0, green: 0.25, blue: 0.4).opacity(0.16), radius: 9, x: 0, y: 3))
        sh.fill(cap, with: .color(.white))
        var tc = bc
        tc.opacity = 1 - 0.55 * st.press
        tc.draw(tc.resolve(Text("喝一杯水").font(.system(size: bh * 0.40, weight: .heavy)).foregroundColor(Color(red: 0.07, green: 0.09, blue: 0.12))),
                at: .zero, anchor: .center)
    }
}

// MARK: - 纯函数时间线：给一个时间就能算出这一帧

private enum WaterTime {
    static let loop = 16.0 / 3.0    // 演示一轮 5.33 秒
    static let drain = 0.8          // 放水 0.8 秒
    static let idle = 3.2           // 停手 3.2 秒后放水
    static let tail = 1.1           // 放完水再等 1.1 秒
}

private struct WaterTap { var t: Double; var x: Double; var dLv: Double; var dV: Double }
private struct WaterScript { var startLv = 1.0; var startV = 1.0; var taps: [WaterTap] = []; var drainT: Double? = nil }
private struct WaterSample { var lv = 1.0; var v = 1.0; var energy = 0.0; var press = 0.0 }

private func waterSpring(_ tau: Double, omega: Double, zeta: Double) -> Double {
    if tau <= 0 { return 0 }
    let wd = omega * (1 - zeta * zeta).squareRoot()
    return 1 - exp(-zeta * omega * tau) * (cos(wd * tau) + zeta * omega / wd * sin(wd * tau))
}
private func waterSmooth(_ u: Double) -> Double { let x = min(max(u, 0), 1); return x * x * x * (x * (x * 6 - 15) + 10) }
private func waterWindow(_ u: Double) -> Double { u <= 0 || u >= 1 ? 0 : min(u / 0.08, 1) * (1 - u) * (1 - u) }
private func waterHash(_ x: Double) -> Double { let s = sin(x * 127.1 + 311.7) * 43758.5453; return s - floor(s) }
/// 1 杯 10%，每杯涨 11.1%
private func waterLevel(_ lv: Double) -> Double { 0.10 + (min(lv, 8) - 1) * 0.111 + max(0, lv - 8) * 0.22 }
/// 拖动水面的橡皮筋，最多 90
private func waterPull(_ fingerY: Double, _ base: Double) -> Double { 90 * tanh((fingerY - base) / 90) }

private func waterRaw(_ s: WaterScript, _ t: Double) -> (Double, Double) {
    var lv = s.startLv, v = s.startV
    for tap in s.taps where t > tap.t {
        lv += tap.dLv * waterSpring(t - tap.t, omega: 9.5, zeta: 0.42)   // 水位会晃
        v += tap.dV * waterSpring(t - tap.t, omega: 21, zeta: 0.62)      // 数字更利落
    }
    return (lv, v)
}

private func waterEvaluate(_ s: WaterScript, _ t: Double) -> WaterSample {
    var out = WaterSample()
    if let d = s.drainT, t >= d {
        let (l0, v0) = waterRaw(s, d), u = (t - d) / WaterTime.drain
        out.lv = l0 + (1 - l0) * waterSmooth(u)
        out.v = v0 + (1 - v0) * waterSmooth(u * 1.04)
        if u < 1 { out.energy += sin(.pi * u) * 0.9 * min(1, (l0 - 1) / 3) }
    } else {
        (out.lv, out.v) = waterRaw(s, t)
    }
    for tap in s.taps {
        let tau = t - tap.t
        out.energy += waterWindow(tau / 1.25)
        if tau > 0 && tau < 0.3 { let u = tau / 0.3; out.press = max(out.press, u < 0.2 ? u / 0.2 : 1 - waterSmooth((u - 0.2) / 0.8)) }
    }
    return out
}

private let waterAuto: WaterScript = {   // 演示：1 → 8 再放水
    var s = WaterScript()
    for k in 0..<7 { s.taps.append(WaterTap(t: 0.35 + 0.48 * Double(k), x: 0.5, dLv: 1, dV: 1)) }
    s.drainT = 4.3
    return s
}()

private final class WaterModel: ObservableObject {
    let start = Date()
    var autoplay = true
    var manual: WaterScript? = nil
    var target = 1
    var lastTap: Double = -100
    var dragPoint: CGPoint? = nil
    var dragDown: Double = 0
    var releasePoint: CGPoint = .zero
    var releaseTime: Double = -100
    var releasePull: Double = 0

    func now(_ date: Date) -> Double { date.timeIntervalSince(start) }

    /// 现在该用哪段时间线：用户点过就用手动的，放完水再回到自动演示
    func current(_ t: Double) -> (WaterScript, Double) {
        if let m = manual {
            let d = m.drainT ?? (lastTap + WaterTime.idle)
            if t < d + WaterTime.tail {
                var mm = m
                if t >= d { mm.drainT = d }
                return (mm, t)
            }
            if !autoplay { manual = WaterScript(); target = 1; lastTap = .greatestFiniteMagnitude; return (manual!, t) }
            let tl = (t - (d + WaterTime.tail)).truncatingRemainder(dividingBy: WaterTime.loop)
            return (waterAuto, tl < 0 ? tl + WaterTime.loop : tl)
        }
        if !autoplay { manual = WaterScript(); lastTap = .greatestFiniteMagnitude; return (manual!, t) }
        let tl = t.truncatingRemainder(dividingBy: WaterTime.loop)
        return (waterAuto, tl)
    }

    func tap(_ t: Double, x: Double) {
        if let m = manual {
            let d = m.drainT ?? (lastTap + WaterTime.idle)
            if t < d {   // 还没放水：直接再加一杯；满了再点就放水
                if target >= 9 { manual?.drainT = t } else { manual?.taps.append(WaterTap(t: t, x: x, dLv: 1, dV: 1)); target += 1 }
                lastTap = t
                return
            }
        }
        // 其他情况：从当前画面接手
        let (s, tl) = current(t)
        let st = waterEvaluate(s, tl)
        var base = 1
        if s.drainT == nil || tl < (s.drainT ?? 0) {
            base = 1 + s.taps.filter { $0.t <= tl }.count
            if manual != nil { base = target }
        }
        let next = min(base + 1, 9)
        var ns = WaterScript()
        ns.startLv = st.lv; ns.startV = st.v
        ns.taps = [WaterTap(t: t, x: x, dLv: Double(next) - st.lv, dV: Double(next) - st.v)]
        manual = ns; target = next; lastTap = t
    }

    func dragMove(_ t: Double, _ p: CGPoint) {
        if dragPoint == nil { dragDown = t }
        dragPoint = p
    }

    func dragEnd(_ t: Double, height H: Double) {
        guard let p = dragPoint else { return }
        let (s, tl) = current(t)
        let st = waterEvaluate(s, tl)
        releasePull = waterPull(p.y, H * (1 - waterLevel(st.lv))) * min(1, (t - dragDown) / 0.18)
        releasePoint = p; releaseTime = t; dragPoint = nil
    }
}
