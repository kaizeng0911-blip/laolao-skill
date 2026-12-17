import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #115 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#115
// 渐变色标。正式用时把 colors 换成你的三个颜色，onChange 里拿到中间色标的位置
struct GradientStopEditor: View {
    var colors: [Color] = [Color(red: 0.498, green: 0.698, blue: 1), Color(red: 0.659, green: 0.592, blue: 1), Color(red: 0.373, green: 0.827, blue: 0.729)]
    var onChange: (Int) -> Void = { _ in }
    @State private var pos = 50
    @State private var dragging = false
    private let accent = Color(red: 0.416, green: 0.341, blue: 0.839)

    private var gradient: LinearGradient {
        LinearGradient(stops: [.init(color: colors[0], location: 0), .init(color: colors[1], location: CGFloat(pos) / 100), .init(color: colors[2], location: 1)], startPoint: .leading, endPoint: .trailing)
    }

    var body: some View {
        VStack(spacing: 0) {
            VStack(alignment: .leading, spacing: 2) {
                Spacer()
                Text("Aurora").font(.system(size: 28, weight: .heavy)).shadow(color: Color(red: 0.157, green: 0.078, blue: 0.471).opacity(0.25), radius: 5, y: 2)
                Text("n. 极光").font(.system(size: 12, weight: .bold)).opacity(0.9)
            }
            .foregroundStyle(.white).padding(.horizontal, 18).padding(.vertical, 16)
            .frame(maxWidth: .infinity, alignment: .leading).frame(height: 150)
            .background(gradient, in: RoundedRectangle(cornerRadius: 18))
            .shadow(color: Color(red: 0.314, green: 0.235, blue: 0.667).opacity(0.3), radius: 14, y: 12)
            .accessibilityElement(children: .combine)

            GeometryReader { g in
                ZStack(alignment: .leading) {
                    Capsule().fill(gradient)
                    HStack {
                        RoundedRectangle(cornerRadius: 4).fill(colors[0]).frame(width: 14, height: 14).overlay(RoundedRectangle(cornerRadius: 4).stroke(.white, lineWidth: 2))
                        Spacer()
                        RoundedRectangle(cornerRadius: 4).fill(colors[2]).frame(width: 14, height: 14).overlay(RoundedRectangle(cornerRadius: 4).stroke(.white, lineWidth: 2))
                    }
                    .padding(.horizontal, 8)
                    Circle().fill(colors[1]).frame(width: 26, height: 26)
                        .overlay(Circle().stroke(.white, lineWidth: 3))
                        .shadow(color: Color(red: 0.314, green: 0.235, blue: 0.667).opacity(0.35), radius: 6, y: 4)
                        .scaleEffect(dragging ? 1.15 : 1)
                        .animation(.spring(response: 0.2, dampingFraction: 0.55), value: dragging)
                        .overlay(alignment: .top) {
                            Text("\(pos)%").font(.system(size: 12, weight: .heavy)).monospacedDigit().foregroundStyle(accent).fixedSize().offset(y: 32)
                        }
                        .offset(x: g.size.width * CGFloat(pos) / 100 - 13)
                        .gesture(DragGesture(minimumDistance: 0, coordinateSpace: .named("gs"))
                            .onChanged { v in dragging = true; set(Int((v.location.x / g.size.width * 100).rounded())) }
                            .onEnded { _ in dragging = false })
                        .accessibilityElement()
                        .accessibilityLabel("中间色标的位置")
                        .accessibilityValue("\(pos)%")
                        .accessibilityAdjustableAction { d in withAnimation(.timingCurve(0.22, 1, 0.36, 1, duration: 0.3)) { set(pos + (d == .increment ? 5 : -5)) } }
                }
                .coordinateSpace(name: "gs")
            }
            .frame(height: 30)
            .padding(.horizontal, 10).padding(.top, 16)

            Text("拖中间的圆点，改变颜色交汇的位置").font(.system(size: 11)).foregroundStyle(Color(red: 0.541, green: 0.518, blue: 0.612)).padding(.top, 34)
        }
        .frame(width: 300)
        .sensoryFeedback(.selection, trigger: pos) { _, n in n == 50 || n == 5 || n == 95 }   // 原版没有震动，这里经过正中间和拖到两头时轻震一下
    }

    private func set(_ n: Int) { pos = min(95, max(5, n)); onChange(pos) }
}

// 用法：GradientStopEditor { 位置 in 保存(位置) }
