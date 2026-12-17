import SwiftUI

// 需要 iOS 17 及以上
import UIKit

/// 分屏弹性双页（预约 App「日程本」）：墨色底上两张纸。切到日历时，两张纸中间的缝变成一个会弹的把手（「新建预约」）；
/// 往下拖这条缝，一周的日期条展开成整月，松手弹回。5.5 秒自动循环；点底栏的首页 / 日历切换，在日历页点一下展开或收起。
/// 颜色、弹簧、布局照搬参考实现，文字换成中文
final class SplitDriver: ObservableObject {
    let sim = SplitSim()
    @Published var tick: UInt64 = 0
    private var link: CADisplayLink?

    func start() {
        guard link == nil else { return }
        let l = CADisplayLink(target: self, selector: #selector(fire))
        l.preferredFrameRateRange = CAFrameRateRange(minimum: 60, maximum: 60, preferred: 60)
        l.add(to: .main, forMode: .common)
        link = l
    }

    @objc private func fire() {
        sim.step(now: CACurrentMediaTime())
        tick &+= 1
    }
}

struct SplitDualSheet: View {
    @StateObject private var driver = SplitDriver()

    var body: some View {
        GeometryReader { geo in
            let insets = geo.safeAreaInsets
            let size = CGSize(width: geo.size.width + insets.leading + insets.trailing,
                              height: geo.size.height + insets.top + insets.bottom)
            let safeTop: CGFloat = insets.top > 20 ? insets.top : 59
            let sim = driver.sim
            SplitStage(size: size, safeTop: safeTop, p: sim.p, e: sim.e, touch: sim.touch, time: sim.last)
            .contentShape(Rectangle())
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { v in
                        if !sim.dragging {
                            sim.dragging = true
                            sim.userP = sim.p > 0.5 ? 1 : 0
                            sim.dragStartE = sim.userP == 1 ? (sim.e > 0.5 ? 1 : 0) : 0
                            sim.userE = sim.dragStartE
                        }
                        let dy = Double(v.translation.height)
                        guard abs(dy) > 4 else { return }
                        // 在首页往下拖：直接切到日历并跟着手指展开（原版在首页只会被弹回，用户容易以为拖不动）
                        if sim.userP == 0 && dy > 4 { sim.userP = 1; sim.dragStartE = 0; UIImpactFeedbackGenerator(style: .light).impactOccurred() }
                        let raw = sim.dragStartE + dy / 176
                        func r(_ d: Double) -> Double { 0.3 * (1 - exp(-d * 2.2)) }
                        if sim.userP == 1 {
                            sim.userE = raw < 0 ? -r(-raw) * 0.4 : (raw > 1 ? 1 + r(raw - 1) : raw)
                        } else {
                            sim.userE = raw < 0 ? -r(-raw) * 1.2 : r(raw) * 3
                        }
                    }
                    .onEnded { v in
                        sim.dragging = false
                        sim.userUntil = CACurrentMediaTime() + 3.0
                        UIImpactFeedbackGenerator(style: .light).impactOccurred()   // 原版没有震动，这里松手时轻震
                        let moved = abs(v.translation.height) + abs(v.translation.width)
                        if moved < 8 {
                            if v.location.y > size.height - 92 {
                                let idx = Int(v.location.x / (size.width / 5))
                                if idx == 0 { sim.userP = 0; sim.userE = 0 }
                                if idx == 1 { sim.userP = 1; sim.userE = 0 }
                            } else if sim.userP == 1 {
                                sim.userE = sim.dragStartE > 0.5 ? 0 : 1
                            }
                        } else if sim.userP == 1 {
                            let pred = sim.dragStartE + Double(v.predictedEndTranslation.height) / 176
                            sim.userE = pred > 0.5 ? 1 : 0
                        } else {
                            sim.userE = 0
                        }
                    }
            )
            .frame(width: size.width, height: size.height)
            .ignoresSafeArea()
        }
        .background(SplitPal.ink.ignoresSafeArea())
        .onAppear { driver.start() }
    }
}


// MARK: - Palette

