import SwiftUI

// 需要 iOS 17 及以上
/// 侧边磁吸灵动条（项目页「邀请协作者」）：点按钮，黑色灵动条贴着右边缘液态滑出；手指沿条上下滑，头像磁吸放大、条体被手指「吸」得鼓出；
/// 松手，条体向左膨胀成深色名单 → 弹窗确认 → 整体收回右边缘。5.5 秒自动循环；从右边缘按住也能直接拉出来选人。
/// 全部用 SwiftUI 视图逐帧驱动；弹簧、形状、时序照搬参考实现，文字换成中文
struct EdgeIslandInvite: View {
    @State private var model = EdgeModel()
    @State private var started = false

    var body: some View {
        GeometryReader { geo in
            let size = geo.size
            TimelineView(.animation) { tl in
                frame(date: tl.date, size: size)
            }
        }
        .ignoresSafeArea()
        .background(Color.black)
    }

    func frame(date: Date, size: CGSize) -> some View {
        model.step(date: date, size: size)
        let m = model
        let g = m.geo
        let pressBtn: CGFloat = (m.fPress.x > 0.5 && abs(m.finger.y - m.buttonCenter.y) < 30 && m.finger.x < size.width - 110 && m.sheetE < 0.3) ? 1 : 0
        return ZStack {
            EdgeProjectsScreen(btn: m.btn.x, isl: m.isl.x, top: m.top, press: pressBtn)
            Group {
                grabber(m, size)
                island(m, g, size)
                Group {
                    sheetContent(m, size)
                    avatars(m, g, size)
                }
                .mask(EdgeShape(geo: g).fill(Color.white).frame(width: size.width, height: size.height))
                label(m, g, size)
                alertView(m, size)
                ripples(m)
                fingerView(m)
            }
            .allowsHitTesting(false)
        }
        .frame(width: size.width, height: size.height)
        .clipped()
        .contentShape(Rectangle())
        .gesture(
            DragGesture(minimumDistance: 0, coordinateSpace: .local)
                .onChanged { v in
                    m.touchChanged(v.location, start: !started)
                    started = true
                }
                .onEnded { v in
                    m.touchEnded(v.location)
                    started = false
                }
        )
    }

    // 边缘待机小把手:提示"这里能拉出东西"
    func grabber(_ m: EdgeModel, _ size: CGSize) -> some View {
        let a = Double(clamp(1 - m.isl.x * 3, 0, 1)) * Double(1 - smooth(m.sheetE * 4))
        return Capsule()
            .fill(Color.white.opacity(0.55))
            .frame(width: 5, height: 46)
            .position(x: size.width - 5.5, y: m.defaultCenterY)
            .opacity(a)
    }

    func island(_ m: EdgeModel, _ g: EdgeGeo, _ size: CGSize) -> some View {
        let sS = smooth(m.sheetE)
        let shape = EdgeShape(geo: g)
        let shadowA = 0.5 * Double(clamp(g.depth / 40, 0, 1)) * Double(1 - sS)
        return ZStack {
            shape
                .fill(Color.black)
                .shadow(color: Color(red: 0.02, green: 0.06, blue: 0.28).opacity(shadowA), radius: 16, x: -6, y: 8)
            shape
                .stroke(LinearGradient(colors: [Color.white.opacity(0.0), Color.white.opacity(0.34), Color(red: 0.55, green: 0.72, blue: 1).opacity(0.3), Color.white.opacity(0.0)],
                                       startPoint: UnitPoint(x: 1, y: (g.centerY - g.halfH) / max(size.height, 1)),
                                       endPoint: UnitPoint(x: 1, y: (g.centerY + g.halfH) / max(size.height, 1))),
                        lineWidth: 1.2)
                .opacity(Double(1 - sS))
        }
        .frame(width: size.width, height: size.height)
    }

    func sheetContent(_ m: EdgeModel, _ size: CGSize) -> some View {
        let W = size.width
        let sE = m.sheetE
        let ta = smooth((sE - 0.5) / 0.4)
        let glow = Double(clamp(m.selGlow.x, 0, 1))
        return ZStack {
            Text("邀请协作者")
                .font(.system(size: 26, weight: .bold, design: .rounded))
                .foregroundColor(.white)
                .frame(width: W - m.padX * 2 - 4, alignment: .leading)
                .position(x: W / 2 + (1 - ta) * 30, y: m.top + 22)
                .opacity(Double(ta))
            ForEach(0..<edgePeople.count, id: \.self) { i in
                rowView(i, a: m.rowAlpha(i), isSel: i == m.sel, glow: glow, W: W)
                    .position(x: W / 2 + (1 - m.rowAlpha(i)) * 46, y: m.rowMidY(i))
            }
        }
        .frame(width: size.width, height: size.height)
        .opacity(sE > 0.02 ? 1 : 0)
    }

