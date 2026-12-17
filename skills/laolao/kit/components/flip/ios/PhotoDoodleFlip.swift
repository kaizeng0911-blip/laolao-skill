import SwiftUI

// 需要 iOS 17 及以上
import UIKit

/// 照片 ⇄ 涂鸦翻转卡（照片转涂鸦 App 的引导页）：一张程序画的「照片」（黄昏草地上牵着气球的小孩）带弹性地 3D 翻面，
/// 背面是同一构图的蜡笔涂鸦，一笔一笔画出来、线条还会抖动；再翻回照片，同向转满 360°，5.3 秒一轮。
/// 左右拖卡片 = 手动搓（松手吸到最近一面）；点卡片或底部按钮 = 翻一次；停手 2.4 秒从当前这一面接着自动播。
/// 颜色、时间线、弹簧照搬参考实现，文字换成中文
struct PhotoDoodleFlip: View {
    @State private var model = DoodleFlipModel()

    var body: some View {
        TimelineView(.animation) { tl in
            let f = model.step(tl.date)
            GeometryReader { geo in
                scene(f, geo.size)
            }
            .ignoresSafeArea()
        }
    }

    private func scene(_ f: DoodleFrame, _ size: CGSize) -> some View {
        let cw = min(size.width * 0.52, 215.0)
        let ch = cw * 4 / 3
        let center = CGPoint(x: size.width / 2, y: size.height * 0.468)
        let rad = f.angle * .pi / 180
        let eff: Double = f.doodle ? f.angle - 180 : (f.angle < 90 ? f.angle : f.angle - 360)
        let wob = 1.1 * sin(2 * Double.pi / loopP * 2 * f.t)
        let rz = -0.6 - 3.6 * cos(rad) + wob
        let edge = abs(sin(rad))
        let warm = f.doodle ? clamp01(f.pop) : 0.0
        let bg = rgb(0.936 + 0.030 * warm, 0.936 + 0.020 * warm, 0.946 - 0.016 * warm)
        let scale = 1 + 0.085 * f.lift

        return ZStack {
            bg

            Canvas { ctx, _ in
                drawMarks(ctx, center: center, unit: cw / 236, f: f)
            }
            .allowsHitTesting(false)

            Canvas(rendersAsynchronously: false) { ctx, sz in
                var c = ctx
                c.scaleBy(x: sz.width / 300, y: sz.height / 400)
                if f.doodle { drawDoodle(c, f) } else { drawPhoto(c, f) }
            }
            .frame(width: cw, height: ch)
            .overlay(
                LinearGradient(colors: [.white.opacity(0), .white.opacity(0.55), .white.opacity(0)],
                               startPoint: .leading, endPoint: .trailing)
                    .frame(width: cw * 0.8)
                    .rotationEffect(.degrees(14))
                    .scaleEffect(y: 1.4)
                    .offset(x: -sin(eff * .pi / 180) * cw * 1.5)
                    .opacity(min(1, edge * 1.6) * (f.doodle ? 0.5 : 0.8))
            )
            .overlay(Color.black.opacity(0.30 * edge * edge))
            .clipShape(RoundedRectangle(cornerRadius: cw * 0.105, style: .continuous))
            .overlay(
                RoundedRectangle(cornerRadius: cw * 0.105, style: .continuous)
                    .strokeBorder(f.doodle ? Color.black.opacity(0.05) : Color.white.opacity(0.14), lineWidth: 1)
            )
            .rotation3DEffect(.degrees(eff), axis: (x: 0, y: 1, z: 0), perspective: 0.6)
            .rotation3DEffect(.degrees(f.tiltX + 5 * sin(rad)), axis: (x: 1, y: 0, z: 0), perspective: 0.6)
            .rotationEffect(.degrees(rz))
            .scaleEffect(scale)
            .shadow(color: .black.opacity(0.10), radius: 3, x: 0, y: 2)
            .shadow(color: .black.opacity(0.16 - 0.04 * f.lift), radius: 16 + 18 * f.lift, x: 0, y: 12 + 20 * f.lift)
            .position(center)
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { v in model.dragChanged(v.translation) }
                    .onEnded { v in model.dragEnded(v.translation) }
            )

            VStack(spacing: 7) {
                HStack(spacing: 0) {
                    Text("把照片变成")
                    Text("涂鸦")
                        .overlay(alignment: .bottom) {
                            Canvas { ctx, sz in
                                let k = f.doodle ? seg(f.draw, 0.55, 0.95) : f.pop
                                if k > 0.01 {
                                    let boil = Int(f.t * 7) % 4
                                    let p = wobble([pt(-2, 5), pt(sz.width * 0.5, 3.4), pt(sz.width + 2, 5.5), pt(sz.width * 0.3, 8.5), pt(sz.width * 0.9, 8)],
                                                   seed: 500 + boil, amp: 0.6, step: 14)
                                    ctx.stroke(p.trimmedPath(from: 0, to: k), with: .color(crRed), style: penStyle(2.2))
                                }
                            }
                            .frame(height: 12)
                            .offset(y: 9)
                        }
                }
                .font(.system(size: 19, weight: .bold, design: .rounded))
                .foregroundStyle(rgb(0.07, 0.07, 0.09))
                Text("挑一张喜欢的照片，剩下的交给我们画。")
                    .font(.system(size: 13.5, weight: .medium, design: .rounded))
                    .foregroundStyle(rgb(0.07, 0.07, 0.09, 0.48))
            }
            .position(x: size.width / 2, y: center.y + ch / 2 + 54)

            Button {
                model.flip()
            } label: {
                HStack(spacing: 7) {
                    Image(systemName: "sparkles").font(.system(size: 13, weight: .bold))
                    Text("选一张照片").font(.system(size: 15, weight: .semibold, design: .rounded))
                }
                .foregroundStyle(.white)
                .padding(.horizontal, 22)
                .padding(.vertical, 13)
                .background(Capsule().fill(rgb(0.07, 0.07, 0.09)))
            }
            .buttonStyle(.plain)
            .position(x: size.width / 2, y: size.height - 96)
        }
    }
}

