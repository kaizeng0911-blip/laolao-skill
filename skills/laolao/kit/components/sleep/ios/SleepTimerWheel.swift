import SwiftUI

// 需要 iOS 17 及以上
import UIKit

/// 午夜睡眠计时滚轮（白噪音 App 的「睡眠定时」）：午夜天空 + 云海。点右下角月亮按钮，面板从底部弹起、云海一起上浮；
/// 上下拖滚轮选时长（圆柱滚轮，拉过头有橡皮筋），点「开始」后左上角出现倒计时。没人碰时 5.5 秒自动循环，停手 4 秒回到演示。
/// 颜色、弹簧、布局照搬参考实现，文字换成中文
struct SleepTimerWheel: View {
    @State private var engine = SleepEngine()

    var body: some View {
        GeometryReader { geo in
            let topInset = max(Double(geo.safeAreaInsets.top), 24)
            TimelineView(.animation) { tl in
                Canvas(rendersAsynchronously: false) { ctx, size in
                    let t = tl.date.timeIntervalSinceReferenceDate
                    let W = Double(size.width), H = Double(size.height)
                    engine.layout = SleepLayout(W: W, H: H, u: min(W / 390, H / 844 * 1.05), top: topInset)
                    let snap = engine.frame(t)
                    let amb = t - (engine.t0 ?? t)
                    SleepPainter(ctx: ctx, L: engine.layout, o: snap, amb: amb).draw()
                }
            }
            .ignoresSafeArea()
            .contentShape(Rectangle())
            .gesture(
                DragGesture(minimumDistance: 0, coordinateSpace: .global)
                    .onChanged { engine.touchChanged($0) }
                    .onEnded { engine.touchEnded($0) }
            )
        }
        .background(Color.black.ignoresSafeArea())
    }
}


// MARK: - Helpers

@inline(__always) private func slClamp01(_ x: Double) -> Double { min(1, max(0, x)) }
@inline(__always) private func slSmooth(_ a: Double, _ b: Double, _ x: Double) -> Double {
    let u = slClamp01((x - a) / (b - a)); return u * u * (3 - 2 * u)
}
@inline(__always) private func slLerp(_ a: Double, _ b: Double, _ t: Double) -> Double { a + (b - a) * t }
/// 欠阻尼弹簧阶跃响应 0→1
private func slSpringStep(_ u: Double, damp: Double, freq: Double) -> Double {
    if u <= 0 { return 0 }
    if u >= 1.6 { return 1 }
    return 1 - exp(-damp * u) * (cos(freq * u) + damp / freq * sin(freq * u))
}
private func slBump(_ x: Double, _ a: Double, _ b: Double) -> Double {
    let u = (x - a) / (b - a)
    if u <= 0 || u >= 1 { return 0 }
    return sin(u * .pi)
}
private func slRGB(_ hex: UInt32, _ a: Double = 1) -> Color {
    Color(.sRGB,
          red: Double((hex >> 16) & 0xFF) / 255,
          green: Double((hex >> 8) & 0xFF) / 255,
          blue: Double(hex & 0xFF) / 255,
          opacity: a)
}
private struct SleepLCG {
    var s: UInt64
    mutating func next() -> Double {
        s = s &* 6364136223846793005 &+ 1442695040888963407
        return Double((s >> 33) & 0xFFFFFF) / Double(0xFFFFFF)
    }
}

// MARK: - Data

private struct SleepWheelOption { let label: String; let minutes: Int }
private let sleepWheelOptions: [SleepWheelOption] = [
    .init(label: "1 分钟", minutes: 1), .init(label: "5 分钟", minutes: 5),
    .init(label: "10 分钟", minutes: 10), .init(label: "15 分钟", minutes: 15),
    .init(label: "20 分钟", minutes: 20), .init(label: "25 分钟", minutes: 25),
    .init(label: "30 分钟", minutes: 30), .init(label: "45 分钟", minutes: 45),
    .init(label: "50 分钟", minutes: 50), .init(label: "55 分钟", minutes: 55),
    .init(label: "1 小时", minutes: 60), .init(label: "1 小时 30 分", minutes: 90),
    .init(label: "2 小时", minutes: 120), .init(label: "2 小时 30 分", minutes: 150),
    .init(label: "3 小时", minutes: 180),
]

private struct SleepDome { let x: Double; let r: Double; let dy: Double; let ph: Double }
private struct SleepCloudLayer { let cy: Double; let top: Color; let mid: Color; let base: Color; let rim: Color; let domes: [SleepDome] }

