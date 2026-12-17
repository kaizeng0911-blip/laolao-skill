import SwiftUI

// 需要 iOS 17 及以上
/// 长按确认：按住 1.9 秒，颜色像液体一样从左边灌满按钮；中途松手 0.45 秒退空，灌满就变绿、压扁再弹回来
/// 适合「提交、删除、付款」这类不能随手点错的操作。演示时每 5.2 秒自己按一次，用户碰过后停 3 秒
struct HoldConfirmCard: View {
    var autoplay = true

    @State private var phase: HoldPhase = .idle
    @State private var anchorDate = Date()
    @State private var anchorProgress: Double = 0
    @State private var token = 0
    @State private var successCount = 0
    @State private var pressCount = 0
    @State private var touchActive = false
    @State private var touchCancelled = false
    @State private var pauseUntil = Date.distantPast

    private let buttonHeight: CGFloat = 64

    var body: some View {
        GeometryReader { geo in
            let cardWidth = min(geo.size.width * 0.9, 430)
            ZStack {
                RadialGradient(colors: [phase.ambient.opacity(0.14), .clear], center: .center, startRadius: 10, endRadius: 330)
                    .animation(.easeInOut(duration: 0.6), value: phase)
                card(width: cardWidth)
            }
            .frame(width: geo.size.width, height: geo.size.height)
        }
        .task { if autoplay { await demoLoop() } }
        .sensoryFeedback(.success, trigger: successCount)
        .sensoryFeedback(.impact(weight: .light), trigger: pressCount)
    }

    private func card(width: CGFloat) -> some View {
        let shape = RoundedRectangle(cornerRadius: 30, style: .continuous)
        return VStack(spacing: 0) {
            header
            Spacer(minLength: 0)
            details
            Spacer(minLength: 0)
            holdButton(width: width - 40)
            Text(phase.hint)
                .font(.system(size: 12.5, weight: .medium))
                .foregroundStyle(phase == .success ? HoldInk.green : HoldInk.faint)
                .contentTransition(.opacity)
                .animation(.easeInOut(duration: 0.25), value: phase)
                .frame(height: 16)
                .padding(.top, 13)
        }
        .padding(.horizontal, 20).padding(.top, 22).padding(.bottom, 20)
        .frame(width: width, height: 352)
        .background(shape.fill(.white))
        .overlay(shape.strokeBorder(Color.ink.opacity(0.07), lineWidth: 0.75))
        .shadow(color: Color(red: 0.16, green: 0.08, blue: 0.35).opacity(0.16), radius: 24, x: 0, y: 14)
    }

    private var header: some View {
        HStack(spacing: 12) {
            RoundedRectangle(cornerRadius: 13, style: .continuous)
                .fill(Color.accent.opacity(0.08))
                .overlay(
                    Image(systemName: phase == .success ? "checkmark.seal.fill" : "paperplane.fill")
                        .font(.system(size: 18, weight: .semibold))
                        .foregroundStyle(phase == .success ? HoldInk.green : Color.accent)
                        .contentTransition(.symbolEffect(.replace))
                )
                .frame(width: 44, height: 44)
                .animation(.easeInOut(duration: 0.3), value: phase)
            VStack(alignment: .leading, spacing: 3) {
                Text("提交审核").font(.system(size: 18, weight: .semibold)).foregroundStyle(Color.ink)
                Text("提交后要等审核完才能再改").font(.system(size: 13)).foregroundStyle(HoldInk.sub).lineLimit(1)
            }
            Spacer(minLength: 8)
            HoldChip(phase: phase)
        }
    }

    private var details: some View {
        VStack(spacing: 0) {
            row("应用", "专注森林 1.2.0", Color.ink)
            Rectangle().fill(Color.ink.opacity(0.07)).frame(height: 0.75)
            row("截图", "8 张", Color.ink)
            Rectangle().fill(Color.ink.opacity(0.07)).frame(height: 0.75)
            row("状态", phase == .success ? "已提交" : "待提交", phase == .success ? HoldInk.green : Color.ink)
                .animation(.easeInOut(duration: 0.3), value: phase)
        }
        .padding(.horizontal, 14)
        .background(RoundedRectangle(cornerRadius: 16, style: .continuous).fill(Color(red: 0.969, green: 0.969, blue: 0.976)))
    }

    private func row(_ label: String, _ value: String, _ tint: Color) -> some View {
        HStack {
            Text(label).font(.system(size: 13.5)).foregroundStyle(HoldInk.sub)
            Spacer()
            Text(value).font(.system(size: 13.5, weight: .medium)).foregroundStyle(tint).monospacedDigit().contentTransition(.opacity)
        }
        .frame(height: 38)
    }