// MARK: - Timing

private let loopP: Double = 5.3
private let flipA: Double = 0.70
private let flipB: Double = 3.35

private func clamp01(_ x: Double) -> Double { min(1, max(0, x)) }
private func smooth(_ x: Double) -> Double { let c = clamp01(x); return c * c * (3 - 2 * c) }
private func seg(_ d: Double, _ a: Double, _ b: Double) -> Double { smooth((d - a) / (b - a)) }

private func springStep(_ u: Double) -> Double {
    if u <= 0 { return 0 }
    let z = 0.62, w = 7.5
    let wd = w * (1 - z * z).squareRoot()
    let e = exp(-z * w * u)
    return 1 - e * (cos(wd * u) + (z * w / wd) * sin(wd * u))
}

private func liftBump(_ u: Double) -> Double {
    if u <= 0 || u >= 0.95 { return 0 }
    let s = sin(Double.pi * u / 0.95)
    return s * s
}

private func backOut(_ x: Double) -> Double {
    let c = clamp01(x) - 1
    return 1 + 2.4 * c * c * c + 1.4 * c * c
}

// MARK: - Model

private struct DoodleFrame {
    var t: Double = 0
    var angle: Double = 0      // 0..360
    var doodle: Bool = false
    var draw: Double = 0       // 涂鸦落笔进度
    var pop: Double = 0        // 卡外小涂鸦弹出
    var lift: Double = 0
    var tiltX: Double = 0
}

private final class DoodleFlipModel {
    private var origin: Date?
    private var autoOrigin: Double = 0.72
    private var manual = false
    private var angle: Double = 0
    private var vel: Double = 0
    private var target: Double = 0
    private var dragging = false
    private var dragBase: Double = 0
    private var dragX: Double = 0
    private var dragY: Double = 0
    private var lastTouch: Double = -100
    private var now: Double = 0
    private var doodle = false
    private var changedAt: Double = -100
    private var lift: Double = 0
    private var tiltX: Double = 0
    private let haptic = UIImpactFeedbackGenerator(style: .soft)   // 原版没有震动：手动翻到另一面时轻震

    func step(_ date: Date) -> DoodleFrame {
        if origin == nil { origin = date }
        let t = date.timeIntervalSince(origin!)
        let dt = min(max(t - now, 0), 0.05)
        now = t

        if manual {
            if dragging {
                let na = dragBase + dragX * 0.75
                if dt > 0 { vel = vel * 0.6 + ((na - angle) / dt) * 0.4 }
                angle = na
            } else {
                let n = 4
                let h = dt / Double(n)
                for _ in 0..<n {
                    let acc = -130 * (angle - target) - 13.5 * vel
                    vel += acc * h
                    angle += vel * h
                }
            }
            let busy = dragging || abs(target - angle) > 4
            lift += ((busy ? 1.0 : 0.0) - lift) * min(1, dt * 9)
            let tx = dragging ? max(-14, min(14, -dragY * 0.09)) : 0
            tiltX += (tx - tiltX) * min(1, dt * 10)
            if !dragging && t - lastTouch > 2.4 && abs(angle - target) < 0.3 && abs(vel) < 2 {
                manual = false
                let isD = cos(target * .pi / 180) < 0
                autoOrigin = t - (isD ? 2.75 : 0.0)
            }
        }
        if !manual {
            var tau = (t - autoOrigin).truncatingRemainder(dividingBy: loopP)
            if tau < 0 { tau += loopP }
            angle = 180 * (springStep(tau - flipA) + springStep(tau - flipB))
            lift = liftBump(tau - flipA) + liftBump(tau - flipB)
            tiltX += (0 - tiltX) * min(1, dt * 10)
            vel = 0
        }

        let isD = cos(angle * .pi / 180) < 0
        if isD != doodle { doodle = isD; changedAt = t; if manual { haptic.impactOccurred() } }

        var a = angle.truncatingRemainder(dividingBy: 360)
        if a < 0 { a += 360 }
        var f = DoodleFrame()
        f.t = t
        f.angle = a
        f.doodle = doodle
        f.draw = doodle ? clamp01((t - changedAt - 0.04) / 1.25) : 0
        f.pop = doodle ? backOut((t - changedAt - 0.22) / 0.5) * (t - changedAt > 0.22 ? 1 : 0)
                       : 1 - clamp01((t - changedAt) / 0.16)
        if changedAt < -50 { f.pop = 0 }
        f.lift = lift
        f.tiltX = tiltX
        return f
    }

    private func enterManual() {
        if !manual {
            manual = true
            target = (angle / 180).rounded() * 180
            vel = 0
        }
        lastTouch = now
    }

    func dragChanged(_ tr: CGSize) {
        enterManual()
        if !dragging {
            dragging = true
            dragBase = angle
        }
        dragX = tr.width
        dragY = tr.height
    }