private let sleepCloudLayers: [SleepCloudLayer] = [
    SleepCloudLayer(cy: 0.500, top: slRGB(0x4A2390), mid: slRGB(0x321A78), base: slRGB(0x22145E), rim: slRGB(0x8A5CE0),
               domes: [SleepDome(x: 0.04, r: 0.21, dy: 0.012, ph: 0.3), SleepDome(x: 0.34, r: 0.27, dy: -0.006, ph: 1.7),
                       SleepDome(x: 0.64, r: 0.22, dy: 0.016, ph: 3.1), SleepDome(x: 0.93, r: 0.26, dy: 0.0, ph: 4.4)]),
    SleepCloudLayer(cy: 0.575, top: slRGB(0x3A2AB8), mid: slRGB(0x271C96), base: slRGB(0x1B1478), rim: slRGB(0x7B6CF2),
               domes: [SleepDome(x: -0.03, r: 0.24, dy: 0.0, ph: 2.2), SleepDome(x: 0.22, r: 0.20, dy: 0.018, ph: 0.9),
                       SleepDome(x: 0.50, r: 0.29, dy: -0.004, ph: 5.0), SleepDome(x: 0.80, r: 0.22, dy: 0.014, ph: 3.6),
                       SleepDome(x: 1.04, r: 0.21, dy: 0.0, ph: 1.2)]),
    SleepCloudLayer(cy: 0.665, top: slRGB(0x3434DC), mid: slRGB(0x2020B4), base: slRGB(0x16169A), rim: slRGB(0x7F86FF),
               domes: [SleepDome(x: 0.12, r: 0.28, dy: 0.0, ph: 4.0), SleepDome(x: 0.44, r: 0.22, dy: 0.02, ph: 2.6),
                       SleepDome(x: 0.73, r: 0.31, dy: -0.008, ph: 0.4), SleepDome(x: 1.02, r: 0.22, dy: 0.012, ph: 5.5)]),
    SleepCloudLayer(cy: 0.785, top: slRGB(0x3D48F8), mid: slRGB(0x2228D8), base: slRGB(0x181CC0), rim: slRGB(0x8E9BFF),
               domes: [SleepDome(x: -0.06, r: 0.30, dy: 0.01, ph: 1.0), SleepDome(x: 0.30, r: 0.34, dy: -0.006, ph: 3.3),
                       SleepDome(x: 0.66, r: 0.26, dy: 0.02, ph: 5.2), SleepDome(x: 0.97, r: 0.33, dy: 0.0, ph: 2.0)]),
    SleepCloudLayer(cy: 0.935, top: slRGB(0x4C60FF), mid: slRGB(0x2A38F2), base: slRGB(0x1E28DC), rim: slRGB(0xA4B4FF),
               domes: [SleepDome(x: 0.08, r: 0.35, dy: 0.0, ph: 0.0), SleepDome(x: 0.50, r: 0.39, dy: 0.012, ph: 2.9),
                       SleepDome(x: 0.93, r: 0.36, dy: -0.004, ph: 4.7)]),
]

private struct SleepStar { let x: Double; let y: Double; let r: Double; let k: Double; let ph: Double }
private let sleepStars: [SleepStar] = {
    var g = SleepLCG(s: 20261130)
    return (0..<54).map { _ in
        SleepStar(x: g.next(), y: g.next() * 0.46, r: 0.5 + g.next() * 1.1,
             k: Double(1 + Int(g.next() * 2.99)), ph: g.next() * 6.283)
    }
}()

// MARK: - Simulation

private struct SleepSnapshot {
    var s = 0.0          // 面板展开进度
    var w = 5.0          // 滚轮位置（浮点下标）
    var fabPress = 0.0
    var startPress = 0.0
    var chipAlpha = 0.0
    var chipSeconds = 60
    var ripples: [(CGPoint, Double)] = []   // (位置, 进度 0..1)
}

private struct SleepLayout {
    let W: Double, H: Double, u: Double, top: Double
    var sheetH: Double { H * 0.64 }
    func sheetTop(_ s: Double) -> Double { H - sheetH * s }
    var rowH: Double { 37 * u }
    func wheelCY(_ s: Double) -> Double { sheetTop(s) + sheetH * 0.435 }
    func startRect(_ s: Double) -> CGRect {
        let h = 48 * u, w = W - 84 * u
        return CGRect(x: (W - w) / 2, y: sheetTop(s) + sheetH - 118 * u - h / 2, width: w, height: h)
    }
    var fabSize: Double { 56 * u }
    var fabCenter: CGPoint { CGPoint(x: W - 50 * u, y: H - 92 * u) }
}

