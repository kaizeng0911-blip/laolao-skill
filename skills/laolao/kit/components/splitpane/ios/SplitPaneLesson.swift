import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #101 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#101
// 可拖分栏。左边放课文，右边放配图；正式用时把两个 section 换成你的内容
struct SplitPaneLesson: View {
    @State private var split: CGFloat = 42      // 课文占的百分比
    @State private var dragging = false
    @State private var edgeTick = 0
    private let accent = Color(red: 0.486, green: 0.388, blue: 0.902)

    var body: some View {
        GeometryReader { g in
            let total = g.size.width - 24, left = total * split / 100
            HStack(spacing: 0) {
                VStack(alignment: .leading, spacing: 8) {
                    Text("LESSON 3").font(.system(size: 10, weight: .heavy)).tracking(1).foregroundStyle(accent)
                    Text("Sunset").font(.custom("Georgia", size: 22)).fontWeight(.semibold)
                    Text("The sky turns orange.\n天空变成了橙色。").font(.system(size: 12.5)).lineSpacing(3)
                    Text("Birds fly home.\n鸟儿飞回家。").font(.system(size: 12.5)).lineSpacing(3)
                    Spacer(minLength: 0)
                }
                .foregroundStyle(Color(red: 0.239, green: 0.22, blue: 0.314))
                .padding(.horizontal, 14).padding(.vertical, 22)
                .frame(width: left, alignment: .leading).frame(maxHeight: .infinity).clipped()
                .background(Color(red: 0.965, green: 0.957, blue: 0.984))
                // 分隔条
                ZStack {
                    Color(red: 0.933, green: 0.922, blue: 0.961)
                    Capsule().fill(dragging ? accent : Color(red: 0.722, green: 0.69, blue: 0.839)).frame(width: 4, height: dragging ? 50 : 34)
                        .animation(.spring(response: 0.25, dampingFraction: 0.6), value: dragging)
                }
                .frame(width: 24)
                .contentShape(Rectangle())
                .gesture(DragGesture(minimumDistance: 0, coordinateSpace: .named("split"))
                    .onChanged { v in dragging = true; set(v.location.x / total * 100) }
                    .onEnded { _ in dragging = false })
                .accessibilityElement()
                .accessibilityLabel("课文宽度")
                .accessibilityValue("\(Int(split))%")
                .accessibilityAdjustableAction { d in withAnimation(.timingCurve(0.22, 1, 0.36, 1, duration: 0.3)) { set(split + (d == .increment ? 3 : -3)) } }
                // 配图
                ZStack(alignment: .bottom) {
                    LinearGradient(colors: [Color(red: 1, green: 0.788, blue: 0.541), Color(red: 0.941, green: 0.541, blue: 0.42), Color(red: 0.604, green: 0.51, blue: 0.961)], startPoint: .topLeading, endPoint: .bottomTrailing)
                    Circle().fill(Color(red: 1, green: 0.906, blue: 0.659)).frame(width: 96).shadow(color: Color(red: 1, green: 0.906, blue: 0.659).opacity(0.8), radius: 20).offset(y: -10)
                    Ellipse().fill(Color(red: 0.357, green: 0.294, blue: 0.604)).frame(height: 70).padding(.horizontal, -20).offset(y: 30)
                }
                .clipShape(UnevenRoundedRectangle(topLeadingRadius: 90, bottomLeadingRadius: 6, bottomTrailingRadius: 6, topTrailingRadius: 90))
                .frame(height: 176)
                .padding(.horizontal, 14).padding(.vertical, 22)
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
                .accessibilityLabel("配图：日落")
            }
        }
        .coordinateSpace(name: "split")
        .frame(width: 360, height: 240)
        .background(.white)
        .clipShape(RoundedRectangle(cornerRadius: 18))
        .sensoryFeedback(.impact(weight: .light), trigger: edgeTick)   // 原版没有震动，这里拖到最窄 / 最宽时轻震一下
    }

    private func set(_ x: CGFloat) {
        let nv = min(65, max(25, x.rounded()))
        if (nv == 25 || nv == 65) && nv != split { edgeTick += 1 }
        split = nv
    }
}

// 用法：SplitPaneLesson()
