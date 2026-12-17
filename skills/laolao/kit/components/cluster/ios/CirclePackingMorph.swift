import SwiftUI

// 需要 iOS 17 及以上
import UIKit

/// 圆点团变形（启动页 / 主题切换的背景动画）：280 个正圆挤成一团，每 1.8 秒带弹性地重新排布一次，同时换一套配色（余烬 → 暮色 → 花瓣）；
/// 手指按住时附近的圆点被推开、缩小，点一下有一圈涟漪。配色、时间、弹簧照搬参考实现，配色名换成中文
struct CirclePackingMorph: View {
    private let scene = ClusterScene()
    private let start = Date().timeIntervalSinceReferenceDate
    private let haptic = UIImpactFeedbackGenerator(style: .soft)   // 原版没有震动：手指按下时轻震

    var body: some View {
        TimelineView(.animation) { tl in
            let now = tl.date.timeIntervalSinceReferenceDate
            Canvas(rendersAsynchronously: false) { ctx, size in
                draw(ctx: &ctx, size: size, now: now)
            }
        }
        .ignoresSafeArea()
        .contentShape(Rectangle())
        .gesture(
            DragGesture(minimumDistance: 0, coordinateSpace: .global)
                .onChanged { v in
                    let now = Date().timeIntervalSinceReferenceDate
                    if !scene.touchDown {
                        scene.touchDown = true
                        scene.touchStart = now
                        haptic.impactOccurred()
                        scene.ripples.append((v.location, now))
                        if scene.ripples.count > 4 { scene.ripples.removeFirst() }
                    }
                    scene.touch = v.location
                }
                .onEnded { _ in
                    scene.touchDown = false
                    scene.touchEnd = Date().timeIntervalSinceReferenceDate
                }
        )
    }

    private func draw(ctx: inout GraphicsContext, size: CGSize, now: Double) {
        let t = (now - start + clusterLoopDur - 0.65).truncatingRemainder(dividingBy: clusterLoopDur)
        let seg = Int(t / clusterSegDur) % 3
        let u = t - Double(seg) * clusterSegDur

        // 当前处于：从 from 布局到 to 布局，e 为过渡已进行秒数
        let from: Int, to: Int, e: Double
        if u >= clusterHoldDur {
            from = seg; to = (seg + 1) % 3; e = u - clusterHoldDur
        } else {
            from = (seg + 2) % 3; to = seg; e = u + (clusterSegDur - clusterHoldDur)
        }
        let A = scene.layouts[from], B = scene.layouts[to]
        let pa = clusterPalettes[from], pb = clusterPalettes[to]
        let delays = scene.delays[to]

        // 背景
        let bgT = clSmooth((e - 0.06) / 0.42)
        ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .color(pa.bg.mix(pb.bg, bgT).color))

        let side = min(size.width, size.height)
        let breathe = 1 + 0.012 * sin(2 * .pi * t / clusterLoopDur * 3)
        let R = side * 0.455 * breathe
        let cx = size.width / 2, cy = size.height * 0.47

        // 触摸强度
        let touchAmt: Double = scene.touchDown
            ? clSmooth((now - scene.touchStart) / 0.18)
            : exp(-(now - scene.touchEnd) * 6)
        let tx = (Double(scene.touch.x) - cx) / R, ty = (Double(scene.touch.y) - cy) / R

        // 从小到大的索引倒序绘制，使大圆在上层弹出更有体积感
        for i in stride(from: clusterDotCount - 1, through: 0, by: -1) {
            let a = A[i], b = B[i]
            let p = (e - delays[i]) / 0.5
            var s = 0.0, squeeze = 0.0, cm = 0.0
            if p > 0 {
                // 欠阻尼弹簧
                s = 1 - exp(-6.2 * p) * cos(8.4 * p)
                squeeze = sin(.pi * clClamp01(p * 1.25))
                cm = clSmooth(p * 1.6)
            }
            // 弧形路径：垂直于位移方向的侧向偏移
            let dx = b.x - a.x, dy = b.y - a.y
            let arc = sin(.pi * clClamp01(p)) * 0.22 * (scene.jitter[i] - 0.5) * 2
            var x = a.x + dx * s - dy * arc
            var y = a.y + dy * s + dx * arc
            var r = (a.r + (b.r - a.r) * s) * (1 - 0.3 * squeeze)

            // 静息微漂
            let ph = scene.jitter[i] * 2 * .pi
            let w = 2 * .pi * t / clusterLoopDur
            x += 0.004 * sin(w * 3 + ph)
            y += 0.004 * cos(w * 2 + ph * 1.7)

            // 手指排斥
            if touchAmt > 0.003 {
                let qx = x - tx, qy = y - ty
                let d2 = qx * qx + qy * qy
                let f = touchAmt * 0.2 * exp(-d2 / 0.09)
                let d = max(sqrt(d2), 0.0001)
                x += qx / d * f
                y += qy / d * f
                r *= 1 - 0.35 * touchAmt * exp(-d2 / 0.05)
            }
            // 点击涟漪
            for rp in scene.ripples {
                let age = now - rp.t
                if age > 1.4 { continue }
                let rx = x - (Double(rp.p.x) - cx) / R, ry = y - (Double(rp.p.y) - cy) / R
                let d = max(sqrt(rx * rx + ry * ry), 0.0001)
                let front = age * 2.2
                let k = exp(-pow((d - front) / 0.22, 2)) * exp(-age * 2.6)
                x += rx / d * k * 0.11
                y += ry / d * k * 0.11
                r *= 1 + 0.35 * k
            }

            let col = pa.tones[a.tone].mix(pb.tones[b.tone], cm)
            let rr = max(r, 0.0005) * R
            let rect = CGRect(x: cx + x * R - rr, y: cy + y * R - rr, width: rr * 2, height: rr * 2)
            ctx.fill(Path(ellipseIn: rect), with: .color(col.color))
        }

