import SwiftUI

// 需要 iOS 17 及以上
/// 液态底栏：左边搜索珠 + 三个标签。点标签时选中块的前沿先冲过去、后沿被拖着走；
/// 点搜索，搜索珠像液体一样漫过去把标签吞掉，右端凝成一颗关闭钮；再点关闭，液体弹回去。
/// 液体用 Canvas「模糊 + 透明度阈值」做出融合效果；弹簧和几何照搬参考实现，文字换成中文
struct LiquidTabBar: View {
    var body: some View {
        GeometryReader { geo in
            LiquidTabBarDemo(W: max(280, min(geo.size.width - 44, 356)))
                .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .background(Color(red: 0.03, green: 0.03, blue: 0.045))
        .ignoresSafeArea(.keyboard)
    }
}

// MARK: - Demo host (state, choreography, hit testing)

struct LiquidTabBarDemo: View {
    let W: CGFloat

    @State private var expanded = false
    @State private var selected = 0
    @State private var query = ""
    @FocusState private var focused: Bool

    // Independent spring-driven edges of the liquid.
    @State private var sR: CGFloat = 0   // search body, right edge   0 → 1
    @State private var tL: CGFloat = 0   // tabs body, left edge      0 → 1
    @State private var iL: CGFloat = 0   // indicator, left edge  (tab units)
    @State private var iR: CGFloat = 0   // indicator, right edge (tab units)

    // Auto-demo
    @State private var lastTouch = Date.distantPast
    @State private var ghostPos = CGPoint.zero
    @State private var ghostOn = false

    private var m: LiquidMetrics { LiquidMetrics(W: W) }
    private var accent: Color { liquidTabs[selected].accent }

    var body: some View {
        ZStack(alignment: .bottom) {
            backdrop
            page
            VStack(spacing: 18) {
                caption
                bar
            }
            .padding(.bottom, 34)
        }
        .sensoryFeedback(.selection, trigger: selected)
        .sensoryFeedback(.impact(weight: .light), trigger: expanded)
        .task { await runDemo() }
    }

    // 底栏上面的页面：跟着标签换（只是示意，换成自己的页面）
    private var page: some View {
        let tab = liquidTabs[selected]
        return VStack(alignment: .leading, spacing: 12) {
            Text(tab.title).font(.system(size: 30, weight: .bold)).foregroundStyle(.white)
                .padding(.bottom, 6)
            ForEach(0..<4, id: \.self) { k in
                HStack(spacing: 14) {
                    RoundedRectangle(cornerRadius: 11, style: .continuous).fill(tab.accent.opacity(0.22))
                        .frame(width: 38, height: 38)
                        .overlay(Image(systemName: tab.icon).font(.system(size: 15, weight: .semibold)).foregroundStyle(tab.accent))
                    VStack(alignment: .leading, spacing: 8) {
                        Capsule().fill(.white.opacity(0.22)).frame(width: 190 - CGFloat(k) * 24, height: 10)
                        Capsule().fill(.white.opacity(0.10)).frame(width: 120 + CGFloat(k % 2) * 30, height: 8)
                    }
                    Spacer(minLength: 0)
                }
                .padding(12)
                .background(RoundedRectangle(cornerRadius: 18, style: .continuous).fill(.white.opacity(0.05)))
            }
            Spacer(minLength: 0)
        }
        .padding(.horizontal, 20)
        .padding(.top, 50)
        .id(selected)
        .transition(.opacity.combined(with: .offset(y: 6)))
        .animation(.easeInOut(duration: 0.32), value: selected)
    }

    // MARK: Backdrop

    private var backdrop: some View {
        ZStack {
            RadialGradient(colors: [accent.opacity(0.20), accent.opacity(0.0)],
                           center: UnitPoint(x: 0.5, y: 0.95), startRadius: 0, endRadius: 300)
                .scaleEffect(x: 1.25, y: expanded ? 0.62 : 0.5)
                .blur(radius: 40)
                .offset(y: 26)
            RadialGradient(colors: [.clear, .black.opacity(0.55)],
                           center: .center, startRadius: 160, endRadius: 560)
        }
        .ignoresSafeArea()
        .allowsHitTesting(false)
        .animation(.easeInOut(duration: 0.7), value: selected)
        .animation(.easeInOut(duration: 0.7), value: expanded)
    }

