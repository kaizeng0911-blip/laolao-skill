import SwiftUI

// 需要 iOS 17 及以上
/// 打卡周月日历：一周的那一行原地展开成整月，下面的打卡记录收成一条；
/// 选中的黑圆点用利落的弹簧追过去，细圈晚半拍跟上。点「周 / 月」或在卡片上竖着划都能切换
struct CheckInCalendar: View {
    var autoplay = true

    var body: some View {
        GeometryReader { geo in
            ZStack {
                CalInk.canvas
                CalCard(autoplay: autoplay)
                    .scaleEffect(min(geo.size.width, geo.size.height) / 393)   // 卡片按 352 设计，参考实现在 393 宽的屏上居中
            }
            .frame(width: geo.size.width, height: geo.size.height)
        }
    }
}

// MARK: - 颜色、弹簧、尺寸（照搬参考实现）

private extension Color {
    init(calHex hex: UInt32, alpha: Double = 1) {
        self.init(.sRGB, red: Double((hex >> 16) & 0xFF) / 255, green: Double((hex >> 8) & 0xFF) / 255,
                  blue: Double(hex & 0xFF) / 255, opacity: alpha)
    }
}

private enum CalInk {
    static let canvas = Color(calHex: 0xF5F6F8)
    static let surface = Color(calHex: 0xFFFFFF)
    static let primary = Color(calHex: 0x141518)
    static let secondary = Color(calHex: 0x141518, alpha: 0.46)
    static let tertiary = Color(calHex: 0x141518, alpha: 0.28)
    static let hairline = Color(calHex: 0x141518, alpha: 0.07)
    static let well = Color(calHex: 0xF4F5F7)
    static let accent = Color(calHex: 0xFF5A2D)      // 唯一的饱和色：今天
    static let sage = Color(calHex: 0x9DB193)
    static let mist = Color(calHex: 0x9AA9C4)
    static let clay = Color(calHex: 0xD4A78C)
}

private enum CalMotion {
    static let lead: Double = 1.15
    static let cycle: Double = 5.5
    static let morph = Animation.spring(response: 0.42, dampingFraction: 0.84)
    static let track = Animation.spring(response: 0.34, dampingFraction: 0.80)
    static let trail = Animation.spring(response: 0.44, dampingFraction: 0.80)
    static let swap = Animation.spring(response: 0.36, dampingFraction: 0.86)
    static let quick = Animation.easeOut(duration: 0.14)
}

private enum CalMetric {
    static let side: CGFloat = 352
    static let pad: CGFloat = 22
    static let inner: CGFloat = side - pad * 2          // 308
    static let col: CGFloat = inner / 7                 // 44
    static let row: CGFloat = 32
    static let rows = 5
    static let fold: CGFloat = 26                       // 收起时每行的间距
    static let weekInset: CGFloat = 4
    static let gridTop: CGFloat = 108
    static let monthH: CGFloat = row * CGFloat(rows)    // 160
    static let weekH: CGFloat = row + weekInset * 2     // 40
    static let gap: CGFloat = 10
    static let bottom: CGFloat = 20
    static let entry: CGFloat = 54
    static let disk: CGFloat = 30
    static let ring: CGFloat = 36
    static let segW: CGFloat = 124
    static let segH: CGFloat = 30
}

// MARK: - 打卡数据（换成自己的打卡记录）

private struct CalEntry: Identifiable {
    let id = UUID()
    let title: String
    let detail: String
    let time: String        // 过去：打卡时间；以后：提醒时间
    let tone: Color
    var done = true
}

private enum CalMonth {
    static let title = "11 月打卡"
    static let days = 30
    static let today = 19
    static let weekdays = ["日", "一", "二", "三", "四", "五", "六"]

    // 2026 年 11 月 1 日是周日，所以 序号 = 日 − 1
    static func row(of day: Int) -> Int { (day - 1) / 7 }
    static func col(of day: Int) -> Int { (day - 1) % 7 }