    func dragEnded(_ tr: CGSize) {
        enterManual()
        let wasTap = abs(tr.width) < 8 && abs(tr.height) < 8
        dragging = false
        if wasTap {
            flip()
        } else {
            let v = max(-900, min(900, vel))
            target = ((angle + v * 0.16) / 180).rounded() * 180
        }
        lastTouch = now
    }

    func flip() {
        enterManual()
        target = ((angle / 180).rounded() + 1) * 180
        vel += 240
        lastTouch = now
    }
}

// MARK: - Drawing helpers

private func rgb(_ r: Double, _ g: Double, _ b: Double, _ a: Double = 1) -> Color {
    Color(.sRGB, red: r, green: g, blue: b, opacity: a)
}

private func rnd(_ a: Int, _ b: Int) -> Double {
    let x = sin(Double(a) * 127.1 + Double(b) * 311.7 + 1.3) * 43758.5453
    return (x - x.rounded(.down)) * 2 - 1
}

private func pt(_ x: Double, _ y: Double) -> CGPoint { CGPoint(x: x, y: y) }

private func smoothPath(_ p: [CGPoint], closed: Bool) -> Path {
    var path = Path()
    let n = p.count
    if n < 2 { return path }
    func mid(_ a: CGPoint, _ b: CGPoint) -> CGPoint { pt((a.x + b.x) / 2, (a.y + b.y) / 2) }
    if closed {
        path.move(to: mid(p[n - 1], p[0]))
        for i in 0..<n {
            path.addQuadCurve(to: mid(p[i], p[(i + 1) % n]), control: p[i])
        }
        path.closeSubpath()
    } else {
        path.move(to: p[0])
        if n == 2 { path.addLine(to: p[1]); return path }
        for i in 1..<(n - 1) {
            let to = i == n - 2 ? p[n - 1] : mid(p[i], p[i + 1])
            path.addQuadCurve(to: to, control: p[i])
        }
    }
    return path
}

/// 把折线细分并抖动成手绘线
private func wobble(_ pts: [CGPoint], seed: Int, amp: Double, closed: Bool = false, step: Double = 9) -> Path {
    var out: [CGPoint] = []
    let n = pts.count
    let segs = closed ? n : n - 1
    var k = 0
    for i in 0..<segs {
        let a = pts[i], b = pts[(i + 1) % n]
        let len = hypot(b.x - a.x, b.y - a.y)
        let m = max(1, Int((len / step).rounded(.up)))
        for j in 0..<m {
            let u = Double(j) / Double(m)
            let x = a.x + (b.x - a.x) * u + rnd(seed, k) * amp
            let y = a.y + (b.y - a.y) * u + rnd(seed + 57, k) * amp
            out.append(pt(x, y))
            k += 1
        }
    }
    if !closed, let l = pts.last {
        out.append(pt(l.x + rnd(seed, k) * amp, l.y + rnd(seed + 57, k) * amp))
    }
    return smoothPath(out, closed: closed)
}

private func wobCircle(_ c: CGPoint, _ rx: Double, _ ry: Double, seed: Int, amp: Double, n: Int = 13, over: Double = 0.12) -> Path {
    var out: [CGPoint] = []
    let total = Int(Double(n) * (1 + over))
    let a0 = rnd(seed, 99) * 3.0
    for i in 0...total {
        let a = a0 + Double(i) / Double(n) * 2 * .pi
        let j = 1 + rnd(seed, i) * amp / max(rx, 1) + Double(i) * 0.004
        out.append(pt(c.x + cos(a) * rx * j, c.y + sin(a) * ry * j))
    }
    return smoothPath(out, closed: false)
}

/// 锯齿状蜡笔填充:rows 行,每行左右边界由 span(y 归一 0..1) 给出
private func zigzag(rows: Int, seed: Int, y0: Double, y1: Double, amp: Double, span: (Double) -> (Double, Double)) -> Path {
    var out: [CGPoint] = []
    for k in 0...rows {
        let u = Double(k) / Double(rows)
        let y = y0 + (y1 - y0) * u
        let s = span(u)
        let x = k % 2 == 0 ? s.0 : s.1
        out.append(pt(x + rnd(seed, k) * amp, y + rnd(seed + 9, k) * amp * 0.6))
    }
    var p = Path()
    if let f = out.first { p.move(to: f) }
    for q in out.dropFirst() { p.addLine(to: q) }
    return p
}

private func circleSpan(_ c: CGPoint, _ r: Double, _ u: Double) -> (Double, Double) {
    let y = (u * 2 - 1) * r
    let w = max(0, r * r - y * y).squareRoot() * 0.9
    return (c.x - w, c.x + w)
}

// MARK: - Shared pose

private struct DoodlePose {
    var b: [CGPoint]
    var hand: CGPoint
    static let r: Double = 25
}

private func pose(_ t: Double) -> DoodlePose {
    let w = 2 * Double.pi / loopP
    let base: [CGPoint] = [pt(108, 100), pt(158, 76), pt(207, 106)]
    var b: [CGPoint] = []
    for i in 0..<3 {
        let fi = Double(i)
        let dx = 5.5 * sin(w * t + fi * 1.3) + 2.0 * sin(w * 3 * t + fi * 2.0)
        let dy = 3.0 * sin(w * 2 * t + fi * 2.1)
        b.append(pt(base[i].x + dx, base[i].y + dy))
    }
    return DoodlePose(b: b, hand: pt(151, 199))
}

private func stringPath(_ from: CGPoint, _ to: CGPoint, bend: Double) -> Path {
    var p = Path()
    p.move(to: from)
    let mx = (from.x + to.x) / 2 + bend
    let my = (from.y + to.y) / 2 + 6
    p.addQuadCurve(to: to, control: pt(mx, my))
    return p
}