enum SplitPal {
    static let ink = Color(red: 0.035, green: 0.039, blue: 0.055)
    static let sheet = Color(red: 0.984, green: 0.978, blue: 0.965)
    static let card = Color(red: 0.948, green: 0.940, blue: 0.920)
    static let line = Color(red: 0.905, green: 0.895, blue: 0.872)
    static let text = Color(red: 0.085, green: 0.090, blue: 0.110)
    static let sub = Color(red: 0.545, green: 0.550, blue: 0.590)
    static let accent = Color(red: 1.0, green: 0.365, blue: 0.235)
    static let amber = Color(red: 0.965, green: 0.655, blue: 0.140)
    static let teal = Color(red: 0.070, green: 0.690, blue: 0.560)
    static let violet = Color(red: 0.490, green: 0.365, blue: 0.985)
    static let sky = Color(red: 0.185, green: 0.585, blue: 0.985)
    static let pill = Color(red: 0.115, green: 0.120, blue: 0.145)
}

private func splitFont(_ size: CGFloat, _ weight: Font.Weight = .regular) -> Font {
    .system(size: size, weight: weight, design: .rounded)
}

private func lerp(_ a: Double, _ b: Double, _ t: Double) -> Double { a + (b - a) * t }
private func clamp01(_ x: Double) -> Double { min(1, max(0, x)) }
private func smooth(_ x: Double) -> Double { let u = clamp01(x); return u * u * (3 - 2 * u) }

// MARK: - Spring simulation (script + user driven)

final class SplitSim {
    static let loop = 5.5

    var p = 0.0, pv = 0.0      // page: 0 home, 1 calendar
    var e = 0.0, ev = 0.0      // expansion: 0 week strip, 1 full month
    var touch = 0.0            // ghost finger opacity
    var start: Double?
    var last = 0.0

    var dragging = false
    var userUntil = -1.0
    var userP = 0.0
    var userE = 0.0
    var dragStartE = 0.0

    func step(now: Double) {
        guard let s = start else { start = now; last = now; return }
        var dt = min(max(now - last, 0), 0.05)
        last = now
        let tau = (now - s).truncatingRemainder(dividingBy: SplitSim.loop)

        var pt = 0.0, et = 0.0, ke = 190.0, ze = 0.5, touchT = 0.0
        if dragging || now < userUntil {
            pt = userP; et = userE
            if dragging { ke = 900; ze = 1.0 }
        } else {
            pt = (tau >= 0.75 && tau < 4.78) ? 1 : 0
            if tau >= 1.55 && tau < 2.15 {
                et = 1.14 * smooth((tau - 1.55) / 0.6); ke = 800; ze = 1; touchT = 1
            } else if tau >= 2.15 && tau < 3.35 {
                et = 1
                if tau > 3.2 { touchT = 1 }
            } else if tau >= 3.35 && tau < 3.9 {
                et = 1 - 1.075 * smooth((tau - 3.35) / 0.55); ke = 800; ze = 1; touchT = 1
            } else if tau >= 1.42 && tau < 1.55 {
                touchT = 1
            }
        }

        let kp = 210.0, zp = 0.68
        while dt > 0 {
            let h = min(dt, 1.0 / 240.0)
            let ap = -kp * (p - pt) - 2 * zp * kp.squareRoot() * pv
            pv += ap * h; p += pv * h
            let ae = -ke * (e - et) - 2 * ze * ke.squareRoot() * ev
            ev += ae * h; e += ev * h
            touch += (touchT - touch) * min(1, h * 16)
            dt -= h
        }
    }
}

// MARK: - SplitStage (pure function of p, e)

struct SplitStage: View {
    let size: CGSize
    let safeTop: CGFloat
    let p: Double
    let e: Double
    let touch: Double
    let time: Double

    static let rowH = 44.0
    static let selRow = 2