    func rowView(_ i: Int, a: CGFloat, isSel: Bool, glow: Double, W: CGFloat) -> some View {
        let p = edgePeople[i]
        let dot: Color = p.status == "在线" ? Color(red: 0.3, green: 0.85, blue: 0.45) : (p.status == "离开" ? Color(red: 1, green: 0.75, blue: 0.25) : Color.gray)
        let accent = Color(red: 0.35, green: 0.62, blue: 1)
        return HStack(spacing: 0) {
            Color.clear.frame(width: 62, height: 10)
            VStack(alignment: .leading, spacing: 4) {
                Text(p.name).font(.system(size: 16, weight: .semibold)).foregroundColor(.white)
                HStack(spacing: 5) {
                    Circle().fill(dot).frame(width: 7, height: 7)
                    Text(p.status).font(.system(size: 12, weight: .medium)).foregroundColor(Color.white.opacity(0.55))
                }
            }
            Spacer(minLength: 0)
            ZStack {
                Image(systemName: "chevron.right").font(.system(size: 12, weight: .bold)).foregroundColor(Color.white.opacity(0.25))
                    .opacity(isSel ? 1 - glow : 1)
                Image(systemName: "checkmark.circle.fill").font(.system(size: 20, weight: .semibold)).foregroundColor(accent)
                    .opacity(isSel ? glow : 0)
            }
            .frame(width: 28)
        }
        .padding(.trailing, 12)
        .frame(width: W - 52, height: 58)
        .background(RoundedRectangle(cornerRadius: 18, style: .continuous).fill(Color.white.opacity(isSel ? 0.085 + 0.075 * glow : 0.085)))
        .overlay(RoundedRectangle(cornerRadius: 18, style: .continuous).stroke(accent.opacity(isSel ? 0.9 * glow : 0), lineWidth: 1.6))
        .opacity(Double(a))
    }

    func avatars(_ m: EdgeModel, _ g: EdgeGeo, _ size: CGSize) -> some View {
        let d: CGFloat = EdgeModel.avatarR * 2
        return ZStack {
            ForEach(0..<edgePeople.count, id: \.self) { i in
                let st = m.avatarState(i, geo: g)
                ZStack {
                    Circle().stroke(Color.white.opacity(st.ring * 0.95), lineWidth: 1.4)
                        .frame(width: d + 6, height: d + 6)
                    EdgeAvatar(person: edgePeople[i]).frame(width: d, height: d)
                        .opacity(st.opacity)
                }
                .scaleEffect(st.scale)
                .position(st.c)
            }
        }
        .frame(width: size.width, height: size.height)
    }

    func label(_ m: EdgeModel, _ g: EdgeGeo, _ size: CGSize) -> some View {
        let la = clamp(m.magV, 0, 1) * (1 - smooth(m.sheetE * 3))
        let st = m.avatarState(m.sel, geo: g)
        let r = EdgeModel.avatarR * st.scale
        let edge = size.width - g.profile(st.c.y)
        let right = min(edge, st.c.x - r) - 12
        return Text(edgePeople[m.sel].name)
            .font(.system(size: 14, weight: .semibold, design: .rounded))
            .foregroundColor(.white)
            .lineLimit(1)
            .fixedSize()
            .padding(.horizontal, 13)
            .frame(height: 34)
            .background(Capsule().fill(Color.black))
            .shadow(color: Color(red: 0.02, green: 0.06, blue: 0.3).opacity(0.35), radius: 8, y: 5)
            .frame(width: 240, alignment: .trailing)
            .position(x: right - 120 + (1 - la) * 16, y: st.c.y)
            .opacity(Double(la))
    }

    func alertView(_ m: EdgeModel, _ size: CGSize) -> some View {
        let al = m.alert.x
        let a = clamp(al, 0, 1)
        let c = m.alertCenter
        let okPressed = clamp(m.fPress.x, 0, 1) * (abs(m.finger.y - m.okCenter.y) < 30 ? 1 : 0)
        let p = edgePeople[m.sel]
        return ZStack {
            Color.black.opacity(0.55 * Double(a))
            VStack(spacing: 0) {
                HStack(spacing: 11) {
                    EdgeAvatar(person: p).frame(width: 38, height: 38)
                    VStack(alignment: .leading, spacing: 3) {
                        Text(p.name).font(.system(size: 17, weight: .bold)).foregroundColor(.white)
                        Text("邀请已发送").font(.system(size: 13, weight: .medium)).foregroundColor(Color.white.opacity(0.55))
                    }
                    Spacer(minLength: 0)
                }
                .padding(.horizontal, 19)
                .frame(height: 80)
                Spacer(minLength: 0)
                Text("好的").font(.system(size: 16, weight: .semibold)).foregroundColor(.white)
                    .frame(width: 238, height: 40)
                    .background(Capsule().fill(Color(red: 0.25, green: 0.52, blue: 0.98).opacity(1 - 0.3 * Double(okPressed))))
                    .scaleEffect(1 - 0.04 * okPressed)
                Color.clear.frame(height: 16)
            }
            .frame(width: 270, height: 156)
            .background(RoundedRectangle(cornerRadius: 26, style: .continuous)
                .fill(LinearGradient(colors: [Color(white: 0.2), Color(white: 0.13)], startPoint: .top, endPoint: .bottom)))
            .overlay(RoundedRectangle(cornerRadius: 26, style: .continuous).stroke(Color.white.opacity(0.12), lineWidth: 1))
            .scaleEffect(0.82 + 0.18 * al)
            .opacity(Double(smooth(a * 1.4)))
            .position(c)
        }
        .frame(width: size.width, height: size.height)
        .opacity(al > 0.01 ? 1 : 0)
    }

