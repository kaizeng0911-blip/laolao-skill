import SwiftUI

// 需要 iOS 17 及以上
/// 灵动岛提示：顶部的小胶囊弹开成一条提示，图标一笔画出来、右边的小进度条走完再缩回去
/// 没人碰时两条提示轮流播放（每条 2.6 秒）；点一下展开或收起，按住会停住，往上一甩收起，拖动有橡皮筋
/// 下面的「手机屏幕」只是演示背景，接入时换成自己的页面即可
struct IslandToast: View {
    var autoplay = true

    @State private var noteIndex = 0
    @State private var expanded = false
    @State private var shown = false
    @State private var trim: CGFloat = 0
    @State private var progress: CGFloat = 0
    @State private var pulse = false
    @State private var tilt: CGFloat = 0
    @State private var drag: CGSize = .zero
    @State private var pressed = false
    @State private var touching = false
    @State private var hapticTick = 0
    @State private var loopTask: Task<Void, Never>?
    @State private var resumeTask: Task<Void, Never>?

    private var note: IslandNote { IslandNote.all[noteIndex] }

    var body: some View {
        GeometryReader { geo in
            let stageWidth = min(geo.size.width * 0.90, 430)
            ZStack {
                Circle()   // 舞台后面一团很淡的光，颜色跟着提示走
                    .fill(note.accent.opacity(expanded ? 0.16 : 0.06))
                    .frame(width: 380, height: 380)
                    .blur(radius: 90)
                    .offset(y: -120)
                    .animation(.easeInOut(duration: 0.6), value: expanded)
                    .animation(.easeInOut(duration: 0.4), value: noteIndex)
                    .allowsHitTesting(false)
                stage(width: stageWidth)
            }
            .frame(width: geo.size.width, height: geo.size.height)
        }
        .sensoryFeedback(.impact(weight: .light), trigger: hapticTick)
        .onAppear { if autoplay { startLoop() } }
        .onDisappear { loopTask?.cancel(); resumeTask?.cancel() }
    }

    private func stage(width: CGFloat) -> some View {
        let pillWidth = width - 28
        let shape = RoundedRectangle(cornerRadius: IslandSize.stageRadius, style: .continuous)
        return ZStack(alignment: .top) {
            LinearGradient(colors: [Color(red: 0.984, green: 0.984, blue: 0.992), Color(red: 0.945, green: 0.945, blue: 0.961)],
                           startPoint: .top, endPoint: .bottom)
            IslandBackdrop(dimmed: expanded)
                .padding(.top, 58).padding(.horizontal, 18)
            IslandStatusBar(hidden: expanded)
                .padding(.top, IslandSize.pillTop + 8).padding(.horizontal, 26)
            pill(expandedWidth: pillWidth)
                .padding(.top, IslandSize.pillTop)
        }
        .frame(width: width, height: IslandSize.stageHeight, alignment: .top)
        .clipShape(shape)
        .overlay(shape.strokeBorder(Color.ink.opacity(0.06), lineWidth: 1))
        .shadow(color: Color(red: 0.16, green: 0.08, blue: 0.35).opacity(0.18), radius: 24, x: 0, y: 14)
    }

