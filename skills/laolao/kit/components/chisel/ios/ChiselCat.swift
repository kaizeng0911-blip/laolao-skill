import SwiftUI

// 需要 iOS 17 及以上
/// 凿石小猫：草坪上一块粗石头被凿三下、冒火花，「砰」地炸出泡泡和星星，弹出一只刻好的小猫雕像，Q 弹地晃两下；
/// 最后一团灰尘把它收回石头，4.5 秒无缝循环。点一下冒星星、再多弹一下；拖动让整块草坪倾斜。
/// 全部用 SwiftUI Canvas 画，60 帧，不需要图片素材（颜色、时序照搬参考实现）
struct ChiselCat: View {
    @State private var start = Date()
    @State private var pokes: [ChiselPoke] = []
    @State private var tilt: CGSize = .zero
    @State private var taps = 0

    var body: some View {
        GeometryReader { geo in
            TimelineView(.animation) { tl in
                let now = tl.date.timeIntervalSince(start)
                Canvas(rendersAsynchronously: false) { ctx, size in
                    draw(&ctx, size: size, now: now)
                }
            }
            .rotation3DEffect(.degrees(Double(tilt.width) * 0.09), axis: (0, 1, 0), perspective: 0.6)
            .rotation3DEffect(.degrees(Double(-tilt.height) * 0.09), axis: (1, 0, 0), perspective: 0.6)
            .background(ChiselPal.bg1)
            .sensoryFeedback(.impact(weight: .light), trigger: taps)
            .contentShape(Rectangle())
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { v in
                        let w = v.translation
                        tilt = CGSize(width: max(-160, min(160, w.width)), height: max(-160, min(160, w.height)))
                    }
                    .onEnded { v in
                        if abs(v.translation.width) + abs(v.translation.height) < 12 {
                            let s = min(geo.size.width, geo.size.height) / 330
                            let p = P((v.location.x - geo.size.width / 2) / s,
                                      (v.location.y - geo.size.height / 2) / s - 12)
                            pokes.append(ChiselPoke(time: Date().timeIntervalSince(start), pos: p))
                            if pokes.count > 6 { pokes.removeFirst(pokes.count - 6) }
                            taps += 1   // 原版没有震动，这里点一下轻震
                        }
                        withAnimation(.spring(response: 0.5, dampingFraction: 0.45)) { tilt = .zero }
                    }
            )
        }
    }

    // MARK: Draw

    private func draw(_ ctx: inout GraphicsContext, size: CGSize, now: Double) {
        let t = now.truncatingRemainder(dividingBy: loopT)
        let s = min(size.width, size.height) / 330

        // background
        let full = Path(CGRect(origin: .zero, size: size))
        ctx.fill(full, with: .radialGradient(Gradient(colors: [ChiselPal.bg0, ChiselPal.bg1]),
                                             center: P(size.width / 2, size.height / 2 - 20 * s),
                                             startRadius: 0, endRadius: 300 * s))

        ctx.translateBy(x: size.width / 2, y: size.height / 2 + 12 * s)
        ctx.scaleBy(x: s, y: s)

        let tb = t - tBurst                // time since burst (neg before)
        let isCat = t >= tBurst && t < tSwap
        let burstK = tb >= 0 ? exp(-6.5 * tb) * sin(21 * tb) : 0

        // user pokes → extra bounce
        var pokeSq = 0.0
        for p in pokes {
            let d = now - p.time
            if d >= 0 && d < 2 { pokeSq += 0.26 * exp(-5.5 * d) * sin(19 * d) }
        }

        // ---- burst rays behind everything
        if tb >= 0 && tb < 0.8 {
            var c = ctx
            c.translateBy(x: 0, y: -40)
            c.rotate(by: .radians(tb * 0.9))
            let a = (1 - smooth(0.05, 0.75, tb)) * 0.20
            let len = 120 + 110 * (1 - exp(-6 * tb))
            var rays = Path()
            for i in 0..<12 {
                let ang = Double(i) / 12 * 2 * .pi
                let w = 0.085
                rays.move(to: .zero)
                rays.addLine(to: P(cos(ang - w) * len, sin(ang - w) * len))
                rays.addLine(to: P(cos(ang + w) * len, sin(ang + w) * len))
                rays.closeSubpath()
            }
            c.fill(rays, with: .radialGradient(Gradient(colors: [Color(0xFFFFFF, a * 1.6), Color(0xBFF6E6, 0)]),
                                               center: .zero, startRadius: 30, endRadius: len))
        }

        // ---- ambient motes, periodic over the loop
        for i in 0..<14 {
            let ph = (t / loopT + rnd(i, 70)).truncatingRemainder(dividingBy: 1)
            let x = (rnd(i, 71) - 0.5) * 320 + sin((ph + rnd(i, 72)) * 2 * .pi) * 8
            let y = 170 - ph * 340
            let r = 1.2 + 1.8 * rnd(i, 73)
            let al = sin(.pi * ph) * (0.18 + 0.22 * rnd(i, 74))
            ctx.fill(Path(ellipseIn: CGRect(x: x - r, y: y - r, width: 2 * r, height: 2 * r)), with: .color(Color(0xBFF6E6, al)))
        }

        // ---- card
        var card = ctx
        let bump = 1 + 0.035 * burstK - pokeSq * 0.05
        card.translateBy(x: 0, y: 118)
        card.scaleBy(x: bump, y: 2 - bump)
        card.translateBy(x: 0, y: -118)
        drawCard(&card, t: t, tb: tb, burstK: burstK + pokeSq)

        // ---- statue
        let ground = 34.0
        var sy = 1.0, rot = 0.0, hop = 0.0, jx = 0.0
        if isCat {
            sy = 1 - 0.42 * exp(-5.0 * tb) * cos(15.5 * tb)
            hop = -18 * sin(.pi * clamp01(tb / 0.36))
            rot = 0.05 * exp(-5 * tb) * sin(13 * tb)
            let a = (t - tSquat) / (tSwap - tSquat)
            if a > 0 { sy -= 0.26 * a * a }
            // gentle breathing while it holds the pose
            let env = smooth(2.3, 2.7, t) * (1 - smooth(3.4, 3.72, t))
            sy += 0.016 * env * sin((t - 2.3) * 2 * .pi / 0.7)
        } else {
            let tt = t >= tSwap ? t - loopT : t   // the fresh block belongs to the next loop
            for (i, ct) in chiselTimes.enumerated() {
                let d = tt - ct
                if d >= 0 {
                    sy -= 0.075 * exp(-9 * d) * cos(34 * d)
                    rot += (i % 2 == 0 ? 1 : -1) * 0.055 * exp(-8 * d) * sin(38 * d)
                }
            }
            let a = smooth(tAntic, tBurst, tt)
            sy -= 0.22 * a * a
            jx = sin(t * 95) * 1.3 * a
            let d = t - tSwap
            if d >= 0 { sy -= 0.24 * exp(-11 * d) * cos(24 * d) }
        }
        sy -= pokeSq
        let sx = 1 + (1 - sy) * 0.55

        // contact shadow
        do {
            let k = 1 + hop / 60
            let w = 66 * sx * k
            ctx.fill(Path(ellipseIn: CGRect(x: 6 - w, y: ground - 9, width: w * 2 + 10, height: 24)),
                     with: .color(Color(0x1E6B22, 0.38)))
        }

        // pedestal
        let pedSq = 1 - (1 - sy) * 0.18
        var ped = ctx
        ped.translateBy(x: 0, y: ground + 6)
        ped.scaleBy(x: 2 - pedSq, y: pedSq)
        box(&ped, cx: -8, bottom: 0, w: 104, h: 13, d: 30)
        box(&ped, cx: -6, bottom: -13 - 1.6, w: 80, h: 11, d: 22, shiftD: 4)
        let pedTop = ground + 6 + (-24 - 3.2 - 4) * pedSq

        var st = ctx
        st.translateBy(x: -2 + jx, y: pedTop + hop)
        st.rotate(by: .radians(rot))
        st.scaleBy(x: sx, y: sy)

        if isCat {
            drawCat(&st, t: t, tb: tb)
        } else {
            drawBlock(&st, t: t)
        }

        // ---- chisel sparkles + chips (scene space, roughly following block)
        if t < tBurst {
            for (i, ct) in chiselTimes.enumerated() {
                let d = t - ct
                guard d >= 0 && d < 0.7 else { continue }
                let o = P(-2 + chiselPts[i].x, pedTop + chiselPts[i].y)
                // chips
                for j in 0..<6 {
                    let ang = -.pi / 2 + (rnd(j, i * 7 + 1) - 0.5) * 2.6
                    let sp = 55 + 60 * rnd(j, i * 7 + 2)
                    let x = o.x + cos(ang) * sp * d
                    let y = o.y + sin(ang) * sp * d + 260 * d * d
                    let r = (2.2 + 2.6 * rnd(j, i * 7 + 3)) * (1 - smooth(0.3, 0.62, d))
                    var c = ctx
                    c.translateBy(x: x, y: y); c.rotate(by: .radians(d * 9 * (rnd(j, 5) - 0.5) * 4))
                    c.fill(Path(roundedRect: CGRect(x: -r, y: -r * 0.7, width: 2 * r, height: 1.4 * r), cornerRadius: 0.8),
                           with: .color(j % 2 == 0 ? ChiselPal.stoneHi : ChiselPal.stoneSide))
                }
                // sparkle
                let k = sin(.pi * clamp01(d / 0.42))
                let pop = k * (1 + 0.25 * exp(-12 * d))
                glow(&ctx, at: o, r: 26 * pop, color: Color(0xFFFFFF, 0.55 * k))
                star(&ctx, at: o, r: 15 * pop, rot: d * 2.2, color: .white)
                star(&ctx, at: P(o.x + 14, o.y - 12), r: 6 * sin(.pi * clamp01((d - 0.06) / 0.36)), rot: -d * 3, color: ChiselPal.gold)
                star(&ctx, at: P(o.x - 13, o.y + 9), r: 4.5 * sin(.pi * clamp01((d - 0.12) / 0.3)), rot: d * 3, color: .white)
            }
        }

        // ---- burst particles
        if tb >= 0 && tb < 1.5 {
            let o = P(-2, pedTop - 62)
            // shock ring
            let rr = 28 + 95 * (1 - exp(-7 * tb))
            let ra = (1 - smooth(0.0, 0.45, tb))
            if ra > 0.01 {
                ctx.stroke(Path(ellipseIn: CGRect(x: o.x - rr, y: o.y - rr, width: rr * 2, height: rr * 2)),
                           with: .color(Color(0xFFFFFF, 0.75 * ra)), lineWidth: 1 + 7 * ra)
            }
            for i in 0..<30 {
                let ang = Double(i) / 30 * 2 * .pi + (rnd(i, 1) - 0.5) * 0.5
                let reach = 52 + 72 * rnd(i, 2)
                let life = 0.7 + 0.6 * rnd(i, 3)
                let e = 1 - exp(-4.6 * tb)
                let x = o.x + cos(ang) * reach * e * 1.05
                let y = o.y + sin(ang) * reach * e * 0.95 - 16 * e + 46 * tb * tb
                let grow = smooth(0, 0.07, tb)
                let fade = 1 - smooth(life * 0.45, life, tb)
                let r = (2.5 + 7.5 * pow(rnd(i, 4), 1.6)) * grow * fade
                guard r > 0.15 else { continue }
                if i % 5 == 0 {
                    star(&ctx, at: P(x, y), r: r * 1.9, rot: tb * 3 + Double(i), color: ChiselPal.gold)
                } else {
                    let col: Color = i % 7 == 3 ? Color(0xFFF4BF) : (i % 4 == 1 ? Color(0xDDF8F3) : .white)
                    ctx.fill(Path(ellipseIn: CGRect(x: x - r, y: y - r, width: 2 * r, height: 2 * r)), with: .color(col))
                }
            }
        }

        // ---- hold twinkles
        if isCat {
            let spots: [(Double, CGPoint, Double)] = [
                (2.25, P(-52, -92), 9), (2.55, P(50, -70), 7), (2.95, P(40, -112), 10),
                (3.25, P(-46, -40), 6), (3.45, P(-30, -118), 7)]
            for (ts, p, r) in spots {
                let d = t - ts
                guard d >= 0 && d < 0.55 else { continue }
                let k = sin(.pi * d / 0.55)
                glow(&ctx, at: p, r: r * 1.8 * k, color: Color(0xFFFFFF, 0.35 * k))
                star(&ctx, at: p, r: r * k, rot: d * 2.5, color: ts.truncatingRemainder(dividingBy: 0.5) < 0.26 ? .white : ChiselPal.gold)
            }
        }

        // ---- dust puff covering the swap back
        let dd = t - tDust
        if dd >= 0 && dd < 0.5 {
            let o = P(-2, pedTop)
            for i in 0..<11 {
                let col = Double(i % 3) - 1, row = Double(i / 3)
                let delay = 0.02 * rnd(i, 9)
                let k = sin(.pi * clamp01((dd - delay) / 0.44))
                let late = smooth(0.2, 0.5, dd)
                let spread = 1 + 0.35 * smooth(0, 0.2, dd) + 0.75 * late
                let x = o.x + 4 + (col * 27 + (rnd(i, 10) - 0.5) * 10) * spread
                let y = o.y - 58 + (42 - row * 36 + (rnd(i, 11) - 0.5) * 8) * (0.9 + 0.3 * spread) - 14 * late
                let r = (28 + 7 * rnd(i, 12)) * pow(k, 0.7) * (1 - 0.35 * late)
                guard r > 0.2 else { continue }
                let shade: Color = i % 4 == 0 ? Color(0xD3F0EC) : (i % 4 == 2 ? Color(0xE9F9F6) : .white)
                ctx.fill(Path(ellipseIn: CGRect(x: x - r, y: y - r, width: 2 * r, height: 2 * r)), with: .color(shade))
            }
            for i in 0..<4 {
                let k = sin(.pi * clamp01((dd - 0.05) / 0.4))
                let ang = Double(i) / 4 * 2 * .pi + 0.6
                star(&ctx, at: P(o.x + cos(ang) * 62 * (0.6 + dd), o.y - 60 + sin(ang) * 66 * (0.6 + dd)),
                     r: 6 * k, rot: dd * 4, color: i % 2 == 0 ? ChiselPal.gold : .white)
            }
        }

        // ---- user poke bursts
        for (pi, p) in pokes.enumerated() {
            let d = now - p.time
            guard d >= 0 && d < 1.0 else { continue }
            let k = sin(.pi * clamp01(d / 0.4))
            glow(&ctx, at: p.pos, r: 30 * k, color: Color(0xFFFFFF, 0.5 * k))
            star(&ctx, at: p.pos, r: 16 * k, rot: d * 3, color: .white)
            for i in 0..<10 {
                let ang = Double(i) / 10 * 2 * .pi + rnd(i, pi + 20)
                let e = 1 - exp(-5 * d)
                let reach = 34 + 30 * rnd(i, pi + 21)
                let r = (2 + 4 * rnd(i, pi + 22)) * (1 - smooth(0.3, 0.9, d))
                let q = P(p.pos.x + cos(ang) * reach * e, p.pos.y + sin(ang) * reach * e + 50 * d * d)
                if i % 3 == 0 { star(&ctx, at: q, r: r * 1.8, rot: d * 4, color: ChiselPal.gold) }
                else { ctx.fill(Path(ellipseIn: CGRect(x: q.x - r, y: q.y - r, width: 2 * r, height: 2 * r)), with: .color(.white)) }
            }
        }
    }

    // MARK: Pieces

    private func star(_ ctx: inout GraphicsContext, at p: CGPoint, r: Double, rot: Double, color: Color) {
        guard r > 0.2 else { return }
        var c = ctx
        c.translateBy(x: p.x, y: p.y); c.rotate(by: .radians(rot))
        c.fill(starPath(r), with: .color(color))
    }

    private func glow(_ ctx: inout GraphicsContext, at p: CGPoint, r: Double, color: Color) {
        guard r > 0.5 else { return }
        ctx.fill(Path(ellipseIn: CGRect(x: p.x - r, y: p.y - r, width: 2 * r, height: 2 * r)),
                 with: .radialGradient(Gradient(colors: [color, color.opacity(0)]), center: p, startRadius: 0, endRadius: r))
    }

    /// Oblique box: front face, right side, top face. `cx` is the front-face centre.
    private func box(_ ctx: inout GraphicsContext, cx: Double, bottom: Double, w: Double, h: Double, d: Double, shiftD: Double = 0) {
        let ox = shiftD * depthVec.width, oy = shiftD * depthVec.height
        let x0 = cx - w / 2 + ox, x1 = cx + w / 2 + ox, y1 = bottom + oy, y0 = y1 - h
        let dx = d * depthVec.width, dy = d * depthVec.height
        var side = Path()
        side.addLines([P(x1, y0), P(x1 + dx, y0 + dy), P(x1 + dx, y1 + dy), P(x1, y1)]); side.closeSubpath()
        ctx.fill(side, with: .color(ChiselPal.stoneSide))
        var top = Path()
        top.addLines([P(x0, y0), P(x0 + dx, y0 + dy), P(x1 + dx, y0 + dy), P(x1, y0)]); top.closeSubpath()
        ctx.fill(top, with: .color(ChiselPal.stoneHi))
        ctx.fill(Path(CGRect(x: x0, y: y0, width: w, height: h)), with: .color(ChiselPal.stone))
        ctx.fill(Path(CGRect(x: x0, y: y1 - 3, width: w, height: 3)), with: .color(ChiselPal.stoneMid))
    }

    private func extrude(_ ctx: inout GraphicsContext, _ p: Path, depth: Double) {
        let n = Int(depth * 2)
        for i in stride(from: n, through: 1, by: -1) {
            let k = Double(i) / 2
            ctx.fill(p.offsetBy(dx: k * depthVec.width, dy: k * depthVec.height),
                     with: .color(i > n - 2 ? ChiselPal.stoneDeep : ChiselPal.stoneSide))
        }
        // bevel: light rim on the upper-left, base tone inside
        ctx.fill(p, with: .color(ChiselPal.stoneHi))
        var c = ctx
        c.clip(to: p)
        c.fill(p.offsetBy(dx: 2.2, dy: 2.4), with: .color(ChiselPal.stone))
    }

    private func drawBlock(_ ctx: inout GraphicsContext, t rawT: Double) {
        let t = rawT >= tSwap ? rawT - loopT : rawT
        extrude(&ctx, blockPath, depth: 16)
        var c = ctx
        c.clip(to: blockPath)
        // facets
        var f1 = Path(); f1.addLines([P(-40, -125), P(12, -125), P(-4, -92), P(-40, -70)]); f1.closeSubpath()
        c.fill(f1, with: .color(ChiselPal.stoneHi.opacity(0.75)))
        var f2 = Path(); f2.addLines([P(40, -60), P(8, -34), P(14, 4), P(40, 4)]); f2.closeSubpath()
        c.fill(f2, with: .color(ChiselPal.stoneMid))
        var f3 = Path(); f3.addLines([P(-40, -30), P(-16, -18), P(-22, 4), P(-40, 4)]); f3.closeSubpath()
        c.fill(f3, with: .color(ChiselPal.stoneMid.opacity(0.7)))
        // pits
        for (p, r) in [(P(14, -96), 3.2), (P(-20, -52), 2.4), (P(20, -14), 2.0), (P(-6, -108), 1.8)] {
            c.fill(Path(ellipseIn: CGRect(x: p.x - r, y: p.y - r * 0.7, width: 2 * r, height: 1.4 * r)), with: .color(ChiselPal.carve.opacity(0.8)))
        }
        // cracks grow from each chisel hit
        for (i, ct) in chiselTimes.enumerated() {
            let d = t - ct
            guard d >= 0 else { continue }
            let g = 1 - exp(-14 * d)
            let o = chiselPts[i]
            var crack = Path()
            for b in 0..<3 {
                var ang = Double(b) / 3 * 2 * .pi + rnd(i, 30 + b) * 1.2
                var q = o
                crack.move(to: q)
                for sgm in 0..<3 {
                    ang += (rnd(i * 3 + b, 40 + sgm) - 0.5) * 1.3
                    let len = (9 + 9 * rnd(i * 3 + b, 50 + sgm)) * g
                    q = P(q.x + cos(ang) * len, q.y + sin(ang) * len)
                    crack.addLine(to: q)
                }
            }
            c.stroke(crack.offsetBy(dx: 0.9, dy: 0.9), with: .color(ChiselPal.stoneHi), style: StrokeStyle(lineWidth: 1.4, lineCap: .round, lineJoin: .round))
            c.stroke(crack, with: .color(ChiselPal.stoneDeep), style: StrokeStyle(lineWidth: 1.7, lineCap: .round, lineJoin: .round))
            let r = 4.5 * g
            c.fill(Path(ellipseIn: CGRect(x: o.x - r, y: o.y - r, width: 2 * r, height: 2 * r)), with: .color(ChiselPal.carve))
        }
        // white-hot before the burst
        let a = smooth(tAntic, tBurst, t)
        if a > 0 {
            ctx.fill(blockPath, with: .color(Color.white.opacity(0.85 * a * a)))
        }
    }

    private func drawCat(_ ctx: inout GraphicsContext, t: Double, tb: Double) {
        extrude(&ctx, catPath, depth: 14)
        var c = ctx
        c.clip(to: catPath)
        // soft shade on lower right, belly
        var sh = Path(); sh.addLines([P(44, -70), P(10, -40), P(22, 6), P(60, 6)]); sh.closeSubpath()
        c.fill(sh, with: .color(ChiselPal.stoneMid.opacity(0.8)))
        c.fill(Path(ellipseIn: CGRect(x: -34, y: -99, width: 40, height: 26)), with: .color(ChiselPal.stoneHi.opacity(0.55)))

        // carvings
        var carve = Path()
        for s in [-1.0, 1.0] {
            // happy eyes
            carve.move(to: P(s * 22, -68))
            carve.addQuadCurve(to: P(s * 9, -68), control: P(s * 15.5, -79))
            // whiskers
            carve.move(to: P(s * 25, -60)); carve.addLine(to: P(s * 33, -62))
            carve.move(to: P(s * 25, -55)); carve.addLine(to: P(s * 32, -53))
            // mouth
            carve.move(to: P(0, -58))
            carve.addQuadCurve(to: P(s * 8, -56), control: P(s * 4, -51))
            // paws
            carve.move(to: P(s * 9, -1)); carve.addQuadCurve(to: P(s * 9, -15), control: P(s * 3.5, -9))
        }
        let style = StrokeStyle(lineWidth: 3.2, lineCap: .round, lineJoin: .round)
        c.stroke(carve.offsetBy(dx: 1, dy: 1.1), with: .color(ChiselPal.stoneHi), style: style)
        c.stroke(carve, with: .color(ChiselPal.stoneDeep), style: style)

        var solid = Path()
        // nose
        solid.move(to: P(-4, -63)); solid.addLine(to: P(4, -63)); solid.addLine(to: P(0, -58.5)); solid.closeSubpath()
        // inner ears
        for s in [-1.0, 1.0] {
            solid.move(to: P(s * 30, -90))
            solid.addLine(to: P(s * 28, -111))
            solid.addLine(to: P(s * 15, -98))
            solid.closeSubpath()
        }
        // chest star
        solid.addPath(starPath(9.5, pinch: 0.22).offsetBy(dx: 0, dy: -30))
        c.fill(solid.offsetBy(dx: 1, dy: 1.1), with: .color(ChiselPal.stoneHi))
        c.fill(solid, with: .color(ChiselPal.carve))

        // sheen sweep
        let sw = (t - 2.55) / 0.6
        if sw > 0 && sw < 1 {
            let x = -90 + 180 * (sw * sw * (3 - 2 * sw))
            var band = Path()
            band.addLines([P(x, 10), P(x + 22, 10), P(x + 62, -130), P(x + 40, -130)]); band.closeSubpath()
            c.fill(band, with: .color(Color.white.opacity(0.5 * sin(.pi * sw))))
            var band2 = Path()
            band2.addLines([P(x + 30, 10), P(x + 36, 10), P(x + 76, -130), P(x + 70, -130)]); band2.closeSubpath()
            c.fill(band2, with: .color(Color.white.opacity(0.35 * sin(.pi * sw))))
        }
        // chest star glint during hold
        let gd = t - 3.05
        if gd > 0 && gd < 0.5 {
            let k = sin(.pi * gd / 0.5)
            var g = ctx
            glow(&g, at: P(0, -30), r: 18 * k, color: Color(0xFFFFFF, 0.6 * k))
            star(&g, at: P(0, -30), r: 13 * k, rot: gd * 2, color: .white)
        }
        // flash fading out after burst
        let fl = exp(-6.5 * tb)
        if fl > 0.01 { ctx.fill(catPath, with: .color(Color.white.opacity(min(1, fl * 1.1)))) }
    }

    private func drawCard(_ ctx: inout GraphicsContext, t: Double, tb: Double, burstK: Double) {
        // floor shadow
        ctx.fill(Path(ellipseIn: CGRect(x: -120, y: 108, width: 240, height: 34)),
                 with: .radialGradient(Gradient(colors: [Color(0x000000, 0.45), Color(0x000000, 0)]),
                                       center: P(0, 125), startRadius: 0, endRadius: 120))
        let cardR = CGRect(x: -122, y: -138, width: 244, height: 248)
        ctx.fill(Path(roundedRect: cardR.offsetBy(dx: 0, dy: 9), cornerRadius: 22), with: .color(ChiselPal.cardLo))
        ctx.fill(Path(roundedRect: cardR, cornerRadius: 22), with: .color(ChiselPal.cardHi))
        ctx.fill(Path(roundedRect: cardR.insetBy(dx: 2.5, dy: 2.5).offsetBy(dx: 0, dy: 1.5), cornerRadius: 20), with: .color(ChiselPal.card))

        // lawn
        let lawnR = CGRect(x: -110, y: -126, width: 220, height: 190)
        let lawn = Path(roundedRect: lawnR, cornerRadius: 13)
        ctx.fill(Path(roundedRect: lawnR.offsetBy(dx: 0, dy: 2.5), cornerRadius: 13), with: .color(ChiselPal.cardLo))
        ctx.fill(lawn, with: .color(ChiselPal.grass))
        var g = ctx
        g.clip(to: lawn)
        // mow stripes
        for k in -3..<6 {
            let x = Double(k) * 52
            var sp = Path()
            sp.addLines([P(x, 70), P(x + 26, 70), P(x + 26 + 70, -130), P(x + 70, -130)]); sp.closeSubpath()
            g.fill(sp, with: .color(ChiselPal.grassHi.opacity(0.55)))
        }
        // hedge
        var hedge = Path(CGRect(x: -112, y: -130, width: 224, height: 30))
        for i in 0..<12 {
            let x = -104 + Double(i) * 19, r = 10.5 + 2 * rnd(i, 60)
            hedge.addEllipse(in: CGRect(x: x - r, y: -103 - r * 0.7, width: 2 * r, height: 1.6 * r))
        }
        g.fill(hedge.offsetBy(dx: 0, dy: 5), with: .color(ChiselPal.grassLo))
        g.fill(hedge, with: .color(ChiselPal.hedge))
        for i in 0..<12 {
            let x = -104 + Double(i) * 19 - 2, y = -117 + 6 * rnd(i, 61)
            g.fill(Path(ellipseIn: CGRect(x: x - 5, y: y - 3, width: 10, height: 6)), with: .color(ChiselPal.hedgeHi))
        }
        // tufts & daisies that wobble with the burst
        let tufts: [(Double, Double)] = [(-84, 40), (-70, -40), (82, 46), (74, -30), (-40, 54), (50, 8), (-90, -4)]
        for (i, (x, y)) in tufts.enumerated() {
            var c = g
            c.translateBy(x: x, y: y)
            let sway = sin(t / loopT * 2 * .pi * 2 + Double(i) * 1.7) * 0.06 + burstK * 0.5 * (i % 2 == 0 ? 1 : -1)
            c.rotate(by: .radians(sway))
            c.scaleBy(x: 1, y: 1 + burstK * 0.35)
            var blades = Path()
            for b in -1...1 {
                let bx = Double(b) * 4
                blades.move(to: P(bx - 2, 0))
                blades.addQuadCurve(to: P(bx * 2.1, -9 - (b == 0 ? 3 : 0)), control: P(bx - 1, -6))
                blades.addQuadCurve(to: P(bx + 2, 0), control: P(bx + 2, -5))
            }
            c.fill(blades, with: .color(i % 2 == 0 ? ChiselPal.grassLo : ChiselPal.hedge))
            if i % 3 == 1 {
                for pIdx in 0..<5 {
                    let a = Double(pIdx) / 5 * 2 * .pi
                    c.fill(Path(ellipseIn: CGRect(x: 8 + cos(a) * 2.6 - 1.8, y: -4 + sin(a) * 2.6 - 1.8, width: 3.6, height: 3.6)), with: .color(.white))
                }
                c.fill(Path(ellipseIn: CGRect(x: 6.6, y: -5.4, width: 2.8, height: 2.8)), with: .color(ChiselPal.gold))
            }
        }

        // progress bar in the lip
        let trackR = CGRect(x: -86, y: 78, width: 172, height: 15)
        ctx.fill(Path(roundedRect: trackR.offsetBy(dx: 0, dy: 1.5), cornerRadius: 7.5), with: .color(ChiselPal.cardHi))
        ctx.fill(Path(roundedRect: trackR, cornerRadius: 7.5), with: .color(ChiselPal.track))
        var frac = 0.34
        if tb >= 0 {
            let up = 1 - exp(-7 * tb) * cos(13 * tb)
            let down = smooth(tDust + 0.05, tDust + 0.45, t)
            frac = 0.34 + 0.50 * up * (1 - down)
        }
        let fw = max(15, trackR.width * frac)
        let fillR = CGRect(x: trackR.minX, y: trackR.minY, width: fw, height: trackR.height)
        ctx.fill(Path(roundedRect: fillR, cornerRadius: 7.5), with: .color(ChiselPal.grassHi))
        ctx.fill(Path(roundedRect: CGRect(x: fillR.minX + 6, y: fillR.minY + 3, width: max(2, fw - 12), height: 3.4), cornerRadius: 1.7),
                 with: .color(Color.white.opacity(0.45)))
        // bar tip glint on fill
        if tb >= 0 && tb < 0.7 {
            let k = sin(.pi * tb / 0.7)
            star(&ctx, at: P(fillR.maxX - 2, fillR.midY), r: 9 * k, rot: tb * 3, color: .white)
        }
    }
}