private final class SleepEngine {
    static let loop = 5.5
    var t0: Double?
    var autoStart = 0.0
    var manual = false
    var lastTouch = 0.0
    var lastT = 0.0
    var layout = SleepLayout(W: 390, H: 844, u: 1, top: 59)

    // 手动态
    var s = 0.0, sVel = 0.0, sTarget = 0.0
    var w = 5.0, wVel = 0.0, wTarget = 5.0
    var touching = false, dragging = false, dragStartW = 5.0, lastDragW = 5.0
    var chipOn = false, chipEnd = 0.0, chipAlpha = 0.0, chipSecs = 60
    var fabPressT = -10.0, startPressT = -10.0
    var taps: [(CGPoint, Double)] = []
    // 原版没有震动：滚轮每过一格轻点一下，点月亮按钮和「开始」时轻震
    private let tickHaptic = UISelectionFeedbackGenerator()
    private let tapHaptic = UIImpactFeedbackGenerator(style: .light)
    private var lastIdx = 5

    func autoSnapshot(_ p: Double) -> SleepSnapshot {
        var o = SleepSnapshot()
        let rise = slSpringStep((p - 0.40) / 0.62, damp: 6.2, freq: 5.0)
        let fu = slClamp01((p - 4.28) / 0.52)
        let fall = fu < 0.5 ? 4 * fu * fu * fu : 1 - pow(-2 * fu + 2, 3) / 2
        o.s = rise * (1 - fall)
        func seg(_ a: Double, _ d: Double, _ delta: Double) -> Double {
            delta * slSpringStep((p - a) / d, damp: 6.6, freq: 6.4)
        }
        var w = 5.0
        w += seg(1.22, 0.62, 6)     // 25 MIN → 1 HR 30 MIN
        w += seg(2.12, 0.42, -1)    // → 1 HR
        w += seg(2.66, 0.62, -9)    // → 5 MIN
        w += seg(3.40, 0.40, -1)    // → 1 MIN
        if p > 4.9 { w = 5 }
        o.w = w
        o.fabPress = slBump(p, 0.16, 0.46)
        o.startPress = slBump(p, 3.98, 4.30)
        o.chipAlpha = slSmooth(4.40, 4.66, p) * (1 - slSmooth(5.12, 5.42, p))
        o.chipSeconds = p < 5.02 ? 60 : 59
        let L = layout
        if p > 0.18 && p < 0.80 { o.ripples.append((L.fabCenter, (p - 0.18) / 0.62)) }
        if p > 4.0 && p < 4.5 {
            let r = L.startRect(o.s)
            o.ripples.append((CGPoint(x: r.midX, y: r.midY), (p - 4.0) / 0.5))
        }
        return o
    }

    func frame(_ t: Double) -> SleepSnapshot {
        if t0 == nil { t0 = t; autoStart = t; lastT = t }
        let dt = min(1.0 / 30, max(0, t - lastT)); lastT = t
        if !manual {
            let p = (t - autoStart).truncatingRemainder(dividingBy: SleepEngine.loop)
            return autoSnapshot(p)
        }
        // 物理步进（半步细分保稳定）
        for _ in 0..<2 {
            let h = dt / 2
            sVel += (190 * (sTarget - s) - 23 * sVel) * h; s += sVel * h
            if !dragging { wVel += (150 * (wTarget - w) - 21 * wVel) * h; w += wVel * h }
        }
        let idx = Int(min(Double(sleepWheelOptions.count - 1), max(0, w.rounded())))
        if idx != lastIdx { lastIdx = idx; tickHaptic.selectionChanged() }
        chipAlpha += ((chipOn ? 1 : 0) - chipAlpha) * min(1, dt * 9)
        if chipOn { chipSecs = max(0, Int(ceil(chipEnd - t))); if chipEnd - t <= 0 { chipOn = false } }
        taps.removeAll { t - $0.1 > 0.6 }
        // 闲置后回到自动循环
        if !touching && t - lastTouch > 4.0 {
            sTarget = 0; chipOn = false
            if s < 0.004 && abs(sVel) < 0.02 && chipAlpha < 0.02 {
                manual = false; autoStart = t; w = 5; wTarget = 5; wVel = 0; s = 0; sVel = 0
                return autoSnapshot(0)
            }
        }
        var o = SleepSnapshot()
        o.s = max(0, s); o.w = w
        o.fabPress = slBump(t - fabPressT, 0, 0.3)
        o.startPress = slBump(t - startPressT, 0, 0.32)
        o.chipAlpha = chipAlpha; o.chipSeconds = chipSecs
        o.ripples = taps.map { ($0.0, (t - $0.1) / 0.6) }
        return o
    }

