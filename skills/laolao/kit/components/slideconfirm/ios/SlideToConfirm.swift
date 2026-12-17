import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #462 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#462
// 滑动确认：拖动把手推到底就确认（比如支付）。中途松手会弹回去；推到底轨道缩成「支付成功」药丸。
// 正式用时把 onConfirm 换成你的支付逻辑
struct SlideToConfirm: View {
    var label = "向右滑动支付 ¥68"
    var doneLabel = "支付成功"
    var onConfirm: () -> Void = {}
    @State private var x: CGFloat = 0          // 把手位置（可以是负数，表示往左撞墙）
    @State private var dragStart: CGFloat?
    @State private var done = false
    @State private var shimmer = false
    @State private var rejected = 0
    private let W: CGFloat = 280, TH: CGFloat = 52, PAD: CGFloat = 4
    private var maxX: CGFloat { W - TH - PAD * 2 }
    private let spring = Animation.interpolatingSpring(stiffness: 260, damping: 15)

    var body: some View {
        let px = min(max(x, 0), maxX), p = px / maxX, squash = min(0.16, max(0, -x) / 36)
        ZStack(alignment: .leading) {
            Capsule().fill(done ? SCMint : Color(red: 0.933, green: 0.925, blue: 0.953))
                .overlay(Capsule().strokeBorder(.black.opacity(done ? 0 : 0.09)))
            Capsule().fill(SCAccent.opacity(0.16)).frame(width: px + 60).opacity(done ? 0 : 1)
            // 字上扫过的一道光，推得越远越淡
            Text(label).font(.system(size: 15, weight: .semibold)).foregroundStyle(SCInk3)
                .overlay(
                    LinearGradient(colors: [.clear, SCInk, .clear], startPoint: .leading, endPoint: .trailing)
                        .frame(width: 60).offset(x: shimmer ? 140 : -140)
                        .mask(Text(label).font(.system(size: 15, weight: .semibold)))
                )
                .frame(maxWidth: .infinity).padding(.leading, 52)
                .opacity(done ? 0 : max(0, 1 - p * 1.7)).offset(x: p * 18)
            Text(doneLabel).font(.system(size: 15, weight: .semibold)).foregroundStyle(.white)
                .frame(maxWidth: .infinity).padding(.trailing, 52)
                .opacity(done ? 1 : 0).offset(y: done ? 0 : 6).blur(radius: done ? 0 : 3)
                .animation(.timingCurve(0.34, 1.45, 0.64, 1, duration: 0.45).delay(done ? 0.22 : 0), value: done)
            ZStack {
                Circle().fill(done ? Color.white.opacity(0.22) : SCAccent)
                    .shadow(color: SCAccent.opacity(done ? 0 : 0.5), radius: 8, y: 6)
                Image(systemName: "chevron.right.2").font(.system(size: 18, weight: .bold)).foregroundStyle(.white)
                    .opacity(done ? 0 : 1).scaleEffect(done ? 0.5 : 1)
                Image(systemName: "checkmark").font(.system(size: 20, weight: .bold)).foregroundStyle(.white)
                    .opacity(done ? 1 : 0).scaleEffect(done ? 1 : 0.5).rotationEffect(.degrees(done ? 0 : -20))
                    .animation(.timingCurve(0.34, 1.45, 0.64, 1, duration: 0.45).delay(done ? 0.18 : 0), value: done)
            }
            .frame(width: TH, height: TH)
            .scaleEffect(x: 1 - squash, y: 1 + squash * 0.5, anchor: .leading)
            .offset(x: PAD + px)
            .gesture(drag)
            .accessibilityElement()
            .accessibilityLabel(label)
            .accessibilityValue(done ? "已完成" : "\(Int(p * 100))%")
            .accessibilityAction(named: "确认") { confirm() }
        }
        .frame(width: done ? 172 : W, height: 60)
        .clipShape(Capsule())
        .shadow(color: done ? SCMint.opacity(0.45) : .clear, radius: 13, y: 12)
        .animation(.timingCurve(0.34, 1.32, 0.5, 1, duration: 0.62), value: done)
        .onAppear { withAnimation(.linear(duration: 2.6).repeatForever(autoreverses: false)) { shimmer = true } }
        .sensoryFeedback(.success, trigger: done) { _, new in new }   // 原版没有震动，这里完成时震一下
        .sensoryFeedback(.impact(weight: .light), trigger: rejected)  // 没推到底弹回去时轻轻一下
    }

    private var drag: some Gesture {
        DragGesture(minimumDistance: 0)
            .onChanged { g in
                guard !done else { return }
                if dragStart == nil { dragStart = x }
                let raw = (dragStart ?? 0) + g.translation.width
                // 拉过头像橡皮筋：往左只跟 25%，往右只跟 15%
                x = raw < 0 ? raw * 0.25 : raw > maxX ? maxX + (raw - maxX) * 0.15 : raw
                if raw >= maxX { dragStart = nil; confirm() }
            }
            .onEnded { g in
                guard !done, dragStart != nil else { return }
                dragStart = nil
                let fling = g.predictedEndTranslation.width - g.translation.width
                if x + fling * 0.5 >= maxX * 0.9 { confirm() } else { rejected += 1; withAnimation(spring) { x = 0 } }
            }
    }

    private func confirm() {
        guard !done else { return }
        withAnimation(spring) { x = maxX }
        Task {
            try? await Task.sleep(for: .milliseconds(180))
            done = true
            withAnimation(.timingCurve(0.34, 1.32, 0.5, 1, duration: 0.62)) { x = 172 - TH - PAD * 2 }
            onConfirm()
            try? await Task.sleep(for: .milliseconds(2800))
            done = false
            withAnimation(.timingCurve(0.34, 1.32, 0.5, 1, duration: 0.62)) { x = 0 }
        }
    }
}

private let SCInk = Color(red: 0.086, green: 0.082, blue: 0.106)
private let SCInk3 = Color(red: 0.557, green: 0.541, blue: 0.592)
private let SCAccent = Color(red: 0.416, green: 0.341, blue: 0.949)
private let SCMint = Color(red: 0.067, green: 0.612, blue: 0.447)