// MARK: - Helpers

private extension Color {
    init(_ hex: UInt32, _ a: Double = 1) {
        self.init(.sRGB,
                  red: Double((hex >> 16) & 0xFF) / 255,
                  green: Double((hex >> 8) & 0xFF) / 255,
                  blue: Double(hex & 0xFF) / 255,
                  opacity: a)
    }
}

private func rnd(_ i: Int, _ salt: Int) -> Double {
    let x = sin(Double(i) * 127.1 + Double(salt) * 311.7 + 0.5) * 43758.5453
    return x - floor(x)
}
private func clamp01(_ x: Double) -> Double { min(1, max(0, x)) }
private func smooth(_ a: Double, _ b: Double, _ x: Double) -> Double {
    let t = clamp01((x - a) / (b - a)); return t * t * (3 - 2 * t)
}
private func P(_ x: Double, _ y: Double) -> CGPoint { CGPoint(x: x, y: y) }

private func starPath(_ r: Double, pinch: Double = 0.16) -> Path {
    var p = Path()
    let tips = [P(0, -r), P(r * 0.82, 0), P(0, r), P(-r * 0.82, 0)]
    p.move(to: tips[0])
    for i in 1...4 {
        let a = tips[i - 1], b = tips[i % 4]
        p.addQuadCurve(to: b, control: P((a.x + b.x) * pinch, (a.y + b.y) * pinch))
    }
    p.closeSubpath()
    return p
}