    private func enterManual(_ t: Double) {
        guard !manual else { return }
        let p = (t - autoStart).truncatingRemainder(dividingBy: SleepEngine.loop)
        let o = autoSnapshot(p)
        s = o.s; sVel = 0; sTarget = (p > 0.3 && p < 4.2) ? 1 : 0
        w = o.w; wVel = 0; wTarget = (o.w).rounded(); lastIdx = Int(o.w.rounded())
        chipOn = o.chipAlpha > 0.5; chipAlpha = o.chipAlpha; chipEnd = t + 59.6; chipSecs = 60
        manual = true
    }

    func rubber(_ x: Double) -> Double {
        let hi = Double(sleepWheelOptions.count - 1)
        if x < 0 { return -(1 - 1 / (1 - x * 0.55)) / 0.55 * 0.9 }
        if x > hi { return hi + (1 - 1 / (1 + (x - hi) * 0.55)) / 0.55 * 0.9 }
        return x
    }

    func touchChanged(_ v: DragGesture.Value) {
        let t = Date().timeIntervalSinceReferenceDate
        enterManual(t); lastTouch = t
        let L = layout
        if !touching {
            touching = true
            let y = Double(v.startLocation.y)
            if sTarget > 0.5 && abs(y - L.wheelCY(s)) < L.rowH * 3.3 {
                dragging = true; dragStartW = w; wVel = 0
            }
        }
        if dragging {
            lastDragW = w
            w = rubber(dragStartW - Double(v.translation.height) / L.rowH)
        }
    }

    func touchEnded(_ v: DragGesture.Value) {
        let t = Date().timeIntervalSinceReferenceDate
        lastTouch = t
        let L = layout
        let moved = hypot(Double(v.translation.width), Double(v.translation.height))
        let pt = v.location
        let hi = Double(sleepWheelOptions.count - 1)
        if moved < 8 {
            taps.append((pt, t))
            if sTarget < 0.5 {
                let c = L.fabCenter
                if abs(Double(pt.x) - c.x) < L.fabSize * 0.9 && abs(Double(pt.y) - c.y) < L.fabSize * 0.9 {
                    sTarget = 1; fabPressT = t; tapHaptic.impactOccurred()
                }
            } else if Double(pt.y) < L.sheetTop(s) {
                sTarget = 0
            } else if L.startRect(s).insetBy(dx: -8, dy: -12).contains(pt) {
                startPressT = t; sTarget = 0; tapHaptic.impactOccurred()
                let idx = Int(min(hi, max(0, wTarget.rounded())))
                chipOn = true; chipEnd = t + Double(sleepWheelOptions[idx].minutes * 60) - 0.4
            } else if dragging {
                let d = ((Double(pt.y) - L.wheelCY(s)) / L.rowH).rounded()
                wTarget = min(hi, max(0, w.rounded() + d))
            }
        } else if dragging {
            let proj = dragStartW - Double(v.predictedEndTranslation.height) / L.rowH
            wTarget = min(hi, max(0, proj.rounded()))
            wVel = (w - lastDragW) * 30
        }
        dragging = false; touching = false
    }
}

// MARK: - Drawing

private struct SleepPainter {
    let ctx: GraphicsContext
    let L: SleepLayout
    let o: SleepSnapshot
    let amb: Double

    var W: Double { L.W }
    var H: Double { L.H }
    var u: Double { L.u }
    /// 环境相位：5.5s 周期
    var phase: Double { amb / SleepEngine.loop * 2 * .pi }

    func draw() {
        drawSky()
        drawStars()
        drawShootingStar()
        drawMoon()
        drawClouds()
        drawFab()
        drawHUD()
        drawSheet()
        drawRipples()
    }

    // 天空
    func drawSky() {
        let lift = o.s * H * 0.215
        let horizon = H * 0.56 - lift
        let g = Gradient(stops: [
            .init(color: slRGB(0x03040F), location: 0),
            .init(color: slRGB(0x0A0A2C), location: 0.30),
            .init(color: slRGB(0x2A1466), location: 0.66),
            .init(color: slRGB(0x6A2494), location: 0.90),
            .init(color: slRGB(0x8E3AA6), location: 1.0),
        ])
        ctx.fill(Path(CGRect(x: 0, y: 0, width: W, height: H)),
                 with: .linearGradient(g, startPoint: .zero, endPoint: CGPoint(x: 0, y: horizon)))
        // 地平线辉光（轻微呼吸）
        let breathe = 0.5 + 0.5 * sin(phase)
        let gr = W * 0.95
        let c = CGPoint(x: W * 0.62, y: horizon + W * 0.10)
        ctx.fill(Path(ellipseIn: CGRect(x: c.x - gr, y: c.y - gr, width: gr * 2, height: gr * 2)),
                 with: .radialGradient(Gradient(colors: [slRGB(0xC050C8, 0.30 + 0.08 * breathe), slRGB(0x7A2CA8, 0.10), slRGB(0x7A2CA8, 0)]),
                                       center: c, startRadius: 0, endRadius: gr))
    }

