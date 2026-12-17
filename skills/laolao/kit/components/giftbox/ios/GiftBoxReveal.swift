import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #342 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#342
// 拆礼物盒。正式用时把 giftTitle / giftValue 换成真实的奖励，onOpen 里去领取
struct GiftBoxReveal: View {
    var giftTitle = "送你一份礼物"
    var giftValue = "一套新主题"
    var onOpen: () -> Void = {}
    @State private var open = false
    @State private var spin = false
    @State private var sparks = 0

    private let pink = Color(red: 0.941, green: 0.396, blue: 0.584), pink2 = Color(red: 0.902, green: 0.286, blue: 0.502), pink3 = Color(red: 0.969, green: 0.514, blue: 0.675)
    private let gold = Color(red: 0.988, green: 0.769, blue: 0.098), gold2 = Color(red: 1, green: 0.831, blue: 0.231)
    private let ink = Color(red: 0.361, green: 0.122, blue: 0.227)

    var body: some View {
        ZStack {
            RadialGradient(colors: [Color(red: 1, green: 0.941, blue: 0.965), Color(red: 0.988, green: 0.761, blue: 0.843)], center: UnitPoint(x: 0.5, y: 0.4), startRadius: 0, endRadius: 280)
            // 光芒：12 道，从盒子中间射出来
            GBRays().fill(Color(red: 1, green: 0.953, blue: 0.749).opacity(0.9))
                .frame(width: 420, height: 420)
                .mask(RadialGradient(colors: [.black, .clear], center: .center, startRadius: 0, endRadius: 210))
                .scaleEffect(open ? 1 : 0.3)
                .rotationEffect(.degrees(open ? (spin ? 380 : 20) : 0))
                .opacity(open ? 0.85 : 0)
                .position(x: 170, y: 170)
                .animation(open ? (spin ? .linear(duration: 12).repeatForever(autoreverses: false) : .timingCurve(0.3, 1.2, 0.4, 1, duration: 0.8)) : .easeOut(duration: 0.3), value: open)
                .animation(spin ? .linear(duration: 12).repeatForever(autoreverses: false) : .default, value: spin)
                .allowsHitTesting(false)
            // 礼券
            VStack(spacing: 2) {
                Text(giftTitle).font(.system(size: 10.5, weight: .heavy)).tracking(0.6).foregroundStyle(Color(red: 0.761, green: 0.145, blue: 0.361))
                Text(giftValue).font(.system(size: 20, weight: .black))
            }
            .frame(width: 150).padding(.vertical, 12)
            .background(.white, in: RoundedRectangle(cornerRadius: 14))
            .shadow(color: ink.opacity(0.4), radius: 15, y: 14)
            .scaleEffect(open ? 1 : 0.6)
            .offset(y: open ? -58 : 80)
            .opacity(open ? 1 : 0)
            .position(x: 170, y: 145)
            .animation(open ? .timingCurve(0.3, 1.5, 0.5, 1, duration: 0.7).delay(0.7) : .easeOut(duration: 0.3), value: open)
            .accessibilityHidden(!open)
            // 盒子
            Button { tapOpen() } label: {
                ZStack(alignment: .top) {
                    // 盒身 + 竖丝带
                    RoundedRectangle(cornerRadius: 8).fill(LinearGradient(colors: [pink, pink2], startPoint: .leading, endPoint: .trailing))
                        .overlay(alignment: .bottom) { Rectangle().fill(.black.opacity(0.08)).frame(height: 10) }
                        .overlay(alignment: .top) {
                            Rectangle().fill(gold).frame(width: 24).scaleEffect(x: 1, y: open ? 0 : 1, anchor: .top)
                                .animation(.timingCurve(0.6, 0, 0.4, 1, duration: 0.45).delay(open ? 0.15 : 0), value: open)
                        }
                        .clipShape(RoundedRectangle(cornerRadius: 8))
                        .frame(width: 154, height: 104).padding(.top, 46)
                    // 盖子 + 竖丝带 + 蝴蝶结
                    ZStack(alignment: .top) {
                        RoundedRectangle(cornerRadius: 8).fill(LinearGradient(colors: [pink3, pink], startPoint: .leading, endPoint: .trailing))
                            .overlay {
                                Rectangle().fill(gold2).frame(width: 24).scaleEffect(x: 1, y: open ? 0 : 1, anchor: .bottom)
                                    .animation(.timingCurve(0.6, 0, 0.4, 1, duration: 0.45).delay(open ? 0.15 : 0), value: open)
                            }
                            .clipShape(RoundedRectangle(cornerRadius: 8))
                            .shadow(color: .black.opacity(0.07), radius: 0, y: 6)
                        GBBow().frame(width: 96, height: 44).offset(y: -26)
                            .scaleEffect(open ? 0.2 : 1, anchor: UnitPoint(x: 0.5, y: 0.8))
                            .rotationEffect(.degrees(open ? 30 : 0), anchor: UnitPoint(x: 0.5, y: 0.8))
                            .offset(y: open ? -10 : 0)
                            .opacity(open ? 0 : 1)
                            .animation(.timingCurve(0.5, 0, 0.3, 1, duration: 0.5), value: open)
                    }
                    .frame(width: 170, height: 36)
                    .rotationEffect(.degrees(open ? -70 : 0), anchor: UnitPoint(x: 0.12, y: 1))
                    .offset(x: open ? -170 : 0, y: open ? -130 : 20)
                    .opacity(open ? 0 : 1)
                    .animation(open ? .timingCurve(0.3, 1.1, 0.5, 1, duration: 0.75).delay(0.55) : .timingCurve(0.3, 1.1, 0.5, 1, duration: 0.6), value: open)
                }
                .frame(width: 170, height: 150)
            }
            .buttonStyle(.plain)
            .position(x: 170, y: 225)
            .accessibilityLabel("礼物盒，点一下拆开")
            GBSparkles(trigger: sparks).position(x: 170, y: 150)
            Button("重新包好") { open = false; spin = false }
                .font(.system(size: 12, weight: .heavy)).foregroundStyle(.white)
                .padding(.horizontal, 14).padding(.vertical, 7).background(ink.opacity(0.85), in: Capsule())
                .opacity(open ? 1 : 0).allowsHitTesting(open)
                .animation(.easeOut(duration: 0.3).delay(open ? 1.2 : 0), value: open)
                .frame(maxHeight: .infinity, alignment: .bottom).padding(.bottom, 16)
        }
        .foregroundStyle(ink)
        .frame(width: 340, height: 340)
        .clipShape(RoundedRectangle(cornerRadius: 30))
        .sensoryFeedback(trigger: open) { _, now in now ? .impact(weight: .light) : .impact(weight: .light, intensity: 0.5) }   // 原版没有震动，这里解开时轻震
        .sensoryFeedback(.success, trigger: sparks)                                                                             // 礼券弹出来时再震一下
    }