    // 旋转绕胶囊中心，按压缩放绕顶边；触摸区域是胶囊所在的整条（宽 = 展开宽度，高 96）
    private func pill(expandedWidth: CGFloat) -> some View {
        IslandPill(note: note, expanded: expanded, shown: shown, trim: trim, progress: progress,
                   pulse: pulse, pressed: pressed, expandedWidth: expandedWidth)
            .rotationEffect(.degrees(Double(tilt) * -2.6))
            .offset(x: drag.width - tilt * 6, y: drag.height + (expanded ? IslandSize.drop : 0) - tilt * 3)
            .scaleEffect(pressed ? 0.955 : 1, anchor: .top)
            .frame(width: expandedWidth, height: 96, alignment: .top)
            .contentShape(Rectangle())
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { v in
                        if !touching { touchBegan() }
                        drag = CGSize(width: rubber(v.translation.width), height: rubber(v.translation.height))
                    }
                    .onEnded { v in touchEnded(v.translation) }
            )
    }

    private func rubber(_ v: CGFloat) -> CGFloat { v / (1 + abs(v) / 110) * 0.55 }

    // MARK: 手势

    private func touchBegan() {
        touching = true
        loopTask?.cancel(); resumeTask?.cancel()
        hapticTick += 1
        withAnimation(.spring(response: 0.30, dampingFraction: 0.70)) { pressed = true; tilt = 0 }
        if expanded {   // 按住时把提示停在展开状态
            withAnimation(.easeOut(duration: 0.25)) { progress = 1; trim = 1; shown = true }
        }
    }

    private func touchEnded(_ t: CGSize) {
        touching = false
        let isTap = hypot(t.width, t.height) < 8, flickedUp = t.height < -22
        withAnimation(.spring(response: 0.42, dampingFraction: 0.62)) { pressed = false; drag = .zero }
        if isTap {
            if expanded { collapse() } else { showNextByTap() }
        } else if expanded && flickedUp {
            collapse()
        }
        scheduleResume()
    }

    private func showNextByTap() {
        resetInstantly(to: (noteIndex + 1) % IslandNote.all.count)
        expand()
        Task { @MainActor in
            try? await Task.sleep(for: .seconds(0.2))
            if expanded { reveal() }
        }
    }

    private func scheduleResume() {
        guard autoplay else { return }
        resumeTask?.cancel()
        resumeTask = Task { @MainActor in
            do {
                try await Task.sleep(for: .seconds(3.0))
                if expanded { collapse(); try await Task.sleep(for: .seconds(0.7)) }
                startLoop()
            } catch {}
        }
    }

    // MARK: 自动循环：每条 2.6 秒，两条轮流

    private func startLoop() {
        loopTask?.cancel()
        loopTask = Task { @MainActor in
            do { while true { try await play(0); try await play(1) } } catch {}
        }
    }

    private func play(_ index: Int) async throws {
        resetInstantly(to: index)
        try await Task.sleep(for: .seconds(0.25)); expand()
        try await Task.sleep(for: .seconds(0.20)); reveal()
        try await Task.sleep(for: .seconds(1.50)); collapse()
        try await Task.sleep(for: .seconds(0.65))
    }

    private func resetInstantly(to index: Int) {
        var tx = Transaction(); tx.disablesAnimations = true
        withTransaction(tx) { trim = 0; progress = 0; pulse = false; shown = false }
        noteIndex = index
    }

    private func expand() {
        withAnimation(.spring(response: 0.50, dampingFraction: 0.66)) { expanded = true }
        withAnimation(.easeOut(duration: 0.12)) { tilt = 1 }   // 弹开时先往一边歪一下
    }

    private func reveal() {
        withAnimation(.spring(response: 0.55, dampingFraction: 0.46)) { tilt = 0 }   // 再晃回来
        shown = true
        withAnimation(.easeInOut(duration: 0.44).delay(0.10)) { trim = 1 }
        withAnimation(.linear(duration: 1.30).delay(0.08)) { progress = 1 }
        withAnimation(.easeOut(duration: 0.85).delay(0.25).repeatCount(2, autoreverses: false)) { pulse = true }
    }

    private func collapse() {
        shown = false
        withAnimation(.spring(response: 0.44, dampingFraction: 0.78).delay(0.05)) { expanded = false; tilt = 0 }
    }
}

private enum IslandSize {
    static let stageHeight: CGFloat = 352
    static let stageRadius: CGFloat = 36
    static let pillTop: CGFloat = 12
    static let collapsed = CGSize(width: 104, height: 30)
    static let expandedHeight: CGFloat = 66
    static let drop: CGFloat = 6
    static let barWidth: CGFloat = 40
}

private struct IslandNote {
    let title: String, detail: String, stamp: String
    let accent: Color
    let done: Bool   // true 画对勾，false 画时钟