    func drawStars() {
        let lift = o.s * H * 0.06
        for st in sleepStars {
            let tw = 0.5 + 0.5 * sin(phase * st.k + st.ph)
            let a = (0.18 + 0.72 * tw) * (1 - st.y / 0.46 * 0.75)
            let r = st.r * u * (0.8 + 0.3 * tw)
            let p = CGPoint(x: st.x * W, y: st.y * H - lift * (0.5 + st.r * 0.4))
            ctx.fill(Path(ellipseIn: CGRect(x: p.x - r, y: p.y - r, width: r * 2, height: r * 2)),
                     with: .color(slRGB(0xE6E2FF, a)))
            if st.r > 1.35 {
                let g = r * 4
                ctx.fill(Path(ellipseIn: CGRect(x: p.x - g, y: p.y - g, width: g * 2, height: g * 2)),
                         with: .radialGradient(Gradient(colors: [slRGB(0xBFB4FF, 0.22 * tw), slRGB(0xBFB4FF, 0)]),
                                               center: p, startRadius: 0, endRadius: g))
            }
        }
    }

    func drawShootingStar() {
        let p = amb.truncatingRemainder(dividingBy: SleepEngine.loop)
        let q = (p - 4.86) / 0.50
        guard q > 0, q < 1 else { return }
        let e = 1 - pow(1 - q, 2.2)
        let a = sin(q * .pi)
        let head = CGPoint(x: slLerp(W * 0.86, W * 0.48, e), y: slLerp(H * 0.075, H * 0.215, e))
        let dx = W * 0.20 * a, dy = H * 0.072 * a
        var path = Path(); path.move(to: head); path.addLine(to: CGPoint(x: head.x + dx, y: head.y - dy))
        ctx.stroke(path, with: .linearGradient(Gradient(colors: [slRGB(0xFFFFFF, 0.9 * a), slRGB(0xB8A8FF, 0)]),
                                               startPoint: head, endPoint: CGPoint(x: head.x + dx, y: head.y - dy)),
                   style: StrokeStyle(lineWidth: 1.6 * u, lineCap: .round))
        let r = 1.8 * u
        ctx.fill(Path(ellipseIn: CGRect(x: head.x - r, y: head.y - r, width: r * 2, height: r * 2)), with: .color(.white.opacity(a)))
    }

    /// 月牙（正圆相减）
    func crescent(_ g: GraphicsContext, center c: CGPoint, r: Double, color: Color, tilt: Double) {
        g.drawLayer { l in
            l.fill(Path(ellipseIn: CGRect(x: c.x - r, y: c.y - r, width: r * 2, height: r * 2)), with: .color(color))
            l.blendMode = .destinationOut
            let off = r * 0.46, cr = r * 0.90
            let cc = CGPoint(x: c.x + cos(tilt) * off, y: c.y + sin(tilt) * off)
            l.fill(Path(ellipseIn: CGRect(x: cc.x - cr, y: cc.y - cr, width: cr * 2, height: cr * 2)), with: .color(.black))
        }
    }

    func drawMoon() {
        let c = CGPoint(x: W * 0.385, y: L.top + 66 * u - o.s * H * 0.035 + sin(phase) * 1.5 * u)
        let r = 17.0 * u
        let gr = r * 5.2
        let pulse = 0.5 + 0.5 * sin(phase + 1.0)
        ctx.fill(Path(ellipseIn: CGRect(x: c.x - gr, y: c.y - gr, width: gr * 2, height: gr * 2)),
                 with: .radialGradient(Gradient(colors: [slRGB(0xB9B0FF, 0.26 + 0.06 * pulse), slRGB(0x7A6CE8, 0.07), slRGB(0x7A6CE8, 0)]),
                                       center: c, startRadius: r * 0.4, endRadius: gr))
        // 地照
        ctx.fill(Path(ellipseIn: CGRect(x: c.x - r, y: c.y - r, width: r * 2, height: r * 2)), with: .color(slRGB(0x8C86D8, 0.14)))
        crescent(ctx, center: c, r: r, color: slRGB(0xF1EEFF), tilt: -0.55)
    }

