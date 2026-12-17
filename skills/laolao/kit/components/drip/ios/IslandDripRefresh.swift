import SwiftUI

// 需要 iOS 17 及以上
import UIKit

/// 灵动岛下拉刷新：往下拉，一滴「墨」从灵动岛里鼓出来、被拉长；松手（或拉够了）就断开落下，在里面转圈当加载；
/// 刷新完被吸回灵动岛，灵动岛像果冻一样一抖把它吞掉，点阵纸泛起一圈波纹。5.5 秒自动循环，开头有一段从整机拉近到灵动岛的镜头。
/// 时间线、弹簧、尺寸照搬参考实现，提示文字换成中文。正式用时把演示用的手机外壳、镜头和自动循环去掉，接到自己的刷新逻辑上
struct IslandDripRefresh: View {
    @State private var model = DripModel()

    var body: some View {
        GeometryReader { geo in
            TimelineView(.animation(minimumInterval: 1.0 / 120.0)) { tl in
                Canvas(opaque: true, rendersAsynchronously: false) { ctx, size in
                    DripRenderer.draw(&ctx, size: size,
                                      snap: model.snapshot(tl.date.timeIntervalSinceReferenceDate))
                }
            }
            .frame(width: geo.size.width, height: geo.size.height)
            .contentShape(Rectangle())
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { model.dragChanged($0.translation.height) }
                    .onEnded { model.dragEnded($0.translation) }
            )
        }
        .ignoresSafeArea()
        .background(Color(red: 0.84, green: 0.85, blue: 0.87))
    }
}

// MARK: - Math helpers

@inline(__always) private func dripClamp01(_ x: Double) -> Double { min(1, max(0, x)) }
@inline(__always) private func dripLerp(_ a: Double, _ b: Double, _ t: Double) -> Double { a + (b - a) * t }
@inline(__always) private func dripSmooth(_ a: Double, _ b: Double, _ x: Double) -> Double {
    let t = dripClamp01((x - a) / (b - a))
    return t * t * (3 - 2 * t)
}
@inline(__always) private func dripEaseOutCubic(_ x: Double) -> Double {
    let t = 1 - dripClamp01(x)
    return 1 - t * t * t
}

// MARK: - Timeline constants

private enum DripK {
    static let period = 5.5          // full loop
    static let pullStart = 0.45      // ghost finger starts pulling
    static let pullDur = 0.85
    static let release = 1.45        // drop snaps free
    static let riseS = 2.45          // seconds after release: drop is sucked back
    static let riseDur = 0.5
    static var mergeS: Double { riseS + riseDur }
    static var postDur: Double { period - release }
}

// MARK: - Interaction model

private final class DripModel {
    enum Mode { case auto, drag, retract }
    var mode: Mode = .auto
    var origin: Double = Date().timeIntervalSinceReferenceDate + 1.38   // idle beat before the first demo loop
    var customStart: Double? = nil   // pull amount at user release (first cycle only)
    var dragP: Double = 0
    var dragBase: Double = 0
    var retractFrom: Double = 0
    var retractT0: Double = 0
    var tracking = false

    struct Snapshot {
        var p: Double          // pull 0…~1.2 (only meaningful while s == nil)
        var s: Double?         // seconds since release
        var pStart: Double     // pull amount at the moment of release
        var ghost: Bool        // show demo finger
        var tau: Double
        var cam: Double = 1    // 0 = wide product shot, 1 = island close-up
    }