    // MARK: Bar

    private var bar: some View {
        ZStack(alignment: .topLeading) {
            LiquidBar(sR: sR, tL: tL, iL: iL, iR: iR, m: m)

            field

            hitAreas

            // Ghost finger used by the auto demo.
            Circle()
                .fill(.white.opacity(0.20))
                .overlay(Circle().strokeBorder(.white.opacity(0.35), lineWidth: 1))
                .frame(width: 34, height: 34)
                .scaleEffect(ghostOn ? 1 : 0.45)
                .opacity(ghostOn ? 1 : 0)
                .position(ghostPos)
                .allowsHitTesting(false)
        }
        .frame(width: W, height: m.H)
    }

    private var field: some View {
        ZStack(alignment: .leading) {
            TextField("搜索", text: $query)
                .focused($focused)
                .tint(accent)
                .submitLabel(.search)
                .autocorrectionDisabled()
                .foregroundStyle(.white)
                .opacity(focused ? 1 : 0)

            HStack(spacing: 1.5) {
                if query.isEmpty {
                    LiquidCaret(color: accent)
                    Text("搜索").foregroundStyle(.white.opacity(0.36))
                } else {
                    Text(query).foregroundStyle(.white).lineLimit(1)
                    LiquidCaret(color: accent)
                }
            }
            .opacity(focused ? 0 : 1)
            .allowsHitTesting(false)
        }
        .font(.system(size: 16, weight: .regular))
        .frame(width: m.fieldWidth, height: m.H, alignment: .leading)
        .contentShape(Rectangle())
        .onTapGesture {
            touch()
            focused = true
        }
        .offset(x: m.fieldX + (expanded ? 0 : -14))
        .opacity(expanded ? 1 : 0)
        .blur(radius: expanded ? 0 : 5)
        .animation(expanded ? .easeOut(duration: 0.34).delay(0.16) : .easeOut(duration: 0.14),
                   value: expanded)
        .allowsHitTesting(expanded)
    }

    @ViewBuilder
    private var hitAreas: some View {
        if expanded {
            Color.clear
                .contentShape(Circle())
                .frame(width: m.H, height: m.H)
                .position(m.closeCenter)
                .onTapGesture {
                    touch()
                    setExpanded(false)
                }
        } else {
            Color.clear
                .contentShape(Circle())
                .frame(width: m.H, height: m.H)
                .position(m.searchCenter)
                .onTapGesture {
                    touch()
                    setExpanded(true, focus: true)
                }
            ForEach(0..<liquidTabs.count, id: \.self) { i in
                Color.clear
                    .contentShape(Rectangle())
                    .frame(width: m.tabWidth, height: m.H)
                    .position(m.tabCenter(i))
                    .onTapGesture {
                        touch()
                        select(i)
                    }
            }
        }
    }

    private var caption: some View {
        let text = expanded ? "在「\(liquidTabs[selected].title)」里搜索" : liquidTabs[selected].hint
        return Text(text)
            .font(.system(size: 13, weight: .medium, design: .rounded))
            .foregroundStyle(.white.opacity(0.34))
            .id(text)
            .transition(.asymmetric(
                insertion: .opacity.combined(with: .offset(y: 6)),
                removal: .opacity.combined(with: .offset(y: -6))))
            .animation(.easeInOut(duration: 0.32), value: text)
            .frame(height: 18)
            .allowsHitTesting(false)
    }

    // MARK: Actions

    private func touch() { lastTouch = Date() }

    private func select(_ i: Int) {
        guard i != selected else { return }
        let goingRight = i > selected
        // Leading edge darts to the target, trailing edge is dragged along.
        let lead = Animation.spring(response: 0.34, dampingFraction: 0.80)
        let trail = Animation.spring(response: 0.58, dampingFraction: 0.66)
        withAnimation(goingRight ? lead : trail) { iR = CGFloat(i) }
        withAnimation(goingRight ? trail : lead) { iL = CGFloat(i) }
        selected = i
    }