// MARK: - Photo face

private let balloonPhoto: [(Color, Color, Color)] = [
    (rgb(1.0, 0.52, 0.42), rgb(0.86, 0.16, 0.14), rgb(0.33, 0.03, 0.08)),
    (rgb(1.0, 0.93, 0.55), rgb(0.96, 0.70, 0.10), rgb(0.48, 0.25, 0.02)),
    (rgb(0.55, 0.72, 1.0), rgb(0.16, 0.33, 0.86), rgb(0.03, 0.07, 0.34)),
]

private func drawPhoto(_ ctx: GraphicsContext, _ f: DoodleFrame) {
    let t = f.t
    let w = 2 * Double.pi / loopP
    let full = Path(CGRect(x: 0, y: 0, width: 300, height: 400))
    let ps = pose(t)

    // 天空
    ctx.fill(full, with: .linearGradient(
        Gradient(stops: [
            .init(color: rgb(0.03, 0.05, 0.15), location: 0),
            .init(color: rgb(0.08, 0.16, 0.33), location: 0.30),
            .init(color: rgb(0.36, 0.30, 0.44), location: 0.47),
            .init(color: rgb(0.93, 0.52, 0.32), location: 0.565),
            .init(color: rgb(0.99, 0.74, 0.42), location: 0.60),
        ]), startPoint: pt(0, 0), endPoint: pt(0, 400)))

    // 星
    for i in 0..<26 {
        let x = (rnd(3, i) * 0.5 + 0.5) * 300
        let y = (rnd(4, i) * 0.5 + 0.5) * 150
        let tw = 0.45 + 0.4 * sin(w * 2 * t + Double(i) * 1.7)
        let s = 0.7 + (rnd(5, i) * 0.5 + 0.5) * 0.9
        ctx.fill(Path(ellipseIn: CGRect(x: x, y: y, width: s, height: s)),
                 with: .color(rgb(1, 0.96, 0.9, tw * (1 - y / 190))))
    }

    // 落日光晕
    let sun = pt(222, 232)
    ctx.fill(full, with: .radialGradient(
        Gradient(colors: [rgb(1, 0.86, 0.6, 0.95), rgb(1, 0.6, 0.3, 0.45), rgb(1, 0.5, 0.3, 0)]),
        center: sun, startRadius: 0, endRadius: 150))
    ctx.fill(Path(ellipseIn: CGRect(x: sun.x - 15, y: sun.y - 15, width: 30, height: 30)),
             with: .color(rgb(1, 0.96, 0.84)))

    // 远山
    var hill = Path()
    hill.move(to: pt(0, 400))
    var x = 0.0
    while x <= 300 {
        let y = 222 - 16 * sin(x * 0.017 + 0.6) - 7 * sin(x * 0.045 + 2)
        hill.addLine(to: pt(x, y))
        x += 4
    }
    hill.addLine(to: pt(300, 400))
    ctx.fill(hill, with: .color(rgb(0.25, 0.20, 0.32)))

    // 树线
    var trees = Path()
    trees.move(to: pt(0, 400))
    x = 0
    while x <= 300 {
        let u = x / 11
        let tri = abs(u - u.rounded(.down) - 0.5) * 2
        let big = 12 + 9 * sin(x * 0.031 + 1) + 6 * sin(x * 0.011)
        let gap = 1 - 0.75 * exp(-pow((x - 222) / 34, 2))
        let y = 236 - ((1 - tri) * (9 + 5 * rnd(8, Int(u))) + big) * gap
        trees.addLine(to: pt(x, y))
        x += 1.5
    }
    trees.addLine(to: pt(300, 400))
    ctx.fill(trees, with: .color(rgb(0.045, 0.085, 0.10)))

    // 草地
    let ground = Path(CGRect(x: 0, y: 234, width: 300, height: 166))
    ctx.fill(ground, with: .linearGradient(
        Gradient(colors: [rgb(0.20, 0.25, 0.13), rgb(0.07, 0.15, 0.09), rgb(0.02, 0.06, 0.05)]),
        startPoint: pt(0, 234), endPoint: pt(0, 400)))
    // 落日在草地上的暖光
    ctx.fill(ground, with: .radialGradient(
        Gradient(colors: [rgb(1, 0.62, 0.28, 0.5), rgb(1, 0.6, 0.3, 0)]),
        center: pt(sun.x, 236), startRadius: 0, endRadius: 130))

    // 小路
    ctx.drawLayer { l in
        l.addFilter(.blur(radius: 3))
        var path = Path()
        path.move(to: pt(196, 236))
        path.addQuadCurve(to: pt(40, 400), control: pt(150, 290))
        path.addLine(to: pt(215, 400))
        path.addQuadCurve(to: pt(204, 236), control: pt(196, 300))
        path.closeSubpath()
        l.fill(path, with: .linearGradient(
            Gradient(colors: [rgb(0.95, 0.66, 0.40, 0.75), rgb(0.42, 0.34, 0.26, 0.5), rgb(0.16, 0.15, 0.13, 0.4)]),
            startPoint: pt(0, 236), endPoint: pt(0, 400)))
    }

    // 草叶
    for i in 0..<110 {
        let gx = (rnd(11, i) * 0.5 + 0.5) * 300
        let depth = rnd(12, i) * 0.5 + 0.5
        let gy = 240 + depth * depth * 165
        let h = 5 + depth * 20
        let sway = sin(w * 2 * t + gx * 0.05 + depth * 3) * (1.5 + depth * 4)
        var blade = Path()
        blade.move(to: pt(gx, gy))
        blade.addQuadCurve(to: pt(gx + sway + rnd(13, i) * 4, gy - h), control: pt(gx + rnd(14, i) * 2, gy - h * 0.6))
        let warm = exp(-pow((gx - sun.x) / 80, 2)) * (1 - depth)
        let col = rgb(0.10 + 0.55 * warm, 0.24 + 0.22 * warm - depth * 0.08, 0.10, 0.85)
        ctx.stroke(blade, with: .color(col), style: StrokeStyle(lineWidth: 0.8 + depth * 1.2, lineCap: .round))
    }

    // 小孩的影子
    ctx.drawLayer { l in
        l.addFilter(.blur(radius: 4))
        var sh = Path()
        sh.move(to: pt(108, 292))
        sh.addLine(to: pt(130, 292))
        sh.addLine(to: pt(70, 330))
        sh.addLine(to: pt(34, 326))
        sh.closeSubpath()
        l.fill(sh, with: .color(rgb(0, 0.02, 0.03, 0.55)))
    }

    // 气球线
    for i in 0..<3 {
        let bot = pt(ps.b[i].x, ps.b[i].y + DoodlePose.r + 5)
        let sp = stringPath(ps.hand, bot, bend: Double(i - 1) * 5)
        ctx.stroke(sp, with: .color(rgb(1, 0.9, 0.8, 0.55)), lineWidth: 0.7)
    }

    // 小孩(背影)
    ctx.drawLayer { l in
        l.addFilter(.blur(radius: 0.35))
        let skin = rgb(0.80, 0.56, 0.44)
        // 腿
        l.fill(Path(roundedRect: CGRect(x: 106.5, y: 262, width: 8.5, height: 29), cornerRadius: 4), with: .color(skin))
        l.fill(Path(roundedRect: CGRect(x: 121, y: 262, width: 8.5, height: 29), cornerRadius: 4), with: .color(skin))
        // 鞋
        l.fill(Path(roundedRect: CGRect(x: 104.5, y: 287, width: 12, height: 7), cornerRadius: 3.5), with: .color(rgb(0.9, 0.88, 0.86)))
        l.fill(Path(roundedRect: CGRect(x: 119.5, y: 287, width: 12, height: 7), cornerRadius: 3.5), with: .color(rgb(0.9, 0.88, 0.86)))
        // 垂下的手臂
        var armL = Path()
        armL.move(to: pt(104, 219)); armL.addLine(to: pt(98.5, 241))
        l.stroke(armL, with: .color(skin), style: StrokeStyle(lineWidth: 6, lineCap: .round))
        // 举起的手臂
        var armR = Path()
        armR.move(to: pt(132, 218)); armR.addLine(to: ps.hand)
        l.stroke(armR, with: .color(skin), style: StrokeStyle(lineWidth: 6, lineCap: .round))
        // 短裤
        l.fill(Path(roundedRect: CGRect(x: 102, y: 244, width: 32, height: 22), cornerRadius: 5), with: .color(rgb(0.16, 0.22, 0.42)))
        // 上衣
        var shirt = Path()
        shirt.move(to: pt(100, 219))
        shirt.addQuadCurve(to: pt(111, 210), control: pt(101, 211))
        shirt.addLine(to: pt(125, 210))
        shirt.addQuadCurve(to: pt(136, 219), control: pt(135, 211))
        shirt.addLine(to: pt(135.5, 250))
        shirt.addQuadCurve(to: pt(100.5, 250), control: pt(118, 254))
        shirt.closeSubpath()
        l.fill(shirt, with: .color(rgb(0.95, 0.93, 0.90)))
        // 脖子 + 头
        l.fill(Path(CGRect(x: 114, y: 204, width: 8, height: 8)), with: .color(skin))
        l.fill(Path(ellipseIn: CGRect(x: 103.5, y: 193, width: 5, height: 7)), with: .color(skin))
        l.fill(Path(ellipseIn: CGRect(x: 127.5, y: 193, width: 5, height: 7)), with: .color(skin))
        l.fill(Path(ellipseIn: CGRect(x: 105, y: 182, width: 26, height: 27)),
               with: .radialGradient(Gradient(colors: [rgb(0.30, 0.19, 0.13), rgb(0.12, 0.07, 0.06)]),
                                     center: pt(124, 190), startRadius: 0, endRadius: 20))
        // 逆光:左侧冷暗、右侧暖色轮廓光
        l.blendMode = .sourceAtop
        l.fill(Path(CGRect(x: 80, y: 170, width: 90, height: 130)), with: .linearGradient(
            Gradient(stops: [
                .init(color: rgb(0.03, 0.06, 0.16, 0.62), location: 0),
                .init(color: rgb(0.05, 0.08, 0.18, 0.42), location: 0.62),
                .init(color: rgb(1.0, 0.62, 0.30, 0.55), location: 0.88),
                .init(color: rgb(1.0, 0.80, 0.50, 0.85), location: 1),
            ]), startPoint: pt(98, 0), endPoint: pt(137, 0)))
    }

    // 气球
    for i in 0..<3 {
        let c = ps.b[i]
        let r = DoodlePose.r
        let cols = balloonPhoto[i]
        var body = Path()
        body.addEllipse(in: CGRect(x: c.x - r * 0.9, y: c.y - r, width: r * 1.8, height: r * 2.08))
        var knot = Path()
        knot.move(to: pt(c.x, c.y + r + 0.5))
        knot.addLine(to: pt(c.x - 3, c.y + r + 5.5))
        knot.addLine(to: pt(c.x + 3, c.y + r + 5.5))
        knot.closeSubpath()
        ctx.fill(knot, with: .color(cols.2))
        ctx.fill(body, with: .radialGradient(
            Gradient(stops: [
                .init(color: cols.0, location: 0),
                .init(color: cols.1, location: 0.45),
                .init(color: cols.2, location: 1),
            ]), center: pt(c.x + r * 0.42, c.y - r * 0.05), startRadius: 0, endRadius: r * 1.75))
        // 落日的暖色边光 + 天空的冷高光
        ctx.drawLayer { l in
            l.clip(to: body)
            l.addFilter(.blur(radius: 2.5))
            var rim = Path()
            rim.addEllipse(in: CGRect(x: c.x - r * 0.9 + 1.5, y: c.y - r + 1.5, width: r * 1.8 - 3, height: r * 2.08 - 3))
            l.stroke(rim, with: .linearGradient(
                Gradient(colors: [rgb(1, 0.85, 0.6, 0), rgb(1, 0.85, 0.6, 0.85)]),
                startPoint: pt(c.x - r * 0.2, c.y - r), endPoint: pt(c.x + r, c.y + r)), lineWidth: 3)
            l.fill(Path(ellipseIn: CGRect(x: c.x - r * 0.55, y: c.y - r * 0.72, width: r * 0.42, height: r * 0.62)),
                   with: .color(rgb(0.85, 0.92, 1, 0.5)))
        }
    }

    // 萤火 / 散景
    var glow = ctx
    glow.blendMode = .plusLighter
    for i in 0..<16 {
        let fi = Double(i)
        let bx = (rnd(21, i) * 0.5 + 0.5) * 300 + 9 * sin(w * t + fi * 1.9)
        let by = 215 + (rnd(22, i) * 0.5 + 0.5) * 170 + 7 * sin(w * 2 * t + fi * 0.7)
        let fl = 0.5 + 0.5 * sin(w * 3 * t + fi * 2.3)
        let r = 1.2 + (rnd(23, i) * 0.5 + 0.5) * 5.5
        glow.fill(Path(ellipseIn: CGRect(x: bx - r * 2.2, y: by - r * 2.2, width: r * 4.4, height: r * 4.4)),
                  with: .radialGradient(Gradient(colors: [rgb(1, 0.85, 0.45, 0.20 * fl), rgb(1, 0.7, 0.3, 0)]),
                                        center: pt(bx, by), startRadius: 0, endRadius: r * 2.2))
        glow.fill(Path(ellipseIn: CGRect(x: bx - 0.9, y: by - 0.9, width: 1.8, height: 1.8)),
                  with: .color(rgb(1, 0.93, 0.6, 0.75 * fl)))
    }

    // 暗角
    ctx.fill(full, with: .radialGradient(
        Gradient(colors: [rgb(0, 0, 0, 0), rgb(0, 0, 0.03, 0.12), rgb(0, 0, 0.04, 0.62)]),
        center: pt(160, 205), startRadius: 110, endRadius: 285))

    // 胶片颗粒
    let gs = Int(t * 30) % 64
    for i in 0..<360 {
        let gx = (rnd(31 + gs, i) * 0.5 + 0.5) * 300
        let gy = (rnd(131 + gs, i) * 0.5 + 0.5) * 400
        let bright = i % 2 == 0
        ctx.fill(Path(CGRect(x: gx, y: gy, width: 1.1, height: 1.1)),
                 with: .color(bright ? rgb(1, 1, 1, 0.07) : rgb(0, 0, 0, 0.10)))
    }
}

