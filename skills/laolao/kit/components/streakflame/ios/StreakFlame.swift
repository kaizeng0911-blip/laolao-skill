import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #379 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#379
// 连胜火焰。正式用时把 streak / done 换成真实的连续天数和本周已打卡天数，checkIn 里同步到服务端
struct StreakFlame: View {
    @State private var streak = 11
    @State private var done = 3
    @State private var flareStart: Date? = nil
    private let days = ["一", "二", "三", "四", "五", "六", "日"]
    private let orange = Color(red: 1, green: 0.573, blue: 0.169), red = Color(red: 0.941, green: 0.243, blue: 0.243)

    var body: some View {
        ZStack {
            RadialGradient(colors: [Color(red: 0.231, green: 0.122, blue: 0.055), Color(red: 0.09, green: 0.043, blue: 0.02)], center: UnitPoint(x: 0.5, y: 0.35), startRadius: 0, endRadius: 260)
            Circle().fill(RadialGradient(colors: [orange.opacity(0.35), .clear], center: .center, startRadius: 0, endRadius: 100))
                .frame(width: 200, height: 200).scaleEffect(0.8 + Double(done) * 0.06).opacity(0.4 + Double(done) * 0.09)
                .position(x: 170, y: 160).animation(.easeOut(duration: 0.6), value: done)
            TimelineView(.animation) { tl in
                let t = tl.date.timeIntervalSinceReferenceDate
                let flare = flareStart.map { max(0, 1 - tl.date.timeIntervalSince($0) * 1.2) } ?? 0   // 网页里每帧减 0.02，约 0.8 秒落回
                Canvas { g, size in
                    let sx = size.width / 120, sy = size.height / 144
                    g.scaleBy(x: sx, y: sy)
                    for (k, L) in SFLayer.all.enumerated() {
                        let path = L.outline(t: t, flare: flare)
                        if k == 0 { g.addFilter(.shadow(color: Color(red: 1, green: 0.43, blue: 0.157).opacity(0.55), radius: 10)) }
                        g.fill(path, with: .linearGradient(Gradient(colors: L.colors), startPoint: CGPoint(x: 60, y: 138), endPoint: CGPoint(x: 60, y: 138 - L.h)))
                    }
                    // 火星：数量随打卡天数和 flare 增加
                    let count = 2 + Int((Double(done) * 0.7 + flare * 3).rounded())
                    for k in 0..<min(7, count) {
                        let life = 0.9 + Double(k % 3) * 0.3, q = (t + Double(k) * 0.37).truncatingRemainder(dividingBy: life) / life
                        let x = 60 + sin(Double(k) * 2.3) * 15 + sin(Double(k) * 1.7) * 15 * q + sin(q * 9 + Double(k)) * 3
                        let r = (1 + Double(k % 4) * 0.4) * (1 - q)
                        g.fill(Path(ellipseIn: CGRect(x: x - r, y: 138 - 70 - q * 80 - r, width: r * 2, height: r * 2)), with: .color(Color(red: 1, green: 0.816, blue: 0.541).opacity(1 - q)))
                    }
                }
            }
            .frame(width: 120, height: 144)
            .scaleEffect(0.8 + Double(done) * 0.05, anchor: UnitPoint(x: 0.5, y: 0.96))
            .animation(.timingCurve(0.3, 1.5, 0.5, 1, duration: 0.6), value: done)
            .position(x: 170, y: 98)
            .accessibilityHidden(true)

            HStack(alignment: .firstTextBaseline, spacing: 6) {
                Text("\(streak)").font(.system(size: 40, weight: .black).monospacedDigit()).foregroundStyle(Color(red: 1, green: 0.663, blue: 0.302))
                    .contentTransition(.numericText(value: Double(streak)))
                    .animation(.timingCurve(0.3, 1.5, 0.5, 1, duration: 0.5), value: streak)
                Text("天连续学习").font(.system(size: 14, weight: .heavy)).foregroundStyle(Color(red: 1, green: 0.847, blue: 0.659))
            }
            .position(x: 170, y: 194)
            .accessibilityElement(children: .combine)

            HStack(spacing: 6) {
                ForEach(0..<7, id: \.self) { i in
                    VStack(spacing: 4) {
                        Text(days[i]).font(.system(size: 10, weight: .heavy)).foregroundStyle(Color(red: 0.788, green: 0.651, blue: 0.541))
                        ZStack {
                            if i < done {
                                Circle().fill(LinearGradient(colors: [orange, red], startPoint: .topLeading, endPoint: .bottomTrailing))
                                Image(systemName: "checkmark").font(.system(size: 11, weight: .black)).foregroundStyle(.white)
                            } else {
                                Circle().strokeBorder(Color(red: 1, green: 0.847, blue: 0.659).opacity(0.35), style: StrokeStyle(lineWidth: 2, dash: [4, 3]))
                            }
                        }
                        .frame(width: 30, height: 30)
                        .overlay(Circle().stroke(Color(red: 1, green: 0.847, blue: 0.659), lineWidth: i == done ? 2 : 0).padding(-2))
                        .transition(.scale(scale: 0.3))
                    }
                    .frame(maxWidth: .infinity)
                }
            }
            .animation(.timingCurve(0.3, 1.8, 0.5, 1, duration: 0.45), value: done)
            .padding(.horizontal, 22).position(x: 170, y: 256)

            Text("整周打卡！").font(.system(size: 11, weight: .black)).foregroundStyle(Color(red: 0.231, green: 0.122, blue: 0.055))
                .padding(.horizontal, 10).padding(.vertical, 5).background(Color(red: 1, green: 0.831, blue: 0.231), in: Capsule())
                .rotationEffect(.degrees(done >= 7 ? 6 : -10)).scaleEffect(done >= 7 ? 1 : 0.5).opacity(done >= 7 ? 1 : 0)
                .animation(.timingCurve(0.3, 1.8, 0.5, 1, duration: 0.45), value: done)
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topTrailing).padding(18)

            Button { checkIn() } label: {
                Text(done >= 7 ? "开始下一周" : "今天学完了").font(.system(size: 13, weight: .black)).foregroundStyle(.white)
                    .padding(.horizontal, 20).padding(.vertical, 9)
                    .background(LinearGradient(colors: [orange, red], startPoint: .leading, endPoint: .trailing), in: Capsule())
                    .shadow(color: red.opacity(0.7), radius: 9, y: 8)
            }
            .buttonStyle(.plain)
            .frame(maxHeight: .infinity, alignment: .bottom).padding(.bottom, 20)
        }
        .foregroundStyle(Color(red: 1, green: 0.957, blue: 0.902))
        .frame(width: 340, height: 340)
        .clipShape(RoundedRectangle(cornerRadius: 30))
        .sensoryFeedback(trigger: done) { _, d in d >= 7 ? .success : (d > 0 ? .impact(weight: .medium) : nil) }   // 原版没有震动，这里打卡时震一下，整周打满 success
    }

    private func checkIn() {
        if done >= 7 { done = 0; return }
        done += 1; streak += 1
        flareStart = Date()
    }
}

