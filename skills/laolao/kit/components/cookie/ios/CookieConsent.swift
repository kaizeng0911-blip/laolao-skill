import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #409 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#409
// 饼干 Cookie 弹窗：点「允许」饼干被咬一口、碎屑滚落，卡片缩成「谢谢你」小药丸飘走；
// 点「仅必要」饼干缩成碎屑，卡片缩成小圆点悄悄收起。之后重新出现（演示用，正式用时改成真的关掉）
struct CookieConsent: View {
    var onAllow: () -> Void = {}
    var onEssential: () -> Void = {}

    private enum Phase { case idle, bite, pill, fly, tiny, dot, tuck }
    @State private var phase = Phase.idle
    @State private var shown = true
    @State private var wobble = false
    @State private var crumbs = false
    @State private var bites = 0

    private let ink = Color(red: 0.086, green: 0.082, blue: 0.106)        // #16151B
    private let ink3 = Color(red: 0.557, green: 0.541, blue: 0.592)       // #8E8A97
    private let surface2 = Color(red: 0.961, green: 0.953, blue: 0.937)   // #F5F3EF
    private let spring = Animation.timingCurve(0.34, 1.45, 0.64, 1, duration: 0.6)

    private var small: Bool { [.pill, .fly, .dot, .tuck].contains(phase) }
    private var cardWidth: CGFloat { phase == .dot || phase == .tuck ? 40 : small ? 118 : 300 }

    var body: some View {
        ZStack(alignment: .top) {
            // 卡片
            ZStack {
                VStack(spacing: 0) {
                    Text("可以用 Cookie 吗？").font(.system(size: 15, weight: .semibold)).foregroundStyle(ink)
                    Text("只用来让你用得更顺手。").font(.system(size: 12.5)).foregroundStyle(ink3).padding(.top, 4)
                    HStack(spacing: 8) {
                        Button("仅必要") { essential() }
                            .frame(maxWidth: .infinity).frame(height: 38)
                            .background(surface2, in: RoundedRectangle(cornerRadius: 11))
                            .foregroundStyle(ink)
                        Button("允许") { allow() }
                            .frame(maxWidth: .infinity).frame(height: 38)
                            .background(LinearGradient(colors: [Color(red: 0.659, green: 0.592, blue: 1), Color(red: 0.498, green: 0.698, blue: 1), Color(red: 0.373, green: 0.827, blue: 0.729)], startPoint: .leading, endPoint: .trailing), in: RoundedRectangle(cornerRadius: 11))
                            .foregroundStyle(.white)
                    }
                    .font(.system(size: 13, weight: .semibold))
                    .buttonStyle(.plain)
                    .padding(.top, 16)
                }
                .padding(.top, 54).padding([.horizontal, .bottom], 16)
                .opacity(small ? 0 : 1)
                .animation(.easeOut(duration: 0.18), value: small)

                Text("谢谢你").font(.system(size: 13, weight: .semibold)).foregroundStyle(ink)
                    .frame(maxWidth: .infinity, alignment: .leading).padding(.leading, 42)
                    .opacity(phase == .pill || phase == .fly ? 1 : 0)
                    .offset(x: phase == .pill || phase == .fly ? 0 : -6)
                    .animation(spring.delay(0.22), value: phase)
            }
            .frame(width: cardWidth, height: small ? 40 : nil)
            .background(.white, in: RoundedRectangle(cornerRadius: small ? 20 : 22, style: .continuous))
            .shadow(color: Color(red: 0.16, green: 0.12, blue: 0.31).opacity(0.18), radius: 18, y: 12)
            .clipped()

            // 饼干：坐在卡片上沿；缩成药丸时变成左边的小图标
            CookieArt(bitten: phase == .bite || phase == .pill || phase == .fly)
                .frame(width: 88, height: 88)
                .shadow(color: Color(red: 0.59, green: 0.31, blue: 0.08).opacity(0.3), radius: 4, y: 6)
                .rotationEffect(.degrees(wobble && phase == .idle ? -5 : 0), anchor: UnitPoint(x: 0.5, y: 0.56))
                .scaleEffect(cookieScale)
                .rotationEffect(.degrees(cookieTurn))
                .offset(x: cookieX, y: -44 + (small ? 20 : 0))
                .animation(.timingCurve(0.34, 1.45, 0.64, 1, duration: 0.65), value: phase)
                .overlay(alignment: .center) { CookieCrumbs(falling: crumbs).offset(y: -44).allowsHitTesting(false) }
        }
        .padding(.top, 46)
        .offset(y: phase == .fly ? -30 : phase == .tuck ? 18 : shown ? 0 : 16)
        .scaleEffect(phase == .fly ? 0.96 : phase == .tuck ? 0.75 : shown ? 1 : 0.94)
        .opacity(phase == .fly || phase == .tuck || !shown ? 0 : 1)
        .sensoryFeedback(.impact(weight: .light), trigger: bites)
        .task {
            // 隔一会儿轻轻晃一下
            while !Task.isCancelled {
                try? await Task.sleep(for: .seconds(3.6))
                withAnimation(.easeInOut(duration: 0.2)) { wobble = true }
                try? await Task.sleep(for: .seconds(0.2))
                withAnimation(.spring(duration: 0.5, bounce: 0.6)) { wobble = false }
            }
        }
    }