    // 只在灌和退的时候逐帧刷新
    private func holdButton(width: CGFloat) -> some View {
        let animating = phase == .charging || phase == .draining
        return TimelineView(.animation(minimumInterval: nil, paused: !animating)) { ctx in
            HoldCapsule(progress: CGFloat(easedProgress(at: ctx.date)),
                        time: CGFloat(ctx.date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 600)),
                        phase: phase, width: width, height: buttonHeight, successCount: successCount)
        }
        .frame(width: width, height: buttonHeight)
        .contentShape(Capsule())
        .gesture(holdGesture(width: width))
        .accessibilityLabel("按住两秒提交审核")
    }

    // MARK: 进度

    private func rawProgress(at now: Date) -> Double {
        let dt = now.timeIntervalSince(anchorDate)
        switch phase {
        case .idle: return 0
        case .charging: return min(1, max(0, anchorProgress + dt / HoldTiming.hold))
        case .draining: return max(0, anchorProgress - dt / HoldTiming.drain)
        case .success: return 1
        }
    }

    /// 62% 匀速 + 38% smoothstep：开头和快满时稍微缓一点
    private func easedProgress(at now: Date) -> Double {
        let p = rawProgress(at: now)
        return 0.62 * p + 0.38 * (p * p * (3 - 2 * p))
    }

    // MARK: 状态切换

    private func beginCharge() {
        guard phase == .idle || phase == .draining else { return }
        let now = Date()
        anchorProgress = rawProgress(at: now); anchorDate = now
        phase = .charging
        pressCount += 1
        token += 1
        let mine = token, remaining = (1 - anchorProgress) * HoldTiming.hold
        Task { @MainActor in
            try? await Task.sleep(for: .seconds(remaining))
            guard mine == token, phase == .charging else { return }
            complete()
        }
    }

    private func releaseCharge() {
        guard phase == .charging else { return }
        let now = Date()
        anchorProgress = rawProgress(at: now); anchorDate = now
        phase = .draining
        token += 1
        let mine = token, remaining = anchorProgress * HoldTiming.drain
        Task { @MainActor in
            try? await Task.sleep(for: .seconds(remaining + 0.02))
            guard mine == token, phase == .draining else { return }
            anchorProgress = 0; phase = .idle
        }
    }

    private func complete() {
        anchorProgress = 1; anchorDate = Date()
        phase = .success
        successCount += 1
        token += 1
        let mine = token
        Task { @MainActor in
            try? await Task.sleep(for: .seconds(HoldTiming.successHold))
            guard mine == token, phase == .success else { return }
            anchorProgress = 0; phase = .idle
        }
    }

    // 手指移出按钮四周 30pt 以外就算放弃
    private func holdGesture(width: CGFloat) -> some Gesture {
        let bounds = CGRect(x: 0, y: 0, width: width, height: buttonHeight).insetBy(dx: -30, dy: -30)
        return DragGesture(minimumDistance: 0, coordinateSpace: .local)
            .onChanged { v in
                if !touchActive {
                    touchActive = true; touchCancelled = false; pauseUntil = .distantFuture
                    beginCharge()
                } else if !touchCancelled && !bounds.contains(v.location) {
                    touchCancelled = true
                    releaseCharge()
                }
            }
            .onEnded { _ in
                touchActive = false
                pauseUntil = Date().addingTimeInterval(HoldTiming.userPause)
                if !touchCancelled { releaseCharge() }
            }
    }

    private func demoLoop() async {
        while !Task.isCancelled {
            try? await Task.sleep(for: .seconds(HoldTiming.leadIn))
            if Task.isCancelled { return }
            guard Date() >= pauseUntil, phase == .idle, !touchActive else { continue }
            beginCharge()
            try? await Task.sleep(for: .seconds(HoldTiming.afterPress))
        }
    }
}

private enum HoldTiming {
    static let hold = 1.9          // 按满要多久
    static let drain = 0.45        // 从满退到空要多久
    static let successHold = 1.45  // 成功状态停多久
    static let leadIn = 0.7        // 演示：每轮先等一下再按
    static let afterPress = 4.5    // 演示：按完这一轮剩下的时间（合计 5.2 秒）
    static let userPause = 3.0     // 用户碰过后，演示停多久
}

private enum HoldPhase: Equatable {
    case idle, charging, draining, success

    var hint: String {
        switch self {
        case .idle, .draining: return "按住 2 秒提交"
        case .charging: return "中途松手就会取消"
        case .success: return "已提交审核 · 随时可以撤回"
        }
    }
    var chip: String {
        switch self {
        case .idle, .draining: return "待提交"
        case .charging: return "按住中"
        case .success: return "已提交"
        }
    }
    var tint: Color {
        switch self {
        case .idle, .draining: return HoldInk.sub
        case .charging: return HoldInk.fuchsia
        case .success: return HoldInk.green
        }
    }
    var ambient: Color {
        switch self {
        case .idle, .draining: return Color(red: 0.35, green: 0.38, blue: 0.47)
        case .charging: return HoldInk.fuchsia
        case .success: return HoldInk.mint
        }
    }
}

