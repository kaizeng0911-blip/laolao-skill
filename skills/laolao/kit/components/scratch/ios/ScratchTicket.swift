import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #320 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#320
// 刮刮卡。正式用时把 prizes 换成你的奖品（第三项 true 表示中奖），结果最好由服务端决定
struct ScratchTicket: View {
    var prizes: [(String, String, Bool)] = [("一等奖", "限定主题皮肤", true), ("没中奖", "下次再来", false), ("二等奖", "单词贴纸一套", true), ("幸运奖", "闪光徽章一枚", true)]
    @State private var pi = 0
    @State private var strokes: [[CGPoint]] = []
    @State private var cleared = Set<Int>()      // 按 8 × 8 的格子记哪里已经刮开
    @State private var done = false
    @State private var pop = false
    @State private var burst = 0
    @State private var rub = 0

    private let W: CGFloat = 240, H: CGFloat = 150, cols = 30, rows = 19

    var body: some View {
        let p = prizes[pi % prizes.count]
        ZStack {
            RadialGradient(colors: [Color(red: 1, green: 0.953, blue: 0.749), Color(red: 1, green: 0.847, blue: 0.659)], center: UnitPoint(x: 0.5, y: 0.3), startRadius: 0, endRadius: 300)
            VStack(spacing: 0) {
                // 票面
                ZStack(alignment: .top) {
                    RoundedRectangle(cornerRadius: 20).fill(.white).shadow(color: Color(red: 0.47, green: 0.27, blue: 0.04).opacity(0.4), radius: 17, y: 18)
                    STStripes().frame(height: 44).clipShape(UnevenRoundedRectangle(topLeadingRadius: 20, topTrailingRadius: 20))
                    Text("幸运刮刮卡").font(.system(size: 14, weight: .black)).tracking(1.1).foregroundStyle(.white).padding(.top, 12)
                    ZStack {
                        RoundedRectangle(cornerRadius: 14).fill(Color(red: 1, green: 0.976, blue: 0.859))
                        VStack(spacing: 4) {
                            Text(p.0).font(.system(size: 34, weight: .black)).foregroundStyle(Color(red: 0.91, green: 0.349, blue: 0.047))
                                .scaleEffect(pop ? 1 : 0.4)
                            Text(p.1).font(.system(size: 14, weight: .bold))
                        }
                        .accessibilityElement(children: .combine)
                        STFoil()
                            .mask {
                                ZStack {
                                    Rectangle()
                                    ForEach(strokes.indices, id: \.self) { i in
                                        STStroke(points: strokes[i]).stroke(style: StrokeStyle(lineWidth: 26, lineCap: .round, lineJoin: .round)).blendMode(.destinationOut)
                                    }
                                }
                                .compositingGroup()
                            }
                            .opacity(done ? 0 : 1)
                            .animation(.easeOut(duration: 0.5), value: done)
                            .gesture(DragGesture(minimumDistance: 0)
                                .onChanged { g in
                                    guard !done else { return }
                                    if g.translation == .zero || strokes.isEmpty { strokes.append([g.location]) } else { strokes[strokes.count - 1].append(g.location) }
                                    mark(g.location)
                                }
                                .onEnded { _ in strokes.append([]) })
                            .allowsHitTesting(!done)
                            .accessibilityLabel("刮奖区")
                            .accessibilityAction { reveal() }
                    }
                    .frame(width: W, height: H)
                    .clipShape(RoundedRectangle(cornerRadius: 14))
                    .padding(.top, 60)
                }
                .frame(width: 280, height: 230)
                HStack {
                    Text("已刮 \(done ? 100 : Int(Double(cleared.count) / Double(cols * rows) * 100))%").font(.system(size: 11.5, weight: .bold)).foregroundStyle(Color(red: 0.541, green: 0.353, blue: 0.118))
                    Spacer()
                    Button("换一张") { newTicket() }
                        .font(.system(size: 12, weight: .heavy)).foregroundStyle(Color(red: 1, green: 0.953, blue: 0.749))
                        .padding(.horizontal, 14).padding(.vertical, 7).background(Color(red: 0.231, green: 0.165, blue: 0.071), in: Capsule())
                }
                .padding(.horizontal, 30).padding(.top, 22)
            }
            STConfetti(trigger: burst)
        }
        .foregroundStyle(Color(red: 0.231, green: 0.165, blue: 0.071))
        .frame(width: 340, height: 340)
        .clipShape(RoundedRectangle(cornerRadius: 30))
        .sensoryFeedback(.selection, trigger: rub)                                   // 原版没有震动，这里刮的时候沙沙地轻震
        .sensoryFeedback(trigger: done) { _, now in now ? (p.2 ? .success : .impact(weight: .light)) : nil }   // 刮开时：中奖 success，没中轻震
    }

