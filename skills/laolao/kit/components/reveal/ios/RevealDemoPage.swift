import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #219 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#219
// 圆形扩散深色模式：点右上角的太阳，深色页面从按钮位置画圆扩散盖满整页；再点从同一个地方收回去。
// 正式用时把 dark 绑到你的主题设置，content 传你的真实页面（它会被画两份：一份浅色、一份深色）
struct CircularThemeReveal<Content: View>: View {
    @Binding var dark: Bool
    @ViewBuilder var content: (_ isDark: Bool, _ toggle: @escaping (CGPoint) -> Void) -> Content
    @State private var center = CGPoint(x: 300, y: 30)
    @State private var radius: CGFloat = 0

    var body: some View {
        ZStack {
            content(false) { flip(from: $0) }.environment(\.colorScheme, .light)
                .allowsHitTesting(!dark)
            content(true) { flip(from: $0) }.environment(\.colorScheme, .dark)
                .mask(Circle().frame(width: radius * 2, height: radius * 2).position(center).ignoresSafeArea())
                .allowsHitTesting(dark)
        }
        .onAppear { radius = dark ? 520 : 0 }
        .sensoryFeedback(.impact(weight: .light), trigger: dark)   // 原版没有震动，这里切换时轻震一下
    }

    private func flip(from p: CGPoint) {
        center = p
        dark.toggle()
        withAnimation(.timingCurve(0.65, 0, 0.35, 1, duration: 0.7)) { radius = dark ? 520 : 0 }
    }
}

// 例子：学习小结页面。按钮在自己的坐标空间里取中心点，交给 toggle
struct RevealDemoPage: View {
    let isDark: Bool
    let toggle: (CGPoint) -> Void
    private var bg: Color { isDark ? Color(red: 0.051, green: 0.055, blue: 0.078) : Color(red: 0.969, green: 0.969, blue: 0.98) }
    private var fg: Color { isDark ? Color(red: 0.925, green: 0.929, blue: 0.961) : Color(red: 0.078, green: 0.082, blue: 0.102) }
    private var card: Color { isDark ? Color(red: 0.09, green: 0.098, blue: 0.145) : .white }
    private var mut: Color { isDark ? Color(red: 0.549, green: 0.565, blue: 0.651) : Color(red: 0.478, green: 0.49, blue: 0.549) }
    private var ln: Color { isDark ? Color(red: 0.149, green: 0.161, blue: 0.22) : Color(red: 0.906, green: 0.91, blue: 0.933) }
    private var ac: Color { isDark ? Color(red: 0.647, green: 0.706, blue: 0.988) : Color(red: 0.31, green: 0.275, blue: 0.898) }

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            HStack(spacing: 12) {
                HStack(spacing: 6) { Circle().fill(ac).frame(width: 14, height: 14); Text("姥姥都能学").font(.system(size: 13, weight: .black)).foregroundStyle(fg) }
                Spacer()
                Text("首页"); Text("报告")
                GeometryReader { g in
                    Button { toggle(CGPoint(x: g.frame(in: .named("reveal")).midX, y: g.frame(in: .named("reveal")).midY)) } label: {
                        Image(systemName: isDark ? "moon.fill" : "sun.max.fill").font(.system(size: 14)).foregroundStyle(fg)
                            .rotationEffect(.degrees(isDark ? -90 : 0))
                            .frame(width: 32, height: 32)
                            .background(card, in: RoundedRectangle(cornerRadius: 10))
                            .overlay(RoundedRectangle(cornerRadius: 10).strokeBorder(ln))
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(isDark ? "切换到浅色模式" : "切换到深色模式")
                }
                .frame(width: 32, height: 32)
            }
            .font(.system(size: 11, weight: .bold)).foregroundStyle(mut).frame(height: 32)
            Text("12 月学习小结").font(.system(size: 20, weight: .black)).foregroundStyle(fg).padding(.top, 16).padding(.bottom, 10)
            HStack(spacing: 7) {
                ForEach([("学习天数", "18 天"), ("背过单词", "1,206"), ("正确率", "92%")], id: \.0) { k, v in
                    VStack(alignment: .leading, spacing: 2) {
                        Text(k).font(.system(size: 9.5, weight: .heavy)).foregroundStyle(mut)
                        Text(v).font(.system(size: 15, weight: .black).monospacedDigit()).foregroundStyle(fg)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading).padding(.horizontal, 10).padding(.vertical, 9)
                    .background(card, in: RoundedRectangle(cornerRadius: 12)).overlay(RoundedRectangle(cornerRadius: 12).strokeBorder(ln))
                }
            }
            VStack(alignment: .leading, spacing: 4) {
                Text("每周学习分钟").font(.system(size: 9.5, weight: .heavy)).foregroundStyle(mut)
                ZStack {
                    RevealChart(closed: true).fill(LinearGradient(colors: [ac.opacity(0.35), ac.opacity(0)], startPoint: .top, endPoint: .bottom))
                    RevealChart(closed: false).stroke(ac, lineWidth: 2.5)
                }
                .frame(height: 112)
            }
            .padding(.horizontal, 12).padding(.vertical, 10)
            .background(card, in: RoundedRectangle(cornerRadius: 14)).overlay(RoundedRectangle(cornerRadius: 14).strokeBorder(ln))
            .padding(.top, 8)
            Spacer(minLength: 0)
        }
        .padding(.horizontal, 16).padding(.vertical, 14)
        .frame(width: 340, height: 340)
        .background(bg)
    }
}

private struct RevealChart: Shape {
    let closed: Bool
    func path(in r: CGRect) -> Path {
        let sx = r.width / 280, sy = r.height / 112
        func p(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: x * sx, y: y * sy) }
        var path = Path()
        path.move(to: p(0, 84))
        path.addCurve(to: p(80, 66), control1: p(30, 70), control2: p(50, 92))
        path.addCurve(to: p(160, 54), control1: p(110, 40), control2: p(130, 40))
        path.addCurve(to: p(280, 26), control1: p(190, 68), control2: p(220, 20))
        if closed { path.addLine(to: p(280, 112)); path.addLine(to: p(0, 112)); path.closeSubpath() }
        return path
    }
}

// 用法：
// @State var dark = false
// CircularThemeReveal(dark: $dark) { isDark, toggle in RevealDemoPage(isDark: isDark, toggle: toggle) }
//     .frame(width: 340, height: 340).clipShape(RoundedRectangle(cornerRadius: 30)).coordinateSpace(name: "reveal")
