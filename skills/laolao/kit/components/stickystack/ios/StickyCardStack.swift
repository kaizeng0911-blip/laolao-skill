import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #223 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#223
// 滚动叠卡。正式用时把 cards 换成你的内容
struct SSCard: Identifiable {
    let id: Int
    let num: String
    let title: String
    let text: String
    let colors: [Color]
}

struct StickyCardStack: View {
    var cards: [SSCard] = SSCard.samples
    @State private var offset: CGFloat = 0
    @State private var covered = 0

    private let cardH: CGFloat = 330, gap: CGFloat = 24, top: CGFloat = 22 + 44   // 标题占 44

    var body: some View {
        ScrollView(showsIndicators: false) {
            VStack(alignment: .leading, spacing: 0) {
                Text("怎么学").font(.system(size: 22, weight: .black)).padding(.horizontal, 4).padding(.bottom, 14)
                ZStack(alignment: .top) {
                    ForEach(cards) { c in card(c) }
                }
                .frame(height: CGFloat(cards.count) * (cardH + gap), alignment: .top)
                Button {} label: {
                    Text("开始学习").font(.system(size: 14, weight: .heavy)).foregroundStyle(.white).padding(.horizontal, 22).frame(height: 44)
                        .background(LinearGradient(colors: [Color(red: 0.659, green: 0.592, blue: 1), Color(red: 0.498, green: 0.698, blue: 1), Color(red: 0.373, green: 0.827, blue: 0.729)], startPoint: .leading, endPoint: .trailing), in: Capsule())
                }
                .frame(maxWidth: .infinity).frame(height: 120)
            }
            .padding(.horizontal, 16).padding(.top, 22).padding(.bottom, 30)
            .background(GeometryReader { g in Color.clear.preference(key: SSOffsetKey.self, value: -g.frame(in: .named("ss")).minY) })
        }
        .coordinateSpace(name: "ss")
        .onPreferenceChange(SSOffsetKey.self) { v in
            offset = v
            let n = Int(((v + 6) / (cardH + gap)).rounded(.down))      // 已经盖上了几张
            if n != covered { covered = n }
        }
        .sensoryFeedback(.impact(weight: .light), trigger: covered)   // 原版没有震动，这里每盖上一张卡轻震一下
        .frame(width: 300, height: 500)
        .background(Color(red: 0.961, green: 0.953, blue: 0.937))
        .clipShape(RoundedRectangle(cornerRadius: 30))
    }

    private func card(_ c: SSCard) -> some View {
        let i = CGFloat(c.id)
        let natural = i * (cardH + gap)                     // 不粘的时候在列表里的位置
        let stick = 14 + i * 12                             // 粘住时离可视区顶部的距离
        let y = max(natural, offset + stick - 22 - 44)      // 粘住：跟着滚动走
        // 被后面的卡盖住的程度
        var depth: CGFloat = 0
        for j in (c.id + 1)..<max(c.id + 1, cards.count) {
            let pos = CGFloat(j) * (cardH + gap) - offset + 22 + 44
            depth += max(0, min(1, 1 - (pos - (14 + CGFloat(j) * 12)) / 330))
        }
        return ZStack(alignment: .topLeading) {
            LinearGradient(colors: c.colors, startPoint: UnitPoint(x: 0.25, y: 0), endPoint: UnitPoint(x: 0.75, y: 1))
            RoundedRectangle(cornerRadius: 26).fill(.white.opacity(0.18)).frame(width: 90, height: 90)
                .overlay(Circle().fill(.white.opacity(0.35)).padding(22))
                .rotationEffect(.degrees(12)).frame(maxWidth: .infinity, alignment: .trailing).padding(18)
            VStack(alignment: .leading, spacing: 0) {
                Text(c.num).font(.system(size: 12, weight: .heavy, design: .monospaced)).opacity(0.7)
                Spacer()
                Text(c.title).font(.system(size: 26, weight: .black))
                Text(c.text).font(.system(size: 14)).opacity(0.85).padding(.top, 8)
            }
            .padding(20)
            Color.black.opacity(depth * 0.18)
        }
        .foregroundStyle(.white)
        .frame(height: cardH)
        .clipShape(RoundedRectangle(cornerRadius: 24))
        .shadow(color: .black.opacity(0.2), radius: 15, y: -10)
        .scaleEffect(1 - depth * 0.06, anchor: .top)
        .offset(y: y)
        .zIndex(Double(c.id))
        .accessibilityElement(children: .combine)
    }
}

private struct SSOffsetKey: PreferenceKey {
    static let defaultValue: CGFloat = 0
    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) { value = nextValue() }
}

extension SSCard {
    static let samples: [SSCard] = [
        SSCard(id: 0, num: "01", title: "挑一本词书", text: "从生活常用词开始，一天只学 10 个。", colors: [Color(red: 0.604, green: 0.51, blue: 0.961), Color(red: 0.424, green: 0.545, blue: 0.98)]),
        SSCard(id: 1, num: "02", title: "看图记单词", text: "每个单词配一张图，看一眼就想起来。", colors: [Color(red: 0.969, green: 0.404, blue: 0.027), Color(red: 0.961, green: 0.624, blue: 0)]),
        SSCard(id: 2, num: "03", title: "大声读出来", text: "跟着标准发音读，读对了会夸你。", colors: [Color(red: 0.047, green: 0.651, blue: 0.471), Color(red: 0.082, green: 0.667, blue: 0.749)]),
        SSCard(id: 3, num: "04", title: "每天来复习", text: "快忘的单词会自动排到前面。", colors: [Color(red: 0.902, green: 0.286, blue: 0.502), Color(red: 0.745, green: 0.294, blue: 0.859)])
    ]
}

// 用法：StickyCardStack()
