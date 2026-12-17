import SwiftUI

// 需要 iOS 17 及以上
/// 卡片原地展开：一个进度值 p（0 收起 → 1 展开）驱动所有元素，封面、标题、摘要始终是同一组视图
/// 弹簧：展开 spring(0.42, 0.84)，收起 spring(0.38, 0.86)，按压 spring(0.22, 0.80)
struct ExpandCard: View {
    var autoplay = false            // 演示用：自动循环展开 / 收起
    @State private var progress: CGFloat = 0
    @State private var open = false
    @State private var pressed = false
    @State private var taps = 0
    @State private var loop: Task<Void, Never>?

    var body: some View {
        GeometryReader { geo in
            let k = min(geo.size.width, geo.size.height) / 400   // 按 402pt 屏宽设计，等比缩放
            ExpandStage(p: progress, k: k, onClose: tap)
                .scaleEffect(pressed ? 0.972 : 1)
                .frame(width: geo.size.width, height: geo.size.height)
                .contentShape(Rectangle())
                .onTapGesture(perform: tap)
        }
        .sensoryFeedback(.impact(weight: .light), trigger: taps)
        .onAppear { if autoplay { startLoop(after: 1.7) } }
        .onDisappear { loop?.cancel() }
    }

    private func tap() {
        taps += 1
        loop?.cancel()
        toggle()
        if autoplay { startLoop(after: 3.0) }
    }

    private func toggle() {
        withAnimation(.spring(response: 0.22, dampingFraction: 0.80)) { pressed = true }
        Task { @MainActor in
            try? await Task.sleep(for: .milliseconds(120))
            withAnimation(.spring(response: 0.22, dampingFraction: 0.80)) { pressed = false }
            open.toggle()
            withAnimation(open ? .spring(response: 0.42, dampingFraction: 0.84)
                               : .spring(response: 0.38, dampingFraction: 0.86)) {
                progress = open ? 1 : 0
            }
        }
    }

    private func startLoop(after delay: Double) {
        loop?.cancel()
        loop = Task { @MainActor in
            try? await Task.sleep(for: .seconds(delay))
            while !Task.isCancelled {
                let willOpen = !open
                toggle()
                // 展开后停 2.4 秒（0.12 按压 + 2.28），收起后停 3.1 秒（0.12 + 2.98）
                try? await Task.sleep(for: .seconds(willOpen ? 2.4 : 3.1))
            }
        }
    }
}

struct ExpandStage: View, Animatable {
    var p: CGFloat
    var k: CGFloat
    var onClose: () -> Void = {}
    var animatableData: CGFloat {
        get { p }
        set { p = newValue }
    }

    private func L(_ a: CGFloat, _ b: CGFloat) -> CGFloat { (a + (b - a) * p) * k }
    private let shadowTint = Color(red: 0x1B / 255, green: 0x25 / 255, blue: 0x38 / 255)

