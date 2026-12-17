import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #338 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#338
// 滚动词块。正式用时把 words / descs 换成你的关键词和说明
struct RollingWordCube: View {
    var words = ["Brave", "Bloom", "Wander", "Gentle"]
    var descs = ["adj. 勇敢的 · Be brave and try again.", "v. 开花；绽放 · Flowers bloom in spring.", "v. 闲逛；漫步 · We wander around the old town.", "adj. 温柔的 · She has a gentle voice."]
    @State private var turns = 0          // 一共滚了几面（可以是负数）
    @State private var progress: CGFloat = 0
    @State private var hold = false
    @State private var tick = 0
    @State private var timer: Timer? = nil

    private var idx: Int { ((turns % 4) + 4) % 4 }
    private let roll = Animation.timingCurve(0.5, -0.25, 0.3, 1.3, duration: 0.9)
    private let face1 = LinearGradient(colors: [Color(red: 0.659, green: 0.592, blue: 1), Color(red: 0.498, green: 0.698, blue: 1), Color(red: 0.373, green: 0.827, blue: 0.729)], startPoint: .leading, endPoint: .trailing)
    private let face2 = LinearGradient(colors: [Color(red: 1, green: 0.702, blue: 0.482), Color(red: 1, green: 0.561, blue: 0.639)], startPoint: .leading, endPoint: .trailing)

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Text("今天的 4 个单词").font(.system(size: 12, weight: .bold)).foregroundStyle(Color(red: 0.557, green: 0.541, blue: 0.592))
            HStack(spacing: 12) {
                cube
                VStack(spacing: 6) {
                    arrow("chevron.up", "上一个词") { go(-1) }
                    arrow("chevron.down", "下一个词") { go(1) }
                }
            }
            .padding(.top, 22)
            ZStack(alignment: .topLeading) {
                Text(descs[idx]).id(turns)
                    .transition(.asymmetric(insertion: .move(edge: .bottom).combined(with: .opacity), removal: .move(edge: .top).combined(with: .opacity)))
            }
            .font(.system(size: 16, weight: .semibold)).foregroundStyle(Color(red: 0.341, green: 0.325, blue: 0.373))
            .frame(maxWidth: .infinity, minHeight: 48, maxHeight: 48, alignment: .topLeading).clipped()
            .animation(.timingCurve(0.34, 1.45, 0.64, 1, duration: 0.7), value: turns)
            .padding(.top, 18)
            Spacer(minLength: 0)
            HStack(spacing: 10) {
                HStack(spacing: 6) {
                    ForEach(0..<4, id: \.self) { i in
                        Button { go(i - idx) } label: {
                            Circle().fill(i == idx ? Color(red: 0.086, green: 0.082, blue: 0.106) : Color(red: 0.086, green: 0.082, blue: 0.106).opacity(0.17))
                                .frame(width: 8, height: 8).scaleEffect(i == idx ? 1.3 : 1).frame(width: 26, height: 26)
                        }
                        .buttonStyle(.plain).accessibilityLabel(words[i])
                    }
                }
                .animation(.timingCurve(0.34, 1.45, 0.64, 1, duration: 0.4), value: idx)
                GeometryReader { g in
                    Capsule().fill(Color(red: 0.086, green: 0.082, blue: 0.106).opacity(0.09))
                        .overlay(alignment: .leading) { Capsule().fill(Color(red: 0.545, green: 0.482, blue: 0.961)).frame(width: g.size.width * progress) }
                }
                .frame(height: 3)
            }
        }
        .padding(.horizontal, 20).padding(.top, 22).padding(.bottom, 18)
        .frame(width: 340, height: 282)
        .background(.white, in: RoundedRectangle(cornerRadius: 28))
        .sensoryFeedback(.impact(weight: .light), trigger: tick)   // 原版没有震动，这里手动切换时轻震一下
        .onAppear { restart() }
        .onDisappear { timer?.invalidate() }
    }

    // 四个面绕 X 轴排成一个方块，整体转 turns × 90°
    private var cube: some View {
        ZStack {
            ForEach(0..<4, id: \.self) { k in
                let rel = Double(k * -90 + turns * 90)                 // 这一面现在相对正面转了多少度
                let norm = ((rel.truncatingRemainder(dividingBy: 360)) + 360).truncatingRemainder(dividingBy: 360)
                Text(words[k]).font(.system(size: 42, weight: .black)).foregroundStyle(.white)
                    .padding(.horizontal, 18).frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
                    .background(k % 2 == 0 ? AnyShapeStyle(face1) : AnyShapeStyle(face2), in: RoundedRectangle(cornerRadius: 16))
                    .brightness(k == idx ? 0 : -0.45)
                    .rotation3DEffect(.degrees(rel), axis: (x: 1, y: 0, z: 0), anchorZ: -36, perspective: 0.6)
                    .opacity(norm < 90 || norm > 270 ? 1 : 0)               // 背面不画
                    .accessibilityHidden(k != idx)
            }
        }
        .frame(maxWidth: .infinity).frame(height: 72)
        .animation(roll, value: turns)
        .onLongPressGesture(minimumDuration: 0.01, pressing: { hold = $0; if !$0 { restart(resume: true) } }, perform: {})
    }

    private func arrow(_ icon: String, _ label: String, _ act: @escaping () -> Void) -> some View {
        Button(action: act) {
            Image(systemName: icon).font(.system(size: 14, weight: .bold)).foregroundStyle(Color(red: 0.086, green: 0.082, blue: 0.106))
                .frame(width: 36, height: 33).background(Color(red: 0.961, green: 0.953, blue: 0.937), in: RoundedRectangle(cornerRadius: 11))
        }
        .buttonStyle(.plain).accessibilityLabel(label)
    }

    private func go(_ step: Int) {
        guard step != 0 else { return }
        tick += 1
        turns += step
        restart()
    }

    private func restart(resume: Bool = false) {
        timer?.invalidate()
        if !resume { progress = 0 }
        let left = 2.6 * (1 - progress)
        withAnimation(.linear(duration: left)) { progress = 1 }
        timer = Timer.scheduledTimer(withTimeInterval: left, repeats: false) { _ in
            Task { @MainActor in
                if hold { return }
                turns += 1; restart()
            }
        }
        if hold { timer?.invalidate(); var t = Transaction(); t.disablesAnimations = true; withTransaction(t) { progress = progress } }
    }
}

// 用法：RollingWordCube()