        // 底部原创中性标识：三枚相位圆点 + 小字
        let ink = pa.ink.mix(pb.ink, bgT)
        let by = size.height * 0.885
        let active = Double(to) * bgT + Double(from) * (1 - bgT)
        for k in 0..<3 {
            var dist = abs(Double(k) - active)
            dist = min(dist, 3 - dist)
            let on = clClamp01(1 - dist)
            let pr = side * (0.008 + 0.006 * on)
            let px = cx + (Double(k) - 1) * side * 0.05
            ctx.fill(Path(ellipseIn: CGRect(x: px - pr, y: by - pr, width: pr * 2, height: pr * 2)),
                     with: .color(ink.color.opacity(0.25 + 0.75 * on)))
        }
        let fs = side * 0.03
        let labelA = Text("配色 · \(pa.name)").font(.system(size: fs, weight: .semibold, design: .rounded)).kerning(fs * 0.28)
            .foregroundColor(ink.color.opacity(0.7 * (1 - bgT)))
        let labelB = Text("配色 · \(pb.name)").font(.system(size: fs, weight: .semibold, design: .rounded)).kerning(fs * 0.28)
            .foregroundColor(ink.color.opacity(0.7 * bgT))
        let lp = CGPoint(x: cx, y: by + side * 0.058)
        ctx.draw(labelA, at: CGPoint(x: lp.x, y: lp.y - side * 0.012 * bgT))
        ctx.draw(labelB, at: CGPoint(x: lp.x, y: lp.y + side * 0.012 * (1 - bgT)))
    }
}

private struct ClusterRNG {
    var s: UInt64
    init(_ seed: UInt64) { s = seed &* 0x9E3779B97F4A7C15 | 1 }
    mutating func next() -> Double {
        s ^= s << 13; s ^= s >> 7; s ^= s << 17
        return Double(s % 1_000_003) / 1_000_003.0
    }
    mutating func range(_ a: Double, _ b: Double) -> Double { a + (b - a) * next() }
}

private struct ClusterDot {
    var x: Double
    var y: Double
    var r: Double
    var tone: Int
}

private struct ClusterRGB {
    var r: Double, g: Double, b: Double
    init(_ hex: UInt32) {
        r = Double((hex >> 16) & 0xFF) / 255
        g = Double((hex >> 8) & 0xFF) / 255
        b = Double(hex & 0xFF) / 255
    }
    init(r: Double, g: Double, b: Double) { self.r = r; self.g = g; self.b = b }
    func mix(_ o: ClusterRGB, _ t: Double) -> ClusterRGB {
        ClusterRGB(r: r + (o.r - r) * t, g: g + (o.g - g) * t, b: b + (o.b - b) * t)
    }
    var color: Color { Color(red: r, green: g, blue: b) }
}

private struct ClusterPalette {
    var bg: ClusterRGB
    var tones: [ClusterRGB]
    var ink: ClusterRGB
    var name: String
}

