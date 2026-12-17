import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #447 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#447
// 昼夜开关：点一下，太阳滚过去变成带陨石坑的月亮，蓝天染成深蓝夜空，云沉下去、星星落下来一闪一闪。
// 正式用时把 isNight 绑到你的主题设置上（比如 @AppStorage("dark")），再用 .preferredColorScheme 切换
struct DayNightToggle: View {
    @Binding var isNight: Bool
    private let spring = Animation.timingCurve(0.34, 1.45, 0.64, 1, duration: 0.75)

    var body: some View {
        Button { isNight.toggle() } label: {
            ZStack(alignment: .leading) {
                LinearGradient(colors: [Color(red: 0.243, green: 0.592, blue: 0.925), Color(red: 0.525, green: 0.784, blue: 1)], startPoint: .top, endPoint: .bottom)
                LinearGradient(colors: [Color(red: 0.082, green: 0.094, blue: 0.251), Color(red: 0.173, green: 0.192, blue: 0.439)], startPoint: .top, endPoint: .bottom)
                    .opacity(isNight ? 1 : 0)
                DNStars().frame(width: 90, height: 58).offset(x: 16, y: isNight ? -8 : -44).opacity(isNight ? 1 : 0)
                    .animation(.timingCurve(0.2, 0.8, 0.2, 1, duration: 0.6).delay(isNight ? 0.15 : 0), value: isNight)
                // 光晕三圈
                ZStack { ForEach([96.0, 132, 170], id: \.self) { d in Circle().fill(.white.opacity(d == 96 ? 0.12 : d == 132 ? 0.09 : 0.06)).frame(width: d, height: d) } }
                    .frame(width: 62, height: 62).offset(x: 6 + (isNight ? 102 : 0))
                DNClouds().frame(width: 136, height: 68).offset(x: 54, y: 19 + (isNight ? 56 : 0))
                    .animation(.timingCurve(0.2, 0.8, 0.2, 1, duration: 0.6).delay(isNight ? 0 : 0.05), value: isNight)
                DNOrb(isNight: isNight).frame(width: 62, height: 62)
                    .rotationEffect(.degrees(isNight ? 200 : 0))
                    .offset(x: 6 + (isNight ? 102 : 0))
            }
            .frame(width: 176, height: 74)
            .clipShape(Capsule())
            .overlay(Capsule().strokeBorder(.black.opacity(0.18), lineWidth: 2).blur(radius: 2).offset(y: 2).clipShape(Capsule()))
            .shadow(color: Color(red: 0.08, green: 0.16, blue: 0.35).opacity(0.4), radius: 12, y: 10)
            .animation(spring, value: isNight)
            .animation(.easeInOut(duration: 0.6), value: isNight)
        }
        .buttonStyle(DNPress())
        .accessibilityLabel("深色模式")
        .accessibilityValue(isNight ? "开" : "关")
        .sensoryFeedback(.impact(weight: .light), trigger: isNight)   // 原版没有震动，这里切换时轻震一下
    }
}

// 圆钮：太阳 ↔ 月亮，月亮上的陨石坑一个个冒出来
private struct DNOrb: View {
    let isNight: Bool
    var body: some View {
        ZStack {
            Circle().fill(RadialGradient(colors: [Color(red: 1, green: 0.886, blue: 0.478), Color(red: 1, green: 0.761, blue: 0.122), Color(red: 0.949, green: 0.663, blue: 0)], center: UnitPoint(x: 0.35, y: 0.3), startRadius: 0, endRadius: 40))
            Circle().fill(RadialGradient(colors: [Color(red: 0.957, green: 0.953, blue: 0.98), Color(red: 0.839, green: 0.827, blue: 0.902), Color(red: 0.725, green: 0.71, blue: 0.812)], center: UnitPoint(x: 0.35, y: 0.3), startRadius: 0, endRadius: 40))
                .opacity(isNight ? 1 : 0).animation(.easeOut(duration: 0.45).delay(0.1), value: isNight)
            ForEach(Array([(22.0, 24.0, 6.5), (40, 38, 8), (39, 18, 3.6)].enumerated()), id: \.offset) { i, c in
                Circle().fill(Color(red: 0.663, green: 0.643, blue: 0.769))
                    .frame(width: c.2 * 2, height: c.2 * 2)
                    .scaleEffect(isNight ? 1 : 0.01).opacity(isNight ? 1 : 0)
                    .position(x: c.0, y: c.1)
                    .animation(.timingCurve(0.34, 1.45, 0.64, 1, duration: 0.5).delay(isNight ? 0.25 + Double(i) * 0.06 : 0), value: isNight)
            }
        }
        .shadow(color: .black.opacity(0.28), radius: 4, y: 4)
    }
}

private struct DNClouds: View {
    @State private var drift = false
    var body: some View {
        Canvas { ctx, _ in
            for (x, y, r) in [(34.0, 46.0, 18.0), (58, 36, 20), (86, 40, 18), (110, 28, 21), (132, 40, 18)] {
                ctx.fill(Path(ellipseIn: CGRect(x: x - r, y: y - r, width: r * 2, height: r * 2)), with: .color(Color(red: 0.812, green: 0.906, blue: 1)))
            }
            for (x, y, r) in [(22.0, 60.0, 16.0), (46, 52, 18), (74, 56, 18), (98, 46, 19), (124, 54, 19)] {
                ctx.fill(Path(ellipseIn: CGRect(x: x - r, y: y - r, width: r * 2, height: r * 2)), with: .color(.white))
            }
        }
        .offset(x: drift ? -5 : 0)
        .onAppear { withAnimation(.easeInOut(duration: 7).repeatForever(autoreverses: true)) { drift = true } }
    }
}

private struct DNStars: View {
    @State private var twinkle = false
    var body: some View {
        ZStack {
            ForEach(Array([(14.0, 14.0, 10.0), (42, 10, 8), (28, 35, 8), (60, 26, 6), (7, 31, 2.6), (50, 42, 2.2), (68, 10, 2.6), (36, 51, 2), (76, 38, 2)].enumerated()), id: \.offset) { i, s in
                Image(systemName: s.2 > 4 ? "sparkle" : "circle.fill").font(.system(size: s.2)).foregroundStyle(.white)
                    .scaleEffect(twinkle && i % 2 == 0 ? 0.7 : 1).opacity(twinkle && i % 2 == 0 ? 0.45 : 1)
                    .position(x: s.0, y: s.1)
            }
        }
        .onAppear { withAnimation(.easeInOut(duration: 1.2).repeatForever(autoreverses: true)) { twinkle = true } }
    }
}

private struct DNPress: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label.scaleEffect(configuration.isPressed ? 0.97 : 1)
            .animation(.timingCurve(0.34, 1.45, 0.64, 1, duration: 0.45), value: configuration.isPressed)
    }
}
