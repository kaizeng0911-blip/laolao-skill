import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #013 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#013
// 弹力开关：点一下或拖动滑块。正式用时把 isOn 绑到你的设置，title / offText / onText 换成真实文案
struct StretchySwitch: View {
    @Binding var isOn: Bool
    var title = "每日学习提醒"
    var offText = "不会提醒你背单词"
    var onText = "每天晚上 8 点提醒你"
    @State private var stretch = false
    @State private var dragX: CGFloat? = nil
    @State private var tick = 0

    private let spring = Animation.timingCurve(0.34, 1.45, 0.64, 1, duration: 0.5)
    private let onGrad = LinearGradient(colors: [Color(red: 0.184, green: 0.847, blue: 0.659), Color(red: 0.078, green: 0.722, blue: 0.651), Color(red: 0.055, green: 0.647, blue: 0.914)], startPoint: .topLeading, endPoint: .bottomTrailing)

    var body: some View {
        VStack(spacing: 22) {
            let w: CGFloat = dragX != nil ? 60 + min(18, abs((dragX ?? 0) - (isOn ? 72 : 8)) * 0.25) : (stretch ? 84 : 60)
            let left: CGFloat = dragX ?? (isOn ? (stretch ? 48 : 72) : 8)
            ZStack(alignment: .topLeading) {
                Capsule().fill(Color(red: 0.918, green: 0.906, blue: 0.882))
                Capsule().fill(onGrad).opacity(isOn ? 1 : 0).animation(.easeOut(duration: 0.45), value: isOn)
                Capsule().fill(.white)
                    .frame(width: w, height: 60)
                    .shadow(color: .black.opacity(0.28), radius: 7, y: 6)
                    .overlay(SSMark(on: isOn))
                    .offset(x: left, y: 8)
            }
            .frame(width: 140, height: 76)
            .shadow(color: Color(red: 0.078, green: 0.722, blue: 0.651).opacity(isOn ? 0.5 : 0), radius: 15, y: 16)
            .contentShape(Capsule())
            .gesture(DragGesture(minimumDistance: 4)
                .onChanged { g in dragX = max(8, min(72, (isOn ? 72 : 8) + g.translation.width)) }
                .onEnded { _ in let x = dragX ?? 8; dragX = nil; set(x > 40) })
            .onTapGesture { set(!isOn) }
            .animation(spring, value: left)
            .animation(.easeOut(duration: stretch ? 0.18 : 0.32), value: w)
            .accessibilityElement()
            .accessibilityLabel(title)
            .accessibilityValue(isOn ? "开" : "关")
            .accessibilityAddTraits(.isButton)
            .accessibilityAction { set(!isOn) }
            .sensoryFeedback(.impact(weight: .light), trigger: tick)   // 原版没有震动，这里切换时轻震一下

            VStack(spacing: 5) {
                Text(title).font(.system(size: 18, weight: .bold))
                ZStack {
                    Text(offText).foregroundStyle(Color(red: 0.557, green: 0.541, blue: 0.592))
                        .offset(y: isOn ? -20 : 0).opacity(isOn ? 0 : 1)
                    Text(onText).fontWeight(.semibold).foregroundStyle(Color(red: 0.067, green: 0.612, blue: 0.447))
                        .offset(y: isOn ? 0 : 20).opacity(isOn ? 1 : 0)
                }
                .font(.system(size: 14)).frame(height: 20).clipped()
                .animation(spring, value: isOn)
            }
        }
    }

    private func set(_ v: Bool) {
        isOn = v
        tick += 1
        stretch = true
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.17) { stretch = false }
    }
}

// 滑块里的 ✕ / ✓：用 trim 擦掉和画出来
private struct SSMark: View {
    let on: Bool
    var body: some View {
        ZStack {
            SSPath(points: [[7.5, 7.5, 16.5, 16.5], [16.5, 7.5, 7.5, 16.5]]).trim(from: 0, to: on ? 0 : 1)
                .stroke(Color(red: 0.639, green: 0.627, blue: 0.667), style: StrokeStyle(lineWidth: 3, lineCap: .round))
                .animation(.easeOut(duration: 0.3).delay(on ? 0 : 0.1), value: on)
            SSPath(points: [[5.5, 12.5, 10, 17], [10, 17, 18.5, 8]]).trim(from: 0, to: on ? 1 : 0)
                .stroke(Color(red: 0.078, green: 0.722, blue: 0.651), style: StrokeStyle(lineWidth: 3, lineCap: .round, lineJoin: .round))
                .animation(.easeOut(duration: 0.35).delay(on ? 0.18 : 0), value: on)
        }
        .frame(width: 24, height: 24)
    }
}

private struct SSPath: Shape {
    let points: [[CGFloat]]
    func path(in r: CGRect) -> Path {
        let s = r.width / 24
        var p = Path()
        for seg in points {
            let a = CGPoint(x: seg[0] * s, y: seg[1] * s), b = CGPoint(x: seg[2] * s, y: seg[3] * s)
            if p.currentPoint != a { p.move(to: a) }
            p.addLine(to: b)
        }
        return p
    }
}

// 用法：@State var on = false;  StretchySwitch(isOn: $on)