    private func mark(_ pt: CGPoint) {
        // 笔宽 26：把离这个点 13 以内的格子都记成刮开
        let r: CGFloat = 13, cw = W / CGFloat(cols), ch = H / CGFloat(rows)
        for c in max(0, Int((pt.x - r) / cw))...min(cols - 1, max(0, Int((pt.x + r) / cw))) {
            for rr in max(0, Int((pt.y - r) / ch))...min(rows - 1, max(0, Int((pt.y + r) / ch))) {
                let cx = (CGFloat(c) + 0.5) * cw, cy = (CGFloat(rr) + 0.5) * ch
                if hypot(cx - pt.x, cy - pt.y) < r { cleared.insert(rr * cols + c) }
            }
        }
        if cleared.count % 6 == 0 { rub += 1 }
        if Double(cleared.count) / Double(cols * rows) > 0.55 { reveal() }
    }
    private func reveal() {
        guard !done else { return }
        done = true
        withAnimation(.timingCurve(0.3, 1.8, 0.5, 1, duration: 0.6)) { pop = true }
        if prizes[pi % prizes.count].2 { burst += 1 }
    }
    private func newTicket() {
        pi += 1; strokes = []; cleared = []; pop = false
        var t = Transaction(); t.disablesAnimations = true
        withTransaction(t) { done = false }
    }
}

private struct STStroke: Shape {
    let points: [CGPoint]
    func path(in r: CGRect) -> Path {
        var p = Path()
        guard let f = points.first else { return p }
        p.move(to: f)
        if points.count == 1 { p.addLine(to: CGPoint(x: f.x + 0.1, y: f.y)) }
        for q in points.dropFirst() { p.addLine(to: q) }
        return p
    }
}

// 银色涂层
private struct STFoil: View {
    var body: some View {
        Canvas { g, size in
            let r = CGRect(origin: .zero, size: size)
            g.fill(Path(r), with: .linearGradient(Gradient(stops: [
                .init(color: Color(red: 0.808, green: 0.831, blue: 0.855), location: 0), .init(color: Color(red: 0.945, green: 0.953, blue: 0.961), location: 0.45),
                .init(color: Color(red: 0.678, green: 0.71, blue: 0.741), location: 0.55), .init(color: Color(red: 0.871, green: 0.886, blue: 0.902), location: 1)]),
                startPoint: .zero, endPoint: CGPoint(x: size.width, y: size.height)))
            var k = -size.height
            while k < size.width {
                var l = Path(); l.move(to: CGPoint(x: k, y: 0)); l.addLine(to: CGPoint(x: k + size.height, y: size.height))
                g.stroke(l, with: .color(Color(red: 0.525, green: 0.557, blue: 0.588).opacity(0.35)), lineWidth: 1)
                k += 9
            }
            g.draw(Text("刮这里").font(.system(size: 15, weight: .heavy)).foregroundStyle(Color(red: 0.525, green: 0.557, blue: 0.588)), at: CGPoint(x: size.width / 2, y: size.height / 2))
        }
    }
}

private struct STStripes: View {
    var body: some View {
        Canvas { g, size in
            g.fill(Path(CGRect(origin: .zero, size: size)), with: .color(Color(red: 0.992, green: 0.494, blue: 0.078)))
            var x: CGFloat = -size.height
            while x < size.width {
                var p = Path()
                p.move(to: CGPoint(x: x, y: size.height)); p.addLine(to: CGPoint(x: x + 14.1, y: size.height)); p.addLine(to: CGPoint(x: x + 14.1 + size.height, y: 0)); p.addLine(to: CGPoint(x: x + size.height, y: 0))
                g.fill(p, with: .color(Color(red: 1, green: 0.573, blue: 0.169)))
                x += 28.2
            }
        }
    }
}

// 彩纸：26 片往四周飞，1.2 秒落下淡出
private struct STConfetti: View {
    let trigger: Int
    @State private var go = false
    private let colors: [Color] = [Color(red: 1, green: 0.42, blue: 0.42), Color(red: 0.988, green: 0.769, blue: 0.098), Color(red: 0.318, green: 0.812, blue: 0.4), Color(red: 0.302, green: 0.671, blue: 0.969), Color(red: 0.8, green: 0.365, blue: 0.91)]
    var body: some View {
        ZStack {
            ForEach(0..<26, id: \.self) { i in
                let a = Double((i * 97 + trigger * 31) % 628) / 100, d = 60 + Double((i * 53 + trigger * 17) % 110)
                RoundedRectangle(cornerRadius: 2).fill(colors[i % 5]).frame(width: 8, height: 12)
                    .rotationEffect(.degrees(go ? Double((i * 137) % 720) : 0))
                    .offset(x: go ? cos(a) * d : 0, y: go ? sin(a) * d - 40 : 0)
                    .opacity(go ? 0 : (trigger > 0 ? 1 : 0))
            }
        }
        .allowsHitTesting(false)
        .onChange(of: trigger) {
            go = false
            withAnimation(.easeOut(duration: 1.2)) { go = true }
        }
    }
}

// 用法：ScratchTicket()
