import SwiftUI

// 需要 iOS 17 及以上
/// 弹性数量步进器（演出购票例子）：按 − / + 时整个胶囊往手指那一侧歪一下、拉长一点；
/// 数量往变化方向滚动，小计像里程表一样从个位开始依次滚。没人碰时 5.5 秒演示一轮，用户碰过停 3 秒
struct TicketStepper: View {
    var autoplay = true

    @State private var qty = 2
    @State private var dir: CGFloat = 1
    @State private var pressed: Int? = nil   // -1 减号，1 加号
    @State private var tilt: CGFloat = 0
    @State private var lastTouch = Date.distantPast
    @State private var stepCount = 0

    private let unit = 68
    private let range = 1...8

    var body: some View {
        GeometryReader { geo in
            card
                .scaleEffect(min(geo.size.width, geo.size.height) / 393)   // 卡片按 346 设计，按容器短边缩放
                .frame(width: geo.size.width, height: geo.size.height)
        }
        .task { if autoplay { await demo() } }
        .sensoryFeedback(.impact(weight: .light), trigger: stepCount)
    }

    private var card: some View {
        let shape = RoundedRectangle(cornerRadius: 36, style: .continuous)
        return VStack(alignment: .leading, spacing: 0) {
            HStack(alignment: .top) {
                dateTile
                Spacer()
                Text("电子票")
                    .font(.system(size: 12.5, weight: .medium)).foregroundStyle(StepInk.soft)
                    .padding(.horizontal, 11).frame(height: 26)
                    .background(Capsule().fill(.white.opacity(0.7)))
                    .overlay(Capsule().strokeBorder(StepInk.ink.opacity(0.09), lineWidth: 0.5))
            }
            Spacer(minLength: 0)
            Text("晚场演出").font(.system(size: 31, weight: .semibold)).tracking(-0.6).foregroundStyle(StepInk.ink)
            Text("6月14日 · 19:30 · B 厅").font(.system(size: 15.5)).tracking(-0.1).foregroundStyle(StepInk.soft).padding(.top, 5)
            Rectangle().fill(StepInk.ink.opacity(0.07)).frame(height: 1).padding(.top, 22)
            HStack {
                Text("普通票").font(.system(size: 15, weight: .medium)).tracking(-0.1).foregroundStyle(StepInk.ink)
                Spacer()
                Text("¥\(unit) / 张").font(.system(size: 15)).monospacedDigit().foregroundStyle(StepInk.soft)
            }
            .padding(.top, 18)
            HStack(alignment: .bottom, spacing: 0) {
                stepper
                Spacer(minLength: 0)
                subtotal
            }
            .padding(.top, 20)
        }
        .padding(26)
        .frame(width: 346, height: 346)
        .background(
            ZStack {
                shape.fill(.white)
                // 日期块那边透过来的一点淡紫
                RadialGradient(colors: [StepInk.lilac.opacity(0.95), StepInk.lilac.opacity(0.45), StepInk.lilac.opacity(0)],
                               center: UnitPoint(x: 0.10, y: 0.06), startRadius: 0, endRadius: 250)
                    .clipShape(shape)
            }
        )
        .overlay(shape.strokeBorder(StepInk.ink.opacity(0.07), lineWidth: 0.5))
        .shadow(color: .black.opacity(0.035), radius: 1.5, x: 0, y: 1)
        .shadow(color: StepInk.violetDeep.opacity(0.08), radius: 30, x: 0, y: 18)
    }

    private var dateTile: some View {
        let shape = RoundedRectangle(cornerRadius: 17, style: .continuous)
        return VStack(spacing: -1) {
            Text("周六").font(.system(size: 10.5, weight: .semibold)).tracking(0.8).foregroundStyle(StepInk.ink.opacity(0.46))
            Text("14").font(.system(size: 25, weight: .semibold)).tracking(-0.6).foregroundStyle(StepInk.ink)
        }
        .frame(width: 60, height: 60)
        .background(shape.fill(LinearGradient(colors: [.white, Color(red: 0.965, green: 0.949, blue: 1.0)], startPoint: .top, endPoint: .bottom)))
        .overlay(shape.strokeBorder(StepInk.ink.opacity(0.07), lineWidth: 0.5))
        .shadow(color: StepInk.violetSoft.opacity(0.42), radius: 12, x: 0, y: 7)
    }

    // MARK: 步进器