    private func setExpanded(_ on: Bool, focus: Bool = false) {
        guard on != expanded else { return }
        if on {
            // Search body floods to the right first and swallows the tabs,
            // then the tabs' left edge lets go and beads up into the close button.
            withAnimation(.spring(response: 0.46, dampingFraction: 0.70)) { sR = 1 }
            withAnimation(.spring(response: 0.68, dampingFraction: 0.74)) { tL = 1 }
        } else {
            // Close bead bursts back to the left, the field is pulled in after it.
            withAnimation(.spring(response: 0.44, dampingFraction: 0.72)) { tL = 0 }
            withAnimation(.spring(response: 0.66, dampingFraction: 0.72)) { sR = 0 }
        }
        expanded = on
        if on {
            if focus { focused = true }
        } else {
            focused = false
            Task {
                try? await Task.sleep(for: .seconds(0.2))
                if !expanded { query = "" }
            }
        }
    }

    // MARK: Auto demo

    private func pause(_ s: Double) async {
        try? await Task.sleep(for: .seconds(s))
    }

    /// Waits until the user has left the bar alone for a while.
    private func waitIdle() async {
        while !Task.isCancelled, Date().timeIntervalSince(lastTouch) < 3.2 {
            await pause(0.2)
        }
    }

    private func demoTap(_ p: CGPoint, _ action: () -> Void) async {
        await waitIdle()
        if Task.isCancelled { return }
        ghostPos = p
        withAnimation(.easeOut(duration: 0.16)) { ghostOn = true }
        await pause(0.2)
        action()
        withAnimation(.easeOut(duration: 0.42)) { ghostOn = false }
    }

    private func runDemo() async {
        await pause(0.8)
        while !Task.isCancelled {
            if expanded {
                await demoTap(m.closeCenter) { setExpanded(false) }
                await pause(1.0)
            }
            // 1 · hop through the tabs
            for i in [1, 2, 0] {
                await demoTap(m.tabCenter(i)) { if !expanded { select(i) } }
                await pause(0.85)
            }
            // 2 · liquid expand into the search field
            await demoTap(m.searchCenter) { setExpanded(true) }
            await pause(0.95)
            for ch in "液态底栏" {
                await waitIdle()
                guard expanded, !focused else { break }
                query.append(ch)
                await pause(0.16)
            }
            await pause(0.9)
            // 3 · liquid collapse
            await demoTap(m.closeCenter) { setExpanded(false) }
            await pause(1.25)
        }
    }
}

// MARK: - Model

struct LiquidTab {
    let title: String
    let icon: String
    let hint: String
    let accent: Color
}

let liquidTabs: [LiquidTab] = [
    LiquidTab(title: "文档", icon: "doc.text", hint: "128 份文档",
            accent: Color(red: 0.45, green: 0.52, blue: 1.00)),
    LiquidTab(title: "相册", icon: "photo", hint: "2,406 张照片和视频",
            accent: Color(red: 1.00, green: 0.46, blue: 0.58)),
    LiquidTab(title: "链接", icon: "link", hint: "57 个收藏链接",
            accent: Color(red: 0.32, green: 0.90, blue: 0.74)),
]

// MARK: - Metrics

struct LiquidMetrics {
    let W: CGFloat
    let H: CGFloat = 52
    let gap: CGFloat = 12
    let inset: CGFloat = 5
    var count: Int = liquidTabs.count