// 一层火苗
private struct SFLayer {
    let w: Double, h: Double, ph: Double, sw: Double, colors: [Color]
    static let pro: [(Double, Double)] = [(0.05, 0.6), (0.19, 0.96), (0.37, 1), (0.55, 0.8), (0.71, 0.52), (0.85, 0.26)]
    static let all = [
        SFLayer(w: 40, h: 126, ph: 0, sw: 1, colors: [Color(red: 1, green: 0.478, blue: 0.102), Color(red: 0.961, green: 0.275, blue: 0.165), Color(red: 0.851, green: 0.149, blue: 0.169)]),
        SFLayer(w: 28, h: 88, ph: 1.7, sw: 0.8, colors: [Color(red: 1, green: 0.761, blue: 0.29), Color(red: 1, green: 0.541, blue: 0.122)]),
        SFLayer(w: 15, h: 48, ph: 3.1, sw: 0.55, colors: [Color(red: 1, green: 0.984, blue: 0.918), Color(red: 1, green: 0.886, blue: 0.478)])
    ]

    func outline(t: Double, flare: Double) -> Path {
        let cx = 60.0, base = 138.0
        let w = self.w * (1 + flare * 0.08), h = self.h * (1 + flare * 0.2)
        func swing(_ f: Double) -> Double { (sin(t * 1.7 + ph) * 0.6 + sin(t * 2.9 + ph * 2) * 0.4) * h * 0.13 * sw * pow(f, 1.5) }
        var right: [CGPoint] = [], left: [CGPoint] = []
        for (f, k) in SFLayer.pro {
            let y = base - f * h, x = k * w, s0 = swing(f)
            right.append(CGPoint(x: cx + x + s0 + sin(t * 6.1 + f * 7 + ph) * w * 0.07 * f, y: y))
            left.insert(CGPoint(x: cx - x + s0 - sin(t * 5.3 + f * 6 + ph + 2) * w * 0.07 * f, y: y), at: 0)
        }
        let tip = CGPoint(x: cx + swing(1) + sin(t * 4.3 + ph) * w * 0.12, y: base - h * (1 + sin(t * 5.2 + ph) * 0.035))
        let pts = [CGPoint(x: cx, y: base)] + right + [tip, tip] + left
        let n = pts.count
        var p = Path(); p.move(to: pts[0])
        // Catmull-Rom 转三次贝塞尔：每段的两个控制点 = 端点 ± (相邻两点之差) / 6
        for i in 0..<n {
            let a = pts[(i - 1 + n) % n], b = pts[i], c = pts[(i + 1) % n], e = pts[(i + 2) % n]
            p.addCurve(to: c, control1: CGPoint(x: b.x + (c.x - a.x) / 6, y: b.y + (c.y - a.y) / 6), control2: CGPoint(x: c.x - (e.x - b.x) / 6, y: c.y - (e.y - b.y) / 6))
        }
        p.closeSubpath()
        return p
    }
}

// 用法：StreakFlame()
