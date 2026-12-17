import SwiftUI

// 需要 iOS 17 及以上
// 照 React Bits「HoloCard」移植（MIT 协议）· https://reactbits.dev
// 全息单词闪卡。正式用时把 word / meaning 等换成词库里的数据
struct HoloWordCard: View {
    var word = "serendipity", phonetic = "/ˌserənˈdɪpəti/  n."
    var meaning = "意外发现好东西的运气；机缘巧合"
    var example = "It was pure serendipity that we met.", exampleZh = "我们能遇见，纯属机缘巧合。"
    @State private var pointer: CGPoint? = nil      // 0–1，nil 表示没人碰
    @State private var flipped = false
    @State private var start = Date()
    @Environment(\.accessibilityReduceMotion) private var reduce
    private let w: CGFloat = 250, h: CGFloat = 349, maxTilt = 14.0

    var body: some View {
        TimelineView(.animation(paused: pointer != nil || reduce)) { tl in
            let pose = pose(at: tl.date.timeIntervalSince(start))
            let tx = pose.tx, ty = pose.ty, light = pose.light
            ZStack {
                front(light: light).opacity(flipped ? 0 : 1)
                back.rotation3DEffect(.degrees(180), axis: (x: 0, y: 1, z: 0)).opacity(flipped ? 1 : 0)
            }
            .frame(width: w, height: h)
            .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
            .scaleEffect(pointer == nil ? 1 : 1.04)
            .rotation3DEffect(.degrees(tx), axis: (x: 1, y: 0, z: 0), perspective: 0.45)
            .rotation3DEffect(.degrees(ty + (flipped ? 180 : 0)), axis: (x: 0, y: 1, z: 0), perspective: 0.45)
            .background(RoundedRectangle(cornerRadius: 16).fill(Color(red: 0.196, green: 0.141, blue: 0.471).opacity(0.38)).blur(radius: 22)
                .padding(.horizontal, 20).padding(.top, 34).offset(x: -ty * 0.7, y: 12 + tx * 0.7))
            .animation(.interpolatingSpring(stiffness: 150, damping: 16), value: pointer)
            .animation(.interpolatingSpring(stiffness: 170, damping: 20), value: flipped)
        }
        .contentShape(Rectangle())
        .gesture(DragGesture(minimumDistance: 0)
            .onChanged { v in pointer = CGPoint(x: min(1, max(0, v.location.x / w)), y: min(1, max(0, v.location.y / h))) }
            .onEnded { v in
                pointer = nil; start = Date()
                if hypot(v.translation.width, v.translation.height) < 8 { flipped.toggle() }
            })
        .onContinuousHover { p in
            if case .active(let q) = p { pointer = CGPoint(x: q.x / w, y: q.y / h) } else { pointer = nil }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(flipped ? "\(meaning)。\(example)" : "全息单词卡 \(word)")
        .accessibilityAddTraits(.isButton)
        .accessibilityAction { flipped.toggle() }
        .sensoryFeedback(.impact(weight: .light), trigger: flipped)   // 原版没有震动，这里翻面时轻震一下
    }

    // 目标倾斜和光源：有人碰就跟着指针，没人碰就慢慢晃（照原组件的 idle 公式）
    private func pose(at t: Double) -> (tx: Double, ty: Double, light: CGPoint) {
        if let p = pointer {
            let x = Double(p.x), y = Double(p.y)
            return ((0.5 - y) * 2 * maxTilt, (x - 0.5) * 2 * maxTilt, p)
        }
        if reduce { return (0, 0, CGPoint(x: 0.36, y: 0.26)) }
        let tx: Double = sin(t * 0.7) * maxTilt * 0.28
        let ty: Double = sin(t * 0.53 + 1.2) * maxTilt * 0.4
        let lx: Double = 0.5 + sin(t * 0.41) * 0.42
        let ly: Double = 0.38 + sin(t * 0.33 + 0.6) * 0.3
        return (tx, ty, CGPoint(x: lx, y: ly))
    }

    // 正面：卡面 + 全息箔片 + 高光
    private func front(light: CGPoint) -> some View {
        ZStack(alignment: .topLeading) {
            LinearGradient(colors: [Color(red: 0.557, green: 0.482, blue: 0.969), Color(red: 0.424, green: 0.545, blue: 0.98), Color(red: 0.247, green: 0.722, blue: 0.627)], startPoint: .topLeading, endPoint: .bottomTrailing)
            VStack(alignment: .leading, spacing: 0) {
                HStack { Text("稀有单词卡").font(.system(size: 14, weight: .heavy)); Spacer(); Text("No. 0712").font(.system(size: 11, weight: .bold)) }
                    .foregroundStyle(.white)
                Text("★★★★★").font(.system(size: 18, weight: .bold)).foregroundStyle(Color(red: 1, green: 0.886, blue: 0.478)).padding(.top, 10)
                Spacer()
                VStack(alignment: .leading, spacing: 6) {
                    Text(word).font(.system(size: 30, weight: .heavy)).foregroundStyle(Color(red: 0.165, green: 0.137, blue: 0.314)).minimumScaleFactor(0.6).lineLimit(1)
                    Text(phonetic).font(.system(size: 13)).foregroundStyle(Color(red: 0.431, green: 0.408, blue: 0.502))
                    Text("点一下翻到背面看释义").font(.system(size: 12, weight: .bold)).foregroundStyle(Color(red: 0.486, green: 0.388, blue: 0.902)).padding(.top, 4)
                }
                .padding(16).frame(maxWidth: .infinity, alignment: .leading)
                .background(.white.opacity(0.92), in: RoundedRectangle(cornerRadius: 14))
                Spacer()
                Text("六级 · 已收集 12 / 60").font(.system(size: 11, weight: .bold)).foregroundStyle(.white.opacity(0.85))
            }
            .padding(20)
            // 全息箔片：彩虹渐变按光源平移 + 星星闪点，用滤色叠上去
            LinearGradient(colors: [.red, .orange, .yellow, .green, .cyan, .blue, .purple, .red], startPoint: UnitPoint(x: light.x - 0.9, y: light.y - 0.9), endPoint: UnitPoint(x: light.x + 0.9, y: light.y + 0.9))
                .opacity(0.32).blendMode(.colorDodge)
            HCStars(light: light).blendMode(.screen)
            // 高光
            RadialGradient(colors: [.white.opacity(0.55), .clear], center: UnitPoint(x: light.x, y: light.y), startRadius: 0, endRadius: 170)
                .blendMode(.overlay)
            RoundedRectangle(cornerRadius: 16).strokeBorder(Color(red: 0.886, green: 0.902, blue: 0.925), lineWidth: 10).opacity(0.5)
        }
        .allowsHitTesting(false)
    }

    private var back: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text("释义").font(.system(size: 11, weight: .heavy)).foregroundStyle(Color(red: 0.604, green: 0.584, blue: 0.659))
            Text(meaning).font(.system(size: 18, weight: .heavy))
            Text("例句").font(.system(size: 11, weight: .heavy)).foregroundStyle(Color(red: 0.604, green: 0.584, blue: 0.659)).padding(.top, 8)
            Text(example).font(.system(size: 14)).foregroundStyle(Color(red: 0.239, green: 0.22, blue: 0.314))
            Text(exampleZh).font(.system(size: 12.5)).foregroundStyle(Color(red: 0.541, green: 0.518, blue: 0.596))
            Spacer()
            Text("再点一下翻回正面").font(.system(size: 11.5, weight: .bold)).foregroundStyle(Color(red: 0.651, green: 0.627, blue: 0.71))
        }
        .foregroundStyle(Color(red: 0.165, green: 0.137, blue: 0.314))
        .padding(.horizontal, 22).padding(.vertical, 26)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .background(LinearGradient(colors: [.white, Color(red: 0.945, green: 0.933, blue: 1)], startPoint: .topLeading, endPoint: .bottomTrailing))
    }
}

// 星星闪点：固定位置的小十字星，离光源越近越亮
private struct HCStars: View {
    let light: CGPoint
    var body: some View {
        Canvas { g, size in
            for k in 0..<46 {
                let x = Double((k * 97) % 100) / 100, y = Double((k * 61 + 17) % 100) / 100
                let d = hypot(x - light.x, y - light.y), a = max(0, 1 - d * 2.2)
                guard a > 0.02 else { continue }
                let p = CGPoint(x: x * size.width, y: y * size.height), r = 2.5 + Double(k % 4) * 1.5
                var s = Path(); s.move(to: CGPoint(x: p.x - r, y: p.y)); s.addLine(to: CGPoint(x: p.x + r, y: p.y)); s.move(to: CGPoint(x: p.x, y: p.y - r)); s.addLine(to: CGPoint(x: p.x, y: p.y + r))
                g.stroke(s, with: .color(Color(hue: (x + y + light.x) .truncatingRemainder(dividingBy: 1), saturation: 0.5, brightness: 1).opacity(a)), lineWidth: 1.2)
            }
        }
    }
}

// 用法：HoloWordCard()