    func snapshot(_ now: Double) -> Snapshot {
        switch mode {
        case .drag:
            return Snapshot(p: dragP, s: nil, pStart: dragP, ghost: false, tau: 0)
        case .retract:
            let dt = now - retractT0
            if dt > 0.45 {
                mode = .auto
                origin = now
                customStart = nil
                return snapshot(now)
            }
            let p = retractFrom * exp(-11 * dt) * cos(9 * dt)
            return Snapshot(p: max(0, p), s: nil, pStart: 0, ghost: false, tau: 0)
        case .auto:
            let e = max(0, now - origin)
            let cyc = floor(e / DripK.period)
            let tau = e - cyc * DripK.period
            let custom = (cyc == 0) ? customStart : nil
            let zu = dripClamp01((tau - 0.38) / 0.92)
            let zin = zu * zu * zu * (zu * (zu * 6 - 15) + 10)
            let zv = dripClamp01((tau - (DripK.period - 0.88)) / 0.62)
            let zout = zv * zv * zv * (zv * (zv * 6 - 15) + 10)
            let cam = custom != nil ? 1.0 : zin * (1 - zout)
            if tau < DripK.release {
                let u = dripClamp01((tau - DripK.pullStart) / DripK.pullDur)
                let p = u * u * (3 - 2 * u)
                return Snapshot(p: p, s: nil, pStart: 1, ghost: true, tau: tau, cam: cam)
            }
            return Snapshot(p: 0, s: tau - DripK.release, pStart: custom ?? 1, ghost: custom == nil, tau: tau, cam: cam)
        }
    }

    private func canGrab(_ now: Double) -> Bool {
        if mode != .auto { return true }
        let sn = snapshot(now)
        guard let s = sn.s else { return true }
        return s > DripK.mergeS + 0.55
    }

    func dragChanged(_ dy: CGFloat) {
        let now = Date().timeIntervalSinceReferenceDate
        if !tracking {
            guard canGrab(now) else { return }
            let sn = snapshot(now)
            dragBase = sn.s == nil ? sn.p : 0
            tracking = true
            mode = .drag
        }
        let x = max(0, Double(dy)) / 170
        dragP = min(1.25, dragBase + 1.3 * (1 - exp(-1.15 * x)))
    }

    func dragEnded(_ translation: CGSize) {
        guard tracking else { return }
        tracking = false
        let now = Date().timeIntervalSinceReferenceDate
        let isTap = abs(translation.width) < 8 && abs(translation.height) < 8
        if isTap || dragP > 0.6 {
            customStart = dragP
            origin = now - DripK.release
            mode = .auto
            UIImpactFeedbackGenerator(style: .rigid).impactOccurred(intensity: 0.9)
        } else {
            retractFrom = dragP
            retractT0 = now
            mode = .retract
        }
    }
}

// MARK: - Renderer

private enum DripRenderer {
    static let ink = Color(red: 0.02, green: 0.02, blue: 0.025)

    // One 14pt cell of the dotted paper, generated once in code.
    static let dotTile: Image = {
        let r = UIGraphicsImageRenderer(size: CGSize(width: 14, height: 14))
        let img = r.image { c in
            UIColor(white: 0, alpha: 0.2).setFill()
            c.cgContext.fillEllipse(in: CGRect(x: 7 - 0.85, y: 7 - 0.85, width: 1.7, height: 1.7))
        }
        return Image(uiImage: img)
    }()

    // Drop centre Y after release.
    static func dropY(s: Double, hang: Double, rest: Double, icy: Double) -> Double {
        if s < DripK.riseS {
            let d = 8.5, w = 17.0
            let env = exp(-d * s) * (cos(w * s) + d / w * sin(w * s))
            return rest + (hang - rest) * env
        }
        let u = dripClamp01((s - DripK.riseS) / DripK.riseDur)
        let c1 = 1.9, c3 = c1 + 1
        let back = c3 * u * u * u - c1 * u * u          // dips down, then shoots up
        return rest + (icy - rest) * back
    }