// MARK: - Palette

private enum ChiselPal {
    static let bg0 = Color(0x1B2530), bg1 = Color(0x0E1319)
    static let card = Color(0xC9EFE2), cardHi = Color(0xE4FAF1), cardLo = Color(0x8CC9B8)
    static let grass = Color(0x4DBE38), grassHi = Color(0x63D148), grassLo = Color(0x379F2F)
    static let hedge = Color(0x2C8E2E), hedgeHi = Color(0x3BA637)
    static let stoneHi = Color(0xEEFDFA), stone = Color(0xCDEFEC), stoneMid = Color(0xB4E2DF)
    static let stoneSide = Color(0x86C8C6), stoneDeep = Color(0x64A9AC), carve = Color(0x79BDBD)
    static let track = Color(0x5FA596), gold = Color(0xFFE27A)
}

// MARK: - Shapes

private let depthVec = CGSize(width: 0.55, height: -0.40)

private let catPath: Path = {
    var p = Path()
    // body
    p.move(to: P(-31, 0))
    p.addCurve(to: P(-17, -54), control1: P(-36, -24), control2: P(-27, -46))
    p.addLine(to: P(17, -54))
    p.addCurve(to: P(31, 0), control1: P(27, -46), control2: P(36, -24))
    p.closeSubpath()
    // head
    p.addEllipse(in: CGRect(x: -38, y: -101, width: 76, height: 58))
    // ears
    for s in [-1.0, 1.0] {
        p.move(to: P(s * 36, -78))
        p.addQuadCurve(to: P(s * 30, -121), control: P(s * 37, -104))
        p.addQuadCurve(to: P(s * 5, -97), control: P(s * 20, -116))
        p.closeSubpath()
    }
    // tail
    var tail = Path()
    tail.move(to: P(24, -7))
    tail.addCurve(to: P(46, -46), control1: P(50, -4), control2: P(56, -30))
    p.addPath(tail.strokedPath(StrokeStyle(lineWidth: 12, lineCap: .round)))
    return p
}()

private let blockPath: Path = {
    var p = Path()
    let pts = [P(-35, 0), P(-37, -38), P(-31, -76), P(-34, -103), P(-21, -118), P(7, -122),
               P(27, -113), P(31, -84), P(36, -52), P(33, -20), P(35, 0)]
    p.addLines(pts); p.closeSubpath()
    return p.strokedPath(StrokeStyle(lineWidth: 5, lineJoin: .round)).union(p)
}()

private let chiselPts: [CGPoint] = [P(-13, -86), P(15, -55), P(-7, -27)]
private let chiselTimes: [Double] = [0.50, 0.86, 1.22]

// MARK: - Timeline constants

private let loopT = 4.5
private let tAntic = 1.50, tBurst = 1.72
private let tSquat = 3.72, tDust = 3.86, tSwap = 4.02

private struct ChiselPoke { var time: Double; var pos: CGPoint }
