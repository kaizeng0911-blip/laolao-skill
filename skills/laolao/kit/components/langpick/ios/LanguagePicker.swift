import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #448 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#448
// 语言选择：点地球仪按钮弹出五种语言（每种用它自己的文字写），选一个地球仪转一下、按钮上的字换成新语言。
// 正式用时把 selection 绑到你的语言设置上
struct LanguagePicker: View {
    struct Lang: Identifiable, Hashable { let id: String; let name: String }
    var langs: [Lang] = [.init(id: "ZH", name: "简体中文"), .init(id: "EN", name: "English"), .init(id: "JA", name: "日本語"), .init(id: "KO", name: "한국어"), .init(id: "ES", name: "Español")]
    @Binding var selection: String
    @State private var open = false
    @State private var spin = 0
    private let spring = Animation.timingCurve(0.34, 1.45, 0.64, 1, duration: 0.55)

    private var current: Lang { langs.first { $0.id == selection } ?? langs[0] }

    var body: some View {
        VStack(spacing: 10) {
            Button { withAnimation(open ? .timingCurve(0.2, 0.8, 0.2, 1, duration: 0.25) : spring) { open.toggle() } } label: {
                HStack(spacing: 8) {
                    LPGlobe(spin: spin).frame(width: 22, height: 22)
                    Text(current.name).font(.system(size: 14, weight: .semibold))
                        .id(current.id)
                        .transition(.asymmetric(insertion: .offset(y: 10).combined(with: .opacity), removal: .offset(y: -10).combined(with: .opacity)))
                    Image(systemName: "chevron.down").font(.system(size: 10, weight: .bold)).foregroundStyle(LPInk3)
                        .rotationEffect(.degrees(open ? 180 : 0))
                }
                .foregroundStyle(LPInk)
                .padding(.leading, 10).padding(.trailing, 12).frame(height: 44)
                .background(.white, in: Capsule())
                .overlay(Capsule().strokeBorder(LPInk.opacity(0.17)))
                .shadow(color: Color(red: 0.16, green: 0.12, blue: 0.31).opacity(0.18), radius: 8, y: 6)
                .animation(.timingCurve(0.34, 1.45, 0.64, 1, duration: 0.45), value: selection)
            }
            .buttonStyle(LPPress())
            .accessibilityLabel("切换语言，当前\(current.name)")

            if open {
                VStack(spacing: 0) {
                    ForEach(Array(langs.enumerated()), id: \.element.id) { i, l in
                        LPRow(lang: l, selected: l.id == selection, index: i) { pick(l) }
                    }
                }
                .padding(6)
                .frame(width: 212)
                .background(.white, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).strokeBorder(LPInk.opacity(0.09)))
                .shadow(color: Color(red: 0.16, green: 0.12, blue: 0.31).opacity(0.25), radius: 22, y: 18)
                .transition(.scale(scale: 0.3, anchor: UnitPoint(x: 0.5, y: -0.15)).combined(with: .opacity))
            }
        }
        .frame(height: 262, alignment: .top)
        .sensoryFeedback(.selection, trigger: selection)   // 原版没有震动，这里选中新语言时轻震一下
    }

    private func pick(_ l: Lang) {
        withAnimation(.timingCurve(0.2, 0.8, 0.2, 1, duration: 0.25)) { open = false }
        guard l.id != selection else { return }
        withAnimation(.timingCurve(0.34, 1.45, 0.64, 1, duration: 0.45)) { selection = l.id }
        spin += 1
    }
}

private let LPInk = Color(red: 0.086, green: 0.082, blue: 0.106)
private let LPInk3 = Color(red: 0.557, green: 0.541, blue: 0.592)
private let LPAccent = Color(red: 0.416, green: 0.341, blue: 0.949)

private struct LPRow: View {
    let lang: LanguagePicker.Lang
    let selected: Bool
    let index: Int
    let action: () -> Void
    @State private var shown = false
    var body: some View {
        Button(action: action) {
            HStack(spacing: 10) {
                Text(lang.name).font(.system(size: 14, weight: selected ? .semibold : .regular)).foregroundStyle(LPInk)
                Spacer()
                Text(lang.id).font(.system(size: 11, weight: .semibold)).tracking(0.4).foregroundStyle(LPInk3)
                Image(systemName: "checkmark").font(.system(size: 12, weight: .bold)).foregroundStyle(LPAccent)
                    .opacity(selected ? 1 : 0).scaleEffect(selected ? 1 : 0.4)
            }
            .padding(.horizontal, 10).frame(height: 38)
            .contentShape(Rectangle())
        }
        .buttonStyle(LPRowStyle())
        .opacity(shown ? 1 : 0).offset(y: shown ? 0 : -6)
        .onAppear { withAnimation(.timingCurve(0.34, 1.45, 0.64, 1, duration: 0.35).delay(0.06 + Double(index) * 0.03)) { shown = true } }
        .accessibilityAddTraits(selected ? .isSelected : [])
    }
}

private struct LPRowStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label.background(configuration.isPressed ? Color(red: 0.96, green: 0.953, blue: 0.937) : .clear, in: RoundedRectangle(cornerRadius: 10))
    }
}

// 地球仪：一排经线用圆裁出来，spin 变一次就往旁边滑 16、整只斜一下
private struct LPGlobe: View {
    let spin: Int
    var body: some View {
        ZStack {
            Circle().stroke(LPAccent, lineWidth: 1.6).padding(2.4)
            LPMeridians().stroke(LPAccent, style: StrokeStyle(lineWidth: 1.6, lineCap: .round))
                .keyframeAnimator(initialValue: CGFloat(0), trigger: spin) { v, x in v.offset(x: x) } keyframes: { _ in
                    KeyframeTrack { LinearKeyframe(-16, duration: 0.001); CubicKeyframe(0, duration: 0.9) }
                }
                .clipShape(Circle().inset(by: 2.4))
        }
        .keyframeAnimator(initialValue: CGFloat(0), trigger: spin) { v, t in v.rotationEffect(.degrees(-24 * t)).scaleEffect(1 + 0.12 * t) } keyframes: { _ in
            KeyframeTrack { CubicKeyframe(1, duration: 0.27); SpringKeyframe(0, duration: 0.63, spring: .bouncy) }
        }
    }
}

private struct LPMeridians: Shape {
    func path(in r: CGRect) -> Path {
        let s = r.width / 22
        var p = Path()
        for x in stride(from: -13.0, through: 27, by: 8) {
            for d in [-4.2, 4.2] {
                p.move(to: CGPoint(x: x * s, y: 2.4 * s))
                p.addCurve(to: CGPoint(x: x * s, y: 19.6 * s), control1: CGPoint(x: (x + d) * s, y: 5 * s), control2: CGPoint(x: (x + d) * s, y: 17 * s))
            }
        }
        p.move(to: CGPoint(x: 2.6 * s, y: 8.2 * s)); p.addLine(to: CGPoint(x: 19.4 * s, y: 8.2 * s))
        p.move(to: CGPoint(x: 2.6 * s, y: 13.8 * s)); p.addLine(to: CGPoint(x: 19.4 * s, y: 13.8 * s))
        return p
    }
}

private struct LPPress: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label.scaleEffect(configuration.isPressed ? 0.96 : 1)
            .animation(.timingCurve(0.34, 1.45, 0.64, 1, duration: 0.4), value: configuration.isPressed)
    }
}
