import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #461 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#461
// 登机牌：手指在卡上按住移动，卡片像拿在手里一样倾斜，一道全息光泽滑过；把右边的座位存根往外拖就能撕下来，拖回去又能装上。
// 正式用时把航班信息换成你的数据
struct BoardingPassCard: View {
    var flight = "LL 2618", from = ("PVG", "上海浦东"), to = ("SYX", "三亚凤凰")
    var date = "12.28", boards = "09:40", gate = "12", seat = "14A"
    @State private var tilt = CGPoint.zero        // -1…1
    @State private var stub = CGSize.zero
    @State private var stubRot: Double = 0
    @State private var torn = false
    @State private var tearStart: CGSize?
    @State private var tearCount = 0
    private let rest = CGSize(width: 14, height: 16)
    private let follow = Animation.interpolatingSpring(stiffness: 110, damping: 15)
    private let settle = Animation.interpolatingSpring(stiffness: 240, damping: 14)

    var body: some View {
        HStack(spacing: 0) {
            main.frame(width: 202).background(.white).clipShape(BPTicket(side: .right), style: FillStyle(eoFill: true))
            stubView.frame(width: 86)
                .background(Color(red: 0.953, green: 0.945, blue: 1)).clipShape(BPTicket(side: .left), style: FillStyle(eoFill: true))
                .rotationEffect(.degrees(stubRot), anchor: .bottomLeading)
                .offset(stub)
                .gesture(tear)
                .accessibilityElement(children: .ignore)
                .accessibilityLabel("座位 \(seat)")
                .accessibilityAddTraits(.isButton)
                .accessibilityAction { setTorn(!torn) }
        }
        .frame(height: 148)
        .offset(x: torn ? -9 : 0)
        .shadow(color: Color(red: 0.16, green: 0.12, blue: 0.31).opacity(0.14), radius: 14, y: 14)
        .rotation3DEffect(.degrees(-tilt.y * 9), axis: (1, 0, 0), perspective: 0.45)
        .rotation3DEffect(.degrees(tilt.x * 12), axis: (0, 1, 0), perspective: 0.45)
        .contentShape(Rectangle())
        .simultaneousGesture(DragGesture(minimumDistance: 0).onChanged { g in
            withAnimation(follow) { tilt = CGPoint(x: max(-1, min(1, (g.location.x - 144) / 144)), y: max(-1, min(1, (g.location.y - 74) / 74))) }
        }.onEnded { _ in withAnimation(follow) { tilt = .zero } })
        .sensoryFeedback(.impact(weight: .medium), trigger: tearCount)   // 原版没有震动，这里撕开时震一下
    }

    private var main: some View {
        VStack(alignment: .leading, spacing: 0) {
            HStack(spacing: 7) {
                Image(systemName: "airplane").font(.system(size: 10, weight: .bold)).foregroundStyle(Color(red: 0.17, green: 0.14, blue: 0.44))
                    .frame(width: 20, height: 20)
                    .background(AngularGradient(colors: [BPLilac, Color(red: 0.49, green: 0.83, blue: 0.99), Color(red: 0.53, green: 0.94, blue: 0.67), Color(red: 0.99, green: 0.9, blue: 0.54), Color(red: 0.98, green: 0.66, blue: 0.83), BPLilac], center: .center, angle: .degrees(200 + tilt.x * 90)), in: RoundedRectangle(cornerRadius: 6))
                Text("登机牌").font(.system(size: 10.5, weight: .semibold)).foregroundStyle(BPInk3)
                Spacer()
                Text(flight).font(.system(size: 11, weight: .bold).monospacedDigit()).foregroundStyle(BPInk2)
            }
            .frame(height: 20).offset(x: tilt.x * 1.5, y: tilt.y * 1.05)
            HStack(alignment: .bottom, spacing: 6) {
                BPPort(code: from.0, city: from.1)
                ZStack(alignment: .top) {
                    BPArc().stroke(BPInk.opacity(0.17), style: StrokeStyle(lineWidth: 1.4, lineCap: .round, dash: [2.5, 3.5]))
                    Image(systemName: "airplane").font(.system(size: 15)).foregroundStyle(BPAccent)
                        .rotationEffect(.degrees(tilt.x * 9)).offset(x: tilt.x * 7, y: -3)
                }
                .frame(height: 30).frame(maxHeight: .infinity, alignment: .top)
                BPPort(code: to.0, city: to.1, trailing: true)
            }
            .fixedSize(horizontal: false, vertical: true)
            .padding(.top, 13).offset(x: tilt.x * 3.5, y: tilt.y * 2.45)
            HStack(spacing: 16) { BPField(k: "日期", v: date); BPField(k: "登机", v: boards); BPField(k: "登机口", v: gate) }
                .padding(.top, 16).offset(x: tilt.x * 2, y: tilt.y * 1.4)
            Spacer(minLength: 0)
        }
        .padding(EdgeInsets(top: 14, leading: 16, bottom: 13, trailing: 14))
        .overlay(BPSheen(tilt: tilt))
    }

