import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #424 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#424
// FAQ 折叠问答：点问题，答案顺滑展开，加号的竖线转着躺平变成减号；一次只开一个
struct FAQAccordion: View {
    struct QA: Identifiable { let id = UUID(); let q: String; let a: String }
    var items: [QA] = [
        QA(q: "可以免费试用吗？", a: "可以，所有功能都能免费用 14 天，不用绑定银行卡。"),
        QA(q: "随时能退订吗？", a: "在「设置」里一键退订，已经付过的时间照常用到期。"),
        QA(q: "能和家人一起用吗？", a: "家庭版最多 6 个人共用，每个人的进度分开记。"),
        QA(q: "我的数据安全吗？", a: "所有数据都加密保存，每天自动备份一次。"),
    ]
    @State private var open: UUID?

    var body: some View {
        VStack(spacing: 0) {
            ForEach(Array(items.enumerated()), id: \.element.id) { i, item in
                if i > 0 { Rectangle().fill(FAQLine).frame(height: 1) }
                FAQRow(item: item, isOpen: open == item.id) {
                    withAnimation(.timingCurve(0.25, 1, 0.35, 1, duration: 0.45)) {
                        open = open == item.id ? nil : item.id
                    }
                }
            }
        }
        .padding(6)
        .frame(width: 300)
        .background(.white, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 20, style: .continuous).stroke(FAQLine, lineWidth: 1))
        .shadow(color: Color(red: 0.16, green: 0.12, blue: 0.31).opacity(0.14), radius: 14, y: 10)
        .sensoryFeedback(.selection, trigger: open)   // 原版没有震动，这里开合时轻轻点一下
    }
}

private let FAQInk = Color(red: 0.086, green: 0.082, blue: 0.106)
private let FAQLine = Color(red: 0.086, green: 0.082, blue: 0.106).opacity(0.09)
private let FAQSoft = Color(red: 0.96, green: 0.953, blue: 0.937)

private struct FAQRow: View {
    let item: FAQAccordion.QA
    let isOpen: Bool
    let tap: () -> Void
    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Button(action: tap) {
                HStack(spacing: 12) {
                    Text(item.q).font(.system(size: 13.5, weight: .semibold)).foregroundStyle(FAQInk)
                        .frame(maxWidth: .infinity, alignment: .leading)
                    FAQPlusMinus(isOpen: isOpen)
                }
                .padding(.leading, 14).padding(.trailing, 10)
                .frame(height: 50)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityValue(isOpen ? "已展开" : "已收起")
            if isOpen {
                Text(item.a)
                    .font(.system(size: 12)).lineSpacing(4)
                    .foregroundStyle(Color(red: 0.34, green: 0.325, blue: 0.373))
                    .padding(.leading, 14).padding(.trailing, 46).padding(.bottom, 14)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .transition(.asymmetric(
                        insertion: .opacity.animation(.timingCurve(0.2, 0.8, 0.2, 1, duration: 0.35).delay(0.1))
                            .combined(with: .offset(y: -6)),
                        removal: .opacity.animation(.easeOut(duration: 0.2))))
            }
        }
        .clipped()
    }
}

// 加号 → 减号：两条短线，竖的那条带弹性从 90° 转到 180°，跟横线叠在一起
private struct FAQPlusMinus: View {
    let isOpen: Bool
    var body: some View {
        ZStack {
            Circle().fill(isOpen ? FAQInk : FAQSoft)
            let bar = RoundedRectangle(cornerRadius: 1).fill(isOpen ? Color.white : FAQInk).frame(width: 10, height: 1.75)
            bar
            bar.rotationEffect(.degrees(isOpen ? 180 : 90))
                .animation(.timingCurve(0.3, 1.6, 0.5, 1, duration: 0.55), value: isOpen)
        }
        .frame(width: 26, height: 26)
        .animation(.easeOut(duration: 0.3), value: isOpen)
    }
}
