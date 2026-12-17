import SwiftUI

// 需要 iOS 17 及以上
// 卡片悬停倾斜：手指按住拖（iPad 上鼠标 / 触控板悬停也行），卡片朝手指那一侧压下去，手指处有一团柔光；
// 松手后用 1 秒慢慢放平。最多倾斜 12°，按下时轻震一下
struct TiltCard: View {
    @State private var rx = 0.0          // 绕横轴转的角度（上下倾）
    @State private var ry = 0.0          // 绕竖轴转的角度（左右倾）
    @State private var glare = UnitPoint.center
    @State private var lit = false       // 柔光显示中
    @State private var touching = false
    @State private var touches = 0       // 触发震动用

    private let size = CGSize(width: 200, height: 272)
    private let maxTilt = 12.0
    private let ease = (0.22, 1.0, 0.36, 1.0)

    var body: some View {
        ZStack {
            TiltCardFace()
                .overlay { TiltGlare(center: glare).opacity(lit ? 0.32 : 0) }
                .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                .shadow(color: Color(red: 0.14, green: 0.09, blue: 0.49).opacity(0.45), radius: 20, y: 18)
                // 透视 0.45 ≈ 网页里 perspective: 1000px（卡片 272 高）
                .rotation3DEffect(.degrees(rx), axis: (x: 1, y: 0, z: 0), perspective: 0.45)
                .rotation3DEffect(.degrees(ry), axis: (x: 0, y: 1, z: 0), perspective: 0.45)
        }
        .frame(width: size.width, height: size.height)
        .contentShape(Rectangle())   // 外层不动，当作平的触摸区域
        .gesture(
            DragGesture(minimumDistance: 0)
                .onChanged { v in
                    if !touching { touching = true; touches += 1 }
                    aim(v.location)
                }
                .onEnded { _ in touching = false; settle() }
        )
        .onContinuousHover { phase in
            switch phase {
            case .active(let p): aim(p)
            case .ended: settle()
            }
        }
        .sensoryFeedback(.impact(weight: .light, intensity: 0.6), trigger: touches)
    }

    private func aim(_ p: CGPoint) {
        let px = min(1, max(0, p.x / size.width)), py = min(1, max(0, p.y / size.height))
        withAnimation(.timingCurve(ease.0, ease.1, ease.2, ease.3, duration: 0.4)) {
            rx = (0.5 - py) * 2 * maxTilt
            ry = (px - 0.5) * 2 * maxTilt
            glare = UnitPoint(x: px, y: py)
        }
        withAnimation(.timingCurve(ease.0, ease.1, ease.2, ease.3, duration: 0.3)) { lit = true }
    }

    private func settle() {
        withAnimation(.timingCurve(ease.0, ease.1, ease.2, ease.3, duration: 1.0)) { rx = 0; ry = 0 }
        withAnimation(.timingCurve(ease.0, ease.1, ease.2, ease.3, duration: 0.3)) { lit = false }
    }
}

// 柔光：三层同心的白色径向渐变，用 screen 叠加，像光一样越叠越亮
private struct TiltGlare: View {
    let center: UnitPoint
    var body: some View {
        ZStack {
            RadialGradient(stops: [.init(color: .white.opacity(0.48), location: 0), .init(color: .white.opacity(0.06), location: 0.52), .init(color: .clear, location: 0.84)], center: center, startRadius: 0, endRadius: 95)
            RadialGradient(stops: [.init(color: .white.opacity(0.22), location: 0), .init(color: .white.opacity(0.04), location: 0.58), .init(color: .clear, location: 0.78)], center: center, startRadius: 0, endRadius: 200)
            RadialGradient(stops: [.init(color: .white.opacity(0.10), location: 0), .init(color: .clear, location: 0.88)], center: center, startRadius: 0, endRadius: 360)
        }
        .blendMode(.screen)
        .allowsHitTesting(false)
    }
}

// 卡面：例子是一张课程封面（渐变天空 + 太阳 + 两层山），换成自己的内容就行
private struct TiltCardFace: View {
    var body: some View {
        ZStack(alignment: .bottomLeading) {
            LinearGradient(colors: [Color(red: 0.122, green: 0.247, blue: 0.820), Color(red: 0.416, green: 0.310, blue: 0.910), Color(red: 0.906, green: 0.498, blue: 0.753)],
                           startPoint: .topLeading, endPoint: .bottomTrailing)
            GeometryReader { g in
                let w = g.size.width, h = g.size.height
                Circle().fill(Color(red: 1, green: 0.843, blue: 0.659))
                    .frame(width: w * 0.31, height: w * 0.31)
                    .position(x: w * 0.69, y: h * 0.28)
                TiltHill(points: [0.653, 0.56, 0.573, 0.633, 0.533, 0.593]).fill(Color(red: 0.322, green: 0.212, blue: 0.788).opacity(0.75))
                TiltHill(points: [0.753, 0.687, 0.713, 0.76, 0.693, 0.727]).fill(Color(red: 0.141, green: 0.090, blue: 0.494))
            }
            VStack(alignment: .leading, spacing: 4) {
                Text("本周精选").font(.system(size: 12, weight: .medium)).opacity(0.72)
                Text("慢下来的 30 天").font(.system(size: 21, weight: .bold))
                Text("12 个练习 · 每天 5 分钟").font(.system(size: 12, weight: .medium)).opacity(0.72)
            }
            .foregroundStyle(.white)
            .padding(18)
        }
    }
}

// 山：左端高度、两个控制点、中点、再两个控制点、右端高度（都是占卡片高度的比例）
private struct TiltHill: Shape {
    let points: [Double]
    func path(in r: CGRect) -> Path {
        let w = r.width, h = r.height, p = points
        var path = Path()
        path.move(to: CGPoint(x: 0, y: h * p[0]))
        path.addCurve(to: CGPoint(x: w * 0.47, y: h * p[3]), control1: CGPoint(x: w * 0.18, y: h * p[1]), control2: CGPoint(x: w * 0.32, y: h * p[2]))
        path.addQuadCurve(to: CGPoint(x: w, y: h * p[5]), control: CGPoint(x: w * 0.77, y: h * p[4]))
        path.addLine(to: CGPoint(x: w, y: h)); path.addLine(to: CGPoint(x: 0, y: h)); path.closeSubpath()
        return path
    }
}