    static let all = [
        IslandNote(title: "已复制到剪贴板", detail: "粘贴给你的 AI 就能用", stamp: "刚刚",
                   accent: Color(red: 0.204, green: 0.827, blue: 0.600), done: true),    // #34D399
        IslandNote(title: "AI 正在写代码", detail: "大约还要 30 秒", stamp: "进行中",
                   accent: Color(red: 0.655, green: 0.545, blue: 0.980), done: false)    // #A78BFA
    ]
}

// MARK: - 胶囊本身

private struct IslandPill: View {
    let note: IslandNote
    let expanded: Bool, shown: Bool
    let trim: CGFloat, progress: CGFloat
    let pulse: Bool, pressed: Bool
    let expandedWidth: CGFloat

    private var shape: RoundedRectangle {
        RoundedRectangle(cornerRadius: expanded ? 25 : 15, style: .continuous)
    }

    var body: some View {
        ZStack {
            shape.fill(Color.black)
            LinearGradient(colors: [note.accent.opacity(0.16), .clear], startPoint: .leading, endPoint: UnitPoint(x: 0.55, y: 0.5))
                .opacity(shown ? 1 : 0)
                .animation(.easeInOut(duration: 0.35), value: shown)
            restingHints
            banner
        }
        .frame(width: expanded ? expandedWidth : IslandSize.collapsed.width,
               height: expanded ? IslandSize.expandedHeight : IslandSize.collapsed.height)
        .clipShape(shape)
        .overlay(shape.strokeBorder(LinearGradient(colors: [.white.opacity(0.20), .white.opacity(0.04)], startPoint: .top, endPoint: .bottom), lineWidth: 1))
        .shadow(color: note.accent.opacity(expanded ? (pressed ? 0.42 : 0.24) : 0), radius: 22, x: 0, y: 10)
        .shadow(color: Color(red: 0.08, green: 0.06, blue: 0.16).opacity(expanded ? 0.30 : 0.18), radius: expanded ? 18 : 6, x: 0, y: expanded ? 12 : 3)
    }

    // 收起时：左边一个很暗的「摄像头」圆点，右边一个带光的状态点
    private var restingHints: some View {
        HStack {
            Circle().fill(.white.opacity(0.07)).frame(width: 9, height: 9)
            Spacer(minLength: 0)
            Circle().fill(note.accent).frame(width: 5, height: 5)
                .shadow(color: note.accent.opacity(0.9), radius: 4)
                .animation(.easeInOut(duration: 0.3), value: note.title)
        }
        .padding(.horizontal, 12)
        .frame(width: IslandSize.collapsed.width, height: IslandSize.collapsed.height)
        .opacity(expanded ? 0 : 1)
        .scaleEffect(expanded ? 0.7 : 1)
    }

    private var banner: some View {
        HStack(spacing: 12) {
            IslandGlyph(note: note, trim: trim, pulse: pulse)
                .modifier(SlideIn(shown: shown, delay: 0.00, dx: -16, dy: -10))
            VStack(alignment: .leading, spacing: 3) {
                Text(note.title)
                    .font(.system(size: 15.5, weight: .semibold, design: .rounded))
                    .foregroundStyle(.white.opacity(0.96)).lineLimit(1)
                    .modifier(SlideIn(shown: shown, delay: 0.04, dx: -14, dy: -9))
                Text(note.detail)
                    .font(.system(size: 12.5, weight: .medium, design: .rounded)).monospacedDigit()
                    .foregroundStyle(.white.opacity(0.56)).lineLimit(1).minimumScaleFactor(0.8)
                    .modifier(SlideIn(shown: shown, delay: 0.09, dx: -14, dy: -9))
            }
            Spacer(minLength: 4)
            VStack(alignment: .trailing, spacing: 7) {   // 右侧：时间戳 + 停留进度条
                Text(note.stamp)
                    .font(.system(size: 10.5, weight: .semibold, design: .rounded))
                    .foregroundStyle(note.accent.opacity(0.9)).lineLimit(1).fixedSize()
                ZStack(alignment: .leading) {
                    Capsule().fill(.white.opacity(0.10)).frame(width: IslandSize.barWidth, height: 4)
                    Capsule()
                        .fill(LinearGradient(colors: [note.accent.opacity(0.55), note.accent], startPoint: .leading, endPoint: .trailing))
                        .frame(width: max(4, IslandSize.barWidth * progress), height: 4)
                        .shadow(color: note.accent.opacity(0.85), radius: 5)
                }
            }
            .modifier(SlideIn(shown: shown, delay: 0.10, dx: -8, dy: -6))
        }
        .padding(.leading, 15).padding(.trailing, 18)
        .frame(width: expandedWidth, height: IslandSize.expandedHeight)
    }
}