    static let log: [Int: [CalEntry]] = [
        3: [CalEntry(title: "早起", detail: "已打卡 · 连续 3 天", time: "6:50", tone: CalInk.clay)],
        5: [CalEntry(title: "夜跑 3 公里", detail: "已打卡 · 用时 19 分钟", time: "20:15", tone: CalInk.clay)],
        9: [CalEntry(title: "背单词 30 个", detail: "已打卡 · 正确率 92%", time: "7:40", tone: CalInk.sage),
            CalEntry(title: "读书 20 页", detail: "已打卡 · 《小王子》", time: "22:10", tone: CalInk.mist)],
        12: [CalEntry(title: "喝水 8 杯", detail: "已打卡 · 8/8 杯", time: "21:30", tone: CalInk.mist)],
        14: [CalEntry(title: "冥想 10 分钟", detail: "已打卡 · 睡前", time: "23:00", tone: CalInk.sage)],
        16: [CalEntry(title: "背单词 30 个", detail: "已打卡 · 正确率 88%", time: "7:35", tone: CalInk.sage),
             CalEntry(title: "夜跑 3 公里", detail: "已打卡 · 用时 18 分钟", time: "20:40", tone: CalInk.clay)],
        17: [CalEntry(title: "背单词 30 个", detail: "已打卡 · 连续 8 天", time: "7:45", tone: CalInk.sage),
             CalEntry(title: "喝水 8 杯", detail: "已打卡 · 8/8 杯", time: "21:20", tone: CalInk.mist)],
        18: [CalEntry(title: "背单词 30 个", detail: "已打卡 · 连续 9 天", time: "7:42", tone: CalInk.sage),
             CalEntry(title: "夜跑 3 公里", detail: "已打卡 · 用时 18 分钟", time: "20:30", tone: CalInk.clay),
             CalEntry(title: "喝水 8 杯", detail: "已打卡 · 8/8 杯", time: "21:05", tone: CalInk.mist)],
        19: [CalEntry(title: "背单词 30 个", detail: "已打卡 · 连续 10 天", time: "7:38", tone: CalInk.sage),
             CalEntry(title: "喝水 8 杯", detail: "还差 3 杯 · 5/8", time: "待打卡", tone: CalInk.mist, done: false)],
        20: [CalEntry(title: "夜跑 3 公里", detail: "待打卡 · 河边一圈", time: "20:30", tone: CalInk.clay, done: false),
             CalEntry(title: "读书 20 页", detail: "待打卡 · 《小王子》", time: "22:00", tone: CalInk.mist, done: false)],
        23: [CalEntry(title: "早起", detail: "待打卡 · 闹钟 6:40", time: "6:40", tone: CalInk.clay, done: false)],
        24: [CalEntry(title: "冥想 10 分钟", detail: "待打卡 · 睡前", time: "23:00", tone: CalInk.sage, done: false)],
        26: [CalEntry(title: "背单词 30 个", detail: "待打卡 · 第 17 天", time: "7:40", tone: CalInk.sage, done: false),
             CalEntry(title: "喝水 8 杯", detail: "待打卡 · 每 2 小时提醒", time: "9:00", tone: CalInk.mist, done: false),
             CalEntry(title: "夜跑 3 公里", detail: "待打卡 · 河边一圈", time: "20:30", tone: CalInk.clay, done: false)],
        29: [CalEntry(title: "读书 20 页", detail: "待打卡 · 周末多读一点", time: "10:00", tone: CalInk.mist, done: false)],
    ]

    static func caption(for day: Int) -> String {
        let es = log[day] ?? [], n = es.count
        let tail = n == 0 ? "没有打卡" : (day > today ? "\(n) 项待打卡" : "打卡 \(es.filter(\.done).count)/\(n)")
        return "周\(weekdays[col(of: day)]) \(day) 日 · \(tail)"
    }
}

// MARK: - 卡片

private struct CalCard: View {
    let autoplay: Bool

    @State private var expanded = false
    @State private var selected = 18
    @State private var picks = 0

    @State private var touchPoint = CGPoint(x: 299, y: 39)
    @State private var touchVisible = false
    @State private var touchDown = false
    @State private var holdUntil = Date.distantPast

    private var gridH: CGFloat { expanded ? CalMetric.monthH : CalMetric.weekH }
    private var wellTop: CGFloat { CalMetric.gridTop + gridH + CalMetric.gap }
    private var wellH: CGFloat { CalMetric.side - CalMetric.bottom - wellTop }