    func ripples(_ m: EdgeModel) -> some View {
        ZStack {
            ForEach(m.ripples) { rp in
                let u = clamp(CGFloat((m.clock - rp.t) / 0.55), 0, 1)
                let r = 16 + 34 * (1 - pow(1 - u, 3))
                Circle().stroke(Color.white.opacity(Double(1 - u) * 0.5), lineWidth: 2)
                    .frame(width: 2 * r, height: 2 * r)
                    .position(rp.p)
            }
        }
    }

    func fingerView(_ m: EdgeModel) -> some View {
        let fa = clamp(m.fAlpha.x, 0, 1)
        let pr = clamp(m.fPress.x, -0.2, 1.2)
        let r = 23 - 5 * pr
        return Circle()
            .fill(RadialGradient(colors: [Color(white: 0.95).opacity(0.62 + 0.2 * Double(pr)), Color(white: 0.72).opacity(0.5 + 0.2 * Double(pr))],
                                 center: UnitPoint(x: 0.4, y: 0.38), startRadius: 0, endRadius: r * 1.2))
            .overlay(Circle().stroke(Color.white.opacity(0.75), lineWidth: 1.2))
            .frame(width: 2 * r, height: 2 * r)
            .shadow(color: Color.black.opacity(0.25), radius: 6, y: 4)
            .position(m.finger)
            .opacity(Double(fa))
    }
}


// MARK: - Helpers

@inline(__always) private func clamp<T: Comparable>(_ v: T, _ a: T, _ b: T) -> T { min(max(v, a), b) }
@inline(__always) private func lerp(_ a: CGFloat, _ b: CGFloat, _ t: CGFloat) -> CGFloat { a + (b - a) * t }
@inline(__always) private func smooth(_ t: CGFloat) -> CGFloat { let x = clamp(t, 0, 1); return x * x * (3 - 2 * x) }

struct EdgeSpring {
    var x: CGFloat = 0
    var v: CGFloat = 0
    var target: CGFloat = 0
    var k: CGFloat = 220
    var c: CGFloat = 22
    mutating func step(_ dt: CGFloat) {
        let a = -k * (x - target) - c * v
        v += a * dt
        x += v * dt
    }
}

struct EdgePerson {
    let name: String
    let status: String
    let bg1: Color, bg2: Color
    let skin: Color, hair: Color, shirt: Color
}

let edgePeople: [EdgePerson] = [
    EdgePerson(name: "陈晨", status: "在线", bg1: Color(red: 0.99, green: 0.78, blue: 0.45), bg2: Color(red: 0.96, green: 0.45, blue: 0.35),
           skin: Color(red: 0.98, green: 0.84, blue: 0.72), hair: Color(red: 0.16, green: 0.12, blue: 0.12), shirt: Color(red: 0.2, green: 0.25, blue: 0.4)),
    EdgePerson(name: "金素妍", status: "在线", bg1: Color(red: 0.98, green: 0.62, blue: 0.75), bg2: Color(red: 0.72, green: 0.36, blue: 0.86),
           skin: Color(red: 0.99, green: 0.88, blue: 0.80), hair: Color(red: 0.35, green: 0.16, blue: 0.12), shirt: Color.white),
    EdgePerson(name: "马骁", status: "离开", bg1: Color(red: 0.45, green: 0.86, blue: 0.80), bg2: Color(red: 0.16, green: 0.55, blue: 0.75),
           skin: Color(red: 0.80, green: 0.60, blue: 0.46), hair: Color(red: 0.10, green: 0.08, blue: 0.08), shirt: Color(red: 0.95, green: 0.95, blue: 0.9)),
    EdgePerson(name: "王艾玛", status: "在线", bg1: Color(red: 1.0, green: 0.86, blue: 0.5), bg2: Color(red: 0.98, green: 0.6, blue: 0.3),
           skin: Color(red: 0.99, green: 0.86, blue: 0.76), hair: Color(red: 0.85, green: 0.6, blue: 0.25), shirt: Color(red: 0.85, green: 0.25, blue: 0.35)),
    EdgePerson(name: "李杰", status: "在线", bg1: Color(red: 0.62, green: 0.70, blue: 1.0), bg2: Color(red: 0.36, green: 0.36, blue: 0.9),
           skin: Color(red: 0.93, green: 0.76, blue: 0.62), hair: Color(red: 0.2, green: 0.14, blue: 0.1), shirt: Color(red: 0.12, green: 0.14, blue: 0.2)),
    EdgePerson(name: "欧丽薇", status: "离线", bg1: Color(red: 0.75, green: 0.92, blue: 0.55), bg2: Color(red: 0.25, green: 0.7, blue: 0.45),
           skin: Color(red: 0.72, green: 0.52, blue: 0.4), hair: Color(red: 0.12, green: 0.08, blue: 0.07), shirt: Color(red: 1.0, green: 0.9, blue: 0.6)),
    EdgePerson(name: "朴大卫", status: "在线", bg1: Color(red: 0.7, green: 0.75, blue: 0.82), bg2: Color(red: 0.36, green: 0.42, blue: 0.52),
           skin: Color(red: 0.97, green: 0.82, blue: 0.7), hair: Color(red: 0.25, green: 0.2, blue: 0.18), shirt: Color(red: 0.25, green: 0.5, blue: 0.9)),
    EdgePerson(name: "苏菲", status: "离开", bg1: Color(red: 1.0, green: 0.7, blue: 0.62), bg2: Color(red: 0.9, green: 0.32, blue: 0.5),
           skin: Color(red: 1.0, green: 0.9, blue: 0.84), hair: Color(red: 0.7, green: 0.3, blue: 0.16), shirt: Color(red: 0.3, green: 0.2, blue: 0.45)),
]

