import SwiftUI

// 需要 iOS 17 及以上
import MetalKit
import UIKit

/// 液态玻璃底栏：整个画面是一个运行时编译的 Metal 着色器——底栏、抬起的放大镜、右边的「+」都是会折射的真玻璃
///（边缘弯折、色散、放大），下面压着一页彩色内容。5.5 秒自动循环：按住拖动放大镜划过标签 → 点标签 → 「+」变成工具抽屉 → 关上；
/// 用户可以拖动 / 点底栏、点「+」、点工具或空白处关上，停手 3.5 秒接着演示。着色器、弹簧、时序照搬参考实现，文字换成中文
struct LiquidGlassTabBar: View {
    @State private var engine = LensEngine()
    @State private var isDown = false

    var body: some View {
        GeometryReader { geo in
            let L = LensLayout(geo.size)
            ZStack {
                LensMetalView(engine: engine)
                Color.clear
                    .contentShape(Rectangle())
                    .gesture(
                        DragGesture(minimumDistance: 0, coordinateSpace: .local)
                            .onChanged { v in
                                if !isDown {
                                    isDown = true
                                    engine.down(v.location, L)
                                } else {
                                    engine.move(v.location, L)
                                }
                            }
                            .onEnded { _ in
                                isDown = false
                                engine.up(CACurrentMediaTime())
                            }
                    )
            }
        }
        .background(Color.black)
    }
}

struct LensMetalView: UIViewRepresentable {
    let engine: LensEngine

    func makeCoordinator() -> LensRenderer { LensRenderer(engine: engine) }

    func makeUIView(context: Context) -> MTKView {
        let v = MTKView(frame: .zero, device: context.coordinator.device)
        v.colorPixelFormat = .bgra8Unorm
        v.framebufferOnly = true
        v.preferredFramesPerSecond = 60
        v.isPaused = false
        v.enableSetNeedsDisplay = false
        v.isOpaque = true
        v.isUserInteractionEnabled = false
        v.clearColor = MTLClearColor(red: 0, green: 0, blue: 0, alpha: 1)
        v.delegate = context.coordinator
        return v
    }

    func updateUIView(_ uiView: MTKView, context: Context) {}
}


// MARK: - Spring

struct LensSpring {
    var x: Double
    var v: Double = 0
    var target: Double
    var k: Double
    var c: Double
    init(_ x: Double, k: Double, c: Double) {
        self.x = x; self.target = x; self.k = k; self.c = c
    }
    mutating func step(_ dt: Double) {
        let a = -k * (x - target) - c * v
        v += a * dt
        x += v * dt
    }
}

private func clamp01(_ v: Double) -> Double { min(1, max(0, v)) }
private func smooth(_ v: Double) -> Double { let t = clamp01(v); return t * t * (3 - 2 * t) }

// MARK: - LensLayout

struct LensLayout {
    let size: CGSize
    let s: CGFloat
    let phone: CGRect
    let bezel: CGFloat
    let screen: CGRect
    let bar: CGRect
    let plusC: CGPoint
    let plusR: CGFloat
    let tabPad: CGFloat
    let tabW: CGFloat
    let panelH: CGFloat
    let rowH: CGFloat
    let panelTopPad: CGFloat

    init(_ size: CGSize) {
        self.size = size
        let s = min(size.width / 393, size.height / 852)
        self.s = s
        bezel = 13 * s
        screen = CGRect(origin: .zero, size: size)          // 整块视图就是屏幕（参考实现外面还画了一部手机，这里去掉）
        phone = screen.insetBy(dx: -bezel, dy: -bezel)
        let m: CGFloat = 15 * s
        let bh: CGFloat = 54 * s
        plusR = bh / 2
        plusC = CGPoint(x: screen.maxX - m - bh / 2, y: screen.maxY - m - bh / 2)
        let barX0 = screen.minX + m
        let barX1 = plusC.x - plusR - 9 * s
        bar = CGRect(x: barX0, y: screen.maxY - m - bh, width: barX1 - barX0, height: bh)
        tabPad = 5 * s
        tabW = (bar.width - 2 * tabPad) / 4
        rowH = 56 * s
        panelTopPad = 14 * s
        panelH = panelTopPad + rowH * 3 + 2 * s
    }

    func tabCenter(_ i: Double) -> CGPoint {
        CGPoint(x: bar.minX + tabPad + tabW * (CGFloat(i) + 0.5), y: bar.midY)
    }
    func tabIndex(x: CGFloat) -> Double {
        Double((x - bar.minX - tabPad) / tabW - 0.5)
    }
    var panelFull: CGRect {
        CGRect(x: bar.minX, y: bar.maxY - panelH, width: bar.width, height: panelH)
    }
    func tileCenter(_ i: Int) -> CGPoint {
        let col = i % 4, row = i / 4
        let padX: CGFloat = 7 * s
        let colW = (bar.width - 2 * padX) / 4
        let p = panelFull
        return CGPoint(x: p.minX + padX + colW * (CGFloat(col) + 0.5),
                       y: p.minY + panelTopPad + rowH * CGFloat(row) + 17 * s)
    }
}

// MARK: - LensEngine

final class LensEngine {
    static let loop: Double = 5.5

    var sel = LensSpring(0, k: 230, c: 22)
    var lift = LensSpring(0, k: 340, c: 27)
    var open = LensSpring(0, k: 150, c: 15)
    var plusPress = LensSpring(0, k: 520, c: 30)
    var titleT = LensSpring(1, k: 130, c: 23)
    var tilePress: [LensSpring] = (0..<11).map { _ in LensSpring(0, k: 420, c: 30) }

    var selected = 0
    var titleFrom = 0
    var titleTo = 0
    var isOpen = false

    // auto script
    var auto = true
    var cycle: Double = 0
    var clock: Double = 0
    var nextEvent = 0
    var autoDragging = false
    var last: Double? = nil

    // user
    enum Mode { case none, bar, plus, tile(Int), outside }
    var touching = false
    var mode: Mode = .none
    var lastUser: Double = -1000

    // (time, code)
    let events: [(Double, Int)] = [
        (0.30, 1),   // finger down on Home -> lens lifts
        (1.66, 2),   // release on Notifications
        (2.12, 3),   // tap Apps
        (2.30, 4),
        (2.70, 5),   // tap Home
        (2.88, 4),
        (3.16, 6),   // press +
        (3.28, 7),   // open
        (4.42, 6),   // press x
        (4.54, 8),   // close
    ]

    func dragPos(_ p: Double) -> Double {
        if p < 1.12 { return 3 * smooth((p - 0.46) / 0.58) }
        return 3 - smooth((p - 1.16) / 0.36)
    }

    func select(_ i: Int) {
        selected = i
        sel.target = Double(i)
        if titleTo != i {
            titleFrom = titleTo
            titleTo = i
            titleT.x = 0; titleT.v = 0; titleT.target = 1
        }
    }

    func setOpen(_ o: Bool) {
        isOpen = o
        open.target = o ? 1 : 0
        open.c = o ? 14.5 : 19
    }