    private var stubView: some View {
        VStack(spacing: 0) {
            Text("座位").font(.system(size: 9.5, weight: .semibold)).foregroundStyle(BPInk3)
            Text(seat).font(.system(size: 25, weight: .heavy)).foregroundStyle(BPAccent).padding(.top, 2)
            Text(flight).font(.system(size: 10, weight: .semibold)).tracking(0.4).foregroundStyle(BPInk2).padding(.top, 3)
            Spacer(minLength: 0)
            BPBarcode().fill(BPInk.opacity(0.82)).frame(width: 58, height: 30)
        }
        .padding(EdgeInsets(top: 16, leading: 4, bottom: 13, trailing: 0))
        .offset(x: tilt.x * 2.5, y: tilt.y * 1.75)
        .overlay(alignment: .leading) {
            BPPerforation().stroke(BPInk.opacity(0.17), style: StrokeStyle(lineWidth: 2, lineCap: .round, dash: [0.1, 6])).frame(width: 2).padding(.vertical, 12)
        }
        .overlay(BPSheen(tilt: tilt, shift: -202))
    }

    // 撕存根：没撕开时只是被拉得翘起来（最多 14°），往右下拉过 50 就撕开、自由跟手
    private var tear: some Gesture {
        DragGesture(minimumDistance: 2)
            .onChanged { g in
                let dx = g.translation.width, dy = g.translation.height
                if tearStart == nil { tearStart = torn ? stub : .zero }
                let free = torn || max(0, dx * 0.8 + dy * 0.6) > 50
                if free {
                    if !torn { torn = true; tearCount += 1 }
                    stub = CGSize(width: (tearStart?.width ?? 0) + dx, height: (tearStart?.height ?? 0) + dy)
                    stubRot = -4 + dx * 0.03
                } else {
                    withAnimation(.interpolatingSpring(stiffness: 1400, damping: 62)) {
                        stub = CGSize(width: max(-3, dx * 0.1), height: dy * 0.06)
                        stubRot = min(14, max(0, dx * 0.8 + dy * 0.6) * 0.24)
                    }
                }
            }
            .onEnded { _ in
                let was = tearStart; tearStart = nil
                if torn, let was, was != .zero, hypot(stub.width, stub.height) < 34 { setTorn(false) } else { setTorn(torn) }
            }
    }

    private func setTorn(_ on: Bool) {
        if on && !torn { tearCount += 1 }
        withAnimation(settle) {
            torn = on
            stub = on ? rest : .zero
            stubRot = on ? -4 : 0
        }
    }
}

private let BPInk = Color(red: 0.086, green: 0.082, blue: 0.106)
private let BPInk2 = Color(red: 0.341, green: 0.325, blue: 0.373)
private let BPInk3 = Color(red: 0.557, green: 0.541, blue: 0.592)
private let BPAccent = Color(red: 0.416, green: 0.341, blue: 0.949)
private let BPLilac = Color(red: 0.718, green: 0.643, blue: 1)