    // 云海：分层正圆穹顶
    func drawClouds() {
        for (i, layer) in sleepCloudLayers.enumerated() {
            let fi = Double(i)
            let lift = o.s * H * (0.200 + 0.014 * fi)
            let cy = layer.cy * H - lift
            let sway = sin(phase + fi * 1.3) * (2.0 + fi * 1.2) * u
            // 层底
            let minY = cy - 0.03 * H
            ctx.fill(Path(CGRect(x: 0, y: minY, width: W, height: H - minY + 4)), with: .color(layer.base))
            for d in layer.domes {
                let r = d.r * W * (1 + 0.012 * sin(phase * 2 + d.ph))
                let c = CGPoint(x: d.x * W + sway * cos(d.ph),
                                y: cy + d.dy * H + sin(phase + d.ph) * (2.5 + fi * 0.9) * u)
                let rect = CGRect(x: c.x - r, y: c.y - r, width: r * 2, height: r * 2)
                let path = Path(ellipseIn: rect)
                ctx.fill(path, with: .linearGradient(
                    Gradient(stops: [.init(color: layer.top, location: 0),
                                     .init(color: layer.mid, location: 0.42),
                                     .init(color: layer.base, location: 0.82)]),
                    startPoint: CGPoint(x: c.x - r * 0.25, y: c.y - r),
                    endPoint: CGPoint(x: c.x + r * 0.15, y: c.y + r * 0.9)))
                // 顶缘高光
                ctx.stroke(path, with: .linearGradient(
                    Gradient(colors: [layer.rim.opacity(0.62), layer.rim.opacity(0.0)]),
                    startPoint: CGPoint(x: c.x, y: c.y - r), endPoint: CGPoint(x: c.x, y: c.y + r * 0.1)),
                           lineWidth: 1.3 * u)
            }
        }
        // 底部压暗，托住悬浮按钮
        ctx.fill(Path(CGRect(x: 0, y: H * 0.80, width: W, height: H * 0.20)),
                 with: .linearGradient(Gradient(colors: [slRGB(0x0A0E7A, 0), slRGB(0x0A0E7A, 0.28)]),
                                       startPoint: CGPoint(x: 0, y: H * 0.80), endPoint: CGPoint(x: 0, y: H)))
    }

    // 右下悬浮按钮
    func drawFab() {
        let c = L.fabCenter
        let sc = 1 - 0.10 * o.fabPress
        let sz = L.fabSize * sc
        let rect = CGRect(x: c.x - sz / 2, y: c.y - sz / 2, width: sz, height: sz)
        let rr = Path(roundedRect: rect, cornerRadius: 17 * u * sc, style: .continuous)
        var sh = ctx
        sh.addFilter(.shadow(color: slRGB(0x05063A, 0.55), radius: 14 * u, x: 0, y: 8 * u))
        sh.fill(rr, with: .color(slRGB(0x14124A, 0.90)))
        ctx.fill(rr, with: .linearGradient(Gradient(colors: [slRGB(0x2A2478, 0.95), slRGB(0x100E3C, 0.95)]),
                                           startPoint: CGPoint(x: rect.minX, y: rect.minY), endPoint: CGPoint(x: rect.maxX, y: rect.maxY)))
        ctx.stroke(rr, with: .color(slRGB(0x9C9CFF, 0.30 + 0.4 * o.fabPress)), lineWidth: 1 * u)
        crescent(ctx, center: CGPoint(x: c.x - 1 * u, y: c.y + 1 * u), r: 10.5 * u * sc, color: slRGB(0xF1EEFF), tilt: -0.55)
        // 小星
        let sp = CGPoint(x: c.x + 9 * u, y: c.y - 8 * u)
        let sr = 1.5 * u * (0.8 + 0.4 * (0.5 + 0.5 * sin(phase * 2)))
        ctx.fill(Path(ellipseIn: CGRect(x: sp.x - sr, y: sp.y - sr, width: sr * 2, height: sr * 2)), with: .color(slRGB(0xF1EEFF, 0.9)))
        // 计时中的环
        if o.chipAlpha > 0.01 {
            let ring = Path(roundedRect: rect.insetBy(dx: -4 * u, dy: -4 * u), cornerRadius: 20 * u, style: .continuous)
            ctx.stroke(ring, with: .color(slRGB(0xB9B0FF, 0.55 * o.chipAlpha)), lineWidth: 1.2 * u)
        }
        ctx.draw(Text("睡眠定时").font(.system(size: 9 * u, weight: .semibold)).tracking(1.2 * u)
            .foregroundColor(slRGB(0xDAD6FF, 0.85)),
                 at: CGPoint(x: c.x, y: c.y - L.fabSize / 2 - 11 * u), anchor: .center)
    }

