import SwiftUI

// 需要 iOS 17 及以上
// 照 React Bits「BorderGlow」移植（MIT 协议）· https://reactbits.dev
// 边框流光单词卡。正式用时把 word / phonetic / meaning / example 换成词库里的数据
struct BorderGlowWordCard: View {
    var word = "serendipity", phonetic = "/ˌserənˈdɪpəti/", pos = "n."
    var meaning = "意外发现好东西的运气；机缘巧合"
    var example = "It was pure serendipity that we met.", exampleZh = "我们能遇见，纯属机缘巧合。"
    @State private var edge: Double = 0        // 0–1
    @State private var angle: Double = 45      // 0° 朝上，顺时针
    @State private var open = false
    @State private var litTick = 0
    @State private var lit = false
    private let radius: CGFloat = 28, spread = 25.0
    private let c1 = Color(red: 0.659, green: 0.592, blue: 1), c2 = Color(red: 0.498, green: 0.698, blue: 1), c3 = Color(red: 0.373, green: 0.827, blue: 0.729)
    private var on: Double { min(1, max(0, (edge - 0.3) / 0.7)) }

    var body: some View {
        content
            .frame(width: 300, alignment: .leading)
            .background(.white, in: shape)
            // 里面透出的一层颜色
            .overlay(fillGlow)
            // 2pt 边框，只留锥形那一段
            .overlay(borderGlow)
            // 外圈柔光
            .background(outerGlow)
            .shadow(color: Color(red: 0.235, green: 0.157, blue: 0.549).opacity(0.18), radius: 24, y: 16)
            .contentShape(shape)
            .gesture(DragGesture(minimumDistance: 0)
                .onChanged { v in track(v.location) }
                .onEnded { v in
                    withAnimation(.easeOut(duration: 0.4)) { edge = 0 }
                    lit = false
                    if hypot(v.translation.width, v.translation.height) < 8 { withAnimation(.timingCurve(0.22, 1, 0.36, 1, duration: 0.45)) { open.toggle() } }
                })
            .onContinuousHover { phase in
                if case .active(let p) = phase { track(p) } else { withAnimation(.easeOut(duration: 0.4)) { edge = 0 } }
            }
            .accessibilityElement(children: .combine)
            .accessibilityAddTraits(.isButton)
            .accessibilityHint(open ? "" : "点一下看释义")
            .accessibilityAction { open.toggle() }
            .sensoryFeedback(.impact(weight: .light, intensity: 0.5), trigger: litTick)    // 原版没有震动：手指拖到边上、边框刚亮时轻震
            .sensoryFeedback(.impact(weight: .light), trigger: open)                        // 翻开 / 合上释义
            .task { await sweep() }
    }

    private var content: some View {
        VStack(alignment: .leading, spacing: 0) {
            HStack {
                Text("六级").font(.system(size: 11, weight: .heavy)).foregroundStyle(Color(red: 0.416, green: 0.341, blue: 0.847))
                    .padding(.horizontal, 9).padding(.vertical, 3).background(Color(red: 0.937, green: 0.922, blue: 1), in: Capsule())
                Spacer()
                Text("今日第 7 个").font(.system(size: 11, weight: .bold)).foregroundStyle(Color(red: 0.604, green: 0.584, blue: 0.659))
            }
            Text(word).font(.system(size: 34, weight: .heavy)).tracking(-0.7).padding(.top, 16)
            HStack(spacing: 4) {
                Text(phonetic).foregroundStyle(Color(red: 0.431, green: 0.408, blue: 0.502))
                Text(pos).italic().fontWeight(.bold).foregroundStyle(Color(red: 0.486, green: 0.388, blue: 0.902))
            }
            .font(.system(size: 14)).padding(.top, 6)
            if open {
                VStack(alignment: .leading, spacing: 0) {
                    Divider().overlay(Color.black.opacity(0.06)).padding(.top, 16)
                    Text(meaning).font(.system(size: 16, weight: .heavy)).padding(.top, 14)
                    Text(example).font(.system(size: 14)).foregroundStyle(Color(red: 0.239, green: 0.22, blue: 0.314)).padding(.top, 10)
                    Text(exampleZh).font(.system(size: 12.5)).foregroundStyle(Color(red: 0.541, green: 0.518, blue: 0.596)).padding(.top, 2)
                }
                .transition(.opacity.combined(with: .offset(y: -6)))
            }
            Text("点一下看释义").font(.system(size: 12, weight: .bold)).foregroundStyle(Color(red: 0.651, green: 0.627, blue: 0.71))
                .opacity(open ? 0 : 1).padding(.top, 16)
        }
        .foregroundStyle(Color(red: 0.122, green: 0.106, blue: 0.18))
        .padding(.horizontal, 24).padding(.top, 22).padding(.bottom, 20)
    }

