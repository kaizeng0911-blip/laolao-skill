import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #373 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#373
// 五种下划线。正式用时把 links 换成你的菜单，onSelect 里跳转
struct UnderlineMenu: View {
    var links: [(String, String)] = [("首页", "从左划过"), ("单词", "中间展开"), ("听力", "变成波浪"), ("口语", "两条交叉"), ("我的", "圆点拉长")]
    var onSelect: (Int) -> Void = { _ in }
    @State private var on: Int? = nil
    private let c = Color(red: 0.486, green: 0.388, blue: 0.902), pink = Color(red: 0.941, green: 0.396, blue: 0.584)

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text("菜单").font(.system(size: 10.5, weight: .heavy)).tracking(1.7).foregroundStyle(Color(red: 0.631, green: 0.616, blue: 0.573)).padding(.bottom, 2)
            ForEach(links.indices, id: \.self) { i in
                HStack(alignment: .firstTextBaseline) {
                    Button { on = i; onSelect(i) } label: {
                        Text(links[i].0).font(.system(size: 30, weight: .heavy)).tracking(-0.9).foregroundStyle(Color(red: 0.11, green: 0.102, blue: 0.18))
                            .padding(.top, 4).padding(.bottom, 8)
                            .overlay(alignment: .bottomLeading) { line(i, active: on == i) }
                    }
                    .buttonStyle(.plain)
                    .onHover { h in if h { on = i } else if on == i { on = nil } }
                    .accessibilityAddTraits(on == i ? .isSelected : [])
                    Spacer()
                    Text(links[i].1).font(.system(size: 10, weight: .semibold)).foregroundStyle(Color(red: 0.71, green: 0.694, blue: 0.651))
                }
            }
        }
        .padding(.horizontal, 28).padding(.vertical, 24)
        .frame(width: 340, alignment: .leading)
        .background(Color(red: 1, green: 0.992, blue: 0.969), in: RoundedRectangle(cornerRadius: 30))
        .sensoryFeedback(.selection, trigger: on)   // 原版没有震动，这里选中链接时轻震一下
    }

    @ViewBuilder private func line(_ i: Int, active: Bool) -> some View {
        switch i % 5 {
        case 0:   // 从左划进来，收回时往右划走
            Capsule().fill(c).frame(height: 3).scaleEffect(x: active ? 1 : 0, anchor: active ? .leading : .trailing)
                .animation(.timingCurve(0.6, 0, 0.2, 1, duration: 0.35), value: active).padding(.bottom, 2)
        case 1:   // 从中间往两边展开
            Capsule().fill(c).frame(height: 3).scaleEffect(x: active ? 1 : 0)
                .animation(.timingCurve(0.3, 1.4, 0.5, 1, duration: 0.4), value: active).padding(.bottom, 2)
        case 2:   // 直线变成流动的波浪
            ULWave(active: active, color: c).frame(height: 12).offset(y: 2)
        case 3:   // 两条线交叉划过
            ZStack(alignment: .bottom) {
                Capsule().fill(pink).frame(height: 2).scaleEffect(x: active ? 1 : 0, anchor: .trailing).padding(.bottom, 4)
                Capsule().fill(c).frame(height: 2).scaleEffect(x: active ? 1 : 0, anchor: .leading)
            }
            .animation(.timingCurve(0.6, 0, 0.2, 1, duration: 0.45), value: active).padding(.bottom, 2)
        default:  // 圆点拉成线
            GeometryReader { g in Capsule().fill(c).frame(width: active ? g.size.width : 6, height: 6).frame(maxHeight: .infinity, alignment: .bottom) }
                .frame(height: 6)
                .animation(.timingCurve(0.3, 1.6, 0.5, 1, duration: 0.5), value: active)
        }
    }
}

private struct ULWave: View {
    let active: Bool, color: Color
    var body: some View {
        TimelineView(.animation(paused: !active)) { tl in
            let phase = tl.date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 1)
            Canvas { g, size in
                var p = Path()
                if active {
                    // 波长 20、振幅 6，每秒往左流一个周期
                    var x: CGFloat = -20 * CGFloat(phase)
                    p.move(to: CGPoint(x: x, y: 7))
                    while x < size.width + 20 { p.addQuadCurve(to: CGPoint(x: x + 10, y: 7), control: CGPoint(x: x + 5, y: 1)); p.addQuadCurve(to: CGPoint(x: x + 20, y: 7), control: CGPoint(x: x + 15, y: 13)); x += 20 }
                    g.stroke(p, with: .color(color), style: StrokeStyle(lineWidth: 2.6, lineCap: .round))
                } else {
                    p.move(to: CGPoint(x: 0, y: 7)); p.addLine(to: CGPoint(x: size.width, y: 7))
                    g.stroke(p, with: .color(color), lineWidth: 3)
                }
            }
        }
    }
}

// 用法：UnderlineMenu { 跳转到第 $0 个() }