// MARK: - Avatar (pure shapes)

struct EdgeFringe: Shape {
    func path(in rect: CGRect) -> Path {
        let r = rect.width / 2
        let c = CGPoint(x: rect.midX, y: rect.midY)
        var fr = Path()
        fr.addArc(center: CGPoint(x: c.x, y: c.y - r * 0.18), radius: r * 0.42, startAngle: .degrees(180), endAngle: .degrees(360), clockwise: false)
        fr.addQuadCurve(to: CGPoint(x: c.x - r * 0.42, y: c.y - r * 0.18), control: CGPoint(x: c.x - r * 0.05, y: c.y - r * 0.42))
        fr.closeSubpath()
        return fr
    }
}

struct EdgeAvatar: View {
    let person: EdgePerson
    var body: some View {
        GeometryReader { g in
            let r = min(g.size.width, g.size.height) / 2
            ZStack {
                Circle().fill(LinearGradient(colors: [person.bg1, person.bg2], startPoint: .topLeading, endPoint: .bottomTrailing))
                Ellipse().fill(person.shirt).frame(width: r * 1.56, height: r * 1.5).offset(y: r * 1.17)
                RoundedRectangle(cornerRadius: r * 0.12).fill(person.skin).frame(width: r * 0.34, height: r * 0.5).offset(y: r * 0.35)
                Ellipse().fill(person.hair).frame(width: r * 0.94, height: r * 0.92).offset(y: -r * 0.2)
                Ellipse().fill(person.skin).frame(width: r * 0.72, height: r * 0.82).offset(y: -r * 0.03)
                EdgeFringe().fill(person.hair)
                Circle().fill(LinearGradient(colors: [Color.white.opacity(0.2), Color.white.opacity(0)], startPoint: .top, endPoint: .center))
            }
            .frame(width: 2 * r, height: 2 * r)
            .clipShape(Circle())
            .frame(width: g.size.width, height: g.size.height)
        }
    }
}

// MARK: - Island geometry

struct EdgeGeo {
    var depth: CGFloat = 0
    var halfH: CGFloat = 180
    var fillet: CGFloat = 48
    var bulge: CGFloat = 0
    var fy: CGFloat = 0
    var centerY: CGFloat = 0

    /// 端部轮廓:贴边处一段凹圆角(rc)融入屏幕边缘,再接一段凸圆角(rv)转入平直条身。
    func base(_ e: CGFloat) -> CGFloat {
        if e <= 0 || depth <= 0 { return 0 }
        let rc = min(depth * 0.4, 26), rv = min(depth * 0.6, 40)
        if e < rc { return rc - (rc * rc - e * e).squareRoot() }
        if e < rc + rv {
            let q = rv - (e - rc)
            return depth - rv + max(0, rv * rv - q * q).squareRoot()
        }
        return depth
    }
    func profile(_ y: CGFloat) -> CGFloat {
        let b = base(halfH - abs(y - centerY))
        if b <= 0 { return 0 }
        let dy = y - fy
        return b + bulge * exp(-dy * dy / (2 * 50 * 50)) * (b / max(depth, 1))
    }
}