    var body: some View {
        let W = size.width, H = size.height
        let m: CGFloat = 5
        let pc = clamp01(p)
        let ee = max(e, 0)
        let eo = min(ee, 1)
        let rh = SplitStage.rowH * (1 + max(0, e - 1) * 0.85)
        let gridH = rh * (1 + 4 * eo)
        let calExtra = e < 0 ? 176 * e : gridH - SplitStage.rowH
        let extra = lerp(44 * e, calExtra, pc)
        let homeSplit = Double(safeTop) + 226
        let weekSplit = Double(safeTop) + 212
        let split = CGFloat(lerp(homeSplit, weekSplit, p) + extra)
        let gap = CGFloat(max(5, lerp(7, 58, p)))
        let botTop = split + gap
        let sheetW = W - 2 * m
        let topShape = RoundedRectangle(cornerRadius: 42, style: .continuous)

        ZStack(alignment: .topLeading) {
            SplitPal.ink

            // ---------- Top sheet ----------
            ZStack(alignment: .top) {
                SplitPal.sheet
                SplitHomeTop(p: pc, time: time)
                    .padding(.top, safeTop + 4)
                    .opacity(1 - smooth((pc - 0.08) / 0.6))
                    .offset(y: -14 * pc)
                    .scaleEffect(1 - 0.03 * pc, anchor: .top)
                SplitCalendarTop(e: e, eo: eo, rh: rh, gridH: gridH)
                    .padding(.top, safeTop + 4)
                    .opacity(smooth((pc - 0.32) / 0.6))
                    .offset(y: 18 * (1 - p))
            }
            .frame(width: sheetW, height: max(60, split - m), alignment: .top)
            .overlay(alignment: .bottom) {
                Capsule().fill(SplitPal.line).frame(width: 34, height: 4).padding(.bottom, 6)
            }
            .clipShape(topShape)
            .offset(x: m, y: m)

            // ---------- Seam button ----------
            HStack(spacing: 8) {
                ZStack {
                    Capsule().fill(Color.white).frame(width: 12, height: 2)
                    Capsule().fill(Color.white).frame(width: 2, height: 12)
                }
                .rotationEffect(.degrees(90 * (1 - pc) + 90 * e))
                Text("新建预约").font(splitFont(15, .semibold)).foregroundStyle(.white)
            }
            .frame(width: sheetW - 26, height: 42)
            .background(Capsule().fill(SplitPal.pill))
            .overlay(Capsule().stroke(Color.white.opacity(0.07), lineWidth: 1))
            .scaleEffect(x: 0.86 + 0.14 * p, y: max(0.2, min(1.08, (Double(gap) - 10) / 48)))
            .opacity(smooth(pc * 1.6 - 0.5))
            .offset(x: m + 13, y: split + gap / 2 - 21)

            // ---------- Bottom sheet ----------
            ZStack(alignment: .top) {
                SplitPal.sheet
                SplitHomeBottom(p: pc)
                    .padding(.top, 20)
                    .opacity(1 - smooth((pc - 0.08) / 0.6))
                    .offset(y: 22 * pc)
                SplitDayBottom(lift: e, time: time)
                    .padding(.top, 20)
                    .opacity(smooth((pc - 0.32) / 0.6))
                    .offset(y: 26 * (1 - p))
                Capsule().fill(SplitPal.line).frame(width: 34, height: 4).padding(.top, 7)
            }
            .frame(width: sheetW, height: max(100, H - m - botTop), alignment: .top)
            .overlay(alignment: .bottom) { SplitTabBar(p: p, width: sheetW) }
            .clipShape(topShape)
            .offset(x: m, y: botTop)

            // ---------- Ghost finger (auto-demo only) ----------
            let d: CGFloat = 50
            ZStack {
                Circle().fill(Color.white.opacity(0.30))
                Circle().stroke(Color.white.opacity(0.75), lineWidth: 1.5)
                Circle().fill(SplitPal.accent.opacity(0.35)).padding(11)
            }
            .frame(width: d, height: d)
            .scaleEffect(1.25 - 0.25 * touch)
            .opacity(touch * 0.95)
            .offset(x: W * 0.5 - d / 2 + 96, y: split + gap / 2 - d / 2)
            .allowsHitTesting(false)
        }
        .frame(width: W, height: H, alignment: .topLeading)
    }
}

// MARK: - Home / top

struct SplitLogoMark: View {
    var body: some View {
        ZStack {
            RoundedRectangle(cornerRadius: 9, style: .continuous).fill(SplitPal.accent)
            Circle().fill(Color.white).frame(width: 12, height: 12).offset(x: -3, y: -3)
            Circle().stroke(Color.white, lineWidth: 2.2).frame(width: 12, height: 12).offset(x: 3, y: 3)
        }
        .frame(width: 30, height: 30)
    }
}

