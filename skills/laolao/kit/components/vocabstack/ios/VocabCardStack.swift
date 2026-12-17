import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #422 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#422
// 单词卡片堆：最上面一张单词卡，后面叠两张。每隔几秒最上面那张歪一下飞走，下一张弹上来，熟练度星星一颗颗亮起；
// 也能直接拖着划走（跟手倾斜，后面那张跟着往前凑）。手指按着时暂停自动翻
struct VocabCardStack: View {
    @State private var order = VocabCard.samples
    @State private var drag: CGSize = .zero
    @State private var flying: UUID?
    @State private var flyDir: CGFloat = -1
    @State private var holding = false
    @State private var flips = 0
    @State private var litFor: UUID?

    private let w: CGFloat = 268, h: CGFloat = 176
    private let depth: [(CGFloat, CGFloat, Double)] = [(0, 1, 1), (12, 0.94, 1), (24, 0.88, 1), (24, 0.86, 0)]

    var body: some View {
        ZStack {
            ForEach(Array(order.enumerated().reversed()), id: \.element.id) { d, card in
                let p = depth[min(d, 3)]
                let isTop = d == 0
                let pull = min(1, abs(drag.width) / 140)                 // 拖得越远，后面那张越往前凑
                let dy = d == 1 ? p.0 - 12 * pull : p.0
                let sc = d == 1 ? p.1 + 0.06 * pull : p.1
                let fly = flying == card.id
                VocabCardFace(card: card, lit: litFor == card.id)
                    .opacity(isTop ? 1 : 0.35)
                    .frame(width: w, height: h)
                    .background(.white, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
                    .shadow(color: Color(red: 0.16, green: 0.12, blue: 0.31).opacity(0.16), radius: 16, y: 12)
                    .scaleEffect(sc, anchor: .bottom)
                    .rotationEffect(.degrees(fly ? Double(flyDir) * 14 : isTop ? Double(drag.width / 18) : 0))
                    .offset(x: fly ? flyDir * w * 1.3 : isTop ? drag.width : 0,
                            y: dy + (fly ? -14 : isTop ? drag.height * 0.25 : 0))
                    .opacity(fly ? 0 : p.2)
                    .zIndex(fly ? 12 : Double(10 - d))
            }
        }
        .frame(width: w, height: h + 24)
        .contentShape(Rectangle())
        .gesture(
            DragGesture()
                .onChanged { v in holding = true; drag = v.translation }
                .onEnded { v in
                    holding = false
                    let speed = v.velocity.width / 1000
                    if abs(drag.width) > 80 || abs(speed) > 0.6 { next(drag.width < 0 ? -1 : 1) }
                    else { withAnimation(.timingCurve(0.3, 1.35, 0.5, 1, duration: 0.6)) { drag = .zero } }
                }
        )
        .sensoryFeedback(.impact(weight: .light), trigger: flips)
        .onAppear { litFor = order.first?.id }
        .task(id: holding) {
            // 每 3.2 秒自动翻一张；手指按着时暂停
            guard !holding else { return }
            while !Task.isCancelled {
                try? await Task.sleep(for: .seconds(3.2))
                if !Task.isCancelled && !holding { next(-1, auto: true) }
            }
        }
    }

    private func next(_ dir: CGFloat, auto: Bool = false) {
        guard flying == nil, let top = order.first else { return }
        if !auto { flips += 1 }
        flyDir = dir
        withAnimation(.timingCurve(0.4, 0.1, 0.6, 1, duration: 0.5)) { flying = top.id; drag = .zero }
        withAnimation(.timingCurve(0.3, 1.35, 0.5, 1, duration: 0.6)) {
            order.append(order.removeFirst())
        }
        litFor = order.first?.id
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.46) {
            var t = Transaction(); t.disablesAnimations = true
            withTransaction(t) { flying = nil }
        }
    }
}

struct VocabCard: Identifiable {
    let id = UUID()
    let word: String, phonetic: String, meaning: String, example: String, tag: String
    let color: Color
    let level: Int          // 熟练度 0–5
    static let samples = [
        VocabCard(word: "serendipity", phonetic: "/ˌserənˈdɪpəti/", meaning: "n. 意外发现美好事物的运气", example: "Meeting you was pure serendipity.", tag: "名词", color: Color(red: 0.48, green: 0.38, blue: 1), level: 2),
        VocabCard(word: "resilient", phonetic: "/rɪˈzɪliənt/", meaning: "adj. 有韧性的；能很快恢复的", example: "Kids are more resilient than we think.", tag: "形容词", color: Color(red: 0.05, green: 0.65, blue: 0.91), level: 4),
        VocabCard(word: "procrastinate", phonetic: "/proʊˈkræstɪneɪt/", meaning: "v. 拖延", example: "Don't procrastinate — start today.", tag: "动词", color: Color(red: 0.98, green: 0.45, blue: 0.09), level: 3),
        VocabCard(word: "ubiquitous", phonetic: "/juːˈbɪkwɪtəs/", meaning: "adj. 无处不在的", example: "Phones are ubiquitous now.", tag: "形容词", color: Color(red: 0.08, green: 0.72, blue: 0.65), level: 5),
    ]
}

private struct VocabCardFace: View {
    let card: VocabCard
    let lit: Bool
    private let ink = Color(red: 0.086, green: 0.082, blue: 0.106)
    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            HStack {
                Text(card.tag).font(.system(size: 11, weight: .bold)).foregroundStyle(card.color)
                    .padding(.horizontal, 8).padding(.vertical, 3)
                    .background(card.color.opacity(0.12), in: Capsule())
                Spacer()
                HStack(spacing: 3) {
                    ForEach(0..<5, id: \.self) { k in
                        ZStack {
                            Image(systemName: "star.fill").foregroundStyle(Color(red: 0.92, green: 0.906, blue: 0.882))
                            Image(systemName: "star.fill").foregroundStyle(Color(red: 0.96, green: 0.72, blue: 0.24))
                                .scaleEffect(lit && k < card.level ? 1 : 0.01)
                                .rotationEffect(.degrees(lit && k < card.level ? 0 : -40))
                                .opacity(lit && k < card.level ? 1 : 0)
                                .animation(.timingCurve(0.3, 1.7, 0.5, 1, duration: 0.5).delay(0.18 + Double(k) * 0.08), value: lit)
                        }
                        .font(.system(size: 12))
                    }
                }
                .accessibilityLabel("熟练度 \(card.level) / 5")
            }
            Text(card.word).font(.system(size: 24, weight: .heavy)).foregroundStyle(ink).padding(.top, 12)
            Text(card.phonetic).font(.system(size: 12)).foregroundStyle(Color(red: 0.557, green: 0.541, blue: 0.592)).padding(.top, 2)
            Text(card.meaning).font(.system(size: 13.5, weight: .semibold)).foregroundStyle(ink).padding(.top, 8)
            Spacer(minLength: 0)
            Text(card.example).font(.system(size: 11.5)).foregroundStyle(Color(red: 0.34, green: 0.325, blue: 0.373))
        }
        .padding(.horizontal, 18).padding(.top, 18).padding(.bottom, 16)
    }
}