    // 左上角状态
    func drawHUD() {
        let x0 = 24.0 * u
        let y0 = L.top + 22 * u
        // 律动条
        let hs: [Double] = [0.55, 1.0, 0.7, 0.4]
        for (i, h) in hs.enumerated() {
            let k = Double(i % 2 == 0 ? 2 : 3)
            let v = 0.35 + 0.65 * (0.5 + 0.5 * sin(phase * k + Double(i) * 1.9)) * h
            let bh = 13 * u * v
            let r = CGRect(x: x0 + Double(i) * 4.6 * u, y: y0 + 13 * u - bh, width: 2.6 * u, height: bh)
            ctx.fill(Path(roundedRect: r, cornerRadius: 1.3 * u), with: .color(slRGB(0xF1EEFF, 0.92)))
        }
        ctx.draw(Text("夜间白噪音").font(.system(size: 11 * u, weight: .semibold)).tracking(1.2 * u)
            .foregroundColor(slRGB(0xE4E0FF, 0.78)),
                 at: CGPoint(x: x0 + 26 * u, y: y0 + 7 * u), anchor: .leading)
        // 右上圆钮
        let rc = CGPoint(x: W - 34 * u, y: y0 + 7 * u), rr = 13.0 * u
        ctx.stroke(Path(ellipseIn: CGRect(x: rc.x - rr, y: rc.y - rr, width: rr * 2, height: rr * 2)),
                   with: .color(slRGB(0xE4E0FF, 0.35)), lineWidth: 1 * u)
        for i in -1...1 {
            let d = 1.3 * u
            ctx.fill(Path(ellipseIn: CGRect(x: rc.x + Double(i) * 4.6 * u - d, y: rc.y - d, width: d * 2, height: d * 2)),
                     with: .color(slRGB(0xE4E0FF, 0.8)))
        }
        // 计时徽标
        let a = o.chipAlpha
        if a > 0.01 {
            let cy = y0 + 40 * u + (1 - a) * 8 * u
            let cc = CGPoint(x: x0 + 7 * u, y: cy), cr = 6.5 * u
            let pill = CGRect(x: x0 - 8 * u, y: cy - 13 * u, width: 82 * u, height: 26 * u)
            ctx.fill(Path(roundedRect: pill, cornerRadius: 13 * u, style: .continuous), with: .color(slRGB(0x0A0A2C, 0.45 * a)))
            ctx.stroke(Path(roundedRect: pill, cornerRadius: 13 * u, style: .continuous), with: .color(slRGB(0xB9B0FF, 0.28 * a)), lineWidth: 1 * u)
            ctx.stroke(Path(ellipseIn: CGRect(x: cc.x - cr, y: cc.y - cr, width: cr * 2, height: cr * 2)),
                       with: .color(slRGB(0xF1EEFF, a)), lineWidth: 1.3 * u)
            var hand = Path(); hand.move(to: CGPoint(x: cc.x, y: cc.y - cr * 0.55)); hand.addLine(to: cc)
            hand.addLine(to: CGPoint(x: cc.x + cr * 0.45, y: cc.y + cr * 0.2))
            ctx.stroke(hand, with: .color(slRGB(0xF1EEFF, a)), style: StrokeStyle(lineWidth: 1.2 * u, lineCap: .round, lineJoin: .round))
            let sec = o.chipSeconds
            let txt = sec >= 3600 ? String(format: "%d:%02d:%02d", sec / 3600, (sec / 60) % 60, sec % 60)
                                  : String(format: "%02d:%02d", sec / 60, sec % 60)
            ctx.draw(Text(txt).font(.system(size: 11.5 * u, weight: .semibold, design: .monospaced)).tracking(0.8 * u)
                .foregroundColor(slRGB(0xF1EEFF, a)),
                     at: CGPoint(x: x0 + 20 * u, y: cy), anchor: .leading)
        }
    }