struct SplitHomeTop: View {
    let p: Double
    let time: Double
    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            HStack(spacing: 9) {
                SplitLogoMark()
                Text("日程本").font(splitFont(19, .bold)).foregroundStyle(SplitPal.text)
                Spacer()
                ZStack {
                    Circle().fill(SplitPal.card)
                    Circle().fill(SplitPal.text.opacity(0.75)).frame(width: 11, height: 11).offset(y: -4)
                    Capsule().fill(SplitPal.text.opacity(0.75)).frame(width: 19, height: 9).offset(y: 9)
                }
                .frame(width: 36, height: 36)
                .clipShape(Circle())
                .overlay(alignment: .topTrailing) {
                    let k = (time / 1.1).truncatingRemainder(dividingBy: 1)
                    ZStack {
                        Circle().stroke(SplitPal.accent.opacity(0.7 * (1 - k)), lineWidth: 1.5)
                            .frame(width: 9 + 16 * k, height: 9 + 16 * k)
                        Circle().fill(SplitPal.accent).frame(width: 9, height: 9)
                            .overlay(Circle().stroke(SplitPal.sheet, lineWidth: 2))
                    }
                    .frame(width: 9, height: 9)
                }
            }
            .frame(height: 38)

            Text("晚上好").font(splitFont(11, .semibold)).kerning(1.4)
                .foregroundStyle(SplitPal.sub).padding(.top, 16)
            HStack(alignment: .firstTextBaseline) {
                Text("你好，访客").font(splitFont(31, .bold)).foregroundStyle(SplitPal.text)
                Spacer()
                Text("6月18日 周四").font(splitFont(13, .medium)).foregroundStyle(SplitPal.sub)
            }
            .padding(.top, 2)

            // week card
            VStack(alignment: .leading, spacing: 0) {
                HStack {
                    Text("本周").font(splitFont(15, .semibold)).foregroundStyle(SplitPal.text)
                    Spacer()
                    ZStack {
                        Circle().fill(SplitPal.text)
                        Capsule().fill(Color.white).frame(width: 8, height: 1.8)
                        Capsule().fill(Color.white).frame(width: 1.8, height: 8)
                    }
                    .frame(width: 20, height: 20)
                }
                HStack {
                    Text("已预约").font(splitFont(12, .medium)).foregroundStyle(SplitPal.sub)
                    Spacer()
                    Text("1,860 / 3,000").font(splitFont(12, .semibold)).foregroundStyle(SplitPal.text.opacity(0.8))
                }
                .padding(.top, 5)
                ZStack(alignment: .leading) {
                    Capsule().fill(SplitPal.line)
                    Capsule()
                        .fill(LinearGradient(colors: [SplitPal.amber, SplitPal.accent], startPoint: .leading, endPoint: .trailing))
                        .overlay(alignment: .leading) {
                            let k = (time / 1.375).truncatingRemainder(dividingBy: 1)
                            LinearGradient(colors: [.white.opacity(0), .white.opacity(0.75), .white.opacity(0)],
                                           startPoint: .leading, endPoint: .trailing)
                                .frame(width: 70)
                                .offset(x: -70 + 420 * k)
                        }
                        .clipShape(Capsule())
                        .scaleEffect(x: max(0.03, 0.62 * (1 - smooth(p * 1.3))), anchor: .leading)
                }
                .clipShape(Capsule())
                .frame(height: 7)
                .padding(.top, 11)
            }
            .padding(.horizontal, 16)
            .frame(height: 92)
            .background(RoundedRectangle(cornerRadius: 22, style: .continuous).fill(SplitPal.card.opacity(0.75)))
            .padding(.top, 14)
        }
        .padding(.horizontal, 20)
    }
}

// MARK: - Calendar / top

struct SplitCalendarTop: View {
    let e: Double
    let eo: Double
    let rh: Double
    let gridH: Double