/// 贴在右侧屏幕边缘的液态黑条:主体平直,上下以凹圆角融入边缘;手指附近鼓出;可一路膨胀到铺满全屏。
struct EdgeShape: Shape {
    var geo: EdgeGeo
    func path(in rect: CGRect) -> Path {
        let W = rect.width, H = rect.height
        var path = Path()
        guard geo.depth > 0.3 else { return path }
        let y0 = max(-20, geo.centerY - geo.halfH), y1 = min(H + 20, geo.centerY + geo.halfH)
        guard y1 > y0 else { return path }
        path.move(to: CGPoint(x: W + 6, y: y0))
        var y = y0
        while y < y1 {
            path.addLine(to: CGPoint(x: W - geo.profile(y), y: y))
            y += 1
        }
        path.addLine(to: CGPoint(x: W - geo.profile(y1), y: y1))
        path.addLine(to: CGPoint(x: W + 6, y: y1))
        path.closeSubpath()
        return path
    }
}

// MARK: - Model

struct EdgeRipple: Identifiable { let id: Int; let p: CGPoint; let t: Double }

struct EdgeAvatarState {
    var c: CGPoint = .zero
    var scale: CGFloat = 1
    var opacity: Double = 0
    var ring: Double = 0
}

final class EdgeModel {
    static let period: Double = 5.5
    static let lead: Double = 1.0          // 启动后静置,再开始循环
    static let islandCount = 5
    static let spacing: CGFloat = 52
    static let avatarR: CGFloat = 19
    static let baseDepth: CGFloat = 66

    var size: CGSize = .zero
    var lastDate: Date?
    var autoStart: Date?

    var btn = EdgeSpring(k: 260, c: 21)
    var isl = EdgeSpring(k: 290, c: 17)
    var mag = EdgeSpring(k: 320, c: 26)
    var sheet = EdgeSpring(k: 170, c: 22)
    var alert = EdgeSpring(k: 380, c: 26)
    var fAlpha = EdgeSpring(k: 500, c: 42)
    var fPress = EdgeSpring(k: 600, c: 36)
    var selGlow = EdgeSpring(k: 300, c: 30)

    var finger: CGPoint = .zero
    var fy: CGFloat = 0
    var fx: CGFloat = 0
    var centerY: CGFloat = 0
    var sel: Int = 2
    var ripples: [EdgeRipple] = []
    var rippleSeq = 0
    var clock: Double = 0
    var wasPressed = false

    // interactive
    var interactive = false
    var touching = false
    var lastTouch: Double = 0
    var alertAt: Double?
    var touchStart: CGPoint = .zero
    var grabbed = false
    let haptic = UISelectionFeedbackGenerator()
    let impact = UIImpactFeedbackGenerator(style: .medium)

    var top: CGFloat { 66 }
    var defaultCenterY: CGFloat { size.height * 0.56 }
    var buttonCenter: CGPoint { CGPoint(x: size.width / 2, y: top + 44 + 20 + 16 + 174 + 22) }
    var alertCenter: CGPoint { CGPoint(x: size.width / 2, y: size.height * 0.5) }
    var okCenter: CGPoint { CGPoint(x: size.width / 2, y: alertCenter.y + 78 - 16 - 20) }

    // list layout
    let rowH: CGFloat = 58, rowGap: CGFloat = 10, padX: CGFloat = 26
    var listTop: CGFloat { top + 62 }
    func rowMidY(_ i: Int) -> CGFloat { listTop + CGFloat(i) * (rowH + rowGap) + rowH / 2 }

    func addRipple(_ p: CGPoint) { rippleSeq += 1; ripples.append(EdgeRipple(id: rippleSeq, p: p, t: clock)) }

    func avatarBaseY(_ i: Int) -> CGFloat {
        centerY + (CGFloat(i) - CGFloat(Self.islandCount - 1) / 2) * Self.spacing
    }
    func nearest(_ y: CGFloat) -> Int {
        let f = (y - centerY) / Self.spacing + CGFloat(Self.islandCount - 1) / 2
        return clamp(Int(f.rounded()), 0, Self.islandCount - 1)
    }

    var sheetE: CGFloat { max(0, sheet.x) }
    var magV: CGFloat { clamp(mag.x, 0, 1.2) }

    var geo: EdgeGeo {
        let sE = sheetE
        let pull = clamp((size.width - 33 - fx) * 0.55, 0, 36)
        return EdgeGeo(
            depth: max(0, isl.x) * Self.baseDepth + smooth(sE) * (size.width + 30) + max(0, sheet.x - 1) * 60,
            halfH: 150 + 34 * clamp(isl.x, 0, 1.3) + 10 * mag.x + sE * size.height * 1.7,
            fillet: 48 + sE * size.height * 0.8,
            bulge: max(0, mag.x) * (8 + pull) * max(0, 1 - sE * 1.5),
            fy: fy, centerY: centerY)
    }

    func rowAlpha(_ i: Int) -> CGFloat { smooth((sheetE - 0.42 - CGFloat(i) * 0.035) / 0.38) }