    private func tapOpen() {
        guard !open else { return }
        open = true
        onOpen()
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.7) { sparks += 1 }
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.8) { if open { spin = true } }
    }
}

private struct GBRays: Shape {
    func path(in r: CGRect) -> Path {
        var p = Path(); let c = CGPoint(x: r.midX, y: r.midY), R = r.width
        for k in 0..<12 {
            let a0 = Angle.degrees(Double(k) * 30 - 90), a1 = Angle.degrees(Double(k) * 30 - 80)
            p.move(to: c); p.addArc(center: c, radius: R, startAngle: a0, endAngle: a1, clockwise: false); p.closeSubpath()
        }
        return p
    }
}

private struct GBBow: View {
    var body: some View {
        Canvas { g, size in
            let sx = size.width / 96, sy = size.height / 44
            func P(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: x * sx, y: y * sy) }
            let gold = Color(red: 1, green: 0.831, blue: 0.231), edge = Color(red: 0.91, green: 0.643, blue: 0)
            for flip in [false, true] {
                var l = Path()
                func X(_ x: CGFloat) -> CGFloat { flip ? 96 - x : x }
                l.move(to: P(48, 30)); l.addCurve(to: P(X(10), 22), control1: P(X(30), 4), control2: P(X(6), 6))
                l.addCurve(to: P(48, 30), control1: P(X(13), 34), control2: P(X(34), 32))
                g.fill(l, with: .color(gold)); g.stroke(l, with: .color(edge), lineWidth: 2)
            }
            var tails = Path(); tails.move(to: P(44, 30)); tails.addLine(to: P(34, 44)); tails.move(to: P(52, 30)); tails.addLine(to: P(62, 44))
            g.stroke(tails, with: .color(gold), style: StrokeStyle(lineWidth: 6, lineCap: .round))
            g.fill(Path(ellipseIn: CGRect(x: 41 * sx, y: 23 * sy, width: 14 * sx, height: 14 * sy)), with: .color(Color(red: 0.98, green: 0.69, blue: 0.02)))
        }
    }
}

// 星星：18 颗往上方扇形飞散，1.3 秒
private struct GBSparkles: View {
    let trigger: Int
    @State private var go = false
    private let colors: [Color] = [Color(red: 0.988, green: 0.769, blue: 0.098), .white, Color(red: 0.969, green: 0.514, blue: 0.675), Color(red: 0.455, green: 0.753, blue: 0.988)]
    var body: some View {
        ZStack {
            ForEach(0..<18, id: \.self) { i in
                let a = -Double.pi / 2 + (Double((i * 37 + trigger * 13) % 100) / 100 - 0.5) * 2.6, d = 70 + Double((i * 59 + trigger * 7) % 90)
                Image(systemName: "sparkle").font(.system(size: 9)).foregroundStyle(colors[i % 4])
                    .scaleEffect(go ? 1.3 : 0.4).rotationEffect(.degrees(go ? 180 : 0))
                    .offset(x: go ? cos(a) * d : 0, y: go ? sin(a) * d : 0)
                    .opacity(go ? 0 : (trigger > 0 ? 1 : 0))
            }
        }
        .allowsHitTesting(false)
        .onChange(of: trigger) { go = false; withAnimation(.easeOut(duration: 1.3)) { go = true } }
    }
}

// 用法：GiftBoxReveal { 领取奖励() }