    private var cookieScale: CGFloat { phase == .tiny || phase == .dot || phase == .tuck ? 0.2 : small ? 0.24 : 1 }
    private var cookieTurn: Double { phase == .tiny || phase == .dot || phase == .tuck ? -30 : small ? -10 : 0 }
    private var cookieX: CGFloat { phase == .pill || phase == .fly ? -cardWidth / 2 + 24 : 0 }

    private func allow() {
        guard phase == .idle else { return }
        onAllow(); bites += 1
        withAnimation(.timingCurve(0.3, 1.6, 0.5, 1, duration: 0.34)) { phase = .bite }
        crumbs = true
        after(1.25) { withAnimation(spring) { phase = .pill } }
        after(2.45) { withAnimation(.timingCurve(0.4, 0, 0.2, 1, duration: 0.7)) { phase = .fly } }
        after(3.15) { comeBack() }
    }
    private func essential() {
        guard phase == .idle else { return }
        onEssential(); bites += 1
        withAnimation(.timingCurve(0.34, 1.45, 0.64, 1, duration: 0.65)) { phase = .tiny }
        after(0.56) { withAnimation(spring) { phase = .dot } }
        after(1.55) { withAnimation(.timingCurve(0.5, 0, 0.75, 0, duration: 0.55)) { phase = .tuck } }
        after(2.35) { comeBack() }
    }
    private func comeBack() {
        var t = Transaction(); t.disablesAnimations = true
        withTransaction(t) { phase = .idle; shown = false; crumbs = false }
        withAnimation(.timingCurve(0.34, 1.45, 0.64, 1, duration: 0.7)) { shown = true }
    }
    private func after(_ s: Double, _ f: @escaping @MainActor @Sendable () -> Void) { DispatchQueue.main.asyncAfter(deadline: .now() + s) { f() } }
}

// 饼干：烤黄的面团 + 巧克力豆；bitten 时右上角三个圆弹出来，就是咬掉的那一口，边上露出浅色内馅
private struct CookieArt: View {
    var bitten: Bool
    private static let chips: [(CGFloat, CGFloat, CGFloat)] = [(22, 22, 3.2), (39.5, 17, 2.4), (44, 36, 3.0), (27, 40, 2.9), (14, 32, 1.9), (35, 51, 1.9), (51, 25.5, 1.4), (33, 28, 1.6)]
    private static let bite: [(CGFloat, CGFloat, CGFloat)] = [(55, 9, 10), (60.5, 21, 7.2), (45.5, 3, 7)]