    func avatarState(_ i: Int, geo: EdgeGeo) -> EdgeAvatarState {
        let W = size.width
        let sS = smooth(sheetE)
        let target = CGPoint(x: padX + 32, y: rowMidY(i))
        if i >= Self.islandCount {
            let a = rowAlpha(i)
            return EdgeAvatarState(c: CGPoint(x: target.x + (1 - a) * 46, y: target.y), scale: 1, opacity: Double(a), ring: 0)
        }
        let m = magV
        let by = avatarBaseY(i)
        let dy = by - fy
        let g = exp(-dy * dy / (2 * 36 * 36))
        let push = m * 15 * (dy / Self.spacing) * exp(-dy * dy / (2 * 80 * 80))
        let iy = by + push
        let prof = min(geo.profile(iy), 130)
        let ix = W - prof + 33 + m * g * 4
        let appear = smooth((isl.x - 0.2 - CGFloat(abs(i - 2)) * 0.08) / 0.5)
        let vis = max(appear, sS)
        let fly = smooth((sheetE - 0.05) / 0.85)
        let arc = sin(fly * .pi) * -24 * (i == sel ? 1.6 : 1)
        let scale = lerp((1 + 0.42 * m * g) * (0.4 + 0.6 * vis), 1, fly)
        let focus = max(g * m, 1 - m * 0.55, fly)
        return EdgeAvatarState(
            c: CGPoint(x: lerp(ix, target.x, fly), y: lerp(iy, target.y, fly) + arc),
            scale: scale,
            opacity: Double(clamp(vis * (0.45 + 0.55 * focus), 0, 1)),
            ring: Double(clamp(m * g * (1 - fly * 2), 0, 1)))
    }

    // MARK: auto script
    func scriptFinger(_ t: Double) -> CGPoint {
        let W = size.width, H = size.height
        let B = buttonCenter
        let ix = W - 33
        func I(_ i: CGFloat, _ dx: CGFloat) -> CGPoint { CGPoint(x: ix + dx, y: defaultCenterY + (i - 2) * Self.spacing) }
        let P = CGPoint(x: W * 0.74, y: H * 0.74)
        let ok = okCenter
        let keys: [(Double, CGPoint)] = [
            (0.0, CGPoint(x: B.x + 56, y: B.y + 120)),
            (0.36, CGPoint(x: B.x + 8, y: B.y + 3)),
            (0.56, CGPoint(x: B.x + 8, y: B.y + 3)),
            (1.05, I(0, -2)),
            (1.2, I(0, -2)),
            (1.7, I(2, -14)),
            (2.1, I(4, -30)),
            (2.55, I(1, -40)),
            (2.95, I(3, -12)),
            (3.12, I(3, -12)),
            (3.13, P),
            (3.8, P),
            (4.2, CGPoint(x: ok.x + 6, y: ok.y + 3)),
            (4.6, CGPoint(x: ok.x + 6, y: ok.y + 3)),
            (5.5, CGPoint(x: ok.x + 40, y: ok.y + 90)),
        ]
        for i in 0..<(keys.count - 1) {
            let (t0, p0) = keys[i], (t1, p1) = keys[i + 1]
            if t >= t0 && t <= t1 {
                let u = smooth(CGFloat((t - t0) / max(t1 - t0, 0.0001)))
                return CGPoint(x: lerp(p0.x, p1.x, u), y: lerp(p0.y, p1.y, u))
            }
        }
        return keys.last!.1
    }

    func step(date: Date, size: CGSize) {
        self.size = size
        if centerY == 0 { centerY = defaultCenterY; fy = centerY; fx = size.width }
        guard let last = lastDate else {
            lastDate = date; autoStart = date
            return
        }
        var dt = date.timeIntervalSince(last)
        lastDate = date
        if dt <= 0 { return }
        dt = min(dt, 1.0 / 20.0)
        clock += dt

        if interactive {
            if let a = alertAt, clock >= a, sheet.target > 0.5 { alert.target = 1; alertAt = nil }
            if !touching {
                let idle = clock - lastTouch
                if idle > 4.0 {
                    alert.target = 0; sheet.target = 0; isl.target = 0; btn.target = 0; mag.target = 0
                }
                if idle > 5.0 {
                    interactive = false
                    autoStart = date.addingTimeInterval(-Self.lead)
                    centerY = defaultCenterY
                }
            }
            fAlpha.target = touching ? 1 : 0
            fPress.target = touching ? 1 : 0
        }
        if !interactive, let s = autoStart {
            let el = date.timeIntervalSince(s) - Self.lead
            let t = el < 0 ? 0 : el.truncatingRemainder(dividingBy: Self.period)
            let open = t >= 0.46 && t < 4.5
            btn.target = open ? 1 : 0
            isl.target = open ? 1 : 0
            let dragging = t >= 1.05 && t < 3.0
            mag.target = dragging ? 1 : 0
            sheet.target = (t >= 3.0 && t < 4.5) ? 1 : 0
            alert.target = (t >= 3.5 && t < 4.4) ? 1 : 0
            finger = scriptFinger(t)
            if t < 3.0 { fy = finger.y; fx = finger.x }
            if dragging { sel = nearest(fy) }
            fAlpha.target = ((t >= 0.06 && t < 3.06) || (t >= 3.82 && t < 4.62)) ? 1 : 0
            let pressed = (t >= 0.38 && t < 0.52) || dragging || (t >= 4.25 && t < 4.4)
            fPress.target = pressed ? 1 : 0
            if pressed && !wasPressed { addRipple(finger) }
            if !pressed && wasPressed && t >= 3.0 && t < 3.1 { addRipple(finger) }
            wasPressed = pressed
        }
        selGlow.target = sheet.target

        let sub = max(1, Int((dt / (1.0 / 240.0)).rounded(.up)))
        let h = CGFloat(dt) / CGFloat(sub)
        for _ in 0..<sub {
            btn.step(h); isl.step(h); mag.step(h); sheet.step(h); alert.step(h)
            fAlpha.step(h); fPress.step(h); selGlow.step(h)
        }
        ripples.removeAll { clock - $0.t > 0.6 }
    }

