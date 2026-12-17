import SwiftUI

// 需要 iOS 17 及以上
/// 长按快捷操作（背单词 app 例子）：长按一个单词，它从卡片上浮起来，其他行变虚，上方弹出一排黑色胶囊按钮（依次弹出）
/// 按钮：已掌握、发音、收藏 | 删除。点空白处收起。没人碰时每 5.5 秒演示一轮，用户碰过后停 6 秒再演示
struct WordQuickActions: View {
    var autoplay = true

    @State private var active: Int? = nil
    @State private var pressed: Int? = nil
    @State private var starred: Set<Int> = []
    @State private var known: Set<Int> = []
    @State private var removed: Set<Int> = []
    @State private var hot: Int? = nil
    @State private var host = 1   // 胶囊挂在哪一行（收起时保持在原位退场）
    @State private var tip = CGPoint(x: 304, y: 262)   // 演示时的「手指」
    @State private var tipOn = false
    @State private var tipDown = false
    @State private var openCount = 0
    @State private var toggleCount = 0
    @State private var autoTask: Task<Void, Never>? = nil
    @State private var resumeTask: Task<Void, Never>? = nil

    var body: some View {
        GeometryReader { geo in
            let raw = min(geo.size.width, geo.size.height) * 0.875 / QA.card
            let k = abs(raw - 1) < 0.03 ? 1 : raw   // 差不多 1 倍时就不缩放，保证清晰
            ZStack {
                Color.clear.contentShape(Rectangle()).onTapGesture { userTouched(); close() }
                card.scaleEffect(k)
            }
            .frame(width: geo.size.width, height: geo.size.height)
        }
        .sensoryFeedback(.impact(weight: .medium), trigger: openCount)
        .sensoryFeedback(.selection, trigger: toggleCount)
        .onAppear { if autoplay { startAuto(after: 1.5) } }
        .onDisappear { autoTask?.cancel(); resumeTask?.cancel() }
    }

    private var card: some View {
        let open = active != nil
        let paper = RoundedRectangle(cornerRadius: 40, style: .continuous)
        return ZStack(alignment: .topLeading) {
            paper
                .fill(LinearGradient(colors: [Color(red: 0.984, green: 0.980, blue: 1.0), Color(red: 0.945, green: 0.925, blue: 1.0)],
                                     startPoint: .top, endPoint: .bottom))
                .overlay(paper.strokeBorder(.black.opacity(0.07), lineWidth: 0.5))
                .overlay(RoundedRectangle(cornerRadius: 39.5, style: .continuous).strokeBorder(.white.opacity(0.7), lineWidth: 0.5).padding(0.5))
                .shadow(color: Color(red: 0.24, green: 0.12, blue: 0.47).opacity(0.10), radius: 28, x: 0, y: 18)
                .shadow(color: Color(red: 0.24, green: 0.12, blue: 0.47).opacity(0.06), radius: 2, x: 0, y: 1)
                .contentShape(Rectangle())
                .onTapGesture { userTouched(); close() }

            Text("生词本")
                .font(.system(size: 33, weight: .semibold)).tracking(-0.6)
                .foregroundStyle(Color.ink)
                .frame(height: 40)
                .offset(x: 28, y: 24)
                .modifier(QARecede(on: open))

            VStack(spacing: QA.rowGap) {
                ForEach(QAWord.all.indices, id: \.self) { i in row(i).zIndex(active == i ? 2 : 0) }
            }
            .frame(width: QA.card - QA.rowInset * 2)
            .offset(x: QA.rowInset, y: QA.rowTop)

            HStack {
                Text("\(QAWord.all.count) 个单词").font(.system(size: 15)).tracking(-0.2).foregroundStyle(Color.ink.opacity(0.46))
                Spacer()
                Circle().fill(.white)
                    .overlay(Circle().strokeBorder(.black.opacity(0.06), lineWidth: 0.5))
                    .shadow(color: Color(red: 0.24, green: 0.12, blue: 0.47).opacity(0.14), radius: 8, x: 0, y: 4)
                    .frame(width: 42, height: 42)
                    .overlay(Image(systemName: "plus").font(.system(size: 17, weight: .medium)).foregroundStyle(Color.ink))
            }
            .frame(width: QA.card - 28 - 24, height: 42)
            .offset(x: 28, y: 284)
            .modifier(QARecede(on: open))

            capsule.position(x: QA.card / 2, y: QA.pillMidY(host))

            Circle()   // 演示时的「手指」
                .fill(.white.opacity(0.6))
                .overlay(Circle().strokeBorder(Color.ink.opacity(0.32), lineWidth: 1.5))
                .shadow(color: .black.opacity(0.18), radius: 4, x: 0, y: 3)
                .frame(width: 34, height: 34)
                .scaleEffect(tipDown ? 0.88 : 1)
                .opacity(tipOn ? 1 : 0)
                .offset(x: tip.x - 17, y: tip.y - 17)
                .allowsHitTesting(false)
        }
        .frame(width: QA.card, height: QA.card)
    }