    var tabsOriginX: CGFloat { H + gap + inset }
    var tabWidth: CGFloat { (W - H - gap - inset * 2) / CGFloat(count) }
    func tabCenter(_ i: Int) -> CGPoint {
        CGPoint(x: tabsOriginX + (CGFloat(i) + 0.5) * tabWidth, y: H / 2)
    }
    var searchCenter: CGPoint { CGPoint(x: H / 2, y: H / 2) }
    var closeCenter: CGPoint { CGPoint(x: W - H / 2, y: H / 2) }
    var fieldX: CGFloat { 46 }
    var fieldWidth: CGFloat { W - H - gap - 46 - 14 }
}

@inline(__always) private func lqC01(_ v: CGFloat) -> CGFloat { min(max(v, 0), 1) }
@inline(__always) private func lqMix(_ a: CGFloat, _ b: CGFloat, _ t: CGFloat) -> CGFloat { a + (b - a) * t }

// MARK: - LiquidCaret

struct LiquidCaret: View {
    var color: Color
    var body: some View {
        TimelineView(.animation(minimumInterval: 1.0 / 30.0)) { ctx in
            let t = ctx.date.timeIntervalSinceReferenceDate
            let phase = 0.5 + 0.5 * cos(t * .pi * 2 / 1.05)
            RoundedRectangle(cornerRadius: 1, style: .continuous)
                .fill(color)
                .frame(width: 2, height: 19)
                .opacity(phase > 0.45 ? 1 : phase / 0.45)
        }
    }
}

// MARK: - Gooey bar (animatable – re-evaluated every frame of every spring)

struct LiquidBar: View, Animatable {
    var sR: CGFloat
    var tL: CGFloat
    var iL: CGFloat
    var iR: CGFloat
    let m: LiquidMetrics

    var animatableData: AnimatablePair<AnimatablePair<CGFloat, CGFloat>, AnimatablePair<CGFloat, CGFloat>> {
        get { AnimatablePair(AnimatablePair(sR, tL), AnimatablePair(iL, iR)) }
        set {
            sR = newValue.first.first
            tL = newValue.first.second
            iL = newValue.second.first
            iR = newValue.second.second
        }
    }