private let clusterPalettes: [ClusterPalette] = [
    ClusterPalette(bg: ClusterRGB(0xFFF0DC),
            tones: [ClusterRGB(0x1B1F3B), ClusterRGB(0xFF6B4A), ClusterRGB(0xFFFFFF), ClusterRGB(0xFFB52E), ClusterRGB(0xFF8E72), ClusterRGB(0x1B1F3B)],
            ink: ClusterRGB(0x1B1F3B), name: "余烬"),
    ClusterPalette(bg: ClusterRGB(0xC7C4D4),
            tones: [ClusterRGB(0x4B2A8C), ClusterRGB(0x8E5CF5), ClusterRGB(0x2B2733), ClusterRGB(0xC79BFF), ClusterRGB(0x6A3FD0), ClusterRGB(0xE9B8FF)],
            ink: ClusterRGB(0x2B2733), name: "暮色"),
    ClusterPalette(bg: ClusterRGB(0xE3EDF6),
            tones: [ClusterRGB(0xA9C9E8), ClusterRGB(0xFBE3A8), ClusterRGB(0xF4A6B4), ClusterRGB(0xF6CDB0), ClusterRGB(0x8C8272), ClusterRGB(0xBFDDC8)],
            ink: ClusterRGB(0x5A6470), name: "花瓣"),
]

private let clusterDotCount = 280

private func makeClusterLayout(seed: UInt64) -> [ClusterDot] {
    var rng = ClusterRNG(seed)
    // 目标半径：由大到小
    var targets: [Double] = []
    for _ in 0..<6 { targets.append(rng.range(0.165, 0.215)) }
    for _ in 0..<16 { targets.append(rng.range(0.085, 0.125)) }
    for _ in 0..<40 { targets.append(rng.range(0.042, 0.068)) }
    for _ in 0..<80 { targets.append(rng.range(0.022, 0.036)) }
    while targets.count < clusterDotCount { targets.append(rng.range(0.010, 0.019)) }
    targets.sort(by: >)

    var dots: [ClusterDot] = []
    dots.reserveCapacity(clusterDotCount)
    let gap = 0.006
    for (i, t) in targets.enumerated() {
        var r = t
        var placed = false
        while !placed {
            for _ in 0..<260 {
                let a = rng.range(0, 2 * .pi)
                let d = sqrt(rng.next()) * (1 - r)
                let x = cos(a) * d, y = sin(a) * d
                var ok = true
                for o in dots {
                    let dx = o.x - x, dy = o.y - y
                    let m = o.r + r + gap
                    if dx * dx + dy * dy < m * m { ok = false; break }
                }
                if ok {
                    // 相邻大圆避免同色：色调随机但大圆轮转
                    let tone = i < 22 ? (i * 5 + Int(rng.next() * 2)) % 6 : Int(rng.next() * 6) % 6
                    dots.append(ClusterDot(x: x, y: y, r: r, tone: tone))
                    placed = true
                    break
                }
            }
            if !placed { r *= 0.88 }
        }
    }
    return dots
}

private final class ClusterScene {
    let layouts: [[ClusterDot]]
    let delays: [[Double]]   // 进入该布局时每个点的错峰延迟
    let jitter: [Double]
    var touch: CGPoint = .zero
    var touchDown = false
    var touchStart: Double = -100
    var touchEnd: Double = -100
    var ripples: [(p: CGPoint, t: Double)] = []

    init() {
        var ls = [makeClusterLayout(seed: 11), makeClusterLayout(seed: 47), makeClusterLayout(seed: 93)]
        // 打乱同级别大小的对应关系，让路径更有交错感
        var rng = ClusterRNG(5)
        for k in 0..<ls.count {
            var l = ls[k]
            var i = 0
            while i < l.count {
                let j = min(l.count, i + (i < 22 ? 4 : 12))
                var seg = Array(l[i..<j])
                for a in stride(from: seg.count - 1, to: 0, by: -1) {
                    let b = Int(rng.next() * Double(a + 1)) % (a + 1)
                    seg.swapAt(a, b)
                }
                l.replaceSubrange(i..<j, with: seg)
                i = j
            }
            ls[k] = l
        }
        layouts = ls
        var ds: [[Double]] = []
        for k in 0..<ls.count {
            let prev = ls[(k + ls.count - 1) % ls.count]
            // 由中心向外扩散的错峰 + 少量随机
            ds.append(prev.map { d in
                let dist = sqrt(d.x * d.x + d.y * d.y)
                return dist * 0.26 + rng.next() * 0.08
            })
        }
        delays = ds
        jitter = (0..<clusterDotCount).map { _ in rng.next() }
    }
}

private let clusterSegDur = 1.8
private let clusterHoldDur = 0.95
private let clusterLoopDur = clusterSegDur * 3

@inline(__always) private func clClamp01(_ x: Double) -> Double { min(1, max(0, x)) }
@inline(__always) private func clSmooth(_ x: Double) -> Double { let t = clClamp01(x); return t * t * (3 - 2 * t) }
