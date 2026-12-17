import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #331 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#331
// 转盘抽奖。正式用时把 segs 换成你的奖品，结果最好由服务端决定后再算出要停的角度
struct PrizeWheel: View {
    var segs = ["主题", "没中", "贴纸", "书签", "没中", "徽章", "词书", "再来"]
    var colors: [Color] = [Color(red: 1, green: 0.42, blue: 0.42), Color(red: 0.286, green: 0.314, blue: 0.341), Color(red: 0.988, green: 0.769, blue: 0.098), Color(red: 0.318, green: 0.812, blue: 0.4),
                           Color(red: 0.525, green: 0.557, blue: 0.588), Color(red: 0.302, green: 0.671, blue: 0.969), Color(red: 0.969, green: 0.514, blue: 0.675), Color(red: 0.592, green: 0.459, blue: 0.98)]
    @State private var ang: Double = 0
    @State private var vel: Double = 0
    @State private var flap: Double = 0
    @State private var spinning = false
    @State private var dragging = false
    @State private var lastSeg = 0
    @State private var result: Int? = nil
    @State private var lastFrame = Date()
    @State private var history: [(Date, Double)] = []
    @State private var dragAngle: Double = 0
    @State private var tick = 0

    private var n: Int { segs.count }

    var body: some View {
        ZStack {
            RadialGradient(colors: [Color(red: 0.486, green: 0.388, blue: 0.902), Color(red: 0.247, green: 0.173, blue: 0.561)], center: UnitPoint(x: 0.5, y: 0.35), startRadius: 0, endRadius: 280)
            TimelineView(.animation(paused: !spinning && abs(flap) < 0.3)) { tl in
                wheel
                    .onChange(of: tl.date) { step(tl.date) }
            }
            .frame(width: 240, height: 240)
            .shadow(color: .black.opacity(0.45), radius: 10, y: 14)
            .gesture(DragGesture(minimumDistance: 0, coordinateSpace: .local)
                .onChanged { g in
                    let a = atan2(g.location.y - 120, g.location.x - 120) * 180 / .pi
                    if !dragging { dragging = true; spinning = false; vel = 0; result = nil; dragAngle = a; history = [(Date(), ang)]; return }
                    var d = a - dragAngle; if d > 180 { d -= 360 }; if d < -180 { d += 360 }
                    dragAngle = a; ang += d
                    history.append((Date(), ang)); if history.count > 40 { history.removeFirst() }
                    checkSeg()
                }
                .onEnded { _ in
                    dragging = false
                    let now = Date()
                    guard let ref = history.last(where: { now.timeIntervalSince($0.0) >= 0.12 }) ?? history.first else { return }
                    let v = (ang - ref.1) / max(0.05, now.timeIntervalSince(ref.0))
                    if abs(v) > 120 { start(max(-1800, min(1800, v * 1.3))) }
                })
            .padding(.bottom, 60)
            .accessibilityLabel("抽奖转盘")
            .accessibilityAction(named: "转一下") { start(900 + Double.random(in: 0...500)) }

            WheelPointer().frame(width: 26, height: 36).rotationEffect(.degrees(flap), anchor: UnitPoint(x: 0.5, y: 8 / 36))
                .shadow(color: .black.opacity(0.4), radius: 3, y: 3)
                .frame(maxHeight: .infinity, alignment: .top).padding(.top, 26)

            HStack(spacing: 12) {
                Button { if !spinning { start(900 + Double.random(in: 0...500)) } } label: {
                    Text("转一下").font(.system(size: 13, weight: .black)).foregroundStyle(Color(red: 0.247, green: 0.173, blue: 0.561))
                        .padding(.horizontal, 20).padding(.vertical, 9)
                        .background(Color(red: 0.988, green: 0.769, blue: 0.098), in: Capsule())
                        .background(Color(red: 0.902, green: 0.467, blue: 0), in: Capsule()).offset(y: 0)
                        .shadow(color: Color(red: 0.902, green: 0.467, blue: 0), radius: 0, y: 6)
                }
                .buttonStyle(.plain)
                Text(result.map { "结果：" + segs[$0] } ?? " ").font(.system(size: 13, weight: .heavy)).foregroundStyle(.white).frame(minWidth: 96)
                    .opacity(result == nil ? 0 : 1).offset(y: result == nil ? 6 : 0)
                    .animation(.timingCurve(0.3, 1.6, 0.5, 1, duration: 0.4), value: result)
            }
            .frame(maxHeight: .infinity, alignment: .bottom).padding(.bottom, 16)
        }
        .frame(width: 340, height: 340)
        .clipShape(RoundedRectangle(cornerRadius: 30))
        .sensoryFeedback(.selection, trigger: tick)                                            // 原版没有震动，这里指针每拨过一格轻震一下
        .sensoryFeedback(trigger: result) { _, r in r.map { segs[$0] == "没中" ? .impact(weight: .light) : .success } }   // 停下时：中奖 success，没中轻震
    }