// MARK: - Doodle face

private let ink = rgb(0.13, 0.12, 0.16)
private let crRed = rgb(0.93, 0.25, 0.22)
private let crYellow = rgb(0.99, 0.75, 0.12)
private let crBlue = rgb(0.18, 0.36, 0.88)
private let crGreen = rgb(0.22, 0.62, 0.36)
private let crOrange = rgb(0.98, 0.52, 0.18)
private let crayons: [Color] = [crRed, crYellow, crBlue]

private func penStyle(_ w: Double) -> StrokeStyle {
    StrokeStyle(lineWidth: w, lineCap: .round, lineJoin: .round)
}

private func drawDoodle(_ ctx: GraphicsContext, _ f: DoodleFrame) {
    let t = f.t
    let d = f.draw
    let boil = Int(t * 7) % 4            // 线条沸腾:每 1/7 秒换一套抖动
    let full = Path(CGRect(x: 0, y: 0, width: 300, height: 400))
    let ps = pose(t)

    // 纸
    ctx.fill(full, with: .linearGradient(
        Gradient(colors: [rgb(1, 0.995, 0.985), rgb(0.985, 0.975, 0.955)]),
        startPoint: pt(0, 0), endPoint: pt(300, 400)))
    for i in 0..<150 {
        let gx = (rnd(41, i) * 0.5 + 0.5) * 300
        let gy = (rnd(42, i) * 0.5 + 0.5) * 400
        ctx.fill(Path(ellipseIn: CGRect(x: gx, y: gy, width: 1.4, height: 1.4)), with: .color(rgb(0.5, 0.42, 0.3, 0.07)))
    }

    func stroke(_ p: Path, _ col: Color, _ w: Double, _ a: Double, _ b: Double) {
        let k = seg(d, a, b)
        if k <= 0.001 { return }
        ctx.stroke(p.trimmedPath(from: 0, to: k), with: .color(col), style: penStyle(w))
    }

    // 地平线
    stroke(wobble([pt(34, 296), pt(150, 293), pt(268, 297)], seed: 100 + boil, amp: 1.3), ink.opacity(0.85), 1.6, 0.0, 0.22)

    // 小太阳(与照片里的落日同位)
    let sunC = pt(226, 262)
    stroke(zigzag(rows: 9, seed: 110 + boil, y0: sunC.y - 11, y1: sunC.y + 11, amp: 1.2) { u in circleSpan(sunC, 12, u) },
           crOrange.opacity(0.9), 3.6, 0.62, 0.86)
    stroke(wobCircle(sunC, 13, 13, seed: 114 + boil, amp: 0.9), ink, 1.5, 0.55, 0.72)
    for k in 0..<7 {
        let a = -Double.pi + Double(k) / 6 * Double.pi + 0.0
        let p0 = pt(sunC.x + cos(a) * 18, sunC.y + sin(a) * 18)
        let p1 = pt(sunC.x + cos(a) * 25, sunC.y + sin(a) * 25)
        let st = 0.70 + Double(k) * 0.025
        stroke(wobble([p0, p1], seed: 120 + k + boil * 7, amp: 0.7), crOrange, 2.0, st, st + 0.08)
    }

    // 草
    let tufts: [(Double, Double)] = [(52, 300), (84, 322), (176, 306), (206, 330), (246, 304), (140, 334), (66, 346)]
    for (i, g) in tufts.enumerated() {
        let st = 0.18 + Double(i) * 0.04
        let sway = sin(2 * Double.pi / loopP * 2 * t + Double(i)) * 1.5
        let p = wobble([pt(g.0 - 7, g.1 - 7 + 0), pt(g.0 - 3, g.1), pt(g.0 + sway, g.1 - 12), pt(g.0 + 3, g.1), pt(g.0 + 8 + sway, g.1 - 8)],
                       seed: 130 + i * 3 + boil, amp: 0.7, step: 30)
        stroke(p, crGreen, 2.0, st, st + 0.16)
    }

    // 小孩:填色
    let shirtFill = zigzag(rows: 11, seed: 150 + boil, y0: 214, y1: 248, amp: 1.2) { _ in (103, 133) }
    stroke(shirtFill, rgb(0.97, 0.90, 0.72, 0.95), 4.2, 0.30, 0.50)
    let shortsFill = zigzag(rows: 6, seed: 154 + boil, y0: 252, y1: 264, amp: 1.0) { _ in (104, 132) }
    stroke(shortsFill, crBlue.opacity(0.85), 3.8, 0.34, 0.50)
    let headC = pt(118, 196)
    let hair = zigzag(rows: 9, seed: 158 + boil, y0: 184, y1: 203, amp: 1.0) { u in circleSpan(headC, 13, 0.04 + u * 0.72) }
    stroke(hair, rgb(0.36, 0.22, 0.14), 3.4, 0.22, 0.40)

    // 小孩:轮廓
    stroke(wobCircle(headC, 13, 13.5, seed: 160 + boil, amp: 0.8), ink, 1.9, 0.05, 0.20)
    stroke(wobble([pt(104, 212), pt(132, 211), pt(136, 250), pt(100, 251)], seed: 164 + boil, amp: 0.9, closed: true), ink, 1.9, 0.12, 0.30)
    stroke(wobble([pt(102, 251), pt(102, 266), pt(117, 267), pt(118, 258), pt(119, 267), pt(134, 266), pt(134, 251)], seed: 168 + boil, amp: 0.7), ink, 1.9, 0.20, 0.34)
    stroke(wobble([pt(110, 267), pt(109, 291), pt(102, 293)], seed: 172 + boil, amp: 0.7), ink, 1.9, 0.26, 0.36)
    stroke(wobble([pt(126, 267), pt(127, 291), pt(135, 293)], seed: 176 + boil, amp: 0.7), ink, 1.9, 0.29, 0.39)
    stroke(wobble([pt(104, 217), pt(97, 232), pt(98, 242)], seed: 180 + boil, amp: 0.7), ink, 1.9, 0.24, 0.33)
    stroke(wobble([pt(132, 217), pt(142, 209), ps.hand], seed: 184 + boil, amp: 0.7), ink, 1.9, 0.27, 0.37)

    // 气球线
    for i in 0..<3 {
        let bot = pt(ps.b[i].x, ps.b[i].y + DoodlePose.r + 5)
        let st = 0.34 + Double(i) * 0.05
        let mid = pt((ps.hand.x + bot.x) / 2 + Double(i - 1) * 5 + rnd(190 + i, boil) * 1.2, (ps.hand.y + bot.y) / 2 + 6)
        stroke(smoothPath([ps.hand, mid, bot], closed: false), ink.opacity(0.9), 1.3, st, st + 0.16)
    }

    // 气球
    for i in 0..<3 {
        let c = ps.b[i]
        let r = DoodlePose.r
        let st = 0.46 + Double(i) * 0.09
        let ang = -0.5 + Double(i) * 0.45
        var layer = ctx
        layer.translateBy(x: c.x, y: c.y)
        layer.rotate(by: .radians(ang))
        let fill = zigzag(rows: 13, seed: 200 + i * 5 + boil, y0: -r * 0.95, y1: r * 0.95, amp: 1.6) { u in
            let s = circleSpan(.zero, r * 0.98, u)
            return (s.0 * 0.92, s.1 * 0.92)
        }
        let k = seg(d, st + 0.06, st + 0.36)
        if k > 0.001 {
            layer.stroke(fill.trimmedPath(from: 0, to: k), with: .color(crayons[i].opacity(0.88)), style: penStyle(4.6))
            let fill2 = zigzag(rows: 9, seed: 260 + i * 5 + boil, y0: -r * 0.8, y1: r * 0.8, amp: 2.2) { u in
                let s = circleSpan(.zero, r * 0.9, u)
                return (s.0 * 0.85, s.1 * 0.85)
            }
            layer.stroke(fill2.trimmedPath(from: 0, to: k), with: .color(crayons[i].opacity(0.45)), style: penStyle(3))
        }
        stroke(wobCircle(c, r * 0.9, r * 1.02, seed: 220 + i * 5 + boil, amp: 1.0), ink, 1.9, st, st + 0.16)
        stroke(wobble([pt(c.x, c.y + r + 1), pt(c.x - 3, c.y + r + 6), pt(c.x + 3, c.y + r + 6)], seed: 240 + i + boil, amp: 0.4, closed: true, step: 30),
               ink, 1.5, st + 0.12, st + 0.2)
        // 高光小弧
        var hl = Path()
        hl.addArc(center: c, radius: r * 0.58, startAngle: .degrees(200), endAngle: .degrees(250), clockwise: false)
        stroke(hl, .white.opacity(0.95), 2.6, st + 0.3, st + 0.4)
    }

    // 签名
    var sig: [CGPoint] = []
    var sx = 126.0
    while sx <= 172 {
        let u = (sx - 126) / 46
        let y = 366 + sin(u * 17) * 5.5 * (1 - u * 0.5) - u * 3
        sig.append(pt(sx + cos(u * 17) * 3, y))
        sx += 1.6
    }
    stroke(smoothPath(sig, closed: false), ink.opacity(0.7), 1.1, 0.82, 0.97)
    stroke(wobble([pt(122, 376), pt(180, 371)], seed: 300, amp: 0.6), ink.opacity(0.7), 1.0, 0.94, 1.0)
}