    static func draw(_ ctx: inout GraphicsContext, size: CGSize, snap: DripModel.Snapshot) {
        let Wd = Double(size.width), Hd = Double(size.height)
        let W = 393.0, H = 852.0            // virtual phone screen
        let cx = W / 2
        let bez = 13.0

        // ---------- camera ----------
        let kWide = Wd * 0.625 * 0.70 / (H + 2 * bez)     // whole phone inside the 16:10 band
        let kClose = Wd * 0.70 / (W + 2 * bez)            // phone top fills the band
        let k = kWide * pow(kClose / kWide, snap.cam)
        let wz = (k - kWide) / (kClose - kWide)
        let fx = W / 2
        let fy = dripLerp(H / 2, 92, wz)
        let tx = Wd / 2 - fx * k, ty = Hd / 2 - fy * k

        // ---------- studio backdrop ----------
        let full = Path(CGRect(origin: .zero, size: size))
        ctx.fill(full, with: .radialGradient(
            Gradient(colors: [Color(red: 0.895, green: 0.905, blue: 0.92),
                              Color(red: 0.80, green: 0.815, blue: 0.835)]),
            center: CGPoint(x: Wd * 0.5, y: Hd * 0.5 - 30), startRadius: 0, endRadius: Wd * 0.8))
        let bodyS = CGRect(x: tx - bez * k, y: ty - bez * k, width: (W + 2 * bez) * k, height: (H + 2 * bez) * k)
        ctx.drawLayer { l in
            l.addFilter(.blur(radius: 26 * k + 2))
            l.fill(Path(roundedRect: bodyS.offsetBy(dx: 0, dy: 20 * k).insetBy(dx: 4 * k, dy: 4 * k),
                        cornerRadius: 66 * k, style: .continuous),
                   with: .color(Color(red: 0.05, green: 0.07, blue: 0.12).opacity(0.34)))
        }
        ctx.drawLayer { l in
            l.addFilter(.blur(radius: 5 * k + 0.5))
            l.fill(Path(roundedRect: bodyS.offsetBy(dx: 0, dy: 4 * k), cornerRadius: 68 * k, style: .continuous),
                   with: .color(Color.black.opacity(0.28)))
        }

        // ---------- phone body (everything below is in phone space) ----------
        ctx.translateBy(x: tx, y: ty)
        ctx.scaleBy(x: k, y: k)
        var btn = Path()
        btn.addRoundedRect(in: CGRect(x: -bez - 3, y: 168, width: 6, height: 34), cornerSize: CGSize(width: 2, height: 2))
        btn.addRoundedRect(in: CGRect(x: -bez - 3, y: 232, width: 6, height: 60), cornerSize: CGSize(width: 2, height: 2))
        btn.addRoundedRect(in: CGRect(x: -bez - 3, y: 306, width: 6, height: 60), cornerSize: CGSize(width: 2, height: 2))
        btn.addRoundedRect(in: CGRect(x: W + bez - 3, y: 262, width: 6, height: 96), cornerSize: CGSize(width: 2, height: 2))
        ctx.fill(btn, with: .color(Color(red: 0.2, green: 0.2, blue: 0.215)))
        let bodyRect = CGRect(x: -bez, y: -bez, width: W + 2 * bez, height: H + 2 * bez)
        let bodyPath = Path(roundedRect: bodyRect, cornerRadius: 55 + bez, style: .continuous)
        ctx.fill(bodyPath, with: .linearGradient(
            Gradient(colors: [Color(red: 0.36, green: 0.36, blue: 0.38), Color(red: 0.17, green: 0.17, blue: 0.185),
                              Color(red: 0.30, green: 0.30, blue: 0.32)]),
            startPoint: CGPoint(x: -bez, y: -bez), endPoint: CGPoint(x: W + bez, y: H * 0.6)))
        ctx.fill(Path(roundedRect: bodyRect.insetBy(dx: 2.6, dy: 2.6), cornerRadius: 55 + bez - 2.6, style: .continuous),
                 with: .color(Color(red: 0.015, green: 0.015, blue: 0.02)))
        ctx.clip(to: Path(roundedRect: CGRect(x: 0, y: 0, width: W, height: H), cornerRadius: 55, style: .continuous))
        let screenSize = CGSize(width: W, height: H)
        let iw = 126.0, ih = 37.0, itop = 11.0
        let icy = itop + ih / 2
        let ibot = itop + ih
        let rest = ibot + 46
        let restR = 16.0

        let s = snap.s
        let p = snap.p
        let pS = snap.pStart

        // ---------- derived motion ----------
        func hangY(_ q: Double) -> Double { icy + 31 * pow(max(q, 0), 1.2) }
        func hangR(_ q: Double) -> Double { 8 + 3 * min(q, 1.2) }

        var dy = hangY(p), dr = hangR(p), vel = 0.0
        var contentOff = 78 * p
        var islandSX = 1 - 0.035 * p, islandSY = 1 + 0.03 * p
        var nub = 0.0
        if let s {
            let hy = hangY(pS)
            dy = dropY(s: s, hang: hy, rest: rest, icy: icy)
            vel = (dropY(s: s + 0.004, hang: hy, rest: rest, icy: icy) - dy) / 0.004
            if s < DripK.riseS {
                dr = dripLerp(hangR(pS), restR, dripSmooth(0, 0.22, s))
            } else {
                let u = dripClamp01((s - DripK.riseS) / DripK.riseDur)
                dr = dripLerp(restR, 9, dripSmooth(0.6, 1, u))
            }
            // content: settles to a "refreshing" inset, then closes after merge
            let hold = 26.0
            let dec = exp(-9 * s) * (cos(13 * s) + 9.0 / 13.0 * sin(13 * s))
            contentOff = hold + (78 * pS - hold) * dec
            contentOff *= 1 - dripEaseOutCubic((s - DripK.mergeS + 0.05) / 0.55)
            // island jelly
            let rel = pS * exp(-7 * s) * cos(21 * s)
            islandSX = 1 - 0.035 * rel
            islandSY = 1 + 0.03 * rel
            let dt = s - (DripK.mergeS - 0.07)
            if dt > 0 {
                let e = exp(-6.2 * dt)
                islandSX += 0.085 * e * sin(19 * dt)
                islandSY += 0.11 * e * sin(19 * dt + 0.9) * dripSmooth(0, 0.05, dt)
            }
            // remnant of the snapped neck recoiling into the island
            let t0 = 0.09
            if s < t0 { nub = 12 * s / t0 }
            else { nub = max(0, 12 * exp(-13 * (s - t0)) * cos(19 * (s - t0))) }
            nub *= min(1, pS + 0.4)
        }
        let stretch = min(0.26, abs(vel) / 1500)
        let rx = dr * (1 - 0.55 * stretch), ry = dr * (1 + stretch)

        // ---------- paper + dot grid ----------
        ctx.fill(Path(CGRect(origin: .zero, size: screenSize)),
                 with: .color(Color(red: 0.972, green: 0.972, blue: 0.976)))

        var waveFront = -1.0, waveAmp = 0.0
        if let s, s > DripK.mergeS, s < DripK.mergeS + 1.15 {
            let q = (s - DripK.mergeS) / 1.15
            waveFront = 40 + 980 * (1 - pow(1 - q, 2.2))
            waveAmp = (1 - q) * (1 - q)
        }
        let sp = 14.0
        let dotA = dripSmooth(0.25, 0.7, snap.cam)
        let gx0 = cx.truncatingRemainder(dividingBy: sp) - sp
        let gy0 = contentOff.truncatingRemainder(dividingBy: sp) - sp + 6
        var dots = Path()
        var hot = Path()
        var y = gy0
        while dotA > 0.01 && y < H + sp {
            var x = gx0
            while x < W + sp {
                var px = x, py = y, r = 1.0
                if waveFront > 0 {
                    let ddx = x - cx, ddy = y - icy
                    let d = sqrt(ddx * ddx + ddy * ddy) + 0.001
                    let z = (d - waveFront) / 46
                    let b = exp(-z * z) * waveAmp
                    if b > 0.02 {
                        r += 0.7 * b
                        px += ddx / d * 5 * b
                        py += ddy / d * 5 * b
                        if b > 0.3 {
                            hot.addEllipse(in: CGRect(x: px - r, y: py - r, width: 2 * r, height: 2 * r))
                        }
                    }
                }
                dots.addEllipse(in: CGRect(x: px - r, y: py - r, width: 2 * r, height: 2 * r))
                x += sp
            }
            y += sp
        }
        ctx.fill(dots, with: .color(Color(white: 0.0, opacity: 0.21 * dotA)))
        ctx.fill(hot, with: .color(Color(white: 0.0, opacity: 0.16 * dotA)))

        // ---------- caption ----------
        var aPull = 1 - dripSmooth(0.62, 0.74, p), aRelease = dripSmooth(0.62, 0.74, p)
        var aRefreshing = 0.0, aUpdated = 0.0
        if let s {
            aPull = dripSmooth(DripK.postDur - 0.45, DripK.postDur - 0.1, s)
            aRelease = pS > 0.5 ? 1 - dripSmooth(0, 0.14, s) : 0
            aRefreshing = dripSmooth(0.1, 0.3, s) * (1 - dripSmooth(DripK.mergeS - 0.05, DripK.mergeS + 0.15, s))
            aUpdated = dripSmooth(DripK.mergeS + 0.12, DripK.mergeS + 0.38, s) * (1 - dripSmooth(DripK.postDur - 0.7, DripK.postDur - 0.4, s))
        }
        let capY = H * 0.47 + contentOff
        let capFont = Font.system(size: 13, weight: .medium, design: .rounded)
        func caption(_ str: String, _ a: Double, _ lift: Double = 0) {
            guard a > 0.01 else { return }
            var c = ctx
            c.opacity = a
            c.draw(Text(str).font(capFont).foregroundColor(Color(white: 0.5)).kerning(0.2),
                   at: CGPoint(x: cx, y: capY + lift))
        }
        caption("下拉刷新", aPull, (1 - aPull) * -4)
        caption("松手刷新", aRelease, (1 - aRelease) * 4)
        caption("正在刷新…", aRefreshing, (1 - aRefreshing) * 4)
        caption("刚刚更新", aUpdated, (1 - aUpdated) * 4)
        // little chevron hint under the caption while idle
        if aPull > 0.01 {
            var c = ctx
            c.opacity = aPull * 0.55 * (1 - dripSmooth(0.1, 0.5, p))
            var ch = Path()
            let yy = capY + 20 + 2.2 * sin(2 * .pi * snap.tau / (DripK.period / 8))
            ch.move(to: CGPoint(x: cx - 5, y: yy))
            ch.addLine(to: CGPoint(x: cx, y: yy + 4.5))
            ch.addLine(to: CGPoint(x: cx + 5, y: yy))
            c.stroke(ch, with: .color(Color(white: 0.6)),
                     style: StrokeStyle(lineWidth: 1.6, lineCap: .round, lineJoin: .round))
        }

        // ---------- status bar ----------
        let sbY = icy + 0.5
        ctx.draw(Text("13:37").font(.system(size: 16.5, weight: .semibold)).foregroundColor(ink),
                 at: CGPoint(x: (cx - iw / 2) / 2 + 6, y: sbY))
        let rxc = W - (cx - iw / 2) / 2 - 4
        // cellular bars
        var bars = Path()
        for i in 0..<4 {
            let bh = 4.0 + Double(i) * 2.6
            bars.addRoundedRect(in: CGRect(x: rxc - 34 + Double(i) * 4.6, y: sbY + 5.8 - bh, width: 3.1, height: bh),
                                cornerSize: CGSize(width: 0.9, height: 0.9))
        }
        ctx.fill(bars, with: .color(ink))
        ctx.draw(Text(Image(systemName: "wifi")).font(.system(size: 14.5, weight: .semibold)).foregroundColor(ink),
                 at: CGPoint(x: rxc - 3, y: sbY))
        // battery
        let bx = rxc + 12.0, bw = 24.0, bh2 = 11.5
        ctx.stroke(Path(roundedRect: CGRect(x: bx, y: sbY - bh2 / 2, width: bw, height: bh2), cornerRadius: 3.6),
                   with: .color(ink.opacity(0.4)), lineWidth: 1)
        ctx.fill(Path(roundedRect: CGRect(x: bx + 1.8, y: sbY - bh2 / 2 + 1.8, width: bw - 3.6, height: bh2 - 3.6), cornerRadius: 2.1),
                 with: .color(ink))
        ctx.fill(Path(roundedRect: CGRect(x: bx + bw + 1.2, y: sbY - 2, width: 1.5, height: 4), cornerRadius: 0.7),
                 with: .color(ink.opacity(0.4)))

        // ---------- drop shadow on the paper ----------
        let detach = dripClamp01((dy - ry - ibot + 6) / 30)
        var top = ctx
        top.clip(to: Path(CGRect(x: cx - 110, y: 0, width: 220, height: 170)))
        if detach > 0.01 {
            top.drawLayer { l in
                l.addFilter(.blur(radius: 7))
                l.fill(Path(ellipseIn: CGRect(x: cx - rx * 0.95, y: dy + ry * 0.35, width: rx * 1.9, height: ry * 1.25)),
                       with: .color(Color.black.opacity(0.20 * detach)))
            }
        }

        // ---------- liquid (goo) layer ----------
        let islandRect = CGRect(x: cx - iw * islandSX / 2, y: icy - ih * islandSY / 2,
                                width: iw * islandSX, height: ih * islandSY)
        let islandPath = Path(roundedRect: islandRect, cornerRadius: islandRect.height / 2, style: .circular)
        let iBottom = Double(islandRect.maxY)
        let dropRect = CGRect(x: cx - rx, y: dy - ry, width: 2 * rx, height: 2 * ry)
        let dropPath = Path(ellipseIn: dropRect)
        let gap = (dy - ry) - iBottom
        let neckMax = 17.0
        let neckK = dripClamp01(1 - max(gap, 0) / neckMax)

        top.drawLayer { g in
            g.addFilter(.alphaThreshold(min: 0.5, color: ink))
            g.addFilter(.blur(radius: 5.5))
            g.drawLayer { l in
                l.fill(islandPath, with: .color(.black))
                l.fill(dropPath, with: .color(.black))
                if dy > icy + 1 && neckK > 0 {
                    // tapered liquid bridge between island and drop
                    let wb = max(1.5, 2 * rx * 0.86 * pow(neckK, 1.25))
                    let wt = wb + 16 * neckK + 4
                    var neck = Path()
                    neck.move(to: CGPoint(x: cx - wt / 2, y: iBottom - 6))
                    neck.addLine(to: CGPoint(x: cx + wt / 2, y: iBottom - 6))
                    neck.addQuadCurve(to: CGPoint(x: cx + wb / 2, y: dy),
                                      control: CGPoint(x: cx + wb / 2, y: iBottom + 2))
                    neck.addLine(to: CGPoint(x: cx - wb / 2, y: dy))
                    neck.addQuadCurve(to: CGPoint(x: cx - wt / 2, y: iBottom - 6),
                                      control: CGPoint(x: cx - wb / 2, y: iBottom + 2))
                    l.fill(neck, with: .color(.black))
                }
                if nub > 0.2 {
                    var n = Path()
                    n.move(to: CGPoint(x: cx - 11, y: iBottom - 5))
                    n.addLine(to: CGPoint(x: cx + 11, y: iBottom - 5))
                    n.addQuadCurve(to: CGPoint(x: cx, y: iBottom + nub + 3),
                                   control: CGPoint(x: cx + 2, y: iBottom + 1))
                    n.addQuadCurve(to: CGPoint(x: cx - 11, y: iBottom - 5),
                                   control: CGPoint(x: cx - 2, y: iBottom + 1))
                    l.fill(n, with: .color(.black))
                }
            }
        }
        // crisp bodies on top so silhouettes stay perfectly anti-aliased
        ctx.fill(islandPath, with: .color(ink))
        ctx.fill(dropPath, with: .color(ink))

        // camera lens glint inside the island
        let lensX = cx + iw * islandSX / 2 - 21
        ctx.fill(Path(ellipseIn: CGRect(x: lensX - 5.5, y: icy - 5.5, width: 11, height: 11)),
                 with: .color(Color(red: 0.055, green: 0.06, blue: 0.09)))
        ctx.fill(Path(ellipseIn: CGRect(x: lensX - 2.2, y: icy - 2.6, width: 3.4, height: 3.4)),
                 with: .color(Color(red: 0.13, green: 0.15, blue: 0.24)))

        // ---------- spinner ring inside the drop ----------
        if let s, s > 0.2, s < DripK.riseS + 0.3 {
            let a = s - 0.2
            let u = dripClamp01((s - DripK.riseS) / DripK.riseDur)
            let alpha = 1 - dripSmooth(0.08, 0.5, u)
            let k = (dr / restR) * (1 - 0.35 * dripSmooth(0.05, 0.5, u))
            let rr = 6.7 * k
            var start = -90.0, sweep = 360.0
            if a < 0.34 {
                sweep = 360 * dripEaseOutCubic(a / 0.34)
            } else {
                let w = max(0, a - 0.34 - 0.1)
                let open = dripSmooth(0, 0.28, w) * (1 - dripSmooth(DripK.riseS - 0.42, DripK.riseS - 0.1, s))
                let breathe = 0.5 - 0.5 * cos(2 * .pi * w / 0.95)
                let frac = 1 - open * (0.26 + 0.24 * breathe)
                sweep = 360 * frac
                // constant spin that lands back at 12 o'clock when the ring closes
                let spinDur = DripK.riseS - 0.1 - 0.2 - 0.44
                let turns = 2.0
                let q = dripClamp01(w / spinDur)
                let eased = q * q * (3 - 2 * q) * 0.35 + q * 0.65
                start = -90 + 360 * turns * eased + (360 - sweep)
            }
            if alpha > 0.01 && sweep > 1 {
                var c = ctx
                c.opacity = alpha
                var arc = Path()
                arc.addArc(center: CGPoint(x: cx, y: dy), radius: rr,
                           startAngle: .degrees(start), endAngle: .degrees(start + sweep), clockwise: false)
                c.stroke(arc, with: .color(.white),
                         style: StrokeStyle(lineWidth: 2.35 * k, lineCap: .round))
            }
        }

        // ---------- ghost finger (auto demo only) ----------
        if snap.ghost {
            let t = snap.tau
            let a = dripSmooth(DripK.pullStart - 0.2, DripK.pullStart - 0.02, t) * (1 - dripSmooth(DripK.release - 0.02, DripK.release + 0.2, t))
            if a > 0.01 {
                let u = dripClamp01((t - DripK.pullStart) / DripK.pullDur)
                let pp = u * u * (3 - 2 * u)
                let fy = H * 0.5 + 150 * pp
                let fx = W * 0.8 + 6 * sin(pp * 2.2)
                let lift = dripSmooth(DripK.release - 0.02, DripK.release + 0.2, t)
                let fr = dripLerp(30, 15, snap.cam) * (0.8 + 0.2 * a) * (1 + 0.35 * lift)
                var c = ctx
                c.clip(to: Path(CGRect(x: fx - 90, y: fy - 90, width: 180, height: 180)))
                c.opacity = a
                c.drawLayer { l in
                    l.addFilter(.shadow(color: Color(red: 0.1, green: 0.4, blue: 0.95).opacity(0.35), radius: 8, x: 0, y: 3))
                    l.fill(Path(ellipseIn: CGRect(x: fx - fr, y: fy - fr, width: 2 * fr, height: 2 * fr)),
                           with: .color(Color(red: 0.16, green: 0.52, blue: 0.98)))
                }
                c.stroke(Path(ellipseIn: CGRect(x: fx - fr * 0.52, y: fy - fr * 0.52, width: fr * 1.04, height: fr * 1.04)),
                         with: .color(.white.opacity(0.95)), lineWidth: fr * 0.18)
            }
        }
    }
}
