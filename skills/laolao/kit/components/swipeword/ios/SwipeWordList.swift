import SwiftUI

// 需要 iOS 17 及以上
// 左滑单词条：往左滑露出「收藏」「斩」；一口气滑到底直接斩掉（已掌握，移出列表）。
// iOS 自带的 swipeActions 就有「滑到底直接执行第一个按钮」，手感和系统邮件一样，不用自己写手势
struct SwipeWordList: View {
    @State private var words = SwipeWord.samples
    @State private var cuts = 0
    @State private var stars = 0

    private let bg = Color(red: 0.094, green: 0.094, blue: 0.106)        // #18181B
    private let row = Color(red: 0.153, green: 0.153, blue: 0.165)       // #27272A
    private let drawer = Color(red: 0.247, green: 0.247, blue: 0.275)    // #3F3F46
    private let action = Color(red: 0.898, green: 0.282, blue: 0.302)    // #E5484D

    var body: some View {
        List {
            Section {
                ForEach(words) { w in
                    HStack(spacing: 12) {
                        VStack(alignment: .leading, spacing: 3) {
                            Text(w.word).font(.system(size: 16, weight: .bold))
                            Text(w.phonetic).font(.system(size: 11)).foregroundStyle(.white.opacity(0.45))
                        }
                        Spacer(minLength: 8)
                        Text(w.meaning).font(.system(size: 13)).foregroundStyle(.white.opacity(0.7)).lineLimit(1)
                        if w.starred { Image(systemName: "star.fill").font(.system(size: 12)).foregroundStyle(.yellow) }
                    }
                    .foregroundStyle(Color(white: 0.96))
                    .padding(.horizontal, 18)
                    .frame(height: 64)
                    .listRowInsets(EdgeInsets(top: 4, leading: 16, bottom: 4, trailing: 16))
                    .listRowSeparator(.hidden)
                    .listRowBackground(RoundedRectangle(cornerRadius: 16, style: .continuous).fill(row).padding(.vertical, 4).padding(.horizontal, 16))
                    // 第一个按钮在最外侧：滑到底就执行它
                    .swipeActions(edge: .trailing, allowsFullSwipe: true) {
                        Button(role: .destructive) { cut(w) } label: { Label("斩", systemImage: "checkmark") }
                            .tint(action)
                        Button { star(w) } label: { Label(w.starred ? "取消收藏" : "收藏", systemImage: "star") }
                            .tint(drawer)
                    }
                }
            } header: {
                Text("今日新词 \(words.count)").font(.system(size: 13, weight: .semibold)).foregroundStyle(.white.opacity(0.55))
            }
        }
        .listStyle(.plain)
        .scrollContentBackground(.hidden)
        .background(bg)
        .overlay {
            if words.isEmpty {
                Text("都斩完了").font(.system(size: 13)).foregroundStyle(.white.opacity(0.45))
            }
        }
        .sensoryFeedback(.impact(weight: .medium), trigger: cuts)
        .sensoryFeedback(.selection, trigger: stars)
    }

    private func cut(_ w: SwipeWord) {
        withAnimation(.timingCurve(0.22, 1, 0.36, 1, duration: 0.2)) { words.removeAll { $0.id == w.id } }
        cuts += 1
    }
    private func star(_ w: SwipeWord) {
        if let i = words.firstIndex(where: { $0.id == w.id }) { words[i].starred.toggle() }
        stars += 1
    }
}

private struct SwipeWord: Identifiable {
    let id = UUID()
    let word: String, phonetic: String, meaning: String
    var starred = false
    static let samples = [
        SwipeWord(word: "abandon", phonetic: "/əˈbændən/", meaning: "v. 放弃；抛弃"),
        SwipeWord(word: "meticulous", phonetic: "/məˈtɪkjələs/", meaning: "adj. 一丝不苟的"),
        SwipeWord(word: "resilient", phonetic: "/rɪˈzɪliənt/", meaning: "adj. 有韧性的"),
        SwipeWord(word: "ubiquitous", phonetic: "/juːˈbɪkwɪtəs/", meaning: "adj. 无处不在的"),
        SwipeWord(word: "procrastinate", phonetic: "/proʊˈkræstɪneɪt/", meaning: "v. 拖延"),
    ]
}