    var body: some View {
        let W = m.W, H = m.H

        // --- main liquid bodies -------------------------------------------------
        let searchRight = lqMix(H, W - H - m.gap, sR)
        let tabsLeft = min(lqMix(H + m.gap, W - H, tL), W - H * 0.72)
        // How far the two edges are out of sync = how hard the liquid is being pulled.
        let pull = min(abs(sR - tL), 1)
        let transit = sin(.pi * lqC01((sR + tL) / 2))
        let thin = 3.2 * pull + 1.2 * transit         // volume-ish conservation
        let searchRect = CGRect(x: 0, y: thin * 0.5, width: max(searchRight, H * 0.8), height: H - thin)
        let tabsRect = CGRect(x: tabsLeft, y: thin * 0.5, width: W - tabsLeft, height: H - thin)
        // A bead of liquid riding between both bodies – thick mid-flight, gone at rest.
        let beadR = 11 * transit
        let beadX = (searchRight + tabsLeft) / 2
        let bead = CGRect(x: beadX - beadR, y: H / 2 - beadR, width: beadR * 2, height: beadR * 2)
        let bodies = [searchRect, tabsRect, bead]

        // --- selection indicator ------------------------------------------------
        let stretch = min(abs(iR - iL), 1.4)
        let indInset = m.inset + 3.6 * stretch
        let lo = min(iL, iR), hi = max(iL, iR)
        var indL = m.tabsOriginX + lo * m.tabWidth
        var indR = m.tabsOriginX + (hi + 1) * m.tabWidth
        indL = max(indL, tabsLeft + m.inset)
        indR = min(indR, W - m.inset)
        let indRect = CGRect(x: indL, y: indInset, width: max(indR - indL, 0), height: H - indInset * 2)
        let indOpacity = 1 - lqC01(tL * 1.7)
        let indCenter = (iL + iR) / 2

        let labelsOpacity = 1 - lqC01(tL * 2.1)
        let closeT = lqC01((tL - 0.45) / 0.55)

        return ZStack(alignment: .topLeading) {
            // Liquid surface
            LiquidGooSurface(rects: bodies, blur: 6.5,
                       top: Color(red: 0.165, green: 0.165, blue: 0.195),
                       bottom: Color(red: 0.105, green: 0.105, blue: 0.125),
                       rim: 0.16)
                .shadow(color: .black.opacity(0.55), radius: 16, y: 10)

            // Selected pill – its own little puddle
            LiquidGooSurface(rects: [indRect], blur: 3.5,
                       top: Color.white.opacity(0.17),
                       bottom: Color.white.opacity(0.10),
                       rim: 0.12)
                .opacity(indOpacity)

            // Tab labels, clipped by the tabs body so they get "swallowed"
            ZStack(alignment: .topLeading) {
                ForEach(0..<liquidTabs.count, id: \.self) { i in
                    let near = 1 - min(abs(CGFloat(i) - indCenter), 1)
                    HStack(spacing: 6) {
                        Image(systemName: liquidTabs[i].icon)
                            .font(.system(size: 13, weight: .semibold))
                        Text(liquidTabs[i].title)
                            .font(.system(size: 14.5, weight: .semibold, design: .rounded))
                    }
                    .foregroundStyle(.white.opacity(lqMix(0.40, 0.96, near)))
                    .scaleEffect(lqMix(0.97, 1.0, near))
                    .fixedSize()
                    .position(x: m.tabCenter(i).x + lqC01(tL) * 26, y: H / 2)
                }
            }
            .frame(width: W, height: H)
            .opacity(labelsOpacity)
            .blur(radius: lqC01(tL) * 5)
            .mask(alignment: .topLeading) {
                Path(roundedRect: tabsRect.insetBy(dx: 2, dy: 0), cornerRadius: H / 2)
                    .fill(.white)
                    .frame(width: W, height: H)
            }

            // Magnifier – stays put, breathes while the liquid moves
            Image(systemName: "magnifyingglass")
                .font(.system(size: 17, weight: .semibold))
                .foregroundStyle(.white.opacity(0.92))
                .scaleEffect(1 - 0.14 * transit)
                .position(x: H / 2 + lqC01(sR) * -1, y: H / 2)

            // Close – condenses out of the bead
            Image(systemName: "xmark")
                .font(.system(size: 15, weight: .bold))
                .foregroundStyle(.white.opacity(0.92))
                .rotationEffect(.degrees(Double(1 - tL) * -120))
                .scaleEffect(lqMix(0.4, 1, closeT))
                .opacity(closeT)
                .position(x: W - H / 2, y: H / 2)
        }
        .frame(width: W, height: H)
        .allowsHitTesting(false)
    }
}

// MARK: - Metaball rendering

/// Draws rounded blobs, blurs them and thresholds alpha → fused liquid silhouette.
struct LiquidGooCanvas: View {
    var rects: [CGRect]
    var blur: CGFloat
    var pad: CGFloat = 28

    var body: some View {
        Canvas(rendersAsynchronously: false) { ctx, _ in
            ctx.addFilter(.alphaThreshold(min: 0.5, color: .white))
            ctx.addFilter(.blur(radius: blur))
            ctx.drawLayer { layer in
                layer.translateBy(x: pad, y: pad)
                for r in rects where r.width > 1 && r.height > 1 {
                    let radius = min(r.width, r.height) / 2
                    layer.fill(Path(roundedRect: r, cornerRadius: radius, style: .circular),
                               with: .color(.white))
                }
            }
        }
        .padding(-pad)
    }
}

/// Liquid silhouette filled with a soft vertical gradient plus a 1pt top rim light.
struct LiquidGooSurface: View {
    var rects: [CGRect]
    var blur: CGFloat
    var top: Color
    var bottom: Color
    var rim: Double

    var body: some View {
        ZStack {
            LinearGradient(colors: [top, bottom], startPoint: .top, endPoint: .bottom)
                .mask { LiquidGooCanvas(rects: rects, blur: blur) }

            LinearGradient(colors: [.white.opacity(rim), .white.opacity(0)],
                           startPoint: .top, endPoint: .center)
                .mask {
                    ZStack {
                        LiquidGooCanvas(rects: rects, blur: blur)
                        LiquidGooCanvas(rects: rects, blur: blur)
                            .offset(y: 1.1)
                            .blendMode(.destinationOut)
                    }
                    .compositingGroup()
                }
        }
    }
}
