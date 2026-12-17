import SwiftUI

// 需要 iOS 17 及以上
// 照 React Bits「GooeyNav」移植（MIT 协议）· https://reactbits.dev
// 黏液导航栏。正式用时把 items 换成真实的标签，onChange 里切换页面
struct GooeyNavBar: View {
    var items: [(String, String)] = [("单词", "book.closed"), ("听力", "headphones"), ("口语", "mic"), ("我的", "person")]
    var onChange: (Int) -> Void = { _ in }
    @State private var current = 0
    @State private var frames: [Int: CGRect] = [:]
    @State private var sim = GNSim()
    @State private var tick = 0
    private let pill = Color(red: 0.486, green: 0.388, blue: 0.902)
    private let tints: [Color] = [Color(red: 0.659, green: 0.592, blue: 1), Color(red: 0.498, green: 0.698, blue: 1), Color(red: 0.373, green: 0.827, blue: 0.729)]

    var body: some View {
        TimelineView(.animation(paused: sim.resting)) { tl in
            let _ = sim.step(to: tl.date, rects: frames)   // 每帧推进一次模拟
            ZStack {
                // 黏液层：药丸和水滴先模糊、再按透明度阈值切出清晰边缘，挨得近的就会连成一片
                Canvas { g, _ in
                    g.addFilter(.alphaThreshold(min: 0.5, color: pill))
                    g.addFilter(.blur(radius: 6))
                    g.drawLayer { l in
                        for (i, s) in sim.pills where s.scale > 0.002 {
                            if let r = sim.shape(i, s.scale, frames) { l.fill(Capsule().path(in: r), with: .color(.black)) }
                        }
                        for d in sim.drops where d.state != .waiting {
                            let rad = 0.26 * 38 * d.size * min(d.emerged, 1 - d.absorbed)
                            if rad > 0.05 { l.fill(Circle().path(in: CGRect(x: d.x - rad, y: d.y - rad, width: rad * 2, height: rad * 2)), with: .color(.black)) }
                        }
                    }
                }
                .allowsHitTesting(false)
                // 水滴的颜色：在黏液层上面叠一层同位置的彩色小圆（不模糊）
                Canvas { g, _ in
                    for d in sim.drops where d.state == .flying {
                        let rad = 0.26 * 38 * d.size * min(d.emerged, 1 - d.absorbed) * 0.8
                        g.fill(Circle().path(in: CGRect(x: d.x - rad, y: d.y - rad, width: rad * 2, height: rad * 2)), with: .color(tints[d.tint]))
                    }
                }
                .allowsHitTesting(false)
                labels(active: false)
                // 选中标签的白字：只在药丸形状里显示
                labels(active: true)
                    .mask {
                        Canvas { g, _ in
                            g.addFilter(.alphaThreshold(min: 0.5))
                            g.addFilter(.blur(radius: 6))
                            g.drawLayer { l in
                                for (i, s) in sim.pills where s.scale > 0.002 {
                                    if let r = sim.shape(i, s.scale, frames) { l.fill(Capsule().path(in: r), with: .color(.black)) }
                                }
                            }
                        }
                    }
                    .allowsHitTesting(false)
                    .accessibilityHidden(true)
            }
            .coordinateSpace(name: "gn")
        }
        .padding(6)
        .background(.white.opacity(0.78), in: Capsule())
        .background(.ultraThinMaterial, in: Capsule())
        .overlay(Capsule().strokeBorder(Color.black.opacity(0.07)))
        .shadow(color: Color(red: 0.235, green: 0.157, blue: 0.549).opacity(0.3), radius: 22, y: 14)
        .onPreferenceChange(GNFrames.self) { f in
            frames = f
            if sim.pills.isEmpty { sim.settle(current) }
        }
        .sensoryFeedback(.impact(weight: .light), trigger: tick)   // 原版没有震动，这里切换标签时轻震一下
    }