// MARK: - Background scribbles (outside the card)

private struct DoodleMark { var dx: Double; var dy: Double; var kind: Int; var col: Color; var rot: Double; var s: Double }

private let marks: [DoodleMark] = [
    DoodleMark(dx: -152, dy: -128, kind: 0, col: crYellow, rot: 0.2, s: 1.0),
    DoodleMark(dx: 156, dy: -150, kind: 1, col: crBlue, rot: -0.3, s: 1.0),
    DoodleMark(dx: -162, dy: 28, kind: 2, col: crBlue, rot: 0, s: 0.9),
    DoodleMark(dx: 160, dy: -12, kind: 0, col: crRed, rot: 0.6, s: 0.8),
    DoodleMark(dx: 150, dy: 122, kind: 3, col: crYellow, rot: 0.1, s: 1.0),
    DoodleMark(dx: -146, dy: 138, kind: 1, col: crRed, rot: 0.5, s: 0.9),
    DoodleMark(dx: -150, dy: -52, kind: 3, col: crRed, rot: -0.4, s: 0.8),
    DoodleMark(dx: 158, dy: 58, kind: 2, col: crGreen, rot: 0, s: 0.75),
]

private func drawMarks(_ ctx: GraphicsContext, center: CGPoint, unit: Double, f: DoodleFrame) {
    let boil = Int(f.t * 7) % 4
    for (i, m) in marks.enumerated() {
        let delay = Double(i) * 0.035
        let p = f.doodle ? max(0, min(1.15, f.pop - delay * 2.2 * (1 - clamp01(f.pop)))) : f.pop
        if p <= 0.01 { continue }
        var c = ctx
        // 从卡片中心向外弹出
        let k = 0.55 + 0.45 * p
        c.translateBy(x: center.x + m.dx * k * unit, y: center.y + m.dy * k * unit)
        c.rotate(by: .radians(m.rot + (1 - p) * 0.9))
        c.scaleBy(x: p * m.s, y: p * m.s)
        c.opacity = clamp01(p * 1.4)
        let sd = 400 + i * 11 + boil
        switch m.kind {
        case 0: // 星芒
            for q in 0..<4 {
                let a = Double(q) / 4 * Double.pi
                let r = q % 2 == 0 ? 10.0 : 6.5
                c.stroke(wobble([pt(-cos(a) * r, -sin(a) * r), pt(cos(a) * r, sin(a) * r)], seed: sd + q, amp: 0.6),
                         with: .color(m.col), style: penStyle(2.6))
            }
        case 1: // 波浪
            var pts: [CGPoint] = []
            for q in 0..<7 { pts.append(pt(Double(q) * 5 - 15, q % 2 == 0 ? -4 : 4)) }
            c.stroke(wobble(pts, seed: sd, amp: 0.6, step: 30), with: .color(m.col), style: penStyle(2.6))
        case 2: // 圈
            c.stroke(wobCircle(.zero, 7, 7, seed: sd, amp: 0.7, n: 9), with: .color(m.col), style: penStyle(2.6))
        default: // 三道小撇
            for q in 0..<3 {
                let x = Double(q - 1) * 7
                c.stroke(wobble([pt(x - 2, 6), pt(x + 2, -6 - Double(q % 2) * 3)], seed: sd + q, amp: 0.5),
                         with: .color(m.col), style: penStyle(2.6))
            }
        }
    }
}