    // MARK: 单词行

    private func row(_ i: Int) -> some View {
        let w = QAWord.all[i]
        let lifted = active == i, down = pressed == i && !lifted, dimmed = active != nil && !lifted
        let shape = RoundedRectangle(cornerRadius: 19, style: .continuous)
        return HStack(spacing: 10) {
            VStack(alignment: .leading, spacing: 2) {
                Text(w.word).font(.system(size: 18, weight: .medium)).tracking(-0.4).foregroundStyle(Color.ink)
                Text("\(w.when) · \(w.meaning)").font(.system(size: 14.5)).tracking(-0.15).foregroundStyle(Color.ink.opacity(0.48)).lineLimit(1)
            }
            Spacer(minLength: 0)
            HStack(spacing: 7) {
                if known.contains(i) {
                    Image(systemName: "checkmark.circle.fill").font(.system(size: 14, weight: .semibold))
                        .foregroundStyle(Color(red: 0.063, green: 0.725, blue: 0.506))
                        .transition(.scale(scale: 0.3).combined(with: .opacity))
                }
                if starred.contains(i) {
                    Image(systemName: "star.fill").font(.system(size: 13, weight: .semibold))
                        .foregroundStyle(Color(red: 0.949, green: 0.569, blue: 0.0))
                        .transition(.scale(scale: 0.3).combined(with: .opacity))
                }
            }
        }
        .padding(.horizontal, 16)
        .frame(height: QA.rowH)
        .background(
            ZStack {
                shape.fill(Color.ink.opacity(down ? 0.055 : 0))
                shape.fill(.white)
                    .overlay(shape.strokeBorder(.black.opacity(0.06), lineWidth: 0.5))
                    .shadow(color: Color(red: 0.16, green: 0.08, blue: 0.35).opacity(lifted ? 0.16 : 0), radius: 22, x: 0, y: 14)
                    .shadow(color: Color(red: 0.16, green: 0.08, blue: 0.35).opacity(lifted ? 0.08 : 0), radius: 2, x: 0, y: 1)
                    .opacity(lifted ? 1 : 0)
            }
        )
        .scaleEffect(lifted ? 1.035 : (down ? 0.975 : 1))
        .blur(radius: dimmed ? 2.5 : 0)
        .opacity(removed.contains(i) ? 0 : (dimmed ? 0.34 : 1))
        .contentShape(shape)
        // 按住 0.32 秒打开；手指移动超过 24 取消
        .onLongPressGesture(minimumDuration: 0.32, maximumDistance: 24) {
            userTouched(); open(i)
        } onPressingChanged: { p in
            if p { userTouched() }
            guard active == nil else { return }
            withAnimation(QAMotion.tap) { pressed = p ? i : nil }
        }
        .allowsHitTesting(active == nil)
    }

    // MARK: 胶囊

