import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #321 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#321
// 幕布转场。正式用时把 pages 换成你的页面（名字、大标题、小标题），内容区换成真实页面
struct CurtainTransitionDemo: View {
    var pages: [(name: String, title: String, kicker: String)] = [("单词", "每天十分钟\n记住 10 个新词", "今日任务"), ("听力", "跟着对话\n练耳朵", "听力练习"), ("我的", "已经连续\n学习 12 天", "学习记录")]
    @State private var current = 0
    @State private var marker = 0
    @State private var curtain: CGFloat = 1        // 1 = 在下面藏着，0 = 盖住，-1 = 掀到上面
    @State private var curtainLabel = ""
    @State private var labelOn = false
    @State private var revealed = true
    @State private var busy = false
    @Namespace private var ns
    private let ink = Color(red: 0.133, green: 0.125, blue: 0.11), accent = Color(red: 0.486, green: 0.388, blue: 0.902)
    private let art: [[Color]] = [[Color(red: 0.945, green: 0.827, blue: 0.702), Color(red: 0.788, green: 0.561, blue: 0.416)], [Color(red: 0.725, green: 0.831, blue: 0.784), Color(red: 0.31, green: 0.498, blue: 0.42)], [Color(red: 0.839, green: 0.816, blue: 0.941), Color(red: 0.486, green: 0.435, blue: 0.722)]]

    var body: some View {
        ZStack(alignment: .topLeading) {
            Color(red: 0.984, green: 0.969, blue: 0.949)
            // 页面内容：三样东西依次升起
            VStack(alignment: .leading, spacing: 6) {
                Text(pages[current].kicker).font(.system(size: 10, weight: .heavy)).tracking(0.8).foregroundStyle(accent).modifier(CTRise(on: revealed, delay: 0.05))
                Text(pages[current].title).font(.system(size: 26, weight: .black)).tracking(-1.1).lineSpacing(-2).foregroundStyle(ink).modifier(CTRise(on: revealed, delay: 0.12))
                Spacer()
                RoundedRectangle(cornerRadius: 16).fill(LinearGradient(colors: art[current % 3], startPoint: .topLeading, endPoint: .bottomTrailing)).frame(height: 118).modifier(CTRise(on: revealed, delay: 0.22))
            }
            .padding(.top, 66).padding([.horizontal, .bottom], 18)
            // 幕布
            GeometryReader { g in
                LinearGradient(colors: [Color(red: 0.604, green: 0.51, blue: 0.961), Color(red: 0.424, green: 0.545, blue: 0.98)], startPoint: .topLeading, endPoint: .bottomTrailing)
                    .overlay(Text(curtainLabel).font(.system(size: 30, weight: .black)).foregroundStyle(.white).opacity(labelOn ? 1 : 0).offset(y: labelOn ? 0 : 10))
                    .offset(y: curtain * g.size.height * 1.01)
            }
            .allowsHitTesting(false)
            // 顶部菜单
            HStack {
                Text("姥姥都能学").font(.system(size: 13, weight: .black)).foregroundStyle(ink)
                Spacer()
                HStack(spacing: 2) {
                    ForEach(pages.indices, id: \.self) { i in
                        Button { go(i) } label: {
                            Text(pages[i].name).font(.system(size: 11, weight: .heavy))
                                .foregroundStyle(i == marker ? Color(red: 0.984, green: 0.969, blue: 0.949) : Color(red: 0.369, green: 0.345, blue: 0.314))
                                .padding(.horizontal, 11).padding(.vertical, 5)
                                .background { if i == marker { Capsule().fill(ink).matchedGeometryEffect(id: "mk", in: ns) } }
                        }
                        .buttonStyle(.plain)
                        .accessibilityAddTraits(i == current ? .isSelected : [])
                    }
                }
                .padding(3).background(ink.opacity(0.06), in: Capsule())
            }
            .padding(.horizontal, 18).padding(.top, 16)
        }
        .frame(width: 340, height: 340)
        .clipShape(RoundedRectangle(cornerRadius: 30))
        .sensoryFeedback(.impact(weight: .light), trigger: marker)   // 原版没有震动，这里点菜单换页时轻震一下
    }

    private func go(_ i: Int) {
        guard i != current, !busy else { return }
        withAnimation(.timingCurve(0.3, 1.3, 0.5, 1, duration: 0.45)) { marker = i }
        busy = true; curtainLabel = pages[i].name
        var t = Transaction(); t.disablesAnimations = true
        withTransaction(t) { curtain = 1 }
        withAnimation(.timingCurve(0.7, 0, 0.2, 1, duration: 0.5)) { curtain = 0 }
        withAnimation(.easeOut(duration: 0.4).delay(0.25)) { labelOn = true }
        Task { @MainActor in
            try? await Task.sleep(for: .seconds(0.52))
            withTransaction(t) { current = i; revealed = false }
            try? await Task.sleep(for: .seconds(0.38))
            withAnimation(.timingCurve(0.7, 0, 0.2, 1, duration: 0.55)) { curtain = -1 }
            labelOn = false
            revealed = true
            try? await Task.sleep(for: .seconds(0.6))
            busy = false
        }
    }
}

// 升起：从下面 18pt、透明，晚 delay 秒升到原位（0.7 秒 cubic-bezier(0.2, 0.8, 0.2, 1)，透明度 0.5 秒）
private struct CTRise: ViewModifier {
    let on: Bool, delay: Double
    func body(content: Content) -> some View {
        content.opacity(on ? 1 : 0).offset(y: on ? 0 : 18)
            .animation(on ? .timingCurve(0.2, 0.8, 0.2, 1, duration: 0.7).delay(delay) : nil, value: on)
    }
}

// 用法：CurtainTransitionDemo()
