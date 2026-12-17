import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #180 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#180
// 盖章打卡。正式用时把 steps 换成你的三项任务，done 接到真实进度
struct StampCheckIn: View {
    var steps: [(name: String, seal: String)] = [("背单词", "单词"), ("练听力", "听力"), ("做复习", "复习")]
    @State private var done = 1
    private let ink = Color(red: 0.416, green: 0.341, blue: 0.839), muted = Color(red: 0.541, green: 0.518, blue: 0.612)
    private let labels = ["完成听力，盖章", "完成复习，盖章", "三项都完成了 · 重来"]

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Text("12 月 14 日").font(.system(size: 10, weight: .semibold, design: .monospaced)).tracking(1.2).foregroundStyle(muted)
            Text("今日学习打卡").font(.system(size: 20, weight: .heavy)).padding(.top, 4)
            HStack(spacing: 0) {
                ForEach(steps.indices, id: \.self) { i in
                    VStack(spacing: 10) {
                        Text(steps[i].name).font(.system(size: 11)).foregroundStyle(muted)
                        SOSeal(text: steps[i].seal, on: i < done, ink: ink)
                    }
                    .frame(maxWidth: .infinity)
                    .overlay(alignment: .trailing) { if i < steps.count - 1 { Rectangle().fill(Color(red: 0.933, green: 0.922, blue: 0.961)).frame(width: 1) } }
                }
            }
            .padding(.vertical, 22)
            Button {
                done = done == 3 ? 1 : done + 1
            } label: {
                Text(labels[done - 1]).font(.system(size: 12.5, weight: .heavy)).foregroundStyle(done == 3 ? ink : .white)
                    .frame(minWidth: 150, minHeight: 38).padding(.horizontal, 16)
                    .background {
                        if done == 3 { RoundedRectangle(cornerRadius: 10).fill(Color(red: 0.933, green: 0.918, blue: 0.984)) }
                        else { RoundedRectangle(cornerRadius: 10).fill(LinearGradient(colors: [Color(red: 0.604, green: 0.51, blue: 0.961), Color(red: 0.486, green: 0.388, blue: 0.902)], startPoint: .topLeading, endPoint: .bottomTrailing)) }
                    }
            }
            .buttonStyle(.plain)
            .frame(maxWidth: .infinity)
        }
        .foregroundStyle(Color(red: 0.122, green: 0.106, blue: 0.18))
        .padding(.horizontal, 19).padding(.top, 22).padding(.bottom, 20)
        .frame(width: 320)
        .background(.white, in: RoundedRectangle(cornerRadius: 4))
        .overlay(RoundedRectangle(cornerRadius: 4).stroke(Color(red: 0.894, green: 0.878, blue: 0.941)))
        .background(RoundedRectangle(cornerRadius: 4).fill(Color(red: 0.886, green: 0.863, blue: 0.969)).offset(x: 5, y: 5))
        .sensoryFeedback(trigger: done) { _, n in n == 3 ? .success : n == 1 ? .selection : .impact(weight: .medium) }   // 原版没有震动，这里盖章时“咚”一下，三个盖满时连震
    }
}

// 一个章位：没盖时是虚线圆；盖上时从 1.35 倍、斜 25° 落下来，停在斜 12°
private struct SOSeal: View {
    let text: String, on: Bool, ink: Color
    @State private var landed = true
    var body: some View {
        ZStack {
            Circle().fill(on ? ink.opacity(0.09) : .clear)
            Circle().strokeBorder(on ? ink : Color(red: 0.851, green: 0.831, blue: 0.91), style: StrokeStyle(lineWidth: 2, dash: on ? [] : [4, 3]))
            Text(on ? text + "✓" : text).font(.system(size: 14, weight: .bold, design: .serif)).foregroundStyle(on ? ink : Color(red: 0.71, green: 0.686, blue: 0.776))
        }
        .frame(width: 54, height: 54)
        .rotationEffect(.degrees(on ? (landed ? -12 : -25) : 0))
        .scaleEffect(on && !landed ? 1.35 : 1)
        .opacity(on && !landed ? 0.2 : 1)
        .onChange(of: on) { _, now in
            guard now else { return }
            var t = Transaction(); t.disablesAnimations = true
            withTransaction(t) { landed = false }
            withAnimation(.timingCurve(0.2, 0.8, 0.2, 1, duration: 0.45)) { landed = true }
        }
        .animation(.easeOut(duration: 0.35), value: on)
    }
}

// 用法：StampCheckIn()