    var body: some View {
        GeometryReader { g in
            let k = g.size.width / 64
            ZStack {
                Circle()
                    .fill(RadialGradient(colors: [Color(red: 0.96, green: 0.81, blue: 0.56), Color(red: 0.89, green: 0.66, blue: 0.37), Color(red: 0.74, green: 0.48, blue: 0.23)],
                                         center: UnitPoint(x: 0.38, y: 0.32), startRadius: 0, endRadius: 46 * k))
                    .overlay(Circle().stroke(Color(red: 0.62, green: 0.37, blue: 0.15).opacity(0.35), lineWidth: 3 * k))
                    .frame(width: 54.4 * k, height: 54.4 * k)
                    .position(x: 32.2 * k, y: 32.1 * k)
                ForEach(0..<Self.chips.count, id: \.self) { i in
                    let c = Self.chips[i]
                    Ellipse().fill(Color(red: 0.29, green: 0.16, blue: 0.09))
                        .frame(width: c.2 * 2 * k, height: c.2 * 1.7 * k)
                        .position(x: c.0 * k, y: c.1 * k)
                }
                ForEach(0..<3, id: \.self) { i in
                    let b = Self.bite[i]
                    Circle().stroke(Color(red: 0.97, green: 0.87, blue: 0.65), lineWidth: 2.4 * k)
                        .frame(width: b.2 * 2 * k, height: b.2 * 2 * k)
                        .position(x: b.0 * k, y: b.1 * k)
                        .opacity(bitten ? 1 : 0)
                        .animation(.easeOut(duration: 0.2).delay(0.14), value: bitten)
                }
            }
            .mask {
                ZStack {
                    Rectangle()
                    ForEach(0..<3, id: \.self) { i in
                        let b = Self.bite[i]
                        Circle().frame(width: b.2 * 2 * k, height: b.2 * 2 * k)
                            .scaleEffect(bitten ? 1 : 0.001)
                            .position(x: b.0 * k, y: b.1 * k)
                            .blendMode(.destinationOut)
                            .animation(.timingCurve(0.3, 1.6, 0.5, 1, duration: 0.34).delay(Double(i) * 0.055), value: bitten)
                    }
                }
                .compositingGroup()
            }
        }
    }
}

// 碎屑：从咬掉的地方弹起来，再翻滚着落下。[x, y, 大小, 横向位移, 纵向位移, 旋转]
private struct CookieCrumbs: View {
    var falling: Bool
    private static let list: [(CGFloat, CGFloat, CGFloat, CGFloat, CGFloat, Double)] =
        [(64, 13, 10, 18, 118, 230), (73, 23, 8, 34, 104, -180), (58, 6, 9, -10, 128, 260), (79, 31, 7, 42, 92, -140), (68, 10, 8, 6, 136, 200), (56, 19, 7, -22, 112, -230)]
    var body: some View {
        ZStack(alignment: .topLeading) {
            ForEach(0..<Self.list.count, id: \.self) { i in
                let c = Self.list[i]
                RoundedRectangle(cornerRadius: c.2 * 0.3)
                    .fill(Color(red: 0.87, green: 0.64, blue: 0.36))
                    .frame(width: c.2, height: c.2 * 0.85)
                    .rotationEffect(.degrees(falling ? c.5 : 0))
                    .offset(x: c.0 + (falling ? c.3 : 0), y: c.1 + (falling ? c.4 : 0))
                    .opacity(falling ? 0 : 1)
                    .animation(falling ? .timingCurve(0.45, 0, 0.85, 0.55, duration: 1.02 + Double(i) * 0.04).delay(0.015 + Double(i) * 0.025) : nil, value: falling)
                    .opacity(falling ? 1 : 0)
            }
        }
        .frame(width: 88, height: 88, alignment: .topLeading)
    }
}
