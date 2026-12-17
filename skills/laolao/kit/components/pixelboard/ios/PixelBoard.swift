import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #113 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#113
// 像素画板。正式用时把 initial 换成你的初始图案（0–63 的格子编号）
struct PixelBoard: View {
    var initial: Set<Int> = [10, 11, 12, 13, 17, 22, 25, 30, 33, 38, 41, 46, 50, 51, 52, 53]
    @State private var pixels: Set<Int> = []
    @State private var draw: Bool? = nil        // 这一笔是涂（true）还是擦（false）
    @State private var tick = 0
    private let accent = Color(red: 0.486, green: 0.388, blue: 0.902)

    var body: some View {
        VStack(spacing: 10) {
            HStack(alignment: .firstTextBaseline) {
                Text("画一个单词图标").font(.system(size: 15, weight: .heavy))
                Spacer()
                Text("\(pixels.count) 格").font(.system(size: 11, weight: .bold)).monospacedDigit().foregroundStyle(accent)
            }
            .padding(.horizontal, 4)
            GeometryReader { g in
                let cell = (g.size.width - 4 - 14) / 8
                VStack(spacing: 2) {
                    ForEach(0..<8, id: \.self) { r in
                        HStack(spacing: 2) {
                            ForEach(0..<8, id: \.self) { c in
                                let i = r * 8 + c, on = pixels.contains(i)
                                RoundedRectangle(cornerRadius: 2)
                                    .fill(on ? AnyShapeStyle(LinearGradient(colors: [Color(red: 0.659, green: 0.592, blue: 1), accent], startPoint: .topLeading, endPoint: .bottomTrailing)) : AnyShapeStyle(Color.white))
                                    .frame(width: cell, height: cell)
                                    .animation(.spring(response: 0.26, dampingFraction: 0.5), value: on)
                                    .accessibilityElement()
                                    .accessibilityLabel("第 \(r + 1) 行第 \(c + 1) 列")
                                    .accessibilityAddTraits(on ? [.isButton, .isSelected] : .isButton)
                                    .accessibilityAction { draw = !on; set(i); draw = nil }
                            }
                        }
                    }
                }
                .padding(2)
                .background(Color(red: 0.894, green: 0.878, blue: 0.941))
                .contentShape(Rectangle())
                .gesture(DragGesture(minimumDistance: 0)
                    .onChanged { v in
                        let c = Int((v.location.x - 2) / (cell + 2)), r = Int((v.location.y - 2) / (cell + 2))
                        guard (0..<8).contains(c), (0..<8).contains(r) else { return }
                        let i = r * 8 + c
                        if draw == nil { draw = !pixels.contains(i) }   // 第一下决定这一笔是涂还是擦
                        set(i)
                    }
                    .onEnded { _ in draw = nil })
            }
            .aspectRatio(1, contentMode: .fit)
            .padding(5).background(.white, in: RoundedRectangle(cornerRadius: 6))
            .shadow(color: Color(red: 0.31, green: 0.235, blue: 0.627).opacity(0.16), radius: 12, y: 8)
            HStack {
                Text("点格子涂色，按住拖可以连着涂").font(.system(size: 11)).foregroundStyle(Color(red: 0.541, green: 0.518, blue: 0.612))
                Spacer()
                Button("还原") { pixels = initial; tick += 1 }
                    .font(.system(size: 11, weight: .heavy)).foregroundStyle(Color(red: 0.416, green: 0.341, blue: 0.839))
                    .padding(.horizontal, 12).padding(.vertical, 5).background(Color(red: 0.933, green: 0.918, blue: 0.984), in: Capsule())
                    .buttonStyle(.plain)
            }
            .padding(.horizontal, 4)
        }
        .foregroundStyle(Color(red: 0.122, green: 0.106, blue: 0.18))
        .frame(width: 272)
        .onAppear { pixels = initial }
        .sensoryFeedback(.selection, trigger: tick)   // 原版没有震动，这里每改一格轻震一下
    }

    private func set(_ i: Int) {
        guard let d = draw, d != pixels.contains(i) else { return }
        if d { pixels.insert(i) } else { pixels.remove(i) }
        tick += 1
    }
}

// 用法：PixelBoard()