    // MARK: touch
    func touchChanged(_ p: CGPoint, start: Bool) {
        let W = size.width
        if start {
            interactive = true
            touching = true
            touchStart = p
            grabbed = false
            addRipple(p)
            haptic.prepare()
            if sheet.target < 0.5 {
                let islandOpen = isl.target > 0.5
                let nearIsland = islandOpen && p.x > W - 120 && abs(p.y - centerY) < 190
                if (!islandOpen && p.x > W - 60) || nearIsland {
                    if !islandOpen && isl.x < 0.15 {
                        centerY = clamp(p.y, 230, size.height - 230)
                    }
                    isl.target = 1; btn.target = 1; mag.target = 1
                    grabbed = true
                    impact.impactOccurred(intensity: 0.6)
                }
            }
        }
        lastTouch = clock
        finger = p
        if grabbed {
            fy = p.y; fx = p.x
            let n = nearest(p.y)
            if n != sel { sel = n; haptic.selectionChanged() }
        }
    }

    func touchEnded(_ p: CGPoint) {
        touching = false
        lastTouch = clock
        let W = size.width
        if sheet.target > 0.5 {
            alert.target = 0; sheet.target = 0; isl.target = 0; btn.target = 0; alertAt = nil
        } else if grabbed {
            mag.target = 0
            if p.x > W - 150 {
                sheet.target = 1
                alertAt = clock + 0.6
                impact.impactOccurred()
                addRipple(p)
            }
        } else {
            let b = buttonCenter
            let moved = hypot(p.x - touchStart.x, p.y - touchStart.y)
            if moved < 14 && abs(p.y - b.y) < 30 && abs(p.x - b.x) < W / 2 - 30 {
                let open = isl.target > 0.5
                if !open { centerY = defaultCenterY; fy = centerY; fx = W }
                isl.target = open ? 0 : 1
                btn.target = open ? 0 : 1
                impact.impactOccurred(intensity: 0.7)
            } else if moved < 14 && isl.target > 0.5 {
                isl.target = 0; btn.target = 0
            }
        }
        grabbed = false
    }
}

struct EdgeProjectsScreen: View {
    let btn: CGFloat
    let isl: CGFloat
    let top: CGFloat
    let press: CGFloat

    static let blue = Color(red: 0.235, green: 0.49, blue: 0.95)