    var body: some View {
        ZStack(alignment: .topLeading) {
            header
            weekdayRow
                .offset(x: CalMetric.pad, y: 86)
            CalMonthGrid(selected: selected, expanded: expanded, onSelect: { day in
                hold()
                if select(day) { picks += 1 }
            })
            .offset(x: CalMetric.pad, y: CalMetric.gridTop)
            well
            touchDot
        }
        .frame(width: CalMetric.side, height: CalMetric.side, alignment: .topLeading)
        .background(CalInk.surface)
        .clipShape(RoundedRectangle(cornerRadius: 36, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 36, style: .continuous).strokeBorder(Color(calHex: 0x141518, alpha: 0.07), lineWidth: 0.5))
        .shadow(color: Color(calHex: 0x141518, alpha: 0.07), radius: 30, x: 0, y: 18)
        .shadow(color: Color(calHex: 0x141518, alpha: 0.04), radius: 3, x: 0, y: 1)
        .contentShape(Rectangle())
        // 竖着划：往下展开成整月，往上收回一周
        .simultaneousGesture(
            DragGesture(minimumDistance: 14).onEnded { value in
                let dy = value.translation.height
                guard abs(dy) > 24, abs(dy) > abs(value.translation.width) else { return }
                hold()
                if setExpanded(dy > 0) { picks += 1 }
            }
        )
        .sensoryFeedback(.selection, trigger: picks)
        .task { if autoplay { await runDemo() } }
    }

    // MARK: 标题

    private var header: some View {
        HStack(alignment: .top, spacing: 0) {
            VStack(alignment: .leading, spacing: 3) {
                Text(CalMonth.title)
                    .font(.system(size: 28, weight: .semibold))
                    .tracking(-0.6)
                    .foregroundStyle(CalInk.primary)
                Text(CalMonth.caption(for: selected))
                    .font(.system(size: 13.5, weight: .regular))
                    .monospacedDigit()
                    .foregroundStyle(CalInk.secondary)
                    .contentTransition(.numericText())
                    .animation(CalMotion.swap, value: selected)
            }
            Spacer(minLength: 0)
            CalScopeSwitch(expanded: expanded) { value in
                hold()
                if setExpanded(value) { picks += 1 }
            }
            .padding(.top, 5)
        }
        .padding(.horizontal, CalMetric.pad)
        .padding(.top, 19)
        .frame(width: CalMetric.side, alignment: .topLeading)
    }

    private var weekdayRow: some View {
        HStack(spacing: 0) {
            ForEach(0..<7, id: \.self) { c in
                Text(CalMonth.weekdays[c])
                    .font(.system(size: 11, weight: .semibold))
                    .foregroundStyle(c == CalMonth.col(of: selected) ? CalInk.primary : CalInk.tertiary)
                    .frame(width: CalMetric.col, height: 16)
            }
        }
        .animation(CalMotion.quick, value: selected)
    }

    // MARK: 打卡记录