    func fire(_ code: Int) {
        switch code {
        case 1:
            autoDragging = true
            lift.target = 1
            sel.k = 420; sel.c = 30
        case 2:
            autoDragging = false
            lift.target = 0
            sel.k = 230; sel.c = 22
            select(2)
        case 3:
            lift.target = 0.6; select(3)
        case 4:
            lift.target = 0
        case 5:
            lift.target = 0.6; select(0)
        case 6:
            plusPress.target = 1
        case 7:
            plusPress.target = 0; setOpen(true)
        case 8:
            plusPress.target = 0; setOpen(false)
        default: break
        }
    }

    func update(_ now: Double) {
        guard let l = last else { last = now; return }
        var dt = now - l
        last = now
        if dt <= 0 { return }
        dt = min(dt, 0.1)
        clock += dt

        if !auto && !touching && now - lastUser > 3.5 {
            // resume the show
            auto = true
            cycle = -0.9
            nextEvent = 0
            autoDragging = false
            lift.target = 0
            plusPress.target = 0
            sel.k = 230; sel.c = 22
            select(0)
            setOpen(false)
        }

        if auto {
            cycle += dt
            if cycle >= LensEngine.loop {
                while nextEvent < events.count { fire(events[nextEvent].1); nextEvent += 1 }
                cycle -= LensEngine.loop
                nextEvent = 0
            }
            while nextEvent < events.count && events[nextEvent].0 <= cycle {
                fire(events[nextEvent].1)
                nextEvent += 1
            }
            if autoDragging { sel.target = dragPos(cycle) }
        }

        let n = max(1, Int((dt * 240).rounded(.up)))
        let h = dt / Double(n)
        for _ in 0..<n {
            sel.step(h); lift.step(h); open.step(h); plusPress.step(h); titleT.step(h)
            for i in 0..<tilePress.count { tilePress[i].step(h) }
        }
    }

    // MARK: touches

    func stopAuto() {
        if auto {
            auto = false
            autoDragging = false
            lift.target = 0
            plusPress.target = 0
            sel.k = 230; sel.c = 22
            sel.target = Double(selected)
        }
    }

    func down(_ p: CGPoint, _ L: LensLayout) {
        stopAuto()
        touching = true
        let dx = p.x - L.plusC.x, dy = p.y - L.plusC.y
        if dx * dx + dy * dy < (L.plusR + 10 * L.s) * (L.plusR + 10 * L.s) {
            mode = .plus
            plusPress.target = 1
            return
        }
        if isOpen {
            if L.panelFull.contains(p) {
                var best = -1
                var bd: CGFloat = 30 * L.s
                for i in 0..<11 {
                    let c = L.tileCenter(i)
                    let d = hypot(p.x - c.x, p.y - (c.y + 6 * L.s))
                    if d < bd { bd = d; best = i }
                }
                if best >= 0 {
                    mode = .tile(best)
                    tilePress[best].target = 1
                } else { mode = .none }
            } else {
                mode = .outside
            }
            return
        }
        if L.bar.insetBy(dx: -8 * L.s, dy: -12 * L.s).contains(p) {
            mode = .bar
            lift.target = 1
            sel.k = 420; sel.c = 30
            sel.target = min(3, max(0, L.tabIndex(x: p.x)))
        } else {
            mode = .none
        }
    }

    func move(_ p: CGPoint, _ L: LensLayout) {
        if case .bar = mode {
            sel.target = min(3.12, max(-0.12, L.tabIndex(x: p.x)))
        }
    }

    func up(_ now: Double) {
        touching = false
        lastUser = now
        switch mode {
        case .bar:
            lift.target = 0
            sel.k = 230; sel.c = 22
            let i = min(3, max(0, Int(sel.target.rounded())))
            if i != selected { UISelectionFeedbackGenerator().selectionChanged() }   // 原版没有震动，这里加上
            select(i)
        case .plus:
            plusPress.target = 0
            setOpen(!isOpen)
            UIImpactFeedbackGenerator(style: .light).impactOccurred()
        case .tile(let i):
            tilePress[i].target = 0
            setOpen(false)
        case .outside:
            setOpen(false)
        case .none: break
        }
        mode = .none
    }
}

// MARK: - Content

private let tabIcons = ["house", "tray", "bell", "square.stack.3d.up"]
private let tabTitles = ["首页", "收件箱", "通知", "应用"]
private let tileIcons = ["scissors", "crop", "wand.and.stars", "textformat", "music.note", "hare",
                 "square.on.square", "arrow.uturn.backward", "square.and.arrow.up", "bookmark", "trash"]
private let tileNames = ["剪辑", "裁剪", "增强", "文字", "音频", "变速",
                 "复制", "撤销", "分享", "保存", "删除"]

private func ui(_ hex: UInt32, _ a: CGFloat = 1) -> UIColor {
    UIColor(red: CGFloat((hex >> 16) & 0xFF) / 255,
            green: CGFloat((hex >> 8) & 0xFF) / 255,
            blue: CGFloat(hex & 0xFF) / 255,
            alpha: a)
}

// MARK: - CoreGraphics painters (textures)

private func drawText(_ str: String, x: CGFloat, y: CGFloat, size: CGFloat, weight: UIFont.Weight,
              color: UIColor, align: Int = 0) {
    let a: [NSAttributedString.Key: Any] = [
        .font: UIFont.systemFont(ofSize: size, weight: weight),
        .foregroundColor: color,
    ]
    let ns = str as NSString
    let sz = ns.size(withAttributes: a)
    let ox = align == 1 ? x - sz.width / 2 : (align == 2 ? x - sz.width : x)
    ns.draw(at: CGPoint(x: ox, y: y), withAttributes: a)
}

private func drawSymbol(_ name: String, cx: CGFloat, cy: CGFloat, pt: CGFloat,
                weight: UIImage.SymbolWeight, color: UIColor) {
    let cfg = UIImage.SymbolConfiguration(pointSize: pt, weight: weight)
    guard let img = UIImage(systemName: name, withConfiguration: cfg)?
        .withTintColor(color, renderingMode: .alwaysOriginal) else { return }
    img.draw(at: CGPoint(x: cx - img.size.width / 2, y: cy - img.size.height / 2))
}

private func fillGrad(_ c: CGContext, _ r: CGRect, _ cols: [UInt32], vertical: Bool = false) {
    let cg = cols.map { ui($0).cgColor } as CFArray
    guard let g = CGGradient(colorsSpace: CGColorSpace(name: CGColorSpace.sRGB), colors: cg, locations: nil) else { return }
    c.drawLinearGradient(g, start: CGPoint(x: r.minX, y: r.minY),
                         end: CGPoint(x: vertical ? r.minX : r.maxX, y: r.maxY),
                         options: [.drawsBeforeStartLocation, .drawsAfterEndLocation])
}