private struct BPPort: View {
    let code: String, city: String
    var trailing = false
    var body: some View {
        VStack(alignment: trailing ? .trailing : .leading, spacing: 5) {
            Text(code).font(.system(size: 28, weight: .bold)).foregroundStyle(BPInk)
            Text(city).font(.system(size: 10.5)).foregroundStyle(BPInk3)
        }
    }
}

private struct BPField: View {
    let k: String, v: String
    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(k).font(.system(size: 9.5, weight: .semibold)).foregroundStyle(BPInk3)
            Text(v).font(.system(size: 13, weight: .bold).monospacedDigit()).foregroundStyle(BPInk)
        }
    }
}

// 全息光泽：一条斜着的彩色光带，随倾斜滑过
private struct BPSheen: View {
    let tilt: CGPoint
    var shift: CGFloat = 0
    var body: some View {
        GeometryReader { _ in
            LinearGradient(stops: [.init(color: .clear, location: 0.3), .init(color: Color(red: 1, green: 0.59, blue: 0.88).opacity(0.13), location: 0.4), .init(color: Color(red: 0.59, green: 0.78, blue: 1).opacity(0.17), location: 0.47), .init(color: Color(red: 0.59, green: 0.96, blue: 0.84).opacity(0.13), location: 0.54), .init(color: .clear, location: 0.63)], startPoint: .leading, endPoint: .trailing)
                .frame(width: 576).offset(x: -tilt.x * 150 - 144 + shift)
        }
        .opacity(tilt == .zero ? 0 : 1)
        .animation(.timingCurve(0.2, 0.8, 0.2, 1, duration: 0.45), value: tilt == .zero)
        .allowsHitTesting(false)
    }
}

// 票的形状：齿孔那一边上下各挖一个半径 9 的半圆（用奇偶填充裁出缺口）
private struct BPTicket: Shape {
    enum Side { case left, right }
    let side: Side
    func path(in r: CGRect) -> Path {
        var p = Path(roundedRect: r, cornerRadii: side == .right ? .init(topLeading: 16, bottomLeading: 16) : .init(bottomTrailing: 16, topTrailing: 16))
        let x = side == .right ? r.maxX : r.minX
        p.addEllipse(in: CGRect(x: x - 9, y: r.minY - 9, width: 18, height: 18))
        p.addEllipse(in: CGRect(x: x - 9, y: r.maxY - 9, width: 18, height: 18))
        return p
    }
}

private struct BPArc: Shape {
    func path(in r: CGRect) -> Path {
        var p = Path()
        p.move(to: CGPoint(x: r.width * 0.05, y: r.height * 0.9))
        p.addCurve(to: CGPoint(x: r.width * 0.95, y: r.height * 0.9), control1: CGPoint(x: r.width * 0.23, y: r.height * 0.2), control2: CGPoint(x: r.width * 0.77, y: r.height * 0.2))
        return p
    }
}

private struct BPPerforation: Shape {
    func path(in r: CGRect) -> Path { var p = Path(); p.move(to: CGPoint(x: r.midX, y: r.minY)); p.addLine(to: CGPoint(x: r.midX, y: r.maxY)); return p }
}

// 条形码：用固定种子画一排粗细不同的竖条
private struct BPBarcode: Shape {
    func path(in r: CGRect) -> Path {
        var p = Path(); var x: CGFloat = 0; var s = 7
        while x < 57 {
            s = (s * 37 + 11) % 101
            let w: CGFloat = s % 3 == 0 ? 2.2 : s % 5 == 0 ? 1.6 : 1
            if x + w > 58 { break }
            p.addRect(CGRect(x: x * r.width / 58, y: 0, width: w * r.width / 58, height: r.height))
            x += w + (s % 2 == 1 ? 1.4 : 2)
        }
        return p
    }
}