    private var stepper: some View {
        let a = abs(tilt)
        return HStack(spacing: 0) {
            stepButton(-1)
            StepRollSlot(char: Character(String(qty)), dir: dir, dist: 19, font: .system(size: 23, weight: .semibold), color: .white)
                .frame(width: 50, height: 44)
            stepButton(1)
        }
        .padding(7)
        .background(
            ZStack {
                Capsule().fill(LinearGradient(colors: [StepInk.violet, StepInk.purple, StepInk.fuchsia], startPoint: .topLeading, endPoint: .bottomTrailing))
                Capsule().fill(LinearGradient(colors: [.white.opacity(0.12), .clear], startPoint: .top, endPoint: .center))
            }
        )
        .overlay(Capsule().strokeBorder(.white.opacity(0.14), lineWidth: 0.5))
        .compositingGroup()
        .shadow(color: StepInk.violetDeep.opacity(0.10), radius: 2, x: 0, y: 1)
        .shadow(color: StepInk.violetDeep.opacity(0.28), radius: 14, x: tilt * 2.5, y: 9)
        // 歪向按的那一侧：以那一侧为轴横向拉长 2.2%、纵向压 1.2%，绕竖轴转 13°、平面转 3.2°
        .scaleEffect(x: 1 + 0.022 * a, y: 1 - 0.012 * a, anchor: tilt >= 0 ? .leading : .trailing)
        .rotation3DEffect(.degrees(Double(tilt) * 13), axis: (x: 0, y: 1, z: 0), anchor: .center, perspective: 0.55)
        .rotationEffect(.degrees(Double(tilt) * 3.2))
        .offset(x: tilt * 2.5, y: a * 1.2)
    }

    private func stepButton(_ side: Int) -> some View {
        let on = pressed == side
        let atLimit = side > 0 ? qty >= range.upperBound : qty <= range.lowerBound
        return ZStack {
            Circle().fill(.white.opacity(on ? 0.28 : 0.12))
            Circle().strokeBorder(.white.opacity(0.14), lineWidth: 0.5)
            Image(systemName: side > 0 ? "plus" : "minus")
                .font(.system(size: 15, weight: .semibold))
                .foregroundStyle(.white.opacity(atLimit ? 0.32 : 0.96))   // 到上限 / 下限时符号变淡
        }
        .frame(width: 44, height: 44)
        .scaleEffect(on ? 0.90 : 1)
        .contentShape(Circle().inset(by: -8))   // 点击范围比圆圈大 8
        .gesture(
            DragGesture(minimumDistance: 0)
                .onChanged { _ in lastTouch = Date(); if pressed != side { press(side) } }
                .onEnded { _ in lastTouch = Date(); if commit(side) { stepCount += 1 }; release() }
        )
    }

    // MARK: 小计

    private var subtotal: some View {
        let digits = Array(String(qty * unit))
        let big = Font.system(size: 33, weight: .semibold)
        return VStack(alignment: .trailing, spacing: 1) {
            Text("小计").font(.system(size: 13)).foregroundStyle(StepInk.faint)
            HStack(alignment: .firstTextBaseline, spacing: 0) {
                Text("¥").font(big).foregroundStyle(StepInk.ink).padding(.trailing, 0.5)
                // 从右往左编号，个位始终是同一个格子；越往左的位晚 0.035 秒开始滚
                ForEach((0..<digits.count).reversed(), id: \.self) { fromRight in
                    StepRollSlot(char: digits[digits.count - 1 - fromRight], dir: dir, dist: 17, delay: Double(fromRight) * 0.035, font: big, color: StepInk.ink)
                        .transition(.opacity.combined(with: .scale(scale: 0.7, anchor: .bottom)))
                }
                Text(".00").font(.system(size: 19, weight: .medium)).foregroundStyle(StepInk.faint).padding(.leading, 1)
            }
            .tracking(-0.6)
        }
        .padding(.bottom, 4)
    }

    // MARK: 动作

    private func press(_ side: Int) {
        withAnimation(StepMotion.pressIn) { pressed = side; tilt = CGFloat(side) }
    }

    private func release() {
        withAnimation(StepMotion.settle) { pressed = nil; tilt = 0 }
    }

    @discardableResult
    private func commit(_ side: Int) -> Bool {
        let next = qty + side
        guard range.contains(next) else { return false }
        dir = CGFloat(side)
        withAnimation(StepMotion.layout) { qty = next }
        return true
    }