private func artCard(_ c: CGContext, _ r: CGRect, _ rad: CGFloat, _ cols: [UInt32], motif: Int,
             title: String? = nil, sub: String? = nil) {
    c.saveGState()
    UIBezierPath(roundedRect: r, cornerRadius: rad).addClip()
    fillGrad(c, r, cols)
    c.translateBy(x: r.minX, y: r.minY)
    let w = r.width, h = r.height
    switch motif {
    case 0: // sun + hills
        c.setFillColor(ui(0xFFF3B0, 0.95).cgColor)
        c.fillEllipse(in: CGRect(x: w * 0.60, y: h * 0.14, width: h * 0.44, height: h * 0.44))
        let hill: [UInt32] = [0x7A1FA2, 0x4A148C, 0x2A0845]
        for k in 0..<3 {
            let p = CGMutablePath()
            p.move(to: CGPoint(x: 0, y: h))
            var x: CGFloat = 0
            while x <= w + 4 {
                let y = h * (0.56 + 0.13 * CGFloat(k)) + sin(x * 0.034 + CGFloat(k) * 1.9) * h * 0.075
                p.addLine(to: CGPoint(x: x, y: y))
                x += 4
            }
            p.addLine(to: CGPoint(x: w, y: h))
            p.closeSubpath()
            c.addPath(p)
            c.setFillColor(ui(hill[k], 0.55 + 0.15 * CGFloat(k)).cgColor)
            c.fillPath()
        }
    case 1: // rings
        c.setStrokeColor(ui(0xFFFFFF, 0.62).cgColor)
        c.setLineWidth(h * 0.04)
        for k in 1...7 {
            let rr = CGFloat(k) * h * 0.115
            c.strokeEllipse(in: CGRect(x: w * 0.70 - rr, y: h * 0.34 - rr, width: rr * 2, height: rr * 2))
        }
    case 2: // diagonal stripes
        c.saveGState()
        c.rotate(by: -0.62)
        c.setFillColor(ui(0xFFFFFF, 0.30).cgColor)
        var x = -w * 1.5
        while x < w * 2 {
            c.fill(CGRect(x: x, y: -w, width: 10, height: w * 3 + h))
            x += 23
        }
        c.restoreGState()
    case 3: // star field + moon
        c.setFillColor(ui(0xFFFFFF, 0.85).cgColor)
        var gy: CGFloat = 12
        var row = 0
        while gy < h * 0.62 {
            var gx: CGFloat = 12 + (row % 2 == 0 ? 0 : 8)
            while gx < w - 6 {
                c.fillEllipse(in: CGRect(x: gx - 2.4, y: gy - 2.4, width: 4.8, height: 4.8))
                gx += 16
            }
            gy += 14
            row += 1
        }
        c.setFillColor(ui(0xFFE680, 1).cgColor)
        c.fillEllipse(in: CGRect(x: w * 0.74, y: h * 0.16, width: h * 0.40, height: h * 0.40))
    case 4: // blobs
        c.setFillColor(ui(0xE8FF6A, 0.95).cgColor)
        c.fillEllipse(in: CGRect(x: w * 0.06, y: h * 0.06, width: h * 0.52, height: h * 0.52))
        c.setFillColor(ui(0xFFFFFF, 0.55).cgColor)
        c.fillEllipse(in: CGRect(x: w * 0.56, y: h * 0.10, width: h * 0.36, height: h * 0.36))
        c.setFillColor(ui(0x053B2C, 0.60).cgColor)
        c.fillEllipse(in: CGRect(x: w * 0.36, y: h * 0.44, width: h * 0.62, height: h * 0.62))
    default: // waves
        c.setStrokeColor(ui(0xFFFFFF, 0.68).cgColor)
        c.setLineWidth(3.6)
        for k in 0..<6 {
            let p = CGMutablePath()
            var x: CGFloat = -4
            var first = true
            while x <= w + 4 {
                let y = h * (0.14 + 0.115 * CGFloat(k)) + sin(x * 0.085 + CGFloat(k) * 1.1) * 6.5
                if first { p.move(to: CGPoint(x: x, y: y)); first = false } else { p.addLine(to: CGPoint(x: x, y: y)) }
                x += 3
            }
            c.addPath(p)
            c.strokePath()
        }
    }
    if let t = title {
        if let sb = sub {
            drawText(t, x: 13, y: h - 43, size: 15.5, weight: .bold, color: .white)
            drawText(sb, x: 13, y: h - 23, size: 11, weight: .medium, color: ui(0xFFFFFF, 0.88))
        } else {
            drawText(t, x: 13, y: h - 30, size: 15, weight: .bold, color: .white)
        }
    }
    c.restoreGState()
}

private let vivid: [[UInt32]] = [
    [0xFF8A3D, 0xFF2D78], [0x12C2A9, 0x1E5BFF], [0xFFD23D, 0xFF6A1A], [0x7B3DFF, 0x19B5FF],
    [0xFF4D6D, 0xA5179E], [0x3DDC84, 0x0A7F6B], [0x1B2A8A, 0x19B5FF], [0xFFB347, 0xFF4E62],
]