    // 三色渐变（绕一圈）
    private var mesh: AngularGradient { AngularGradient(colors: [c1, c2, c3, c2, c1], center: .center) }
    private var shape: RoundedRectangle { RoundedRectangle(cornerRadius: radius, style: .continuous) }

    // 里面透出的一层颜色：同一段锥形，从边往里淡掉
    private var fillGlow: some View {
        Rectangle().fill(mesh)
            .mask(cone)
            .mask(RadialGradient(colors: [.clear, .black], center: .center, startRadius: 60, endRadius: 170))
            .clipShape(shape)
            .opacity(on * 0.5 * 0.35)
            .allowsHitTesting(false)
    }
    // 2pt 边框，只留锥形那一段
    private var borderGlow: some View {
        shape.strokeBorder(mesh, lineWidth: 2).mask(cone).opacity(on).allowsHitTesting(false)
    }
    // 外圈柔光：卡片形状的多层阴影，同样只留锥形那一段
    private var outerGlow: some View {
        shape.stroke(c1, lineWidth: 2)
            .shadow(color: c1, radius: 3)
            .shadow(color: c2.opacity(0.6), radius: 12)
            .shadow(color: c3.opacity(0.4), radius: 24)
            .mask(cone.padding(-40))   // 遮罩比卡片大 40，外面的阴影才不会被裁掉
            .opacity(on)
            .allowsHitTesting(false)
    }

    // 锥形遮罩：以指针方向为中心左右各 25°。AngularGradient 的 0° 朝右，所以减 90°
    private var cone: some View {
        AngularGradient(stops: [
            .init(color: .black, location: 0), .init(color: .clear, location: spread / 360),
            .init(color: .clear, location: 1 - spread / 360), .init(color: .black, location: 1)
        ], center: .center, angle: .degrees(angle - 90))
    }

    private func track(_ p: CGPoint) {
        let w = 300.0, h = max(1, sizeGuessHeight), dx = p.x - w / 2, dy = p.y - h / 2
        let kx = dx == 0 ? Double.infinity : (w / 2) / abs(dx), ky = dy == 0 ? Double.infinity : (h / 2) / abs(dy)
        edge = min(max(1 / min(kx, ky), 0), 1)
        var d = atan2(dy, dx) * 180 / .pi + 90; if d < 0 { d += 360 }
        angle = d
        let now = edge > 0.72
        if now && !lit { litTick += 1 }
        lit = now
    }
    private var sizeGuessHeight: Double { open ? 300 : 190 }

    // 扫一圈（照原组件的 animated 时间线）
    private func sweep() async {
        angle = 110
        withAnimation(.timingCurve(0.33, 1, 0.68, 1, duration: 0.5)) { edge = 1 }
        withAnimation(.timingCurve(0.32, 0, 0.67, 0, duration: 1.5)) { angle = 287.5 }
        try? await Task.sleep(for: .seconds(1.5))
        withAnimation(.timingCurve(0.33, 1, 0.68, 1, duration: 2.25)) { angle = 465 }
        try? await Task.sleep(for: .seconds(1))
        withAnimation(.timingCurve(0.32, 0, 0.67, 0, duration: 1.5)) { edge = 0 }
    }
}

// 用法：BorderGlowWordCard()