    // MARK: 演示：固定 5.5 秒一轮（按绝对时钟，不会越跑越偏）

    private func demo() async {
        let script: [(Double, Int)] = [(2.10, 1), (2.74, 1), (3.38, 1), (4.30, -1), (4.94, -1), (5.58, -1)]
        let origin = Date()
        var cycle = 0
        while !Task.isCancelled {
            let base = origin.addingTimeInterval(Double(cycle) * 5.5)
            for (at, side) in script {
                await sleep(until: base.addingTimeInterval(at))
                if Task.isCancelled { return }
                guard Date().timeIntervalSince(lastTouch) > 3.0 else { continue }
                press(side)
                try? await Task.sleep(nanoseconds: 120_000_000)
                commit(side)
                release()
            }
            cycle += 1
            await sleep(until: base.addingTimeInterval(5.5 + 1.2))   // 用户改过数量又走开了，就回到 2
            if qty != 2, Date().timeIntervalSince(lastTouch) > 3.0 {
                dir = qty > 2 ? -1 : 1
                withAnimation(StepMotion.layout) { qty = 2 }
            }
        }
    }

    private func sleep(until date: Date) async {
        let dt = date.timeIntervalSinceNow
        if dt > 0 { try? await Task.sleep(nanoseconds: UInt64(dt * 1_000_000_000)) }
    }
}

private enum StepInk {
    static let ink = Color(red: 0.078, green: 0.082, blue: 0.094)      // #141518
    static let soft = ink.opacity(0.50)
    static let faint = ink.opacity(0.36)
    static let lilac = Color(red: 0.929, green: 0.898, blue: 1.0)      // #EDE5FF
    static let violet = Color(red: 0.486, green: 0.227, blue: 0.929)   // #7C3AED
    static let purple = Color(red: 0.659, green: 0.333, blue: 0.969)   // #A855F7
    static let fuchsia = Color(red: 0.851, green: 0.275, blue: 0.937)  // #D946EF
    static let violetSoft = Color(red: 0.655, green: 0.545, blue: 0.980)   // #A78BFA
    static let violetDeep = Color(red: 0.357, green: 0.129, blue: 0.714)   // #5B21B6
}

private enum StepMotion {
    static let pressIn = Animation.easeOut(duration: 0.11)
    static let settle = Animation.spring(response: 0.40, dampingFraction: 0.80)
    static let roll = Animation.spring(response: 0.38, dampingFraction: 0.82)
    static let layout = Animation.spring(response: 0.36, dampingFraction: 0.86)
}

/// 一个字的滚动：t 追着 target 走，「还差多少」就是这次换字的进度，所以连点很快也不会乱
private struct StepRollFX: ViewModifier, Animatable {
    var t: Double
    let target: Double, entering: Bool, dir: CGFloat, dist: CGFloat
    var animatableData: Double { get { t } set { t = newValue } }

    func body(content: Content) -> some View {
        let p = max(0, t - (target - 1)), c = min(1, p)
        if entering {   // 新字从变化方向滚进来：放大、去模糊
            content.scaleEffect(0.74 + 0.26 * c).blur(radius: 2.4 * (1 - c)).opacity(min(1, c * 1.7)).offset(y: dir * dist * (1 - p))
        } else {        // 旧字往反方向滚出去：缩小、变模糊
            content.scaleEffect(1 - 0.26 * c).blur(radius: 2.4 * c).opacity(max(0, 1 - c * 1.9)).offset(y: -dir * dist * p)
        }
    }
}

private struct StepRollSlot: View {
    let char: Character
    let dir: CGFloat
    var dist: CGFloat = 18
    var delay: Double = 0
    let font: Font
    let color: Color

    @State private var old: Character? = nil
    @State private var target: Double = 0
    @State private var t: Double = 0

    var body: some View {
        ZStack {
            if let old { glyph(old).modifier(StepRollFX(t: t, target: target, entering: false, dir: dir, dist: dist)) }
            glyph(char).modifier(StepRollFX(t: t, target: target, entering: true, dir: dir, dist: dist))
        }
        .onChange(of: char) { previous, _ in
            old = previous
            target += 1
            withAnimation(StepMotion.roll.delay(delay)) { t = target }
        }
    }

    private func glyph(_ c: Character) -> some View {
        Text(String(c)).font(font).monospacedDigit().foregroundStyle(color).fixedSize()
    }
}
