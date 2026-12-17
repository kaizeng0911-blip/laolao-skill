import SwiftUI

// 需要 iOS 17 及以上
// 点赞按钮：点一下爱心填满变红、先缩一下再弹回，周围炸开 8 个小点；再点取消。点赞时轻震一下
struct LikeButton: View {
    @State private var liked = false
    @State private var count = 128
    @State private var pops = 0                      // 触发弹一下和震动
    @State private var dots: [LikeDot] = []

    private let red = Color(red: 0.957, green: 0.0, blue: 0.318)   // #F40051

    var body: some View {
        Button(action: toggle) {
            HStack(spacing: 8) {
                ZStack {
                    Image(systemName: liked ? "heart.fill" : "heart")
                        .font(.system(size: 19, weight: .semibold))
                        .foregroundStyle(liked ? red : Color.ink)
                        .contentTransition(.identity)
                        .animation(.timingCurve(0.22, 1, 0.36, 1, duration: 0.15), value: liked)
                        .keyframeAnimator(initialValue: 1.0, trigger: pops) { view, s in
                            view.scaleEffect(s)
                        } keyframes: { _ in
                            CubicKeyframe(0.82, duration: 0.105)
                            // cubic-bezier(0.34, 1.96, 0.64, 1) 的回弹：先冲过 1 再回来
                            CubicKeyframe(1.08, duration: 0.14)
                            CubicKeyframe(1.0, duration: 0.105)
                        }
                    ForEach(dots) { d in
                        Circle().fill(red)
                            .frame(width: 2.5 * d.size, height: 2.5 * d.size)
                            .modifier(LikeDotEffect(t: d.t, vector: d.vector, endScale: d.endScale))
                    }
                }
                .frame(width: 22, height: 22)
                Text("喜欢").foregroundStyle(Color.ink)
                Text("\(count)").foregroundStyle(Color(white: 0.54)).monospacedDigit()
                    .contentTransition(.numericText(value: Double(count)))
                    .frame(minWidth: 34, alignment: .leading)
            }
            .font(.system(size: 15, weight: .semibold))
            .padding(.leading, 16).padding(.trailing, 20)
            .frame(height: 48)
            .background(.white, in: Capsule())
            .overlay(Capsule().stroke(Color(white: 0.9), lineWidth: 1))
        }
        .buttonStyle(.plain)
        .sensoryFeedback(.impact(weight: .light), trigger: pops)
    }

    private func toggle() {
        liked.toggle()
        withAnimation(.snappy) { count += liked ? 1 : -1 }
        guard liked else { return }
        pops += 1
        // 每次都重新随机方向、远近、大小，看起来更自然
        let fresh: [LikeDot] = (0..<8).map { i in
            let ang = Double(i) / 8 * 2 * .pi + .random(in: -0.35...0.35), dist = 20 * Double.random(in: 0.8...1.45)
            return LikeDot(vector: CGSize(width: cos(ang) * dist, height: sin(ang) * dist),
                           size: .random(in: 0.7...1.35), endScale: .random(in: 0.3...0.8),
                           duration: .random(in: 0.48...0.68), delay: .random(in: 0...0.06))
        }
        var tr = Transaction(); tr.disablesAnimations = true
        withTransaction(tr) { dots = fresh }
        // 下一帧再让每个点按自己的时长、延迟飞出去
        DispatchQueue.main.async {
            for i in dots.indices {
                withAnimation(.timingCurve(0, 0, 0.58, 1, duration: dots[i].duration).delay(dots[i].delay)) { dots[i].t = 1 }
            }
        }
    }
}

private struct LikeDot: Identifiable {
    let id = UUID()
    let vector: CGSize
    let size: Double, endScale: Double, duration: Double, delay: Double
    var t = 0.0
}

// 一个小点的轨迹：前 20% 淡入、飞出 1/4 并放大到 1；之后边飞到终点边变小、淡出
private struct LikeDotEffect: ViewModifier, Animatable {
    var t: Double
    let vector: CGSize
    let endScale: Double
    nonisolated var animatableData: Double { get { t } set { t = newValue } }

    func body(content: Content) -> some View {
        let a = min(1, t / 0.2), b = max(0, (t - 0.2) / 0.8)
        let reach = t < 0.2 ? 0.25 * a : 0.25 + 0.75 * b
        let scale = t < 0.2 ? 0.4 + 0.6 * a : 1 + (endScale - 1) * b
        let opacity = t <= 0 || t >= 1 ? 0 : (t < 0.2 ? a : 1 - b)
        content
            .scaleEffect(scale)
            .offset(x: vector.width * reach, y: vector.height * reach)
            .opacity(opacity)
    }
}