    // 底部面板 + 滚轮
    func drawSheet() {
        guard o.s > 0.001 else { return }
        let top = L.sheetTop(o.s)
        // 面板上缘投在云上的暗影
        ctx.fill(Path(CGRect(x: 0, y: top - 46 * u, width: W, height: 46 * u)),
                 with: .linearGradient(Gradient(colors: [slRGB(0x02020A, 0), slRGB(0x02020A, 0.55 * min(1, o.s * 1.5))]),
                                       startPoint: CGPoint(x: 0, y: top - 46 * u), endPoint: CGPoint(x: 0, y: top)))
        ctx.fill(Path(CGRect(x: 0, y: top, width: W, height: H - top + 60)), with: .color(slRGB(0x050509)))
        ctx.fill(Path(CGRect(x: 0, y: top, width: W, height: 1)), with: .color(slRGB(0x8E7CFF, 0.22)))

        let ca = slSmooth(0.25, 0.9, o.s)
        let slide = (1 - min(1, o.s)) * 26 * u
        var g = ctx
        g.opacity = ca

        g.draw(Text("定时关闭").font(.system(size: 27 * u, weight: .heavy)).tracking(2 * u)
            .foregroundColor(.white),
               at: CGPoint(x: W / 2, y: top + 62 * u + slide), anchor: .center)
        g.draw(Text("时间到了，声音会慢慢淡出").font(.system(size: 11 * u, weight: .medium)).tracking(1.2 * u)
            .foregroundColor(slRGB(0xD8D6E8, 0.85)),
               at: CGPoint(x: W / 2, y: top + 89 * u + slide), anchor: .center)

        // 滚轮
        let cy = L.wheelCY(o.s) + slide * 1.4
        let rowH = L.rowH
        let barW = W * 0.54
        let frac = o.w - o.w.rounded()
        let tick = 1 - min(1, abs(frac) * 2)       // 过格时高亮条轻闪
        let bar = CGRect(x: (W - barW) / 2, y: cy - rowH / 2, width: barW, height: rowH)
        g.fill(Path(roundedRect: bar, cornerRadius: 7 * u, style: .continuous), with: .color(slRGB(0xFFFFFF, 0.085 + 0.035 * tick)))
        g.stroke(Path(roundedRect: bar, cornerRadius: 7 * u, style: .continuous), with: .color(slRGB(0xA79BFF, 0.10 + 0.10 * tick)), lineWidth: 1 * u)

        let step = 0.33                               // 每格对应的圆柱角
        let R = rowH / step
        let i0 = max(0, Int(floor(o.w)) - 4), i1 = min(sleepWheelOptions.count - 1, Int(ceil(o.w)) + 4)
        if i0 <= i1 {
            for i in i0...i1 {
                let d = Double(i) - o.w
                let th = d * step
                guard abs(th) < 1.5 else { continue }
                let y = cy + R * sin(th) * 1.06
                let sy = cos(th)
                let near = slClamp01(1 - abs(d))
                let alpha = pow(max(0, cos(th * 1.06)), 2.4) * slLerp(0.62, 1, near)
                let gray = slLerp(0.50, 1.0, near)
                var r = g
                r.opacity = ca * alpha
                r.translateBy(x: W / 2, y: y)
                r.scaleBy(x: slLerp(0.90, 1.0, sy) * (1 + 0.06 * near), y: sy * (1 + 0.06 * near))
                r.draw(Text(sleepWheelOptions[i].label)
                    .font(.system(size: 22 * u, weight: .heavy)).tracking(0.5 * u)
                    .foregroundColor(Color(white: gray)),
                       at: .zero, anchor: .center)
            }
        }

        // 开始按钮
        let br = L.startRect(o.s).offsetBy(dx: 0, dy: slide * 1.8)
        let p = o.startPress
        let ins = 3 * u * p
        let pill = Path(roundedRect: br.insetBy(dx: ins * 2, dy: ins), cornerRadius: br.height / 2, style: .continuous)
        g.fill(pill, with: .color(.white.opacity(0.92 * p)))
        g.stroke(pill, with: .color(.white.opacity(0.95)), lineWidth: 1.6 * u)
        g.draw(Text("开始").font(.system(size: 14 * u, weight: .bold)).tracking(6 * u)
            .foregroundColor(Color(white: 1 - p)),
               at: CGPoint(x: br.midX, y: br.midY), anchor: .center)
    }

    func drawRipples() {
        for (pt, q) in o.ripples {
            let e = 1 - pow(1 - slClamp01(q), 3)
            let r = (10 + 30 * e) * u
            let a = (1 - slClamp01(q)) * 0.55
            ctx.fill(Path(ellipseIn: CGRect(x: pt.x - r, y: pt.y - r, width: r * 2, height: r * 2)), with: .color(.white.opacity(a * 0.35)))
            ctx.stroke(Path(ellipseIn: CGRect(x: pt.x - r, y: pt.y - r, width: r * 2, height: r * 2)),
                       with: .color(.white.opacity(a)), lineWidth: 1.2 * u)
        }
    }
}