    private var wheel: some View {
        ZStack {
            ForEach(0..<n, id: \.self) { i in
                WheelSlice(i: i, n: n).fill(colors[i % colors.count])
                    .brightness(result == nil ? 0 : (result == i ? 0.2 : -0.25))
                WheelSlice(i: i, n: n).stroke(.white, lineWidth: 2)
                Text(segs[i]).font(.system(size: 13, weight: .black)).foregroundStyle(.white)
                    .offset(y: -74).rotationEffect(.degrees((Double(i) + 0.5) * 360 / Double(n)))
                Circle().fill(Color(red: 1, green: 0.953, blue: 0.749)).frame(width: 6, height: 6)
                    .offset(y: -106).rotationEffect(.degrees(Double(i) * 360 / Double(n)))
            }
            Circle().stroke(Color(red: 1, green: 0.831, blue: 0.231), lineWidth: 8).frame(width: 232, height: 232)
            Circle().fill(.white).frame(width: 44, height: 44)
            Circle().fill(Color(red: 0.988, green: 0.769, blue: 0.098)).frame(width: 24, height: 24)
        }
        .rotationEffect(.degrees(ang))
    }

    private func under() -> Int { let a = ((-ang).truncatingRemainder(dividingBy: 360) + 360).truncatingRemainder(dividingBy: 360); return Int(a / (360 / Double(n))) % n }

    private func checkSeg() {
        let seg = Int((ang / (360 / Double(n))).rounded(.down))
        if seg != lastSeg {
            flap = max(-28, min(28, -(vel == 0 ? 1 : (vel > 0 ? 1 : -1)) * min(28, 8 + abs(vel) / 40)))
            lastSeg = seg; tick += 1
        }
    }

    private func step(_ now: Date) {
        let dt = min(0.033, max(0, now.timeIntervalSince(lastFrame))); lastFrame = now
        if !dragging && spinning {
            vel *= pow(0.42, dt)
            if abs(vel) < 260 { vel -= (vel > 0 ? 1 : -1) * 60 * dt }
            ang += vel * dt
        }
        checkSeg()
        flap *= pow(0.0005, dt)
        if !dragging && spinning && abs(vel) < 6 { spinning = false; vel = 0; result = under() }
    }

    private func start(_ v: Double) {
        result = nil; vel = v; lastFrame = Date(); spinning = true
    }
}

private struct WheelSlice: Shape {
    let i: Int, n: Int
    func path(in r: CGRect) -> Path {
        let c = CGPoint(x: r.midX, y: r.midY), R = r.width / 2 * 112 / 120
        let a0 = Angle(radians: Double(i) / Double(n) * 2 * .pi - .pi / 2), a1 = Angle(radians: Double(i + 1) / Double(n) * 2 * .pi - .pi / 2)
        var p = Path(); p.move(to: c); p.addArc(center: c, radius: R, startAngle: a0, endAngle: a1, clockwise: false); p.closeSubpath()
        return p
    }
}

private struct WheelPointer: View {
    var body: some View {
        ZStack(alignment: .top) {
            WheelTri().fill(Color(red: 0.973, green: 0.976, blue: 0.98))
            Circle().fill(Color(red: 0.973, green: 0.976, blue: 0.98)).frame(width: 14, height: 14).padding(.top, 1)
            Circle().fill(Color(red: 0.98, green: 0.322, blue: 0.322)).frame(width: 6, height: 6).padding(.top, 5)
        }
    }
}
private struct WheelTri: Shape {
    func path(in r: CGRect) -> Path {
        var p = Path(); let sx = r.width / 26, sy = r.height / 36
        p.move(to: CGPoint(x: 5 * sx, y: 10 * sy)); p.addLine(to: CGPoint(x: 13 * sx, y: 34 * sy)); p.addLine(to: CGPoint(x: 21 * sx, y: 10 * sy)); p.closeSubpath()
        return p
    }
}

// 用法：PrizeWheel()