    private var capsule: some View {
        let open = active != nil
        return HStack(spacing: 4) {
            capsuleButton(0, symbol: known.contains(host) ? "checkmark.circle.fill" : "checkmark.circle", open: open)
            capsuleButton(1, symbol: "speaker.wave.2", open: open)
            capsuleButton(2, symbol: starred.contains(host) ? "star.fill" : "star", open: open)
            Rectangle().fill(.white.opacity(0.16)).frame(width: 0.5, height: 18)
                .opacity(open ? 1 : 0)
                .animation(open ? .easeOut(duration: 0.2).delay(0.2) : .easeOut(duration: 0.1), value: open)
            capsuleButton(3, symbol: "trash", open: open)
        }
        .padding(4)
        .background(
            Capsule(style: .continuous).fill(Color(red: 0.071, green: 0.075, blue: 0.090))
                .overlay(Capsule(style: .continuous).strokeBorder(.white.opacity(0.13), lineWidth: 0.5))
                .shadow(color: .black.opacity(0.26), radius: 18, x: 0, y: 10)
                .shadow(color: .black.opacity(0.16), radius: 2, x: 0, y: 1)
        )
        .scaleEffect(open ? 1 : 0.7, anchor: .bottom)
        .offset(y: open ? 0 : 8)
        .opacity(open ? 1 : 0)
        .animation(open ? QAMotion.pop : .easeOut(duration: 0.13), value: open)
        .allowsHitTesting(open)
    }

    private func capsuleButton(_ a: Int, symbol: String, open: Bool) -> some View {
        let starOn = a == 2 && starred.contains(host)
        let amber = Color(red: 1.0, green: 0.690, blue: 0.122)
        return Button {
            userTouched(); perform(a)
        } label: {
            Image(systemName: symbol)
                .font(.system(size: 18, weight: .medium))
                .foregroundStyle(starOn ? amber : .white.opacity(0.94))
                .contentTransition(.symbolEffect(.replace.downUp))
                .shadow(color: amber.opacity(starOn ? 0.55 : 0), radius: 7)
                .frame(width: QA.btn, height: QA.btn)
        }
        .buttonStyle(QAButtonStyle(hot: hot == a))
        .scaleEffect(open ? 1 : 0.3)
        .opacity(open ? 1 : 0)
        .animation(open ? QAMotion.pop.delay(0.07 + Double(a) * 0.05) : .easeOut(duration: 0.10), value: open)   // 四个按钮依次弹出
    }

    // MARK: 动作

    private func open(_ i: Int) {
        host = i
        withAnimation(QAMotion.lift) { pressed = nil; active = i }
        openCount += 1
    }

    private func close() {
        guard active != nil else { return }
        withAnimation(QAMotion.settle) { active = nil; hot = nil }
    }

    private func perform(_ a: Int) {
        guard let i = active else { return }
        switch a {
        case 0: withAnimation(QAMotion.pop) { flip(&known, i) }; toggleCount += 1; closeSoon(0.5)     // 已掌握
        case 2: withAnimation(QAMotion.pop) { flip(&starred, i) }; toggleCount += 1; closeSoon(0.6)   // 收藏
        case 1: closeSoon(0.12)   // 发音：在这里播放读音
        default:                  // 删除（演示：1.6 秒后放回来）
            close()
            withAnimation(.easeOut(duration: 0.22).delay(0.1)) { _ = removed.insert(i) }
            Task { @MainActor in
                try? await Task.sleep(for: .seconds(1.6))
                withAnimation(QAMotion.settle) { _ = removed.remove(i) }
            }
        }
    }

    private func flip(_ set: inout Set<Int>, _ i: Int) { if set.contains(i) { set.remove(i) } else { set.insert(i) } }

    private func closeSoon(_ s: Double) {
        Task { @MainActor in try? await Task.sleep(for: .seconds(s)); close() }
    }

    // MARK: 演示

    private func userTouched() {
        guard autoTask != nil || resumeTask != nil else { return }
        autoTask?.cancel(); autoTask = nil
        withAnimation(.easeOut(duration: 0.15)) { tipOn = false; tipDown = false; hot = nil }
        resumeTask?.cancel()
        resumeTask = Task { @MainActor in
            try? await Task.sleep(for: .seconds(6))
            guard !Task.isCancelled else { return }
            withAnimation(QAMotion.settle) { active = nil; pressed = nil; starred = []; known = [] }
            startAuto(after: 0.9)
        }
    }

    private func startAuto(after delay: Double) {
        autoTask?.cancel()
        autoTask = Task { @MainActor in
            do {
                try await Task.sleep(for: .seconds(delay))
                while true {
                    let t0 = ContinuousClock.now
                    try await playOnce(from: t0)
                    try await Task.sleep(until: t0 + .seconds(5.5), clock: .continuous)
                }
            } catch {}
        }
    }