/// One page of feed content, drawn in nominal 324 x 960 units.
private func drawPage(_ c: CGContext, _ page: Int) {
    let W: CGFloat = 324, H: CGFloat = 960
    c.setFillColor(ui(0xF2F2F5).cgColor)
    c.fill(CGRect(x: 0, y: 0, width: W, height: H))
    let ink = ui(0x111114)
    let gray = ui(0x6B6B76)

    switch page {
    case 0:
        drawText("早上好", x: 18, y: 212, size: 23, weight: .bold, color: ink)
        drawText("今天给你挑的", x: 18, y: 242, size: 13, weight: .medium, color: gray)
        artCard(c, CGRect(x: 16, y: 270, width: 292, height: 166), 26, [0xFFB03D, 0xFF3D77, 0x7B3DFF], motif: 0,
                title: "海边的早晨", sub: "12 张照片  ·  今天更新")
        artCard(c, CGRect(x: 16, y: 448, width: 140, height: 128), 24, vivid[1], motif: 1, title: "潮汐池")
        artCard(c, CGRect(x: 168, y: 448, width: 140, height: 128), 24, vivid[2], motif: 2, title: "柠檬实验室")
        artCard(c, CGRect(x: 16, y: 588, width: 292, height: 120), 26, vivid[6], motif: 3,
                title: "夜骑", sub: "环线 8.4 公里  ·  42 分钟")
        artCard(c, CGRect(x: 16, y: 720, width: 140, height: 150), 24, vivid[4], motif: 5, title: "花开")
        artCard(c, CGRect(x: 168, y: 720, width: 140, height: 150), 24, vivid[5], motif: 4, title: "蕨类小径")
        artCard(c, CGRect(x: 16, y: 882, width: 292, height: 120), 26, vivid[7], motif: 2, title: nil)
    case 1:
        drawText("收件箱", x: 18, y: 212, size: 23, weight: .bold, color: ink)
        drawText("6 个未读对话", x: 18, y: 242, size: 13, weight: .medium, color: gray)
        let names = ["林米拉", "工作室笔记", "朴西奥", "周末小队", "昆艾达", "印刷店", "伊藤六月", "登山俱乐部", "诺尔"]
        let lines = ["发给你新的配色了", "第三版草稿可以看了", "周五的午饭还约吗？",
                     "徒步的打包清单", "很喜欢上一组照片", "你的订单已发货",
                     "落地了给我打电话", "六点日出集合", "谢谢你的反馈"]
        var y: CGFloat = 272
        for i in 0..<9 {
            let cols = vivid[(i * 3 + 1) % vivid.count]
            let r = CGRect(x: 16, y: y, width: 292, height: 72)
            c.saveGState()
            UIBezierPath(roundedRect: r, cornerRadius: 22).addClip()
            c.setFillColor(UIColor.white.cgColor); c.fill(r)
            c.setFillColor(ui(cols[0], 0.20).cgColor); c.fill(r)
            fillGrad(c, CGRect(x: r.maxX - 76, y: r.minY, width: 76, height: r.height), cols)
            c.setFillColor(ui(0xFFFFFF, 0.35).cgColor)
            c.fillEllipse(in: CGRect(x: r.maxX - 58, y: r.minY + 16, width: 40, height: 40))
            c.restoreGState()
            c.saveGState()
            let av = CGRect(x: r.minX + 12, y: r.minY + 14, width: 44, height: 44)
            UIBezierPath(ovalIn: av).addClip()
            fillGrad(c, av, cols)
            c.restoreGState()
            drawText(String(names[i].prefix(1)), x: av.midX, y: av.minY + 10, size: 19, weight: .bold, color: .white, align: 1)
            drawText(names[i], x: r.minX + 68, y: r.minY + 16, size: 15, weight: .semibold, color: ink)
            drawText(lines[i], x: r.minX + 68, y: r.minY + 38, size: 12, weight: .regular, color: gray)
            y += 82
        }
    case 2:
        drawText("最近", x: 18, y: 212, size: 23, weight: .bold, color: ink)
        drawText("昨天以来的全部动态", x: 18, y: 242, size: 13, weight: .medium, color: gray)
        let syms = ["heart.fill", "star.fill", "bolt.fill", "leaf.fill", "flame.fill", "moon.fill", "drop.fill", "sparkles"]
        let ts = ["你的帖子收到新的赞", "本周精选来了", "充电完成", "浇花提醒",
                  "连续 14 天", "准备睡觉的时间到了", "喝水目标达成", "三条新建议"]
        let ss = ["2 分钟前", "18 分钟前", "1 小时前", "2 小时前", "今天 9:20", "今天 8:05", "昨天", "昨天"]
        var y: CGFloat = 272
        for i in 0..<8 {
            let cols = vivid[(i * 5 + 3) % vivid.count]
            let r = CGRect(x: 16, y: y, width: 292, height: 78)
            c.saveGState()
            UIBezierPath(roundedRect: r, cornerRadius: 24).addClip()
            fillGrad(c, r, cols)
            c.setFillColor(ui(0xFFFFFF, 0.16).cgColor)
            c.fillEllipse(in: CGRect(x: r.maxX - 96, y: r.minY - 34, width: 130, height: 130))
            c.setFillColor(ui(0xFFFFFF, 0.28).cgColor)
            c.fillEllipse(in: CGRect(x: r.minX + 12, y: r.minY + 15, width: 48, height: 48))
            c.restoreGState()
            drawSymbol(syms[i], cx: r.minX + 36, cy: r.minY + 39, pt: 20, weight: .semibold, color: .white)
            drawText(ts[i], x: r.minX + 72, y: r.minY + 18, size: 15, weight: .bold, color: .white)
            drawText(ss[i], x: r.minX + 72, y: r.minY + 41, size: 12, weight: .medium, color: ui(0xFFFFFF, 0.88))
            y += 88
        }
    default:
        drawText("应用库", x: 18, y: 212, size: 23, weight: .bold, color: ink)
        drawText("18 个工具，按常用排序", x: 18, y: 242, size: 13, weight: .medium, color: gray)
        let syms = ["camera.fill", "map.fill", "music.note", "book.fill", "paintbrush.fill", "gamecontroller.fill",
                    "cloud.fill", "bicycle", "cup.and.saucer.fill", "globe", "pencil", "photo.fill",
                    "clock.fill", "gift.fill", "airplane", "leaf.fill", "star.fill", "bolt.fill"]
        let names = ["相机", "地图", "音乐", "图书", "画板", "游戏", "天气", "骑行", "咖啡",
                     "浏览", "笔记", "照片", "时钟", "礼物", "旅行", "花园", "收藏", "能量"]
        for i in 0..<18 {
            let col = CGFloat(i % 3), row = CGFloat(i / 3)
            let r = CGRect(x: 16 + col * 102, y: 272 + row * 120, width: 88, height: 88)
            c.saveGState()
            UIBezierPath(roundedRect: r, cornerRadius: 24).addClip()
            fillGrad(c, r, vivid[(i * 3 + i / 3) % vivid.count])
            c.setFillColor(ui(0xFFFFFF, 0.18).cgColor)
            c.fillEllipse(in: CGRect(x: r.minX - 20, y: r.minY - 40, width: 110, height: 80))
            c.restoreGState()
            drawSymbol(syms[i], cx: r.midX, cy: r.midY, pt: 32, weight: .semibold, color: .white)
            drawText(names[i], x: r.midX, y: r.maxY + 6, size: 12, weight: .semibold, color: ink, align: 1)
        }
    }
}

// MARK: - Shader

private let bootT = CACurrentMediaTime()
private func stamp(_ m: String) { print("T+\(Int((CACurrentMediaTime() - bootT) * 1000))ms \(m) up=\(Int(ProcessInfo.processInfo.systemUptime * 1000) % 100000)") }

private let shaderSource = #"""
#include <metal_stdlib>
using namespace metal;

struct VOut { float4 position [[position]]; };

vertex VOut vmain(uint vid [[vertex_id]]) {
    VOut o;
    float2 p = float2(float((vid << 1) & 2), float(vid & 2));
    o.position = float4(p * 2.0 - 1.0, 0.0, 1.0);
    return o;
}

struct U {
    float4 view;    // W, H, px per pt, s
    float4 phone;   // cx, cy, hw, hh
    float4 screen;  // cx, cy, hw, hh
    float4 panel;   // cx, cy, hw, hh (animated glass slab)
    float4 panelP;  // radius, o, oc, tabA
    float4 bar;     // minX, minY, w, h
    float4 plus;    // cx, cy, r, rot
    float4 lens;    // cx, cy, hw, hh
    float4 lensP;   // la, mag, rest, selX
    float4 feed;    // offA, offB, T, pageH
    float4 title;   // from, to, T, y
    float4 pfull;   // minX, minY, w, h
    float4 tileG;   // padX, colW, topPad, rowH
    float4 misc;    // tabScale, tabBlurPt, plusPress, tabPad
    float4 tp0;
    float4 tp1;
    float4 tp2;
};

#define FEEDP constant U &u, texture2d<float> fa, texture2d<float> fb, sampler sm
#define FEEDA u, fa, fb, sm
#define L1P FEEDP, texture2d<float> tabT, texture2d<float> tileT, texture2d<float> plusT
#define L1A FEEDA, tabT, tileT, plusT

static float3 hx(uint h) {
    return float3(float((h >> 16) & 255u), float((h >> 8) & 255u), float(h & 255u)) / 255.0;
}