/// 内容从左上斜着滑进来：出现用弹簧（各自错开一点），消失用 0.13 秒 easeIn
private struct SlideIn: ViewModifier {
    let shown: Bool, delay: Double, dx: CGFloat, dy: CGFloat

    func body(content: Content) -> some View {
        content
            .opacity(shown ? 1 : 0)
            .blur(radius: shown ? 0 : 6)
            .offset(x: shown ? 0 : dx, y: shown ? 0 : dy)
            .scaleEffect(shown ? 1 : 0.9)
            .animation(shown ? .spring(response: 0.46, dampingFraction: 0.72).delay(delay) : .easeIn(duration: 0.13), value: shown)
    }
}

private struct IslandGlyph: View {
    let note: IslandNote, trim: CGFloat, pulse: Bool

    var body: some View {
        ZStack {
            Circle().stroke(note.accent, lineWidth: 1.5)   // 往外扩散两次的脉冲圈
                .scaleEffect(pulse ? 1.7 : 1).opacity(pulse ? 0 : 0.6)
            Circle().fill(note.accent.opacity(0.14))
            Circle().strokeBorder(note.accent.opacity(0.18), lineWidth: 2)
            Circle().inset(by: 1).trim(from: 0, to: trim)   // 一圈描出来的进度环
                .stroke(note.accent, style: StrokeStyle(lineWidth: 2, lineCap: .round))
                .rotationEffect(.degrees(-90))
                .shadow(color: note.accent.opacity(0.7), radius: 4)
            IslandMark(done: note.done).trim(from: 0, to: trim)
                .stroke(note.accent, style: StrokeStyle(lineWidth: 2.4, lineCap: .round, lineJoin: .round))
        }
        .frame(width: 36, height: 36)
    }
}

private struct IslandMark: Shape {
    let done: Bool
    func path(in r: CGRect) -> Path {
        var p = Path()
        let pts: [(CGFloat, CGFloat)] = done ? [(0.31, 0.52), (0.45, 0.65), (0.70, 0.37)]    // 对勾
                                             : [(0.50, 0.29), (0.50, 0.52), (0.66, 0.62)]    // 时钟指针
        p.addLines(pts.map { CGPoint(x: r.minX + r.width * $0.0, y: r.minY + r.height * $0.1) })
        return p
    }
}

// MARK: - 演示背景：状态栏 + 一个模糊的首页

private struct IslandStatusBar: View {
    let hidden: Bool
    var body: some View {
        HStack {
            Text("9:41").font(.system(size: 13, weight: .semibold, design: .rounded)).monospacedDigit()
                .foregroundStyle(Color.ink.opacity(0.55))
            Spacer()
            HStack(alignment: .bottom, spacing: 2.5) {
                ForEach(0..<4, id: \.self) { i in
                    RoundedRectangle(cornerRadius: 1).fill(Color.ink.opacity(i < 3 ? 0.5 : 0.18))
                        .frame(width: 3, height: 4 + CGFloat(i) * 2.4)
                }
            }
        }
        .frame(height: 14)
        .opacity(hidden ? 0 : 1)
        .animation(.easeInOut(duration: 0.22), value: hidden)
        .allowsHitTesting(false)
    }
}