    static let dots: Set<Int> = [3, 9, 11, 16, 18, 19, 24, 26]
    static let letters = ["一", "二", "三", "四", "五", "六", "日"]

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Text("日历").font(splitFont(22, .bold)).foregroundStyle(SplitPal.text)
                .frame(height: 38)
            HStack {
                Text("本周共 ").font(splitFont(14, .medium)).foregroundStyle(SplitPal.sub)
                + Text("10 小时").font(splitFont(14, .bold)).foregroundStyle(SplitPal.text)
                Spacer()
                Text("汇总").font(splitFont(13, .semibold)).foregroundStyle(SplitPal.text)
                    .padding(.horizontal, 14).frame(height: 30)
                    .background(Capsule().fill(SplitPal.card))
            }
            .frame(height: 34)
            .padding(.top, 8)

            HStack(spacing: 14) {
                Text("2026年6月").font(splitFont(16, .semibold)).foregroundStyle(SplitPal.text)
                Spacer()
                SplitChevron(left: true)
                SplitChevron(left: false)
            }
            .frame(height: 28)
            .padding(.top, 12)

            HStack(spacing: 0) {
                ForEach(0..<7, id: \.self) { c in
                    Text(Self.letters[c]).font(splitFont(11, .semibold)).foregroundStyle(SplitPal.sub.opacity(0.8))
                        .frame(maxWidth: .infinity)
                }
            }
            .frame(height: 20)
            .padding(.top, 6)

            // elastic grid: one row at rest, five when unfolded
            ZStack(alignment: .top) {
                ForEach(0..<5, id: \.self) { r in
                    let isSel = r == SplitStage.selRow
                    let dist = Double(abs(r - SplitStage.selRow))
                    let vis = isSel ? 1.0 : smooth(eo * 1.5 - dist * 0.22)
                    HStack(spacing: 0) {
                        ForEach(0..<7, id: \.self) { c in
                            SplitDayCell(day: r * 7 + c + 1)
                        }
                    }
                    .frame(height: SplitStage.rowH)
                    .scaleEffect(isSel ? 1 : 0.9 + 0.1 * vis)
                    .opacity(vis)
                    .offset(y: Double(r) * rh - Double(SplitStage.selRow) * rh * (1 - eo) + (rh - SplitStage.rowH) / 2)
                }
            }
            .frame(height: max(SplitStage.rowH, gridH), alignment: .top)
            .clipped()
        }
        .padding(.horizontal, 20)
    }
}

struct SplitChevron: View {
    let left: Bool
    var body: some View {
        Path { p in
            p.move(to: CGPoint(x: left ? 7 : 3, y: 1))
            p.addLine(to: CGPoint(x: left ? 2 : 8, y: 6))
            p.addLine(to: CGPoint(x: left ? 7 : 3, y: 11))
        }
        .stroke(SplitPal.text.opacity(0.7), style: StrokeStyle(lineWidth: 1.8, lineCap: .round, lineJoin: .round))
        .frame(width: 10, height: 12)
    }
}

struct SplitDayCell: View {
    let day: Int
    var body: some View {
        let inMonth = day <= 30
        let label = inMonth ? day : day - 30
        let sel = day == 18
        VStack(spacing: 3) {
            ZStack {
                if sel {
                    Circle().fill(SplitPal.accent)
                        .shadow(color: SplitPal.accent.opacity(0.35), radius: 5, y: 2)
                }
                Text("\(label)").font(splitFont(14, sel ? .bold : .medium))
                    .foregroundStyle(sel ? Color.white : (inMonth ? SplitPal.text : SplitPal.sub.opacity(0.45)))
            }
            .frame(width: 30, height: 30)
            Circle()
                .fill(sel ? SplitPal.accent : SplitPal.text.opacity(0.55))
                .frame(width: 4, height: 4)
                .opacity(SplitCalendarTop.dots.contains(day) ? 1 : 0)
        }
        .frame(maxWidth: .infinity)
    }
}

// MARK: - Home / bottom

struct SplitHomeBottom: View {
    let p: Double