private enum HoldInk {
    static let sub = Color(red: 0.541, green: 0.541, blue: 0.588)      // #8A8A96
    static let faint = Color(red: 0.631, green: 0.631, blue: 0.671)    // #A1A1AB
    static let fuchsia = Color(red: 0.851, green: 0.275, blue: 0.937)  // #D946EF
    static let mint = Color(red: 0.204, green: 0.827, blue: 0.600)     // #34D399
    static let green = Color(red: 0.063, green: 0.725, blue: 0.506)    // #10B981
    static let sealInk = Color(red: 0.020, green: 0.231, blue: 0.149)  // #053B26
    // 灌进去的颜色：紫 → 品红 → 粉
    static let heat = LinearGradient(colors: [Color.accent, fuchsia, Color(red: 0.925, green: 0.282, blue: 0.600)],
                                     startPoint: .leading, endPoint: .trailing)
    static let sealed = LinearGradient(colors: [mint, green], startPoint: .top, endPoint: .bottom)
}

private struct HoldChip: View {
    let phase: HoldPhase
    var body: some View {
        HStack(spacing: 6) {
            Circle().fill(phase.tint).frame(width: 6, height: 6).shadow(color: phase.tint.opacity(0.8), radius: 4)
            Text(phase.chip).font(.system(size: 11.5, weight: .semibold)).foregroundStyle(phase.tint).contentTransition(.opacity)
        }
        .padding(.horizontal, 10).frame(height: 26)
        .background(Capsule().fill(phase.tint.opacity(0.10)))
        .overlay(Capsule().strokeBorder(phase.tint.opacity(0.24), lineWidth: 0.75))
        .animation(.easeInOut(duration: 0.28), value: phase)
    }
}

// MARK: - 按钮本体

private struct HoldPop { var sx: CGFloat = 1; var sy: CGFloat = 1 }

private struct HoldCapsule: View {
    let progress: CGFloat
    let time: CGFloat
    let phase: HoldPhase
    let width: CGFloat
    let height: CGFloat
    let successCount: Int

    private var sealed: Bool { phase == .success }
    private var charging: Bool { phase == .charging }
    private var charge: CGFloat { sealed ? 0 : progress }   // 驱动按压和抖动，成功后归零

    // 快满时的细微抖动
    private var tremor: CGSize {
        guard charging else { return .zero }
        let a = pow(charge, 1.6) * 1.25
        return CGSize(width: sin(time * 61) * a + sin(time * 37) * a * 0.4, height: cos(time * 53) * a * 0.55)
    }

    var body: some View {
        ZStack {
            // 灌进去的部分上方飘着一层暖光
            HStack(spacing: 0) {
                Capsule().fill(HoldInk.heat).frame(width: max(width * charge, 1), height: height * 0.7)
                Spacer(minLength: 0)
            }
            .frame(width: width, height: height)
            .blur(radius: 18).offset(y: -9).opacity(Double(charge) * 0.62)
            .allowsHitTesting(false)
            Capsule().fill(HoldInk.mint)
                .frame(width: width * 0.6, height: height * 0.7)
                .blur(radius: 22).offset(y: -4).opacity(sealed ? 0.42 : 0)
                .allowsHitTesting(false)
            body3d
                .frame(width: width * (sealed ? 0.76 : 1), height: height)   // 成功时缩到 76% 宽
                .scaleEffect(1 - 0.022 * charge)
                .scaleEffect(charging ? 0.968 : 1)
                .offset(tremor)
        }
        .frame(width: width, height: height)
        .animation(sealed ? .spring(response: 0.42, dampingFraction: 0.58) : .spring(response: 0.50, dampingFraction: 0.82), value: phase)
        // 成功瞬间：横向拉到 1.07、纵向压到 0.88，再弹回来
        .keyframeAnimator(initialValue: HoldPop(), trigger: successCount) { content, v in
            content.scaleEffect(x: v.sx, y: v.sy)
        } keyframes: { _ in
            KeyframeTrack(\.sx) {
                CubicKeyframe(1.07, duration: 0.11)
                SpringKeyframe(1.0, duration: 0.6, spring: Spring(response: 0.30, dampingRatio: 0.42))
            }
            KeyframeTrack(\.sy) {
                CubicKeyframe(0.88, duration: 0.11)
                SpringKeyframe(1.0, duration: 0.6, spring: Spring(response: 0.32, dampingRatio: 0.38))
            }
        }
    }