    private var well: some View {
        ZStack(alignment: .topLeading) {
            CalAgendaList(entries: CalMonth.log[selected] ?? [], expanded: expanded)
                .id(selected)
                .transition(.asymmetric(
                    insertion: .calSoftSwap.animation(.easeOut(duration: 0.22).delay(0.07)),
                    removal: .calSoftSwap.animation(.easeOut(duration: 0.11))
                ))
        }
        .frame(width: CalMetric.inner, height: wellH, alignment: .topLeading)
        .background(CalInk.well)
        .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 18, style: .continuous).strokeBorder(Color(calHex: 0x141518, alpha: 0.035), lineWidth: 0.5))
        .offset(x: CalMetric.pad, y: wellTop)
    }

    // MARK: 演示用的手指

    private var touchDot: some View {
        Circle()
            .fill(Color.white.opacity(0.22))
            .overlay(Circle().strokeBorder(Color.white.opacity(0.95), lineWidth: 2))
            .overlay(Circle().strokeBorder(Color(calHex: 0x141518, alpha: 0.42), lineWidth: 0.75))
            .frame(width: 24, height: 24)
            .shadow(color: Color(calHex: 0x141518, alpha: 0.14), radius: 4, x: 0, y: 2)
            .scaleEffect(touchDown ? 0.80 : 1)
            .opacity(touchVisible ? 1 : 0)
            .position(touchPoint)
            .allowsHitTesting(false)
    }

    // MARK: 动作

    /// 用户一碰：停 6 秒演示，演示用的手指立刻消失
    private func hold() {
        holdUntil = Date().addingTimeInterval(6)
        touchVisible = false
        touchDown = false
    }

    @discardableResult
    private func setExpanded(_ value: Bool) -> Bool {
        guard value != expanded else { return false }
        withAnimation(CalMotion.morph) { expanded = value }
        return true
    }

    @discardableResult
    private func select(_ day: Int) -> Bool {
        guard day != selected else { return false }
        withAnimation(CalMotion.swap) { selected = day }
        return true
    }

    // MARK: 自动演示：手指点「月」→ 26 日 → 18 日 →「周」，一轮 5.5 秒

    private var held: Bool { Date() < holdUntil }

    private func pause(_ seconds: Double) async {
        try? await Task.sleep(nanoseconds: UInt64(seconds * 1_000_000_000))
    }

    private func dayPoint(_ day: Int) -> CGPoint {
        CGPoint(x: CalMetric.pad + (CGFloat(CalMonth.col(of: day)) + 0.5) * CalMetric.col,
                y: CalMetric.gridTop + (CGFloat(CalMonth.row(of: day)) + 0.5) * CalMetric.row)
    }

    /// 手指滑过去、按下、触发、松开；用户中途接手就返回 false
    private func tap(at point: CGPoint, travel: Double, _ action: () -> Void) async -> Bool {
        if held { return false }
        if touchVisible {
            withAnimation(.timingCurve(0.4, 0, 0.2, 1, duration: travel)) { touchPoint = point }
            await pause(travel + 0.12)
        } else {
            touchPoint = point
            withAnimation(.easeOut(duration: 0.18)) { touchVisible = true }
            await pause(0.30)
        }
        if held { return false }
        withAnimation(.easeOut(duration: 0.09)) { touchDown = true }
        await pause(0.09)
        if held { return false }
        action()
        withAnimation(.spring(response: 0.3, dampingFraction: 0.7)) { touchDown = false }
        return true
    }

    private func runDemo() async {
        await pause(CalMotion.lead)
        let monthSeg = CGPoint(x: CalMetric.side - CalMetric.pad - CalMetric.segW * 0.25, y: 39)
        let weekSeg = CGPoint(x: CalMetric.side - CalMetric.pad - CalMetric.segW * 0.75, y: 39)

        while !Task.isCancelled {
            if held {
                await pause(0.4)
                continue
            }
            let started = Date()
            // 起点：收起、选中 18 日
            if expanded || selected != 18 {
                withAnimation(CalMotion.morph) {
                    expanded = false
                    selected = 18
                }
                await pause(0.9)
                continue
            }

            script: do {
                guard await tap(at: monthSeg, travel: 0, { setExpanded(true) }) else { break script }
                await pause(0.32)
                guard await tap(at: dayPoint(26), travel: 0.36, { select(26) }) else { break script }
                await pause(0.30)
                guard await tap(at: dayPoint(18), travel: 0.32, { select(18) }) else { break script }
                await pause(0.26)
                guard await tap(at: weekSeg, travel: 0.38, { setExpanded(false) }) else { break script }
                await pause(0.26)
                withAnimation(.easeOut(duration: 0.2)) { touchVisible = false }
            }

            let rest = CalMotion.cycle - Date().timeIntervalSince(started)
            if rest > 0 { await pause(rest) }
        }
    }
}

// MARK: - 周 / 月 切换

private struct CalScopeSwitch: View {
    let expanded: Bool
    let onChange: (Bool) -> Void

    var body: some View {
        let half = CalMetric.segW / 2
        ZStack(alignment: .leading) {
            Capsule().fill(Color(calHex: 0xF1F2F4))
            Capsule()
                .fill(CalInk.surface)
                .overlay(Capsule().strokeBorder(Color(calHex: 0x141518, alpha: 0.06), lineWidth: 0.5))
                .shadow(color: Color(calHex: 0x141518, alpha: 0.10), radius: 3, x: 0, y: 1)
                .frame(width: half - 3, height: CalMetric.segH - 5)
                .offset(x: expanded ? half + 0.5 : 2.5)
            HStack(spacing: 0) {
                label("周", active: !expanded).onTapGesture { onChange(false) }
                label("月", active: expanded).onTapGesture { onChange(true) }
            }
        }
        .frame(width: CalMetric.segW, height: CalMetric.segH)
    }

