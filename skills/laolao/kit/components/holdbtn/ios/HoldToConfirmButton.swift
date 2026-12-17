import SwiftUI

// 需要 iOS 17 及以上
// 照 React Bits「HoldButton」移植（MIT 协议）· https://reactbits.dev
// 长按确认按钮。正式用时把 label / doneLabel 换掉，onHold 里做真正的清空
struct HoldToConfirmButton: View {
    var label = "按住 2 秒，清空错题本"
    var doneLabel = "已清空 ✓"
    var holdTime = 2.0
    var onHold: () -> Void = {}
    var onTap: () -> Void = {}
    @State private var progress: CGFloat = 0
    @State private var holding = false
    @State private var done = false
    @State private var pressedAt: Date? = nil
    @State private var job: Task<Void, Never>? = nil
    @State private var size: CGSize = .zero
    @State private var pulse = false

    var body: some View {
        ZStack {
            RoundedRectangle(cornerRadius: 14).fill(Color(red: 0.937, green: 0.922, blue: 1))
            labels(Color(red: 0.294, green: 0.247, blue: 0.659))
            // 灌进来的颜色 + 白字：整块铺满，只露出左边 progress 那一段
            ZStack {
                LinearGradient(colors: [Color(red: 0.659, green: 0.592, blue: 1), Color(red: 0.486, green: 0.388, blue: 0.902), Color(red: 0.424, green: 0.545, blue: 0.98)], startPoint: .topLeading, endPoint: .bottomTrailing)
                labels(.white)
            }
            .mask(alignment: .leading) { Rectangle().frame(width: size.width * progress) }
            // 前沿的波浪
            HBCrest(running: holding).fill(Color(red: 0.486, green: 0.388, blue: 0.902))
                .frame(width: 9).offset(x: size.width * progress - size.width / 2 + 3)
                .opacity(holding ? 1 : 0)
        }
        .frame(height: 50)
        .clipShape(RoundedRectangle(cornerRadius: 14))
        .background(
            RoundedRectangle(cornerRadius: 14).stroke(Color(red: 0.486, green: 0.388, blue: 0.902).opacity(pulse ? 0 : 0.55), lineWidth: pulse ? 28 : 0)
                .opacity(holding ? 1 : 0)
                .animation(holding ? .easeOut(duration: 1.1).repeatForever(autoreverses: false) : .default, value: pulse)
        )
        .scaleEffect(holding ? 0.97 : (done ? 1.0 : 1.0))
        .animation(.spring(response: 0.25, dampingFraction: 0.6), value: holding)
        .onGeometryChange(for: CGSize.self) { $0.size } action: { size = $0 }
        .gesture(DragGesture(minimumDistance: 0)
            .onChanged { v in
                if pressedAt == nil { begin() }
                // 滑出按钮 10pt 外算取消
                if v.location.x < -10 || v.location.y < -10 || v.location.x > size.width + 10 || v.location.y > size.height + 10 { release(drifted: true) }
            }
            .onEnded { _ in release(drifted: false) })
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(done ? doneLabel : label)
        .accessibilityHint("按住 \(Int(holdTime)) 秒确认")
        .accessibilityAddTraits(.isButton)
        .accessibilityAction(named: "确认") { finish() }
        .sensoryFeedback(.impact(weight: .light), trigger: holding) { _, now in now }   // 原版没有震动，这里按下时轻震
        .sensoryFeedback(.success, trigger: done) { _, now in now }                     // 灌满确认时 success
    }

    private func labels(_ c: Color) -> some View {
        ZStack {
            Text(label).opacity(done ? 0 : 1).offset(y: done ? -8 : 0)
            Text(doneLabel).opacity(done ? 1 : 0).offset(y: done ? 0 : 8)
        }
        .font(.system(size: 15, weight: .heavy)).foregroundStyle(c)
        .frame(width: size.width == 0 ? nil : size.width)
        .animation(.spring(response: 0.35, dampingFraction: 0.6), value: done)
    }

    private func begin() {
        guard !holding, !done else { return }
        pressedAt = Date(); holding = true; pulse = false
        DispatchQueue.main.async { pulse = true }
        withAnimation(.linear(duration: holdTime * Double(1 - progress))) { progress = 1 }
        job = Task { @MainActor in
            try? await Task.sleep(for: .seconds(holdTime * Double(1 - 0)))
            if !Task.isCancelled, holding { finish() }
        }
    }

    private func release(drifted: Bool) {
        let held = pressedAt.map { Date().timeIntervalSince($0) } ?? 0
        pressedAt = nil
        guard holding else { return }
        job?.cancel(); holding = false
        withAnimation(.easeOut(duration: 0.2)) { progress = 0 }
        if !drifted && held < 0.25 { onTap() }
    }

    private func finish() {
        job?.cancel(); holding = false; done = true; progress = 1
        onHold()
        Task { @MainActor in
            try? await Task.sleep(for: .seconds(1.2))
            done = false
            withAnimation(.easeOut(duration: 0.2)) { progress = 0 }
        }
    }
}

// 前沿的竖向波浪，按住时往下流动
private struct HBCrest: Shape {
    var running: Bool
    func path(in r: CGRect) -> Path {
        var p = Path(); let step: CGFloat = 15.6, rad: CGFloat = 5.4
        var y: CGFloat = -step
        while y < r.height + step { p.addEllipse(in: CGRect(x: r.minX - rad, y: y - rad, width: rad * 2, height: rad * 2)); y += step }
        return p
    }
}

// 用法：HoldToConfirmButton { 清空错题本() }