    var body: some View {
        let pc = min(1, max(0, p))
        let C = L(340, 362)
        let inset = L(16, 6)
        let coverY = L(80, 6)
        let headerO = 1 - min(1, pc / 0.24)                    // 进度 0–0.24 淡出
        let detailT = min(1, max(0, (pc - 0.62) / 0.34))        // 进度 0.62–0.96 淡入

        ZStack(alignment: .topLeading) {
            // 卡片下面的柔光
            Ellipse()
                .fill(LinearGradient(colors: [.accent, Color(red: 0.925, green: 0.282, blue: 0.6)],
                                     startPoint: .leading, endPoint: .trailing))
                .frame(width: C * 0.78, height: C * 0.5)
                .blur(radius: 38 * k)
                .opacity(0.20 + 0.16 * pc)
                .offset(x: C * 0.11, y: C * 0.56)

            ZStack(alignment: .topLeading) {
                RoundedRectangle(cornerRadius: L(34, 38), style: .continuous)
                    .fill(.white)
                    .shadow(color: shadowTint.opacity(0.07), radius: 26 * k, x: 0, y: 14 * k)
                    .shadow(color: shadowTint.opacity(0.05), radius: 1.5, x: 0, y: 1)
                    .overlay(RoundedRectangle(cornerRadius: L(34, 38), style: .continuous)
                        .stroke(.black.opacity(0.07), lineWidth: 0.5))

                // 收起时的顶部信息
                HStack {
                    Text("灵感库").foregroundStyle(Color.accent).fontWeight(.semibold)
                    Spacer()
                    Text("3 分钟看完").foregroundStyle(.secondary)
                }
                .font(.system(size: 12 * k))
                .frame(width: C - 48 * k)
                .offset(x: 24 * k, y: 18 * k - 8 * k * pc)
                .opacity(headerO)
                .blur(radius: 2 * (1 - headerO))

                CoverArt()
                    .frame(width: C - 2 * inset, height: L(152, 182))
                    .clipShape(RoundedRectangle(cornerRadius: L(20, 32), style: .continuous))
                    .overlay(RoundedRectangle(cornerRadius: L(20, 32), style: .continuous)
                        .stroke(.black.opacity(0.08), lineWidth: 0.5))
                    .offset(x: inset, y: coverY)

                Text("Forest 的专注魔法")
                    .font(.system(size: 28 * k, weight: .semibold))
                    .tracking(-0.6)
                    .foregroundStyle(Color.ink)
                    .fixedSize()
                    .scaleEffect((21 + 7 * p) / 28, anchor: .topLeading)   // 字号 21 → 28
                    .offset(x: 24 * k, y: L(246, 204))

                Text("一棵会枯掉的树，比任何提醒都管用。拆开看它的页面、节奏和反馈。")
                    .font(.system(size: 14 * k))
                    .lineSpacing(6 * k)
                    .foregroundStyle(.secondary)
                    .lineLimit(2)
                    .frame(width: 290 * k, alignment: .leading)
                    .offset(x: 24 * k, y: L(277, 245))

                // 展开后的底部详情
                HStack(spacing: 8 * k) {
                    Circle()
                        .fill(LinearGradient(colors: [.accent, Color(red: 0.925, green: 0.282, blue: 0.6)],
                                             startPoint: .topLeading, endPoint: .bottomTrailing))
                        .frame(width: 28 * k, height: 28 * k)
                    VStack(alignment: .leading, spacing: 0) {
                        Text("姥姥").font(.system(size: 13 * k, weight: .semibold)).foregroundStyle(Color.ink)
                        Text("刚刚更新").font(.system(size: 11 * k)).foregroundStyle(.secondary)
                    }
                    Spacer()
                    Text("看拆解")
                        .font(.system(size: 13 * k, weight: .semibold))
                        .foregroundStyle(.white)
                        .padding(.horizontal, 14 * k)
                        .frame(height: 32 * k)
                        .background(Color.ink, in: Capsule())
                        .opacity(min(1, detailT * 3))
                        .scaleEffect(0.88 + 0.12 * detailT, anchor: .trailing)
                }
                .frame(width: C - 48 * k)
                .offset(x: 24 * k, y: C - 64 * k + 6 * k * (1 - detailT))
                .opacity(min(1, detailT * 1.6))

                Button(action: onClose) {
                    Image(systemName: "xmark")
                        .font(.system(size: 12 * k, weight: .bold))
                        .foregroundStyle(Color.ink)
                        .frame(width: 32 * k, height: 32 * k)
                        .background(.white.opacity(0.9), in: Circle())
                }
                .buttonStyle(.plain)
                .opacity(detailT)
                .scaleEffect(0.8 + 0.2 * detailT)
                .offset(x: C - inset - 44 * k, y: coverY + 12 * k)
                .allowsHitTesting(detailT > 0.5)
            }
            .frame(width: C, height: C, alignment: .topLeading)
        }
        .frame(width: C, height: C, alignment: .topLeading)
    }
}

/// 封面插画：紫粉天空、太阳、两层山坡和一棵小树
struct CoverArt: View {
    var body: some View {
        GeometryReader { g in
            let w = g.size.width, h = g.size.height
            ZStack {
                LinearGradient(colors: [.accent, Color(red: 0.925, green: 0.282, blue: 0.6)],
                               startPoint: .top, endPoint: .bottom)
                Circle().fill(.white.opacity(0.9))
                    .frame(width: w * 0.15, height: w * 0.15)
                    .position(x: w * 0.72, y: h * 0.32)
                Path { p in
                    p.move(to: CGPoint(x: 0, y: h * 0.71))
                    p.addQuadCurve(to: CGPoint(x: w, y: h * 0.62), control: CGPoint(x: w * 0.36, y: h * 0.46))
                    p.addLine(to: CGPoint(x: w, y: h)); p.addLine(to: CGPoint(x: 0, y: h)); p.closeSubpath()
                }.fill(.white.opacity(0.22))
                Path { p in
                    p.move(to: CGPoint(x: 0, y: h * 0.82))
                    p.addQuadCurve(to: CGPoint(x: w, y: h * 0.80), control: CGPoint(x: w * 0.52, y: h * 0.62))
                    p.addLine(to: CGPoint(x: w, y: h)); p.addLine(to: CGPoint(x: 0, y: h)); p.closeSubpath()
                }.fill(.white.opacity(0.38))
                Path { p in
                    p.move(to: CGPoint(x: w * 0.255, y: h * 0.80))
                    p.addLine(to: CGPoint(x: w * 0.297, y: h * 0.635))
                    p.addLine(to: CGPoint(x: w * 0.34, y: h * 0.80)); p.closeSubpath()
                }.fill(Color.ink.opacity(0.55))
            }
        }
    }
}
