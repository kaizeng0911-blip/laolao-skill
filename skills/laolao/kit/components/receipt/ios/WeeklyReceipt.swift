import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #200 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#200
// 折叠小票。正式用时把 total 和 lines 换成真实的本周数据
struct WeeklyReceipt: View {
    var total = 86
    var lines: [(String, String)] = [("NEW WORDS × 40", "40"), ("REVIEW × 46", "46"), ("LISTENING × 3", "24 min")]
    var accuracy = "92%"
    @State private var open = false
    private let ink = Color(red: 0.239, green: 0.235, blue: 0.192), dash = Color(red: 0.6, green: 0.584, blue: 0.502)

    var body: some View {
        VStack(spacing: 0) {
            Text("This week.").font(.custom("Georgia-Italic", size: 29)).padding(.bottom, 18)
            VStack(spacing: 0) {
                Text("本周已学").font(.system(size: 11, design: .monospaced)).tracking(1.1).foregroundStyle(Color(red: 0.365, green: 0.357, blue: 0.31))
                HStack(alignment: .firstTextBaseline, spacing: 2) { Text("\(total)").font(.custom("Georgia", size: 34)); Text("词").font(.system(size: 12)) }
            }
            .padding(.bottom, 20)
            Button {
                withAnimation(.timingCurve(0.22, 1, 0.36, 1, duration: 0.45)) { open.toggle() }
            } label: {
                Text(open ? "收起 ↑" : "明细 ↓").font(.system(size: 11, design: .monospaced)).frame(maxWidth: .infinity, minHeight: 32)
                    .overlay(alignment: .top) { RCDash().stroke(dash, style: StrokeStyle(lineWidth: 1, dash: [3, 3])).frame(height: 1) }
                    .overlay(alignment: .bottom) { RCDash().stroke(dash, style: StrokeStyle(lineWidth: 1, dash: [3, 3])).frame(height: 1) }
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityValue(open ? "已展开" : "已收起")
            // 明细：高度从 0 展开，超出部分裁掉
            VStack(spacing: 8) {
                ForEach(lines.indices, id: \.self) { i in row(lines[i].0, lines[i].1) }
                row("正确率", accuracy).fontWeight(.bold).padding(.top, 8)
                    .overlay(alignment: .top) { RCDash().stroke(dash, style: StrokeStyle(lineWidth: 1, dash: [3, 3])).frame(height: 1) }
                Text("THANK YOU · 下周见").font(.system(size: 9, design: .monospaced)).tracking(2).foregroundStyle(Color(red: 0.478, green: 0.467, blue: 0.4)).padding(.top, 4)
            }
            .padding(.top, 16)
            .frame(height: open ? nil : 0, alignment: .top)
            .clipped()
            .accessibilityHidden(!open)
        }
        .foregroundStyle(ink)
        .padding(.horizontal, 25).padding(.top, 25).padding(.bottom, 32)
        .frame(width: 250)
        .background(Color(red: 0.957, green: 0.929, blue: 0.855))
        .clipShape(RCZigzag())
        .shadow(color: Color(red: 0.157, green: 0.118, blue: 0.314).opacity(0.14), radius: 9, y: 9)
        .sensoryFeedback(.impact(weight: .light), trigger: open)   // 原版没有震动，这里展开 / 折回时轻震一下
    }

    private func row(_ l: String, _ r: String) -> some View {
        HStack { Text(l); Spacer(); Text(r) }.font(.system(size: 10, design: .monospaced))
    }
}

private struct RCDash: Shape {
    func path(in r: CGRect) -> Path { var p = Path(); p.move(to: CGPoint(x: 0, y: r.midY)); p.addLine(to: CGPoint(x: r.width, y: r.midY)); return p }
}

// 小票下沿的锯齿：底边在 97% 和 100% 之间来回，每 5% 一个齿
private struct RCZigzag: Shape {
    func path(in r: CGRect) -> Path {
        var p = Path()
        p.move(to: .zero); p.addLine(to: CGPoint(x: r.width, y: 0)); p.addLine(to: CGPoint(x: r.width, y: r.height * 0.97))
        for k in stride(from: 19, through: 0, by: -1) {
            p.addLine(to: CGPoint(x: r.width * CGFloat(k) / 20 + r.width / 40, y: r.height))
            p.addLine(to: CGPoint(x: r.width * CGFloat(k) / 20, y: r.height * 0.97))
        }
        p.closeSubpath()
        return p
    }
}

// 用法：WeeklyReceipt()