static float sdRR(float2 p, float2 c, float2 hs, float r) {
    r = min(r, min(hs.x, hs.y));
    float2 q = abs(p - c) - hs + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

static float aa(float d, float px) { return clamp(0.5 - d * px, 0.0, 1.0); }

static float3 wall(float2 p, float2 sz, float s) {
    float uu = p.x / sz.x, v = p.y / sz.y;
    float2 a = float2(0.0, sz.y * 0.1), dir = float2(sz.x, -sz.y * 0.1);
    float g = clamp(dot(p - a, dir) / dot(dir, dir), 0.0, 1.0);
    float3 c = mix(hx(0xF0423Au), hx(0xFF6FA0u), smoothstep(0.0, 0.45, g));
    c = mix(c, hx(0x8E6BFFu), smoothstep(0.45, 0.72, g));
    c = mix(c, hx(0x4F63F5u), smoothstep(0.72, 1.0, g));
    const float b0[6] = {0.20, 0.33, 0.415, 0.49, 0.56, 0.64};
    const float b1[6] = {0.33, 0.43, 0.50, 0.565, 0.625, 0.685};
    const float am[6] = {0.020, 0.018, 0.016, 0.014, 0.014, 0.012};
    const float ph[6] = {0.4, 1.7, 2.6, 0.9, 3.3, 2.0};
    const uint cA[6] = {0xE8342Fu, 0xC02630u, 0x0A4424u, 0x15752Eu, 0x3CB22Fu, 0x86D92Bu};
    const uint cB[6] = {0xFF5E8Eu, 0xF0407Au, 0x0F5A2Cu, 0x23923Au, 0x58C631u, 0x9DE42Cu};
    float bl = 15.0 * s / sz.y;
    for (int i = 0; i < 6; i++) {
        float e = b0[i] + (b1[i] - b0[i]) * uu + am[i] * sin(uu * 5.2 + ph[i]);
        float m = smoothstep(-bl, bl, v - e);
        c = mix(c, mix(hx(cA[i]), hx(cB[i]), uu), m);
    }
    const float sx[4] = {0.30, 0.78, 0.36, 0.95};
    const float sy[4] = {0.800, 0.905, 0.985, 0.770};
    const float sh[4] = {0.070, 0.060, 0.050, 0.045};
    const float sa[4] = {0.85, 0.75, 0.90, 0.70};
    const uint sc[4] = {0xD8F94Eu, 0x7CCB22u, 0xE4FB62u, 0xC6F23Cu};
    float cr = cos(0.16), sr = sin(0.16);
    for (int i = 0; i < 4; i++) {
        float2 q = p - float2(sz.x * sx[i], sz.y * sy[i]);
        q = float2(q.x * cr - q.y * sr, q.x * sr + q.y * cr);
        float e = length(q / float2(sz.x * 0.62, sz.y * sh[i] * 0.5));
        c = mix(c, hx(sc[i]), (1.0 - smoothstep(0.45, 1.25, e)) * sa[i]);
    }
    float r = length(p - float2(sz.x * 0.5, sz.y * 0.55));
    c *= 1.0 - 0.22 * smoothstep(sz.y * 0.35, sz.y * 0.8, r);
    return c;
}

static float3 feedAt(float2 p, float lod, FEEDP) {
    float2 smin = u.screen.xy - u.screen.zw;
    float2 sz = float2(u.screen.z * 2.0, u.feed.w);
    float x = (p.x - smin.x) / sz.x;
    float3 c = fb.sample(sm, float2(x, (p.y - smin.y + u.feed.y) / sz.y), level(lod)).rgb;
    if (u.feed.z < 0.999) {
        float3 c0 = fa.sample(sm, float2(x, (p.y - smin.y + u.feed.x) / sz.y), level(lod)).rgb;
        c = mix(c0, c, u.feed.z);
    }
    return c;
}

static float3 feedBlur(float2 p, float r, FEEDP) {
    float lod = log2(max(1.0, r * u.view.z * 0.9));
    float k = r * 0.8;
    float3 c = feedAt(p, lod, FEEDA) * 0.28;
    c += feedAt(p + float2(k, k * 0.45), lod, FEEDA) * 0.18;
    c += feedAt(p + float2(-k * 0.45, k), lod, FEEDA) * 0.18;
    c += feedAt(p + float2(-k, -k * 0.45), lod, FEEDA) * 0.18;
    c += feedAt(p + float2(k * 0.45, -k), lod, FEEDA) * 0.18;
    return c;
}

static float sdGlass(float2 p, constant U &u) {
    float a = sdRR(p, u.panel.xy, u.panel.zw, u.panelP.x);
    float b = length(p - u.plus.xy) - u.plus.z;
    return min(a, b);
}

// Feed + refractive glass slab (bar / drawer / plus) + everything printed on the glass.
static float3 layer1(float2 p, bool chroma, L1P) {
    float s = u.view.w, px = u.view.z;
    float d = sdGlass(p, u);
    float3 outc = float3(0.0);
    if (d > -1.0) {
        outc = feedAt(p, 0.0, FEEDA);
        float ds = sdGlass(p - float2(0.0, 8.0 * s), u);
        float sh = 1.0 - smoothstep(-8.0 * s, 24.0 * s, ds);
        outc *= 1.0 - (0.26 + 0.08 * u.panelP.z) * sh * sh;
        outc *= 1.0 - 0.12 * (1.0 - smoothstep(0.0, 2.5 * s, d));
    }
    if (d >= 1.0) return outc;

    float2 e = float2(0.75, 0.0);
    float2 n = float2(sdGlass(p + e.xy, u) - sdGlass(p - e.xy, u),
                      sdGlass(p + e.yx, u) - sdGlass(p - e.yx, u));
    float nl = length(n);
    n = nl > 1e-4 ? n / nl : float2(0.0, -1.0);

    float oc = u.panelP.z;
    float bev = 17.0 * s;
    float x = 1.0 - clamp(-d / bev, 0.0, 1.0);
    float f = x * x;
    float K = 17.0 * s;
    float r = (1.5 + 2.6 * oc) * s;
    float3 g;
    if (chroma) {
        g.r = feedBlur(p - n * f * K * 0.82, r, FEEDA).r;
        g.g = feedBlur(p - n * f * K, r, FEEDA).g;
        g.b = feedBlur(p - n * f * K * 1.18, r, FEEDA).b;
    } else {
        g = feedBlur(p - n * f * K, r, FEEDA);
    }
    // body tint: stays highly transparent, gets a touch milkier as the drawer opens
    g = mix(g, float3(1.0), 0.10 + 0.20 * oc);
    // thickness: light pooling along the upper bevel, a darker caustic along the lower one
    g += 0.16 * x * x * clamp(-n.y, 0.0, 1.0);
    g *= 1.0 - 0.14 * x * x * x * clamp(n.y, 0.0, 1.0);
    // specular rim
    float rim = smoothstep(-1.7 * s, -0.3 * s, d);
    float spec = pow(abs(dot(n, normalize(float2(-0.55, -0.83)))), 2.5);
    g += rim * (0.20 + 0.75 * spec);
    float rim2 = smoothstep(-4.5 * s, -1.2 * s, d) * (1.0 - rim);
    g += rim2 * 0.10 * spec;
    g = clamp(g, 0.0, 1.0);

    float tabA = u.panelP.w;
    float3 ink = hx(0x111114u);

    // resting selection capsule
    float rest = u.lensP.z * tabA;
    if (rest > 0.01) {
        float dp = sdRR(p, u.lens.xy, u.lens.zw, 999.0);
        float a = aa(dp, px) * rest;
        g = mix(g, float3(0.07, 0.08, 0.11), 0.05 * a);
        g = mix(g, float3(1.0), 0.34 * a);
        g += smoothstep(-1.3 * s, -0.2 * s, dp) * a * 0.25;
        g = min(g, float3(1.0));
    }

    // tab icons
    if (tabA > 0.01) {
        float tabW = (u.bar.z - 2.0 * u.misc.w) / 4.0;
        float i = clamp(floor((p.x - u.bar.x - u.misc.w) / tabW), 0.0, 3.0);
        float2 ci = float2(u.bar.x + u.misc.w + tabW * (i + 0.5), u.bar.y + u.bar.w * 0.5);
        float near = clamp(1.0 - abs(u.lensP.w - i), 0.0, 1.0);
        float k = u.misc.x * (1.0 + 0.06 * near);
        float2 q = ci + (p - ci) / k;
        float2 uv = (q - u.bar.xy) / u.bar.zw;
        if (abs(q.x - ci.x) < tabW * 0.5 && uv.y > 0.0 && uv.y < 1.0) {
            float lod = log2(max(1.0, u.misc.y * px * 0.6));
            float a = tabT.sample(sm, uv, level(lod)).a * tabA * (0.82 + 0.18 * near);
            g = mix(g, ink, a);
        }
    }

    // drawer tiles
    float o = u.panelP.y;
    if (o > 0.02) {
        float dpn = sdRR(p, u.panel.xy, u.panel.zw, u.panelP.x);
        float2 lp = p - u.pfull.xy;
        float colf = floor((lp.x - u.tileG.x) / u.tileG.y);
        float rowf = floor((lp.y - u.tileG.z + 3.0 * s) / u.tileG.w);
        if (dpn < 0.0 && colf >= 0.0 && colf <= 3.0 && rowf >= 0.0 && rowf <= 2.0) {
            int idx = int(rowf) * 4 + int(colf);
            if (idx < 11) {
                float dl = ((2.0 - rowf) * 0.5 + (3.0 - colf) * 0.25) / 1.75;
                float local = clamp((o - dl * 0.34) / 0.66, 0.0, 1.25);
                float press = idx < 4 ? u.tp0[idx] : (idx < 8 ? u.tp1[idx - 4] : u.tp2[idx - 8]);
                float l1 = min(local, 1.0);
                float sc = (0.5 + 0.5 * local) * (1.0 - 0.1 * press);
                float2 c0 = u.pfull.xy + float2(u.tileG.x + u.tileG.y * (colf + 0.5),
                                                u.tileG.z + u.tileG.w * rowf + 17.0 * s);
                float2 q = c0 + (p - c0 - float2(0.0, (1.0 - l1) * 14.0 * s)) / sc;
                float2 cmin = u.pfull.xy + float2(u.tileG.x + u.tileG.y * colf,
                                                  u.tileG.z + u.tileG.w * rowf - 3.0 * s);
                if (q.x > cmin.x && q.x < cmin.x + u.tileG.y && q.y > cmin.y && q.y < cmin.y + u.tileG.w) {
                    float lod = log2(max(1.0, (1.0 - l1) * 7.0 * s * px * 0.6));
                    float4 t = tileT.sample(sm, (q - u.pfull.xy) / u.pfull.zw, level(lod));
                    float a = min(1.0, local * 1.2);
                    g = g * (1.0 - t.a * a) + t.rgb * a;
                }
            }
        }
    }

    // plus / close glyph
    {
        float2 lp = p - u.plus.xy;
        float pp = u.misc.z;
        if (length(lp) < u.plus.z) g = mix(g, float3(0.07, 0.08, 0.11), 0.08 * pp);
        float cr = cos(u.plus.w), sr = sin(u.plus.w);
        float2 q = float2(lp.x * cr + lp.y * sr, -lp.x * sr + lp.y * cr) / (1.0 - 0.1 * pp);
        float hb = 15.0 * s;
        if (abs(q.x) < hb && abs(q.y) < hb) {
            float a = plusT.sample(sm, q / (2.0 * hb) + 0.5).a;
            g = mix(g, ink, a);
        }
    }

    return mix(outc, g, aa(d, px));
}

static float titleA(float2 p, float row, float dy, float blurPt,
                    constant U &u, texture2d<float> tt, sampler sm) {
    float s = u.view.w;
    float2 l = float2(p.x - u.screen.x, p.y - (u.title.w + dy));
    float2 hsz = float2(110.0 * s, 15.0 * s);
    if (abs(l.x) >= hsz.x || abs(l.y) >= hsz.y) return 0.0;
    float2 uv = float2(l.x / (2.0 * hsz.x) + 0.5, (row + l.y / (2.0 * hsz.y) + 0.5) / 4.0);
    return tt.sample(sm, uv, level(log2(max(1.0, blurPt * u.view.z * 0.6)))).a;
}

fragment float4 fmain(VOut in [[stage_in]],
                      constant U &u [[buffer(0)]],
                      texture2d<float> fa [[texture(0)]],
                      texture2d<float> fb [[texture(1)]],
                      texture2d<float> tabT [[texture(2)]],
                      texture2d<float> tileT [[texture(3)]],
                      texture2d<float> plusT [[texture(4)]],
                      texture2d<float> titleT [[texture(5)]],
                      sampler sm [[sampler(0)]]) {
    float px = u.view.z, s = u.view.w;
    float2 p = in.position.xy / px;
    float2 sz = u.view.xy;

    float3 col = wall(p, sz, s);
    float dph = sdRR(p, u.phone.xy, u.phone.zw, 58.0 * s);
    float dsh = sdRR(p - float2(0.0, 14.0 * s), u.phone.xy, u.phone.zw, 58.0 * s);
    float psh = 1.0 - smoothstep(-10.0 * s, 46.0 * s, dsh);
    col *= 1.0 - 0.55 * psh * psh;

    if (dph < 1.0) {
        float3 body = hx(0x060607u);
        float rimb = smoothstep(-2.0 * s, -0.5 * s, dph);
        float sweep = 0.5 + 0.5 * sin(p.x * 0.012 + p.y * 0.007);
        body = mix(body, mix(hx(0x1C1C1Fu), hx(0x5E5E66u), sweep), rimb * 0.9);
        float inner = 1.0 - smoothstep(0.3 * s, 1.0 * s, abs(dph + 3.2 * s));
        body = mix(body, hx(0x26262Au), inner);
        col = mix(col, body, aa(dph, px));

        float dsc = sdRR(p, u.screen.xy, u.screen.zw, 0.0);
        if (dsc < 1.0) {
            float3 sc = layer1(p, true, L1A);

            // lifted magnifier lens
            float la = min(u.lensP.x, 1.0);
            if (la > 0.01) {
                float dl = sdRR(p, u.lens.xy, u.lens.zw, 999.0);
                float dls = sdRR(p - float2(0.0, 7.0 * s), u.lens.xy, u.lens.zw, 999.0);
                float sh = 1.0 - smoothstep(-9.0 * s, 17.0 * s, dls);
                float3 base = sc * (1.0 - 0.30 * la * sh * sh);
                if (dl < 1.0) {
                    float2 e = float2(0.75, 0.0);
                    float2 n = float2(
                        sdRR(p + e.xy, u.lens.xy, u.lens.zw, 999.0) - sdRR(p - e.xy, u.lens.xy, u.lens.zw, 999.0),
                        sdRR(p + e.yx, u.lens.xy, u.lens.zw, 999.0) - sdRR(p - e.yx, u.lens.xy, u.lens.zw, 999.0));
                    float nl = length(n);
                    n = nl > 1e-4 ? n / nl : float2(0.0, -1.0);
                    float bev = u.lens.w * 0.80;
                    float x = 1.0 - clamp(-dl / bev, 0.0, 1.0);
                    float f = x * x * x;
                    float K = u.lens.w * 0.80 * la;
                    float2 q0 = u.lens.xy + (p - u.lens.xy) / u.lensP.y;
                    float3 g;
                    g.r = layer1(q0 - n * f * K * 0.76, false, L1A).r;
                    g.g = layer1(q0 - n * f * K, false, L1A).g;
                    g.b = layer1(q0 - n * f * K * 1.24, false, L1A).b;
                    g = mix(g, float3(1.0), 0.04);
                    g += 0.20 * x * x * clamp(-n.y, 0.0, 1.0);
                    g *= 1.0 - 0.20 * x * x * x * clamp(n.y, 0.0, 1.0);
                    float rim = smoothstep(-1.9 * s, -0.35 * s, dl);
                    float spec = pow(abs(dot(n, normalize(float2(-0.55, -0.83)))), 2.0);
                    g += rim * (0.26 + 0.74 * spec);
                    float rim2 = smoothstep(-6.0 * s, -1.6 * s, dl) * (1.0 - rim);
                    g += rim2 * 0.16 * spec;
                    g = clamp(g, 0.0, 1.0);
                    sc = mix(base, mix(sc, g, la), aa(dl, px));
                } else {
                    sc = base;
                }
            }

            // nav fade + title
            float nav = 1.0 - smoothstep(116.0 * s, 150.0 * s, p.y);
            sc = mix(sc, hx(0xF2F2F5u), nav);
            float T = clamp(u.title.z, 0.0, 1.0);
            float ta = 0.0;
            if (T < 0.995) {
                ta = titleA(p, u.title.x, -7.0 * T * s, 5.0 * T * s, u, titleT, sm) * (1.0 - smoothstep(0.0, 1.0, T * 1.6));
            }
            float tb = titleA(p, u.title.y, 7.0 * (1.0 - T) * s, 5.0 * (1.0 - T) * s, u, titleT, sm)
                       * smoothstep(0.0, 1.0, T * 1.3 - 0.15);
            sc = mix(sc, hx(0x111114u), clamp(ta + tb, 0.0, 1.0));

            col = mix(col, sc, aa(dsc, px));
        }
    }
    return float4(col, 1.0);
}
"""#

// MARK: - LensRenderer

final class LensRenderer: NSObject, MTKViewDelegate {
    let engine: LensEngine
    let device: MTLDevice?
    var queue: MTLCommandQueue?
    var pipeline: MTLRenderPipelineState?
    var sampler: MTLSamplerState?

    var builtFor: CGSize = .zero
    var pages: [MTLTexture] = []
    var tabTex: MTLTexture?
    var tileTex: MTLTexture?
    var plusTex: MTLTexture?
    var titleTex: MTLTexture?
    static let pageH: CGFloat = 960

    init(engine: LensEngine) {
        self.engine = engine
        self.device = MTLCreateSystemDefaultDevice()
        super.init()
        guard let dev = device else { print("METAL: no device"); return }
        stamp("init")
        queue = dev.makeCommandQueue()
        do {
            let lib = try dev.makeLibrary(source: shaderSource, options: nil)
            let d = MTLRenderPipelineDescriptor()
            d.vertexFunction = lib.makeFunction(name: "vmain")
            d.fragmentFunction = lib.makeFunction(name: "fmain")
            d.colorAttachments[0].pixelFormat = .bgra8Unorm
            pipeline = try dev.makeRenderPipelineState(descriptor: d)
        } catch {
            print("METAL SHADER ERROR: \(error)")
        }
        stamp("pipeline")
        let sd = MTLSamplerDescriptor()
        sd.minFilter = .linear
        sd.magFilter = .linear
        sd.mipFilter = .linear
        sd.sAddressMode = .clampToEdge
        sd.tAddressMode = .clampToEdge
        sampler = dev.makeSamplerState(descriptor: sd)
    }

    func makeTex(w: CGFloat, h: CGFloat, scale: CGFloat, draw: (CGContext) -> Void) -> MTLTexture? {
        guard let dev = device else { return nil }
        let pw = max(1, Int((w * scale).rounded(.up)))
        let ph = max(1, Int((h * scale).rounded(.up)))
        guard let cs = CGColorSpace(name: CGColorSpace.sRGB),
              let ctx = CGContext(data: nil, width: pw, height: ph, bitsPerComponent: 8, bytesPerRow: pw * 4,
                                  space: cs,
                                  bitmapInfo: CGImageAlphaInfo.premultipliedFirst.rawValue
                                    | CGBitmapInfo.byteOrder32Little.rawValue) else { return nil }
        ctx.translateBy(x: 0, y: CGFloat(ph))
        ctx.scaleBy(x: scale, y: -scale)
        UIGraphicsPushContext(ctx)
        draw(ctx)
        UIGraphicsPopContext()
        let d = MTLTextureDescriptor.texture2DDescriptor(pixelFormat: .bgra8Unorm, width: pw, height: ph, mipmapped: true)
        d.usage = [.shaderRead, .renderTarget]
        guard let tex = dev.makeTexture(descriptor: d), let data = ctx.data else { return nil }
        tex.replace(region: MTLRegionMake2D(0, 0, pw, ph), mipmapLevel: 0, withBytes: data, bytesPerRow: ctx.bytesPerRow)
        if tex.mipmapLevelCount > 1, let cb = queue?.makeCommandBuffer(), let bl = cb.makeBlitCommandEncoder() {
            bl.generateMipmaps(for: tex)
            bl.endEncoding()
            cb.commit()
        }
        return tex
    }

    func build(_ size: CGSize, _ scale: CGFloat) {
        builtFor = size
        let L = LensLayout(size)
        let s = L.s
        let pk = L.screen.width / 324          // 内容页按 324 宽设计，铺满屏宽
        pages = (0..<4).compactMap { i in
            makeTex(w: L.screen.width, h: LensRenderer.pageH * pk, scale: scale) { c in
                c.scaleBy(x: pk, y: pk)
                drawPage(c, i)
            }
        }
        tabTex = makeTex(w: L.bar.width, h: L.bar.height, scale: scale) { _ in
            for i in 0..<4 {
                let p = L.tabCenter(Double(i))
                drawSymbol(tabIcons[i], cx: p.x - L.bar.minX, cy: p.y - L.bar.minY, pt: 19 * s,
                           weight: .medium, color: .black)
            }
        }
        let pf = L.panelFull
        tileTex = makeTex(w: pf.width, h: pf.height, scale: scale) { c in
            for i in 0..<11 {
                let c0 = L.tileCenter(i)
                let cx = c0.x - pf.minX, cy = c0.y - pf.minY
                let tr = CGRect(x: cx - 20 * s, y: cy - 17 * s, width: 40 * s, height: 34 * s)
                let path = UIBezierPath(roundedRect: tr, cornerRadius: 11.5 * s)
                ui(0xFFFFFF, 0.40).setFill()
                path.fill()
                c.saveGState()
                path.addClip()
                if let cs = CGColorSpace(name: CGColorSpace.sRGB),
                   let g = CGGradient(colorsSpace: cs,
                                      colors: [ui(0xFFFFFF, 0.55).cgColor, ui(0xFFFFFF, 0.0).cgColor] as CFArray,
                                      locations: nil) {
                    c.drawLinearGradient(g, start: CGPoint(x: tr.midX, y: tr.minY),
                                         end: CGPoint(x: tr.midX, y: tr.midY), options: [])
                }
                c.restoreGState()
                ui(0xFFFFFF, 0.85).setStroke()
                let stroke = UIBezierPath(roundedRect: tr.insetBy(dx: 0.4 * s, dy: 0.4 * s), cornerRadius: 11.1 * s)
                stroke.lineWidth = 0.8 * s
                stroke.stroke()
                drawSymbol(tileIcons[i], cx: cx, cy: cy, pt: 15.5 * s, weight: .medium, color: ui(0x111114))
                drawText(tileNames[i], x: cx, y: cy + 22 * s, size: 7.4 * s, weight: .semibold,
                         color: ui(0x16161C, 0.92), align: 1)
            }
        }
        plusTex = makeTex(w: 30 * s, h: 30 * s, scale: scale) { _ in
            drawSymbol("plus", cx: 15 * s, cy: 15 * s, pt: 19 * s, weight: .semibold, color: .black)
        }
        titleTex = makeTex(w: 220 * s, h: 120 * s, scale: scale) { _ in
            let f = UIFont.systemFont(ofSize: 16 * s, weight: .semibold)
            for i in 0..<4 {
                drawText(tabTitles[i], x: 110 * s, y: (CGFloat(i) * 30 + 15) * s - f.lineHeight / 2,
                         size: 16 * s, weight: .semibold, color: .black, align: 1)
            }
        }
    }

    func mtkView(_ view: MTKView, drawableSizeWillChange size: CGSize) {}

    func draw(in view: MTKView) {
        let size = view.bounds.size
        guard size.width > 10, size.height > 10, let pipeline, let sampler, let queue else { return }
        let scale = max(1, view.drawableSize.width / size.width)
        if builtFor != size { stamp("build0"); build(size, scale); stamp("build1") }
        guard pages.count == 4, let tabTex, let tileTex, let plusTex, let titleTex else { return }

        let e = engine
        e.update(CACurrentMediaTime())

        let L = LensLayout(size)
        let s = L.s
        let o = e.open.x
        let oc = clamp01(o)
        let lift = max(0, min(1.15, e.lift.x))
        let bh = L.bar.height

        // glass slab (bar <-> drawer)
        let hgt = max(bh * 0.86, bh + (L.panelH - bh) * CGFloat(o))
        let squash = CGFloat(min(0, o)) * 10 * s
        let grow = CGFloat(lift) * 1.6 * s
        var panel = CGRect(x: L.bar.minX, y: L.bar.maxY - hgt, width: L.bar.width, height: hgt)
        panel = panel.insetBy(dx: -grow + squash, dy: -grow * 0.6)
        let wob = CGFloat(max(-1.5, min(1.5, e.open.v / 9))) * 2.2 * s
        panel = panel.insetBy(dx: -wob, dy: 0)
        let rad = min(panel.height / 2, bh / 2 + (31 * s - bh / 2) * CGFloat(smooth(oc * 1.8)))

        // lens / selection capsule
        let vel = e.sel.v
        let stretch = 1 + CGFloat(min(0.5, abs(vel) * 0.055))
        let squashY = 1 - CGFloat(min(0.14, abs(vel) * 0.014))
        let lf = CGFloat(lift)
        let pw = (L.tabW - 4 * s) * (1 + 0.34 * lf) * stretch
        let ph = (bh - 11 * s) * (1 + 0.52 * lf) * squashY
        let pc0 = L.tabCenter(e.sel.x)
        let lead = CGFloat(max(-1, min(1, vel * 0.02))) * 3 * s
        let lensC = CGPoint(x: pc0.x + lead, y: pc0.y - lf * 1.5 * s)

        // plus
        let pp = CGFloat(e.plusPress.x)
        let pr = L.plusR * (1 - 0.11 * pp) * (1 + CGFloat(max(-0.6, min(0.6, e.open.v / 12))) * 0.05)

        // feed
        let drift = 88 * Double(s) * 0.5 * (1 - cos(2 * Double.pi * e.clock / LensEngine.loop))
        let T = clamp01(e.titleT.x)
        let Ts = smooth(T * 1.25)
        let offA = drift - T * 16 * Double(s)
        let offB = drift + (1 - T) * 16 * Double(s)

        func v4(_ a: CGFloat, _ b: CGFloat, _ c: CGFloat, _ d: CGFloat) -> SIMD4<Float> {
            SIMD4<Float>(Float(a), Float(b), Float(c), Float(d))
        }
        func tp(_ i: Int) -> CGFloat { i < 11 ? CGFloat(e.tilePress[i].x) : 0 }
        let pf = L.panelFull
        let padX = 7 * s
        var u: [SIMD4<Float>] = [
            v4(size.width, size.height, scale, s),
            v4(L.phone.midX, L.phone.midY, L.phone.width / 2, L.phone.height / 2),
            v4(L.screen.midX, L.screen.midY, L.screen.width / 2, L.screen.height / 2),
            v4(panel.midX, panel.midY, panel.width / 2, panel.height / 2),
            v4(rad, CGFloat(o), CGFloat(oc), CGFloat(1 - smooth(o * 2.6))),
            v4(L.bar.minX, L.bar.minY, L.bar.width, L.bar.height),
            v4(L.plusC.x, L.plusC.y, pr, CGFloat(Double.pi * 0.75 * o)),
            v4(lensC.x, lensC.y, pw / 2, ph / 2),
            v4(lf, 1 + 0.30 * lf, max(0, 1 - lf), CGFloat(e.sel.x)),
            v4(CGFloat(offA), CGFloat(offB), CGFloat(Ts), LensRenderer.pageH * L.screen.width / 324),
            v4(CGFloat(e.titleFrom), CGFloat(e.titleTo), CGFloat(T), max(L.screen.minY + 150 * s, 96 * s)),
            v4(pf.minX, pf.minY, pf.width, pf.height),
            v4(padX, (L.bar.width - 2 * padX) / 4, L.panelTopPad, L.rowH),
            v4(1 - 0.18 * CGFloat(oc), CGFloat(oc) * 7 * s, pp, L.tabPad),
            v4(tp(0), tp(1), tp(2), tp(3)),
            v4(tp(4), tp(5), tp(6), tp(7)),
            v4(tp(8), tp(9), tp(10), 0),
        ]

        guard let drawable = view.currentDrawable,
              let rpd = view.currentRenderPassDescriptor,
              let cb = queue.makeCommandBuffer(),
              let enc = cb.makeRenderCommandEncoder(descriptor: rpd) else { return }
        enc.setRenderPipelineState(pipeline)
        enc.setFragmentBytes(&u, length: MemoryLayout<SIMD4<Float>>.stride * u.count, index: 0)
        enc.setFragmentTexture(pages[min(3, max(0, e.titleFrom))], index: 0)
        enc.setFragmentTexture(pages[min(3, max(0, e.titleTo))], index: 1)
        enc.setFragmentTexture(tabTex, index: 2)
        enc.setFragmentTexture(tileTex, index: 3)
        enc.setFragmentTexture(plusTex, index: 4)
        enc.setFragmentTexture(titleTex, index: 5)
        enc.setFragmentSamplerState(sampler, index: 0)
        enc.drawPrimitives(type: .triangle, vertexStart: 0, vertexCount: 3)
        enc.endEncoding()
        cb.present(drawable)
        cb.commit()
    }
}