    @MainActor
    private func playOnce(from t0: ContinuousClock.Instant) async throws {
        func at(_ s: Double) async throws { try await Task.sleep(until: t0 + .seconds(s), clock: .continuous) }
        tip = CGPoint(x: 304, y: 262)
        withAnimation(.easeOut(duration: 0.2)) { tipOn = true }
        withAnimation(QAMotion.glide) { tip = CGPoint(x: 290, y: QA.rowMidY(1) + 3) }   // 滑到第 2 行
        try await at(0.55); withAnimation(QAMotion.tap) { tipDown = true; pressed = 1 }    // 按住
        try await at(0.95); open(1)                                                       // 浮起 + 弹出胶囊
        try await at(1.25); withAnimation(QAMotion.tap) { tipDown = false }
        try await at(1.50); withAnimation(QAMotion.glide) { tip = CGPoint(x: QA.btnMidX(2) + 5, y: QA.pillMidY(1) + 9) }   // 去点「收藏」
        try await at(2.00); withAnimation(QAMotion.tap) { tipDown = true; hot = 2 }
        try await at(2.12); withAnimation(QAMotion.pop) { _ = starred.insert(1) }
        try await at(2.26); withAnimation(QAMotion.tap) { tipDown = false }; withAnimation(.easeOut(duration: 0.25)) { hot = nil }
        try await at(2.50); withAnimation(QAMotion.glide) { tip = CGPoint(x: 268, y: 226) }; withAnimation(.easeOut(duration: 0.28).delay(0.12)) { tipOn = false }
        try await at(2.85); close()
        try await at(3.65); withAnimation(.easeInOut(duration: 0.3)) { _ = starred.remove(1) }   // 悄悄复原，下一轮无缝接上
    }
}

private struct QAWord {
    let word: String, when: String, meaning: String
    static let all = [
        QAWord(word: "serendipity", when: "今天", meaning: "意外发现的美好"),
        QAWord(word: "resilient", when: "周四", meaning: "能很快恢复的"),
        QAWord(word: "meticulous", when: "周一", meaning: "一丝不苟的")
    ]
}

/// 弹簧沿用参考实现
private enum QAMotion {
    static let lift = Animation.spring(response: 0.40, dampingFraction: 0.82)
    static let pop = Animation.spring(response: 0.36, dampingFraction: 0.80)
    static let settle = Animation.spring(response: 0.42, dampingFraction: 0.86)
    static let glide = Animation.spring(response: 0.52, dampingFraction: 0.90)
    static let tap = Animation.spring(response: 0.24, dampingFraction: 0.80)
}

/// 布局按 350 × 350 的卡片设计
private enum QA {
    static let card: CGFloat = 350, rowInset: CGFloat = 12, rowTop: CGFloat = 78, rowH: CGFloat = 60, rowGap: CGFloat = 4
    static let pillH: CGFloat = 52, pillGap: CGFloat = 10, btn: CGFloat = 44
    static func rowMidY(_ i: Int) -> CGFloat { rowTop + CGFloat(i) * (rowH + rowGap) + rowH / 2 }
    static func pillMidY(_ i: Int) -> CGFloat { rowTop + CGFloat(i) * (rowH + rowGap) - pillGap - pillH / 2 }
    static func btnMidX(_ a: Int) -> CGFloat {
        let width: CGFloat = 8 + 4 * btn + 4 * 4 + 0.5
        return card / 2 - width / 2 + 4 + btn / 2 + CGFloat(a) * (btn + 4) + (a == 3 ? 4.5 : 0)
    }
}

/// 打开时：标题和底栏变虚
private struct QARecede: ViewModifier {
    let on: Bool
    func body(content: Content) -> some View { content.blur(radius: on ? 2.5 : 0).opacity(on ? 0.34 : 1) }
}

private struct QAButtonStyle: ButtonStyle {
    let hot: Bool
    func makeBody(configuration: Configuration) -> some View {
        let on = hot || configuration.isPressed
        configuration.label
            .background(Circle().fill(.white.opacity(on ? 0.16 : 0)).frame(width: QA.btn, height: QA.btn))
            .scaleEffect(on ? 0.92 : 1)
            .contentShape(Circle())
            .animation(QAMotion.tap, value: on)
    }
}