    private func labels(active: Bool) -> some View {
        HStack(spacing: 2) {
            ForEach(items.indices, id: \.self) { i in
                Button { select(i) } label: {
                    HStack(spacing: 6) {
                        Image(systemName: items[i].1).font(.system(size: 15, weight: .semibold))
                        Text(items[i].0).font(.system(size: 14, weight: .bold))
                    }
                    .foregroundStyle(active ? Color.white : Color(red: 0.153, green: 0.153, blue: 0.165).opacity(0.62))
                    .padding(.horizontal, 15).frame(height: 38)
                    .contentShape(Capsule())
                }
                .buttonStyle(.plain)
                .disabled(active)
                .accessibilityAddTraits(i == current ? .isSelected : [])
                .background(GeometryReader { g in Color.clear.preference(key: GNFrames.self, value: active ? [:] : [i: g.frame(in: .named("gn"))]) })
            }
        }
    }

    private func select(_ i: Int) {
        guard i != current else { return }
        current = i
        tick += 1
        sim.go(i, rects: frames)
        onChange(i)
    }
}

private struct GNFrames: PreferenceKey {
    static let defaultValue: [Int: CGRect] = [:]
    static func reduce(value: inout [Int: CGRect], nextValue: () -> [Int: CGRect]) { value.merge(nextValue()) { $1 } }
}

// 药丸和水滴的模拟（照网页版的 frame()：水滴等一会儿起飞、飞的时候从旧药丸带走质量、到了被新药丸吸收；药丸大小用弹簧追质量）
// 用 class：TimelineView 每帧调 step 原地推进，不触发额外的状态刷新
private final class GNSim {
    enum State { case waiting, flying, absorbing }
    struct Drop { var x, y: Double; var vx = 0.0, vy = 0.0; var mass, size: Double; var given = 0.0; var source, index: Int; var leave: Double; var emerged = 0.0, absorbed = 0.0; var state = State.waiting; var tint: Int; var start = 0.0, duration = 0.0; var path: [Double] = [] }
    struct Pill { var mass = 0.0, scale = 0.0, velocity = 0.0, outgoing = 0.0 }
    var pills: [Int: Pill] = [:]
    var drops: [Drop] = []
    var target = -1
    var last = Date.timeIntervalSinceReferenceDate
    var resting: Bool {
        guard drops.isEmpty, pills.count == 1, let p = pills[target] else { return pills.isEmpty }
        return abs(p.mass - p.scale) < 0.0008 && abs(p.velocity) < 0.004
    }

    func settle(_ i: Int) { pills = [i: Pill(mass: 1, scale: 1)]; drops = []; target = i }

    func shape(_ i: Int, _ amount: Double, _ rects: [Int: CGRect]) -> CGRect? {
        guard let r = rects[i], amount > 0.002 else { return nil }
        let h = r.height * min(1.08, 0.42 + 0.58 * sqrt(max(0, amount)))
        let w = max(h, r.width * pow(max(0, amount), 0.75))
        return CGRect(x: r.midX - w / 2, y: r.midY - h / 2, width: w, height: h)
    }

    private func plan(_ k: Int, _ rects: [Int: CGRect], _ now: Double, fresh: Bool) {
        guard let r = rects[drops[k].index] else { return }
        let ex = r.midX + Double.random(in: -0.5...0.5) * r.width * 0.45, ey = r.midY + Double.random(in: -0.5...0.5) * r.height * 0.2
        let duration = max(0.15, 0.6 * Double.random(in: 0.62...0.94) + Double.random(in: -0.5...0.5) * 0.3 * 0.6)
        let out = Double.random(in: 0...(2 * .pi)), into = Double.random(in: 0...(2 * .pi))
        let burst = 56 * Double.random(in: 0.7...1.3), swing = 56 * Double.random(in: 0.55...1.1), carry = min(duration / 3, 0.12)
        var d = drops[k]
        d.start = now; d.duration = duration
        d.path = [d.x, d.y,
                  fresh ? d.x + cos(out) * burst * 1.6 : d.x + d.vx * carry, fresh ? d.y + sin(out) * burst * 1.6 : d.y + d.vy * carry,
                  ex + cos(into) * swing * 1.5, ey + sin(into) * swing * 1.5, ex, ey]
        drops[k] = d
    }