    var body: some View {
        GeometryReader { geo in
            let W = geo.size.width
            let inner = W - 40 - 32
            let b = clamp(btn, 0, 1)
            ZStack(alignment: .top) {
                LinearGradient(colors: [Color(red: 0.27, green: 0.53, blue: 0.97), Color(red: 0.2, green: 0.44, blue: 0.93)], startPoint: .top, endPoint: .bottom)
                VStack(spacing: 0) {
                    // header
                    HStack {
                        Text("项目").font(.system(size: 30, weight: .bold, design: .rounded)).foregroundColor(.white)
                        Spacer()
                        EdgeAvatar(person: edgePeople[5]).frame(width: 38, height: 38)
                            .overlay(Circle().stroke(Color.white.opacity(0.7), lineWidth: 1.5))
                    }
                    .frame(height: 44)
                    Color.clear.frame(height: 20)
                    // card
                    VStack(spacing: 0) {
                        HStack(spacing: 12) {
                            RoundedRectangle(cornerRadius: 12, style: .continuous).fill(Color.white.opacity(0.18))
                                .frame(width: 44, height: 44)
                                .overlay(Image(systemName: "paperplane.fill").font(.system(size: 18, weight: .semibold)).foregroundColor(.white))
                            VStack(alignment: .leading, spacing: 4) {
                                Text("App 改版").font(.system(size: 18, weight: .bold)).foregroundColor(.white)
                                Text("进行中 · 已完成 68%").font(.system(size: 13, weight: .medium)).foregroundColor(.white.opacity(0.7))
                            }
                            Spacer(minLength: 0)
                        }
                        .frame(height: 44)
                        Color.clear.frame(height: 12)
                        ZStack(alignment: .leading) {
                            Capsule().fill(Color.white.opacity(0.2))
                            Capsule().fill(Color(red: 0.25, green: 0.86, blue: 0.45)).frame(width: inner * 0.68)
                        }
                        .frame(height: 4)
                        Color.clear.frame(height: 14)
                        Text("重新设计界面，让用户更愿意用，看起来也更新鲜。")
                            .font(.system(size: 14, weight: .regular)).foregroundColor(.white.opacity(0.82))
                            .lineLimit(2)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .frame(height: 40, alignment: .topLeading)
                        Color.clear.frame(height: 14)
                        HStack(spacing: 0) {
                            Text("成员").font(.system(size: 13, weight: .medium)).foregroundColor(.white.opacity(0.7))
                            Spacer()
                            HStack(spacing: -9) {
                                ForEach(0..<3, id: \.self) { i in
                                    EdgeAvatar(person: edgePeople[i]).frame(width: 30, height: 30)
                                        .overlay(Circle().stroke(Self.blue, lineWidth: 2))
                                }
                                Text("+3").font(.system(size: 11, weight: .bold)).foregroundColor(.white)
                                    .frame(width: 30, height: 30)
                                    .background(Circle().fill(Color.white.opacity(0.25)))
                                    .overlay(Circle().stroke(Self.blue, lineWidth: 2))
                            }
                        }
                        .frame(height: 30)
                        Color.clear.frame(height: 16)
                        // morphing button
                        ZStack {
                            Capsule(style: .continuous)
                                .fill(Color(red: lerp(1, 0.93, b), green: lerp(1, 0.2, b), blue: lerp(1, 0.27, b)))
                                .frame(width: max(44, lerp(inner, 66, btn)), height: 44)
                                .shadow(color: Color(red: 0.6, green: 0.05, blue: 0.15).opacity(0.35 * b), radius: 10, y: 5)
                            HStack(spacing: 6) {
                                Image(systemName: "plus").font(.system(size: 13, weight: .bold))
                                Text("邀请协作者").font(.system(size: 15, weight: .semibold))
                            }
                            .foregroundColor(Self.blue)
                            .opacity(Double(1 - smooth(b * 2.2)))
                            .scaleEffect(1 - 0.25 * b)
                            Image(systemName: "xmark").font(.system(size: 16, weight: .heavy)).foregroundColor(.white)
                                .opacity(Double(smooth((b - 0.4) / 0.5)))
                                .rotationEffect(.degrees(Double(-90 * (1 - btn))))
                                .scaleEffect(0.5 + 0.5 * btn)
                        }
                        .frame(width: inner, height: 44)
                        .scaleEffect(1 - 0.05 * press)
                    }
                    .padding(16)
                    .background(RoundedRectangle(cornerRadius: 22, style: .continuous).fill(Color.white.opacity(0.13)))
                    Color.clear.frame(height: 18)
                    // activity
                    VStack(alignment: .leading, spacing: 14) {
                        Text("最近动态").font(.system(size: 17, weight: .bold)).foregroundColor(.white)
                        activity("金素妍更新了设计说明", "2 小时前")
                        activity("马骁完成了代码检查", "5 小时前")
                        activity("王艾玛分享了 4 张新稿", "1 天前")
                    }
                    .padding(16)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(RoundedRectangle(cornerRadius: 22, style: .continuous).fill(Color.white.opacity(0.13)))
                    Color.clear.frame(height: 18)
                    HStack(spacing: 12) {
                        stat("12", "待办任务", "checklist")
                        stat("4", "本周到期", "calendar")
                    }
                    Spacer(minLength: 0)
                }
                .padding(.horizontal, 20)
                .padding(.top, top)
            }
        }
    }

    func activity(_ t: String, _ time: String) -> some View {
        HStack(spacing: 10) {
            Circle().fill(Color(red: 0.25, green: 0.86, blue: 0.45)).frame(width: 7, height: 7)
            Text(t).font(.system(size: 14, weight: .medium)).foregroundColor(.white.opacity(0.9)).lineLimit(1)
            Spacer(minLength: 4)
            Text(time).font(.system(size: 12)).foregroundColor(.white.opacity(0.55))
        }
    }

    func stat(_ n: String, _ label: String, _ icon: String) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Image(systemName: icon).font(.system(size: 15, weight: .semibold)).foregroundColor(.white.opacity(0.8))
            Text(n).font(.system(size: 26, weight: .bold, design: .rounded)).foregroundColor(.white)
            Text(label).font(.system(size: 12, weight: .medium)).foregroundColor(.white.opacity(0.65))
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(RoundedRectangle(cornerRadius: 22, style: .continuous).fill(Color.white.opacity(0.13)))
    }
}
