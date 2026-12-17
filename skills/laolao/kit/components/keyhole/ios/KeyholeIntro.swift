import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #340 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#340
// 钥匙孔转场。正式用时把 title / subtitle 换成这一课的标题
struct KeyholeIntro: View {
    var title = "门后的夜晚"
    var subtitle = "第 3 单元 · Night 夜晚的单词"
    @State private var p: CGFloat = 0
    @State private var entered = false
    private let H: CGFloat = 330, run: CGFloat = 1000

    var body: some View {
        ZStack {
            scene
            // 透明的滚动层：只用来读滚动距离
            ScrollView(showsIndicators: false) {
                Color.clear.frame(height: run)
                    .background(GeometryReader { g in
                        Color.clear.preference(key: KHOffset.self, value: -g.frame(in: .named("kh")).minY)
                    })
            }
            .coordinateSpace(name: "kh")
            .onPreferenceChange(KHOffset.self) { y in
                p = min(1, max(0, y / (run - H)))
                let inside = p > 0.98
                if inside != entered { entered = inside }
            }
        }
        .frame(width: 340, height: H)
        .clipShape(RoundedRectangle(cornerRadius: 28))
        .accessibilityElement(children: .combine)
        .accessibilityLabel("\(title)，\(subtitle)。往下滑进入")
        .sensoryFeedback(.impact(weight: .medium), trigger: entered) { _, now in now }   // 原版没有震动，这里滑进门里时震一下
    }

    private var scene: some View {
        ZStack {
            RadialGradient(colors: [Color(red: 0.231, green: 0.173, blue: 0.478), Color(red: 0.043, green: 0.043, blue: 0.141)], center: .bottom, startRadius: 0, endRadius: 300)
            KHStars()
            Circle().fill(Color(red: 1, green: 0.953, blue: 0.769)).frame(width: 46, height: 46).shadow(color: Color(red: 1, green: 0.898, blue: 0.541), radius: 15)
                .position(x: 340 - 70 - 23, y: 60 + 23)
            Ellipse().fill(Color(red: 0.082, green: 0.067, blue: 0.208)).frame(width: 380, height: 240).position(x: 170, y: H + 40 - 60 + 60)
            VStack(spacing: 4) {
                Text(title).font(.system(size: 30, weight: .heavy)).tracking(-1.2)
                Text(subtitle).font(.system(size: 12.5, weight: .bold)).opacity(0.75)
            }
            .foregroundStyle(.white)
            .opacity(max(0, (p - 0.65) / 0.35)).offset(y: (1 - max(0, (p - 0.65) / 0.35)) * 20)
            .position(x: 170, y: 150)
            // 门：整块木头挖掉一个钥匙孔（奇偶填充）
            Rectangle().fill(Color(red: 0.549, green: 0.353, blue: 0.235))
                .overlay(KHDoor(k: 1 + p * p * 24).fill(.black).blendMode(.destinationOut))   // 挖掉钥匙孔（圆和梯形重叠处也只挖一次）
                .compositingGroup()
                .blur(radius: p * 6).opacity(1 - max(0, p - 0.7) / 0.3)
            Text("往下滑，从钥匙孔看进去").font(.system(size: 12, weight: .heavy)).foregroundStyle(Color(red: 1, green: 0.91, blue: 0.8))
                .opacity(max(0, 1 - p * 5)).frame(maxHeight: .infinity, alignment: .bottom).padding(.bottom, 18)
        }
        .allowsHitTesting(false)
    }
}

private struct KHOffset: PreferenceKey {
    static let defaultValue: CGFloat = 0
    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) { value = nextValue() }
}

// 钥匙孔的形状（圆 + 下面的梯形），按 k 倍放大
private struct KHDoor: Shape {
    var k: CGFloat
    var animatableData: CGFloat { get { k } set { k = newValue } }
    func path(in rect: CGRect) -> Path {
        let sx = rect.width / 340, sy = rect.height / 330
        let cx = 170.0, cy = 140.0, r = 22 * k, w1 = 9 * k, w2 = 20 * k, h = 52 * k
        var p = Path()
        p.addEllipse(in: CGRect(x: (cx - r) * sx, y: (cy - r) * sy, width: 2 * r * sx, height: 2 * r * sy))
        p.move(to: CGPoint(x: (cx - w1) * sx, y: (cy + r * 0.6) * sy))
        p.addLine(to: CGPoint(x: (cx - w2) * sx, y: (cy + r * 0.6 + h) * sy))
        p.addLine(to: CGPoint(x: (cx + w2) * sx, y: (cy + r * 0.6 + h) * sy))
        p.addLine(to: CGPoint(x: (cx + w1) * sx, y: (cy + r * 0.6) * sy))
        p.closeSubpath()
        return p
    }
}

// 星星：26 颗，在上面 60% 的范围里，各自 2 秒明暗交替
private struct KHStars: View {
    var body: some View {
        TimelineView(.animation(minimumInterval: 1 / 20)) { tl in
            let t = tl.date.timeIntervalSinceReferenceDate
            Canvas { g, size in
                for k in 0..<26 {
                    let x = Double((k * 37 + 11) % 100) / 100 * size.width, y = Double((k * 53 + 7) % 60) / 100 * size.height
                    let a = 0.25 + 0.75 * (0.5 + 0.5 * sin((t + Double(k) * 0.31) * .pi / 2))
                    g.fill(Path(ellipseIn: CGRect(x: x, y: y, width: 3, height: 3)), with: .color(.white.opacity(a)))
                }
            }
        }
    }
}

// 用法：KeyholeIntro()