    static let tiles: [(String, Color, String)] = [
        ("收入", SplitPal.teal, "circle.grid.2x2.fill"),
        ("定金", SplitPal.accent, "square.stack.fill"),
        ("发票", SplitPal.sky, "doc.text.fill"),
        ("分析", SplitPal.violet, "chart.bar.fill"),
        ("提现", SplitPal.amber, "arrow.up.right")
    ]
    static let rows: [(String, String, String, String, Bool)] = [
        ("10:00", "林米拉", "首次咨询", "280", true),
        ("12:30", "奥安塞", "复诊", "90", true),
        ("15:00", "卡朱诺", "皮肤咨询", "420", false),
        ("17:30", "林佩特", "咨询", "免费", true)
    ]

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            HStack(spacing: 0) {
                ForEach(0..<5, id: \.self) { i in
                    let t = Self.tiles[i]
                    VStack(spacing: 7) {
                        ZStack {
                            RoundedRectangle(cornerRadius: 14, style: .continuous)
                                .fill(LinearGradient(colors: [t.1.opacity(0.82), t.1], startPoint: .top, endPoint: .bottom))
                            Image(systemName: t.2).font(.system(size: 17, weight: .bold)).foregroundStyle(.white)
                        }
                        .frame(width: 46, height: 46)
                        .shadow(color: t.1.opacity(0.28), radius: 6, y: 3)
                        Text(t.0).font(splitFont(11, .medium)).foregroundStyle(SplitPal.sub)
                    }
                    .frame(maxWidth: .infinity)
                    .offset(y: p * Double(i) * 5)
                }
            }
            .padding(.top, 6)

            HStack(spacing: 6) {
                Text("今天").font(splitFont(11, .bold)).kerning(1.3).foregroundStyle(SplitPal.sub)
                Circle().fill(SplitPal.sub).frame(width: 3, height: 3)
                Text("4 场预约").font(splitFont(11, .bold)).kerning(1.3).foregroundStyle(SplitPal.sub)
            }
            .padding(.top, 22).padding(.horizontal, 8)

            ForEach(0..<4, id: \.self) { i in
                let r = Self.rows[i]
                VStack(spacing: 0) {
                    HStack(alignment: .top, spacing: 0) {
                        Text(r.0).font(splitFont(14, .semibold)).foregroundStyle(SplitPal.text)
                            .frame(width: 62, alignment: .leading)
                        VStack(alignment: .leading, spacing: 4) {
                            Text(r.1).font(splitFont(15, .semibold)).foregroundStyle(SplitPal.text)
                            Text(r.2).font(splitFont(12, .medium)).foregroundStyle(SplitPal.sub)
                        }
                        Spacer()
                        VStack(alignment: .trailing, spacing: 5) {
                            Text(r.3).font(splitFont(15, .bold)).foregroundStyle(SplitPal.text)
                            HStack(spacing: 4) {
                                Circle().fill(r.4 ? SplitPal.teal : SplitPal.amber).frame(width: 6, height: 6)
                                Text(r.4 ? "已确认" : "待确认").font(splitFont(11, .semibold))
                                    .foregroundStyle(r.4 ? SplitPal.teal : SplitPal.amber)
                            }
                        }
                    }
                    .frame(height: 62)
                    Rectangle().fill(SplitPal.line).frame(height: 1).opacity(i < 3 ? 1 : 0)
                }
                .padding(.horizontal, 8)
                .offset(y: p * Double(i + 1) * 9)
            }
            .padding(.top, 6)
        }
        .padding(.horizontal, 14)
    }
}

// MARK: - Calendar / bottom (day timeline)

struct SplitDayBottom: View {
    let lift: Double
    let time: Double
    static let hours = ["09:00", "10:00", "11:00", "12:00", "13:00", "14:00", "15:00"]
    static let hourH = 58.0

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            HStack {
                Text("今天共 ").font(splitFont(14, .medium)).foregroundStyle(SplitPal.sub)
                + Text("5 小时 30 分").font(splitFont(14, .bold)).foregroundStyle(SplitPal.text)
                Spacer()
                Text("今天").font(splitFont(13, .semibold)).foregroundStyle(SplitPal.accent)
            }
            .frame(height: 30)
            .padding(.horizontal, 8)