    private var body3d: some View {
        ZStack {
            LinearGradient(colors: [Color(red: 0.169, green: 0.169, blue: 0.208), Color.ink], startPoint: .top, endPoint: .bottom)
            ZStack {
                HoldInk.heat.opacity(0.42)   // 走在前面的一层浅色浪头
                    .mask(HoldLiquid(progress: progress, time: time * 0.8 + 1.7, amplitude: 7, lead: 9))
                HoldInk.heat
                    .overlay(LinearGradient(stops: [.init(color: .white.opacity(0.30), location: 0),
                                                    .init(color: .white.opacity(0.04), location: 0.48),
                                                    .init(color: .black.opacity(0.14), location: 1)],
                                            startPoint: .top, endPoint: .bottom))
                    .mask(HoldLiquid(progress: progress, time: time, amplitude: 5, lead: 0))
            }
            .opacity(sealed ? 0 : 1)
            .animation(nil, value: phase)
            HoldInk.sealed
                .overlay(LinearGradient(colors: [.white.opacity(0.28), .clear], startPoint: .top, endPoint: .center))
                .opacity(sealed ? 1 : 0)
                .animation(sealed ? .easeOut(duration: 0.12) : .easeInOut(duration: 0.4), value: phase)
            labels
        }
        .clipShape(Capsule())
        .overlay(Capsule().strokeBorder(LinearGradient(colors: [.white.opacity(sealed ? 0.45 : 0.16), .white.opacity(0.03)],
                                                      startPoint: .top, endPoint: .bottom), lineWidth: 0.9))
        .shadow(color: Color(red: 0.08, green: 0.04, blue: 0.16).opacity(0.28), radius: charging ? 4 : 10, x: 0, y: charging ? 2 : 6)
    }

    private var labels: some View {
        ZStack {
            HStack(spacing: 9) {
                Image(systemName: "hand.tap.fill").font(.system(size: 15, weight: .semibold))
                    .foregroundStyle(Color(red: 0.941, green: 0.671, blue: 0.988))   // #F0ABFC
                Text("按住提交审核").font(.system(size: 17, weight: .semibold)).foregroundStyle(.white)
            }
            .opacity(phase == .idle || phase == .draining ? 1 : 0)
            HStack(spacing: 0) {
                Text("继续按住").font(.system(size: 17, weight: .semibold))
                Spacer()
                Text("\(Int((progress * 100).rounded()))%").font(.system(size: 15, weight: .semibold, design: .monospaced)).opacity(0.9)
            }
            .foregroundStyle(.white)
            .shadow(color: .black.opacity(0.28), radius: 3, x: 0, y: 1)
            .padding(.horizontal, 26)
            .opacity(charging ? 1 : 0)
            HStack(spacing: 9) {
                HoldCheck().trim(from: 0, to: sealed ? 1 : 0)
                    .stroke(HoldInk.sealInk, style: StrokeStyle(lineWidth: 3, lineCap: .round, lineJoin: .round))
                    .frame(width: 20, height: 20)
                    .animation(sealed ? .easeOut(duration: 0.4).delay(0.16) : .easeIn(duration: 0.15), value: phase)
                Text("已提交").font(.system(size: 17, weight: .bold)).foregroundStyle(HoldInk.sealInk)
            }
            .opacity(sealed ? 1 : 0)
            .scaleEffect(sealed ? 1 : 0.86)
        }
        .animation(.easeInOut(duration: 0.18), value: phase)
    }
}

/// 液面：从左边灌到一条会动的波浪线；两头波浪变小，空和满的时候边缘是直的
private struct HoldLiquid: Shape {
    var progress: CGFloat, time: CGFloat, amplitude: CGFloat, lead: CGFloat

    func path(in r: CGRect) -> Path {
        var p = Path()
        guard progress > 0.002 else { return p }
        if progress >= 0.998 { p.addRect(r); return p }
        let envelope = min(1, progress * 7) * min(1, (1 - progress) * 9)
        let amp = amplitude * envelope, front = r.width * progress + lead * envelope
        p.move(to: CGPoint(x: r.minX, y: r.minY))
        for i in 0...26 {
            let f = CGFloat(i) / 26
            let x = front + sin(f * .pi * 2.3 + time * 5.2) * amp + sin(f * .pi * 4.6 - time * 3.4) * amp * 0.45 + sin(f * .pi) * amp * 0.9
            p.addLine(to: CGPoint(x: r.minX + x, y: r.minY + r.height * f))
        }
        p.addLine(to: CGPoint(x: r.minX, y: r.maxY))
        p.closeSubpath()
        return p
    }
}

private struct HoldCheck: Shape {
    func path(in r: CGRect) -> Path {
        var p = Path()
        p.addLines([(0.14, 0.54), (0.40, 0.79), (0.87, 0.24)].map { CGPoint(x: r.minX + r.width * $0.0, y: r.minY + r.height * $0.1) })
        return p
    }
}