    private func label(_ text: String, active: Bool) -> some View {
        Text(text)
            .font(.system(size: 12.5, weight: .medium))
            .tracking(-0.1)
            .foregroundStyle(active ? CalInk.primary : CalInk.secondary)
            .frame(width: CalMetric.segW / 2, height: CalMetric.segH)
            .contentShape(Rectangle())
    }
}

// MARK: - 月份格子

private struct CalMonthGrid: View {
    let selected: Int
    let expanded: Bool
    let onSelect: (Int) -> Void

    private var weekRow: Int { CalMonth.row(of: selected) }
    private var height: CGFloat { expanded ? CalMetric.monthH : CalMetric.weekH }

    private func rowY(_ r: Int) -> CGFloat {
        expanded ? CGFloat(r) * CalMetric.row : CalMetric.weekInset + CGFloat(r - weekRow) * CalMetric.fold
    }

    private func rowVisible(_ r: Int) -> Bool { expanded || r == weekRow }

    // 离选中那行越远晚 0.016 秒
    private func rowAnimation(_ r: Int) -> Animation {
        CalMotion.morph.delay(0.016 * Double(abs(r - weekRow)))
    }

    private var selCenter: CGPoint {
        CGPoint(x: (CGFloat(CalMonth.col(of: selected)) + 0.5) * CalMetric.col, y: rowY(weekRow) + CalMetric.row / 2)
    }

    var body: some View {
        let c = selCenter
        ZStack(alignment: .topLeading) {
            // 细圈：同一个目标，弹簧软一点，晚半拍到
            Circle()
                .strokeBorder(Color(calHex: 0x141518, alpha: 0.16), lineWidth: 1)
                .frame(width: CalMetric.ring, height: CalMetric.ring)
                .offset(x: c.x - CalMetric.ring / 2, y: c.y - CalMetric.ring / 2)
                .animation(CalMotion.trail, value: selected)

            Circle()
                .fill(CalInk.primary)
                .frame(width: CalMetric.disk, height: CalMetric.disk)
                .offset(x: c.x - CalMetric.disk / 2, y: c.y - CalMetric.disk / 2)
                .animation(CalMotion.track, value: selected)

            numerals(inverted: false)

            // 白色数字一直都在，只透过移动中的黑圆点露出来，所以圆点还在飞的时候不会出现白底白字
            numerals(inverted: true)
                .mask(alignment: .topLeading) {
                    Circle()
                        .frame(width: CalMetric.disk, height: CalMetric.disk)
                        .offset(x: c.x - CalMetric.disk / 2, y: c.y - CalMetric.disk / 2)
                        .animation(CalMotion.track, value: selected)
                }
                .allowsHitTesting(false)
        }
        .frame(width: CalMetric.inner, height: height, alignment: .topLeading)
        .padding(5)
        .clipped()
        .padding(-5)
    }

    private func numerals(inverted: Bool) -> some View {
        ZStack(alignment: .topLeading) {
            ForEach(0..<CalMetric.rows, id: \.self) { r in
                HStack(spacing: 0) {
                    ForEach(0..<7, id: \.self) { col in
                        cell(index: r * 7 + col, inverted: inverted)
                    }
                }
                .opacity(rowVisible(r) ? 1 : 0)
                .animation(expanded ? .easeOut(duration: 0.26).delay(0.03) : .easeOut(duration: 0.12), value: expanded)
                .offset(y: rowY(r))
                .allowsHitTesting(rowVisible(r))
                .animation(rowAnimation(r), value: expanded)
            }
        }
        .frame(width: CalMetric.inner, height: CalMetric.monthH, alignment: .topLeading)
    }