private struct IslandBackdrop: View {
    let dimmed: Bool
    private let green = Color(red: 0.204, green: 0.827, blue: 0.600)
    private let violet = Color.accent

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(alignment: .bottom) {
                VStack(alignment: .leading, spacing: 8) {
                    bone(84, 7)
                    Text("3:20:15").font(.system(size: 27, weight: .semibold, design: .rounded)).monospacedDigit()
                        .foregroundStyle(Color.ink.opacity(0.62))
                }
                Spacer()
                Capsule().fill(green.opacity(0.16)).frame(width: 58, height: 22)
                    .overlay(Capsule().fill(green.opacity(0.6)).frame(width: 30, height: 5))
            }
            .frame(height: 52)
            HStack(spacing: 12) {
                card(green, [0.80, 0.62, 0.70, 0.44, 0.52, 0.28, 0.34, 0.10])
                card(violet, [0.40, 0.55, 0.30, 0.48, 0.66, 0.50, 0.62, 0.42])
            }
            row(violet, 132, done: false)
            row(green, 104, done: true)
        }
        .blur(radius: dimmed ? 3.2 : 1.4)
        .opacity(dimmed ? 0.55 : 0.9)
        .scaleEffect(dimmed ? 0.975 : 1, anchor: .bottom)
        .offset(y: dimmed ? 5 : 0)
        .mask(LinearGradient(stops: [.init(color: .black, location: 0), .init(color: .black, location: 0.62),
                                     .init(color: .black.opacity(0.15), location: 1)], startPoint: .top, endPoint: .bottom))
        .animation(.spring(response: 0.55, dampingFraction: 0.80), value: dimmed)
        .allowsHitTesting(false)
    }

    private func bone(_ w: CGFloat, _ h: CGFloat, _ a: Double = 0.07) -> some View {
        Capsule().fill(Color.ink.opacity(a)).frame(width: w, height: h)
    }

    private func card(_ c: Color, _ ys: [CGFloat]) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack(spacing: 8) {
                RoundedRectangle(cornerRadius: 7, style: .continuous).fill(c.opacity(0.22)).frame(width: 22, height: 22)
                bone(52, 7)
                Spacer(minLength: 0)
            }
            bone(78, 9, 0.10)
            IslandSparkline(values: ys)
                .stroke(c.opacity(0.75), style: StrokeStyle(lineWidth: 1.6, lineCap: .round, lineJoin: .round))
                .frame(height: 24)
        }
        .padding(12)
        .frame(maxWidth: .infinity).frame(height: 96)
        .background(RoundedRectangle(cornerRadius: 20, style: .continuous).fill(.white))
        .overlay(RoundedRectangle(cornerRadius: 20, style: .continuous).strokeBorder(Color.ink.opacity(0.06), lineWidth: 1))
    }

    private func row(_ c: Color, _ w: CGFloat, done: Bool) -> some View {
        HStack(spacing: 12) {
            Circle().strokeBorder(c.opacity(0.6), lineWidth: 1.6)
                .background(Circle().fill(c.opacity(done ? 0.3 : 0)))
                .frame(width: 18, height: 18)
            VStack(alignment: .leading, spacing: 7) { bone(w, 8, 0.10); bone(w * 0.6, 6) }
            Spacer(minLength: 0)
            Capsule().fill(c.opacity(0.28)).frame(width: 36, height: 8)
        }
        .padding(.horizontal, 14).frame(height: 46)
        .background(RoundedRectangle(cornerRadius: 16, style: .continuous).fill(.white))
        .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).strokeBorder(Color.ink.opacity(0.06), lineWidth: 1))
    }
}

private struct IslandSparkline: Shape {
    let values: [CGFloat]   // 0 在上、1 在下
    func path(in r: CGRect) -> Path {
        var p = Path()
        let step = r.width / CGFloat(max(1, values.count - 1))
        p.addLines(values.enumerated().map { CGPoint(x: r.minX + step * CGFloat($0.offset), y: r.minY + r.height * $0.element) })
        return p
    }
}