    func go(_ i: Int, rects: [Int: CGRect]) {
        guard i != target, rects[i] != nil, target >= 0 else { settle(i); return }
        let now = Date.timeIntervalSinceReferenceDate
        target = i
        if pills[i] == nil { pills[i] = Pill() }
        for k in drops.indices {
            drops[k].index = i
            if drops[k].state != .waiting { drops[k].mass *= 1 - drops[k].absorbed; drops[k].absorbed = 0; drops[k].state = .flying; plan(k, rects, now, fresh: false) }
        }
        for from in Array(pills.keys) where from != i {
            guard var src = pills[from], let r = rects[from] else { continue }
            let avail = src.mass - src.outgoing
            guard avail > 0.002 else { continue }
            let count = min(32 - drops.count, max(1, Int((15 * avail).rounded())))
            guard count > 0 else { continue }
            for _ in 0..<count {
                let m = avail / Double(count)
                src.outgoing += m
                drops.append(Drop(x: r.midX + Double.random(in: -0.5...0.5) * r.width * 0.6, y: r.midY + Double.random(in: -0.5...0.5) * r.height * 0.3,
                                  mass: m, size: Double.random(in: 0.8...1.2), source: from, index: i, leave: now + Double.random(in: 0...0.096), tint: Int.random(in: 0...2)))
            }
            pills[from] = src
        }
        last = now
    }

    func step(to date: Date, rects: [Int: CGRect]) {
        let now = date.timeIntervalSinceReferenceDate, dt = min(0.05, max(0, now - last))
        last = now
        for k in stride(from: drops.count - 1, through: 0, by: -1) {
            var d = drops[k]
            if d.state == .waiting { if now < d.leave { continue }; d.state = .flying; drops[k] = d; plan(k, rects, now, fresh: true); d = drops[k] }
            if d.state == .flying {
                d.emerged = min(1, d.emerged + dt / 0.09)
                if var src = pills[d.source], d.given < d.mass {
                    let st = min(d.mass * (dt / 0.09), d.mass - d.given)
                    src.mass = max(0, src.mass - st); src.outgoing = max(0, src.outgoing - st); d.given += st
                    pills[d.source] = src
                }
                let t = min(1, max(0, (now - d.start) / d.duration))
                let e = t < 0.5 ? 4 * t * t * t : 1 - pow(-2 * t + 2, 3) / 2, u = 1 - e, p = d.path
                let x = u * u * u * p[0] + 3 * u * u * e * p[2] + 3 * u * e * e * p[4] + e * e * e * p[6]
                let y = u * u * u * p[1] + 3 * u * u * e * p[3] + 3 * u * e * e * p[5] + e * e * e * p[7]
                if dt > 0 { d.vx = (x - d.x) / dt; d.vy = (y - d.y) / dt }
                d.x = x; d.y = y
                if t >= 1 { d.state = .absorbing }
            }
            if d.state == .absorbing {
                let st = min(1 - d.absorbed, dt / 0.12)
                d.absorbed += st; d.vx *= 0.8; d.vy *= 0.8
                var host = pills[d.index] ?? Pill()
                host.mass = min(1, host.mass + d.mass * st)
                pills[d.index] = host
                if d.absorbed >= 1 { drops.remove(at: k); continue }
            }
            drops[k] = d
        }
        // 弹簧：ω = 26，阻尼 1 − 0.72 × 晃动(0.5)，按 1/240 秒细分积分
        let zeta = 1 - 0.72 * 0.5, omega = 26.0, steps = max(1, Int((dt * 240).rounded(.up))), h = dt / Double(steps)
        for key in Array(pills.keys) {
            guard var s = pills[key] else { continue }
            for _ in 0..<steps { s.velocity += (omega * omega * (s.mass - s.scale) - 2 * zeta * omega * s.velocity) * h; s.scale += s.velocity * h }
            if key != target && s.mass <= 0.002 && s.outgoing <= 0.002 && abs(s.scale) < 0.004 { pills[key] = nil } else { pills[key] = s }
        }
    }
}

// 用法：GooeyNavBar { 切换到第 $0 页() }