    @ViewBuilder
    private func cell(index: Int, inverted: Bool) -> some View {
        let inMonth = index < CalMonth.days
        let day = inMonth ? index + 1 : index - CalMonth.days + 1
        let isToday = inMonth && day == CalMonth.today
        let hasLog = inMonth && CalMonth.log[day] != nil

        ZStack {
            Text("\(day)")
                .font(.system(size: 15, weight: isToday ? .semibold : .medium))
                .tracking(-0.2)
                .foregroundStyle(inverted ? Color.white : (!inMonth ? Color(calHex: 0x141518, alpha: 0.20) : (isToday ? CalInk.accent : CalInk.primary)))
            // 有打卡的日子下面一个小点
            if hasLog && !inverted {
                Circle()
                    .fill(isToday ? CalInk.accent.opacity(0.7) : Color(calHex: 0x141518, alpha: 0.24))
                    .frame(width: 3, height: 3)
                    .offset(y: 12)
            }
        }
        .frame(width: CalMetric.col, height: CalMetric.row)
        .contentShape(Rectangle())
        .onTapGesture { if inMonth && !inverted { onSelect(day) } }
    }
}

// MARK: - 打卡列表

private struct CalAgendaList: View {
    let entries: [CalEntry]
    let expanded: Bool

    var body: some View {
        ZStack(alignment: .topLeading) {
            if entries.isEmpty {
                Text("这天没有打卡")
                    .font(.system(size: 14, weight: .medium))
                    .tracking(-0.2)
                    .foregroundStyle(CalInk.tertiary)
                    .frame(width: CalMetric.inner, height: CalMetric.entry)
                    .offset(y: expanded ? 0 : 6)
            }
            ForEach(Array(entries.prefix(3).enumerated()), id: \.element.id) { i, entry in
                CalEntryRow(entry: entry, more: i == 0 && expanded ? entries.count - 1 : 0)
                    .overlay(alignment: .top) {
                        if i > 0 {
                            Rectangle().fill(CalInk.hairline).frame(height: 0.5).padding(.leading, 31).padding(.trailing, 14)
                        }
                    }
                    .opacity(i == 0 || !expanded ? 1 : 0)
                    .offset(y: (expanded ? 0 : 6) + CGFloat(i) * CalMetric.entry)
            }
        }
        .frame(width: CalMetric.inner, alignment: .topLeading)
    }
}

private struct CalEntryRow: View {
    let entry: CalEntry
    let more: Int

    var body: some View {
        HStack(spacing: 0) {
            Capsule()
                .fill(entry.tone.opacity(entry.done ? 1 : 0.35))   // 还没打卡的颜色条淡一些
                .frame(width: 3, height: 28)
                .padding(.trailing, 14)
            VStack(alignment: .leading, spacing: 2) {
                Text(entry.title)
                    .font(.system(size: 15, weight: .medium))
                    .tracking(-0.25)
                    .foregroundStyle(CalInk.primary)
                Text(entry.detail)
                    .font(.system(size: 12.5, weight: .regular))
                    .foregroundStyle(CalInk.secondary)
            }
            .lineLimit(1)
            Spacer(minLength: 8)
            if more > 0 {
                Text("+\(more)")
                    .font(.system(size: 11.5, weight: .semibold))
                    .monospacedDigit()
                    .foregroundStyle(CalInk.secondary)
                    .padding(.horizontal, 7)
                    .frame(height: 20)
                    .background(Capsule().fill(Color(calHex: 0x141518, alpha: 0.06)))
                    .padding(.trailing, 9)
                    .transition(.scale(scale: 0.8).combined(with: .opacity))
            }
            Text(entry.time)
                .font(.system(size: 13, weight: .medium))
                .monospacedDigit()
                .foregroundStyle(CalInk.secondary)
        }
        .padding(.horizontal, 14)
        .frame(width: CalMetric.inner, height: CalMetric.entry)
    }
}

// MARK: - 换天时的淡入淡出（带一点模糊）

private struct CalSoftSwap: ViewModifier {
    let active: Bool
    func body(content: Content) -> some View {
        content.opacity(active ? 0 : 1).blur(radius: active ? 2 : 0)
    }
}

private extension AnyTransition {
    static var calSoftSwap: AnyTransition {
        .modifier(active: CalSoftSwap(active: true), identity: CalSoftSwap(active: false))
    }
}
