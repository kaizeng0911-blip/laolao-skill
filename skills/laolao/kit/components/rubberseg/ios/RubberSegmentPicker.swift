import SwiftUI

// 需要 iOS 17 及以上
// 照 React Bits「RubberSegment」移植（MIT 协议）· https://reactbits.dev
// 橡皮筋分段选择。正式用时把 items 换成你的选项，selection 绑定到外面的状态
struct RubberSegmentPicker: View {
    var items = ["全部", "新词", "复习", "生词本"]
    @Binding var selection: Int
    @State private var edgeL: CGFloat = 0
    @State private var edgeR: CGFloat = 0
    @State private var width: CGFloat = 0
    @State private var dragStart: (x: CGFloat, l: CGFloat, w: CGFloat)? = nil
    @State private var gen = 0
    @Environment(\.accessibilityReduceMotion) private var reduce
    private let inset: CGFloat = 3, ink = Color(red: 0.478, green: 0.455, blue: 0.541), inkOn = Color(red: 0.294, green: 0.247, blue: 0.659)

    private var slotW: CGFloat { width / CGFloat(max(1, items.count)) }
    private func slot(_ i: Int) -> (l: CGFloat, r: CGFloat) { (CGFloat(i) * slotW, CGFloat(i + 1) * slotW) }

    var body: some View {
        ZStack(alignment: .leading) {
            row(ink)
            // 滑块：一整条白底 + 深色字，只露出 [edgeL, edgeR] 那一段
            row(inkOn)
                .background(.white)
                .mask(alignment: .leading) {
                    RoundedRectangle(cornerRadius: 9, style: .continuous).frame(width: max(0, edgeR - edgeL)).offset(x: edgeL)
                }
                .shadow(color: Color(red: 0.157, green: 0.118, blue: 0.353).opacity(dragStart == nil ? 0.12 : 0.2), radius: dragStart == nil ? 4 : 9, y: 2)
                .allowsHitTesting(false)
                .accessibilityHidden(true)
        }
        .padding(inset)
        .background(Color(red: 0.933, green: 0.922, blue: 0.973), in: RoundedRectangle(cornerRadius: 12, style: .continuous))
        .onGeometryChange(for: CGFloat.self) { $0.size.width - 6 } action: { w in width = w; let s = slot(selection); edgeL = s.l; edgeR = s.r }
        .gesture(DragGesture(minimumDistance: 0, coordinateSpace: .local)
            .onChanged { v in onDrag(v) }
            .onEnded { v in onEnd(v) })
        .sensoryFeedback(.selection, trigger: selection)   // 原版没有震动，这里选中新的一段时轻震一下
        .accessibilityElement(children: .contain)
    }

    private func row(_ c: Color) -> some View {
        HStack(spacing: 0) {
            ForEach(items.indices, id: \.self) { i in
                Text(items[i]).font(.system(size: 13, weight: .bold)).foregroundStyle(c)
                    .frame(maxWidth: .infinity).frame(height: 36).contentShape(Rectangle())
                    .accessibilityAddTraits(i == selection ? [.isButton, .isSelected] : .isButton)
                    .accessibilityAction { go(i) }
            }
        }
    }

    private func onDrag(_ v: DragGesture.Value) {
        let x = v.startLocation.x - inset
        if dragStart == nil {
            guard x >= edgeL && x <= edgeR, abs(v.translation.width) >= 4 else { return }   // 只有按在滑块上、拖过 4pt 才算拖
            gen += 1
            dragStart = (x, edgeL, edgeR - edgeL)
        }
        guard let d = dragStart else { return }
        let l = d.l + v.translation.width, maxL = width - d.w
        func rubber(_ over: CGFloat) -> CGFloat { over * d.w * 0.55 / (d.w + 0.55 * abs(over)) }
        var t = Transaction(); t.disablesAnimations = true
        withTransaction(t) {
            if reduce { let c = min(max(l, 0), maxL); edgeL = c; edgeR = c + d.w }
            else if l < 0 { edgeL = 0; edgeR = d.w - rubber(-l) }
            else if l > maxL { edgeR = width; edgeL = maxL + rubber(l - maxL) }
            else { edgeL = l; edgeR = l + d.w }
        }
    }

    private func onEnd(_ v: DragGesture.Value) {
        if dragStart != nil {
            dragStart = nil
            let vel = (v.predictedEndLocation.x - v.location.x) * 4          // 近似松手速度（pt/s）
            let flick = abs(vel) > 110
            let glide = vel / 1000 * 0.9 / 0.1
            var to = Int((((edgeL + edgeR) / 2 + glide) / slotW).rounded(.down))
            to = min(max(to, 0), items.count - 1)
            if flick && to == selection { to = min(max(to + (vel > 0 ? 1 : -1), 0), items.count - 1) }
            selection = to
            land(to, flick: flick, squash: flick)
            return
        }
        // 轻点：滑到点的那一段
        let i = min(max(Int((v.location.x - inset) / max(1, slotW)), 0), items.count - 1)
        if abs(v.translation.width) <= 10 { go(i) }
    }

    private func go(_ i: Int) {
        guard i != selection else { return }
        let a = slot(selection), b = slot(i)
        selection = i
        gen += 1; let g = gen
        if reduce { edgeL = b.l; edgeR = b.r; return }
        withAnimation(.timingCurve(0.23, 1, 0.32, 1, duration: 0.19)) { edgeL = min(a.l, b.l); edgeR = max(a.r, b.r) }
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.15) { if gen == g { land(i, flick: false, squash: true) } }
    }

    private func land(_ i: Int, flick: Bool, squash: Bool) {
        let b = slot(i)
        gen += 1; let g = gen
        let dir: CGFloat = (b.l + b.r) / 2 >= (edgeL + edgeR) / 2 ? 1 : -1
        let lead = Animation.spring(duration: flick ? 0.4 : 0.3, bounce: flick ? 0.2 : 0)
        let ui = Animation.spring(duration: 0.3, bounce: 0)
        if dir > 0 {
            withAnimation(lead) { edgeR = b.r }
            withAnimation(ui, completionCriteria: .logicallyComplete) { edgeL = b.l + (squash ? 3 : 0) } completion: {
                if squash && gen == g { withAnimation(.spring(duration: 0.16, bounce: 0)) { edgeL = b.l } }
            }
        } else {
            withAnimation(lead) { edgeL = b.l }
            withAnimation(ui, completionCriteria: .logicallyComplete) { edgeR = b.r - (squash ? 3 : 0) } completion: {
                if squash && gen == g { withAnimation(.spring(duration: 0.16, bounce: 0)) { edgeR = b.r } }
            }
        }
    }
}

// 用法：@State var tab = 0 … RubberSegmentPicker(selection: $tab)