            ZStack(alignment: .topLeading) {
                ForEach(0..<Self.hours.count, id: \.self) { i in
                    HStack(spacing: 10) {
                        Text(Self.hours[i]).font(splitFont(11, .medium)).foregroundStyle(SplitPal.sub)
                            .frame(width: 40, alignment: .leading)
                        Rectangle().fill(SplitPal.line).frame(height: 1)
                    }
                    .frame(height: 14)
                    .offset(y: Double(i) * Self.hourH)
                }
                SplitEventCard(name: "林米拉", sub: "首次咨询", price: "280", tint: SplitPal.teal, tag: "已确认")
                    .frame(height: Self.hourH * 1.5 - 8)
                    .padding(.leading, 52)
                    .offset(y: Self.hourH * 1 + 11)
                SplitEventCard(name: "奥安塞", sub: "复诊", price: "90", tint: SplitPal.violet, tag: "已确认")
                    .frame(height: Self.hourH * 1.0 - 8)
                    .padding(.leading, 52)
                    .offset(y: Self.hourH * 3.5 + 11)
                // "now" needle
                HStack(spacing: 0) {
                    let k = (time / 1.1).truncatingRemainder(dividingBy: 1)
                    ZStack {
                        Circle().fill(SplitPal.accent.opacity(0.35 * (1 - k)))
                            .frame(width: 8 + 20 * k, height: 8 + 20 * k)
                        Circle().fill(SplitPal.accent).frame(width: 8, height: 8)
                    }
                    .frame(width: 8, height: 8)
                    Rectangle().fill(SplitPal.accent).frame(height: 1.5)
                }
                .padding(.leading, 44)
                .offset(y: Self.hourH * 0.62 + 3)
            }
            .padding(.top, 10)
            .padding(.horizontal, 8)
            .offset(y: -lift * 10)
        }
        .padding(.horizontal, 14)
    }
}

struct SplitEventCard: View {
    let name: String, sub: String, price: String
    let tint: Color
    let tag: String
    var body: some View {
        HStack(alignment: .top, spacing: 10) {
            Capsule().fill(tint).frame(width: 4)
            VStack(alignment: .leading, spacing: 4) {
                Text(name).font(splitFont(15, .semibold)).foregroundStyle(SplitPal.text)
                Text(sub).font(splitFont(12, .medium)).foregroundStyle(SplitPal.sub)
            }
            Spacer()
            VStack(alignment: .trailing, spacing: 5) {
                Text(price).font(splitFont(15, .bold)).foregroundStyle(SplitPal.text)
                HStack(spacing: 4) {
                    Circle().fill(tint).frame(width: 6, height: 6)
                    Text(tag).font(splitFont(11, .semibold)).foregroundStyle(tint)
                }
            }
        }
        .padding(.vertical, 10).padding(.leading, 8).padding(.trailing, 14)
        .background(RoundedRectangle(cornerRadius: 16, style: .continuous).fill(tint.opacity(0.10)))
    }
}

// MARK: - Tab bar

struct SplitTabBar: View {
    let p: Double
    let width: CGFloat
    static let icons = ["house.fill", "calendar", "person.2.fill", "chart.pie.fill", "gearshape.fill"]

    var body: some View {
        let cell = width / 5
        ZStack(alignment: .topLeading) {
            SplitPal.sheet
            Rectangle().fill(SplitPal.line).frame(height: 1)
            HStack(spacing: 0) {
                ForEach(0..<5, id: \.self) { i in
                    let on = i == 0 ? 1 - clamp01(p) : (i == 1 ? clamp01(p) : 0)
                    ZStack {
                        Image(systemName: Self.icons[i]).foregroundStyle(SplitPal.sub.opacity(0.7)).opacity(1 - on)
                        Image(systemName: Self.icons[i]).foregroundStyle(SplitPal.text).opacity(on)
                    }
                    .font(.system(size: 19, weight: .semibold))
                    .scaleEffect(1 + 0.1 * on)
                    .frame(width: cell, height: 50)
                }
            }
            .padding(.top, 6)
            // travelling indicator, stretches while in flight
            let stretch = 1 + 2.2 * (p * (1 - p) > 0 ? p * (1 - p) * 4 : 0) * 0.35
            Capsule().fill(SplitPal.accent)
                .frame(width: 18 * stretch, height: 4)
                .offset(x: cell * 0.5 + cell * p - 9 * stretch, y: -2)
        }
        .frame(width: width, height: 86)
    }
}
