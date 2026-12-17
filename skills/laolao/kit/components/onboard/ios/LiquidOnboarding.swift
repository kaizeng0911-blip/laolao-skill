import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #383 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#383
// 液态波浪引导页。正式用时把 OBPage 换成你的引导内容，onFinish 里进入首页
struct OBPage {
    let title: String
    let body: String
    let color: Color
    let shapes: [CGRect]   // 插图里的几个圆（或圆角方块），坐标在 170 × 170 里
    let square: Bool
}

struct LiquidOnboarding: View {
    var pages: [OBPage] = OBPage.samples
    var onFinish: () -> Void = {}
    @State private var cur = 0
    @State private var next = 0
    @State private var wave: CGFloat = 0      // 0 → 1：浪涨上来的进度
    @State private var busy = false
    @State private var shown = true           // 内容在不在
    @State private var tick = 0

    var body: some View {
        ZStack {
            pages[cur].color
            OBWave(k: wave).fill(pages[next].color)
            VStack(spacing: 0) {
                OBIllustration(page: pages[cur])
                    .modifier(OBRise(shown: shown, delay: 0))
                Text(pages[cur].title).font(.system(size: 24, weight: .black)).padding(.top, 30)
                    .modifier(OBRise(shown: shown, delay: 0.06))
                Text(pages[cur].body).font(.system(size: 14.5)).lineSpacing(6).opacity(0.85).multilineTextAlignment(.center).padding(.top, 10)
                    .modifier(OBRise(shown: shown, delay: 0.12))
                Spacer()
            }
            .padding(.top, 70).padding(.horizontal, 26)
            .accessibilityElement(children: .combine)
            VStack {
                HStack { Spacer(); Button("跳过") { go(pages.count - 1) }.font(.system(size: 13, weight: .bold)).foregroundStyle(.white.opacity(0.8)) }
                    .padding(18)
                Spacer()
                HStack {
                    HStack(spacing: 6) {
                        ForEach(pages.indices, id: \.self) { i in
                            Capsule().fill(.white.opacity(i == cur ? 1 : 0.4)).frame(width: i == cur ? 24 : 8, height: 8)
                        }
                    }
                    .animation(.timingCurve(0.34, 1.45, 0.64, 1, duration: 0.45), value: cur)
                    Spacer()
                    Button { cur == pages.count - 1 ? onFinish() : go(cur + 1) } label: {
                        Text(cur == pages.count - 1 ? "开始学习" : "下一步").font(.system(size: 14, weight: .heavy)).foregroundStyle(pages[cur].color)
                            .padding(.horizontal, 22).frame(height: 46).background(.white, in: Capsule())
                    }
                    .buttonStyle(OBPress())
                }
                .padding(.horizontal, 24).padding(.bottom, 26)
            }
        }
        .foregroundStyle(.white)
        .frame(width: 300, height: 500)
        .clipShape(RoundedRectangle(cornerRadius: 36))
        .sensoryFeedback(.impact(weight: .light), trigger: tick)   // 原版没有震动，这里翻页时轻震一下
    }

    private func go(_ n: Int) {
        guard !busy, n != cur else { return }
        busy = true; tick += 1
        next = n
        withAnimation(.easeIn(duration: 0.3)) { shown = false }       // 旧内容往上淡出
        withAnimation(.linear(duration: 1.1)) { wave = 1 }             // 浪涨上来（缓动在 OBWave 里面算）
        DispatchQueue.main.asyncAfter(deadline: .now() + 1.1) {
            var t = Transaction(); t.disablesAnimations = true
            withTransaction(t) { cur = n; wave = 0 }
            withAnimation { shown = true }                             // 新内容从下面浮上来
            busy = false
        }
    }
}

// 浪：k 从 0 到 1，高度先慢后快再慢地从底下涨到顶上，振幅中间最大
struct OBWave: Shape {
    var k: CGFloat
    var animatableData: CGFloat { get { k } set { k = newValue } }
    func path(in r: CGRect) -> Path {
        guard k > 0 else { return Path() }
        let sx = r.width / 300, sy = r.height / 500
        let e = k < 0.5 ? 2 * k * k : 1 - pow(-2 * k + 2, 2) / 2
        let y = 520 - e * 600, amp = 26 * sin(k * .pi)
        var p = Path()
        p.move(to: CGPoint(x: 0, y: 520 * sy))
        var x: CGFloat = 0
        while x <= 300 {
            let yy = y + sin(x / 38 + k * 9) * amp + sin(x / 17 - k * 6) * amp * 0.35
            p.addLine(to: CGPoint(x: x * sx, y: yy * sy))
            x += 10
        }
        p.addLine(to: CGPoint(x: 300 * sx, y: 520 * sy))
        p.closeSubpath()
        return p
    }
}

private struct OBIllustration: View {
    let page: OBPage
    var body: some View {
        ZStack(alignment: .topLeading) {
            ForEach(page.shapes.indices, id: \.self) { k in
                let s = page.shapes[k]
                RoundedRectangle(cornerRadius: page.square ? 10 : min(s.width, s.height) / 2)
                    .fill(.white.opacity(0.9 * (1 - Double(k) * 0.2)))
                    .frame(width: s.width, height: s.height)
                    .offset(x: s.minX, y: s.minY)
            }
        }
        .frame(width: 170, height: 170, alignment: .topLeading)
        .accessibilityHidden(true)
    }
}

// 进场：从下面 30 浮上来；离场：往上 20 淡出。弹簧曲线 0.7 秒
private struct OBRise: ViewModifier {
    let shown: Bool, delay: Double
    func body(content: Content) -> some View {
        content.opacity(shown ? 1 : 0).offset(y: shown ? 0 : -20)
            .animation(shown ? .timingCurve(0.34, 1.45, 0.64, 1, duration: 0.7).delay(delay) : .easeIn(duration: 0.3), value: shown)
    }
}

private struct OBPress: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label.scaleEffect(configuration.isPressed ? 0.94 : 1).animation(.timingCurve(0.34, 1.45, 0.64, 1, duration: 0.35), value: configuration.isPressed)
    }
}

extension OBPage {
    static let samples: [OBPage] = [
        OBPage(title: "每天十分钟", body: "每天背 10 个单词，慢慢来就好。", color: Color(red: 0.486, green: 0.388, blue: 0.902),
               shapes: [CGRect(x: 60, y: 60, width: 50, height: 50), CGRect(x: 20, y: 30, width: 24, height: 24), CGRect(x: 118, y: 110, width: 30, height: 30)], square: false),
        OBPage(title: "看得见进步", body: "学过多少单词、对了几道题，一眼就能看到。", color: Color(red: 0.047, green: 0.522, blue: 0.6),
               shapes: [CGRect(x: 20, y: 100, width: 26, height: 50), CGRect(x: 56, y: 70, width: 26, height: 80), CGRect(x: 92, y: 40, width: 26, height: 110), CGRect(x: 128, y: 86, width: 26, height: 64)], square: true),
        OBPage(title: "和家人一起学", body: "和孙子孙女比一比，互相加油打气。", color: Color(red: 0.91, green: 0.349, blue: 0.047),
               shapes: [CGRect(x: 30, y: 50, width: 60, height: 60), CGRect(x: 80, y: 50, width: 60, height: 60), CGRect(x: 62, y: 112, width: 46, height: 46)], square: false)
    ]
}

// 用法：LiquidOnboarding { 进入首页() }
