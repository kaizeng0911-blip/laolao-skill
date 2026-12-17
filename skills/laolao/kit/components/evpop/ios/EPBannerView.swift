import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #311 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#311
// 活动弹窗：三张横幅自动轮播、也能拖；点「今天不再显示」弹窗缩进右下角的礼物按钮，旁边冒出「明天见～」，点礼物按钮能再看一次。
// 正式用时把 hiddenDay 存进 @AppStorage，今天已经关过就不再弹
struct EventPopup<Content: View>: View {
    var banners: [EventBanner] = [
        .init(tag: "年终大促", title: "全场低至 3 折", sub: "12 月 12 日 – 12 月 18 日", colors: [Color(red: 0.976, green: 0.451, blue: 0.086), Color(red: 0.882, green: 0.114, blue: 0.282)]),
        .init(tag: "新人首单", title: "85 折券 + 包邮", sub: "注册就能领", colors: [Color(red: 0.388, green: 0.4, blue: 0.945), Color(red: 0.659, green: 0.333, blue: 0.969)]),
        .init(tag: "App 专享", title: "每天上午 10 点秒杀", sub: "打开提醒，别错过", colors: [Color(red: 0.055, green: 0.647, blue: 0.914), Color(red: 0.078, green: 0.722, blue: 0.651)])
    ]
    @ViewBuilder var page: Content
    @AppStorage("eventPopupHiddenDay") private var hiddenDay = ""
    @State private var cur = 0
    @State private var drag: CGFloat = 0
    @State private var off = false
    @State private var appeared = false
    @State private var bye = false
    @State private var bump = 0

    private var today: String { Date.now.formatted(.iso8601.year().month().day()) }

    var body: some View {
        GeometryReader { geo in
            ZStack {
                page
                Color(red: 0.04, green: 0.04, blue: 0.08).opacity(off ? 0 : 0.45).ignoresSafeArea()
                    .animation(.easeOut(duration: 0.35), value: off)
                modal(width: geo.size.width - 52)
                    .scaleEffect(off ? 0.08 : appeared ? 1 : 0.9)
                    .offset(x: off ? geo.size.width / 2 - 42 : 0, y: off ? geo.size.height / 2 - 42 - 66 : appeared ? 0 : 40)
                    .opacity(off ? 0 : appeared ? 1 : 0)
                    .frame(maxHeight: .infinity, alignment: .top).padding(.top, 66)
                    .allowsHitTesting(!off)
                gift.frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottomTrailing).padding(16)
            }
        }
        .onAppear {
            off = hiddenDay == today
            withAnimation(.timingCurve(0.3, 1.4, 0.5, 1, duration: 0.55).delay(0.3)) { appeared = true }
        }
        .task(id: off ? -1 : cur) {   // 每 2.8 秒自己换一张
            guard !off else { return }
            try? await Task.sleep(for: .seconds(2.8))
            withAnimation(.timingCurve(0.3, 1, 0.3, 1, duration: 0.5)) { cur = (cur + 1) % banners.count }
        }
        .sensoryFeedback(.impact(weight: .light), trigger: off)   // 原版没有震动，这里收起 / 再打开时轻震一下
    }

    private func modal(width: CGFloat) -> some View {
        VStack(spacing: 0) {
            ZStack(alignment: .bottom) {
                HStack(spacing: 0) {
                    ForEach(banners.indices, id: \.self) { i in EPBannerView(b: banners[i]).frame(width: width) }
                }
                .frame(width: width, alignment: .leading)
                .offset(x: -CGFloat(cur) * width + drag)
                .gesture(DragGesture().onChanged { drag = $0.translation.width }.onEnded { g in
                    withAnimation(.timingCurve(0.3, 1, 0.3, 1, duration: 0.5)) {
                        if g.translation.width < -40 { cur = (cur + 1) % banners.count } else if g.translation.width > 40 { cur = (cur - 1 + banners.count) % banners.count }
                        drag = 0
                    }
                })
                HStack(spacing: 5) {
                    ForEach(banners.indices, id: \.self) { i in Capsule().fill(.white.opacity(i == cur ? 1 : 0.5)).frame(width: i == cur ? 18 : 6, height: 6) }
                }
                .padding(.bottom, 16).animation(.easeOut(duration: 0.3), value: cur)
                Text("\(cur + 1) / \(banners.count)").font(.system(size: 10, weight: .heavy).monospacedDigit()).foregroundStyle(.white)
                    .padding(.horizontal, 8).padding(.vertical, 3).background(.black.opacity(0.3), in: Capsule())
                    .frame(maxWidth: .infinity, alignment: .trailing).padding(12)
            }
            .frame(width: width, height: 300).clipped()
            HStack(spacing: 0) {
                Button("今天不再显示") { hide(today: true) }.foregroundStyle(EPInk2)
                Divider()
                Button("关闭") { hide(today: false) }.foregroundStyle(EPInk)
            }
            .font(.system(size: 12, weight: .heavy)).buttonStyle(EPFootStyle())
            .frame(height: 46)
            .overlay(alignment: .top) { Divider() }
        }
        .frame(width: width)
        .background(.white)
        .clipShape(RoundedRectangle(cornerRadius: 22, style: .continuous))
        .shadow(color: .black.opacity(0.5), radius: 30, y: 30)
        .accessibilityAddTraits(.isModal)
    }

    private var gift: some View {
        ZStack(alignment: .trailing) {
            Text("明天见～").font(.system(size: 11, weight: .heavy)).foregroundStyle(.white)
                .padding(.horizontal, 11).padding(.vertical, 7).background(EPInk, in: RoundedRectangle(cornerRadius: 10))
                .opacity(bye ? 1 : 0).offset(x: bye ? -60 : -52)
                .animation(.timingCurve(0.2, 0.8, 0.2, 1, duration: 0.4), value: bye)
            Button {
                withAnimation(.timingCurve(0.6, 0, 0.3, 1, duration: 0.55)) { off = false }
                bye = false
            } label: {
                Image(systemName: "gift").font(.system(size: 22, weight: .semibold)).foregroundStyle(.white)
                    .frame(width: 52, height: 52)
                    .background(LinearGradient(colors: [Color(red: 0.957, green: 0.247, blue: 0.369), Color(red: 0.976, green: 0.451, blue: 0.086)], startPoint: .topLeading, endPoint: .bottomTrailing), in: Circle())
                    .shadow(color: Color(red: 0.957, green: 0.247, blue: 0.369).opacity(0.6), radius: 12, y: 12)
            }
            .buttonStyle(.plain)
            .keyframeAnimator(initialValue: CGFloat(1), trigger: bump) { v, s in v.scaleEffect(s) } keyframes: { _ in
                KeyframeTrack { CubicKeyframe(1.2, duration: 0.2); SpringKeyframe(1, duration: 0.3, spring: .bouncy) }
            }
            .scaleEffect(off ? 1 : 0.01)
            .animation(.timingCurve(0.3, 1.7, 0.5, 1, duration: 0.45).delay(off ? 0.45 : 0), value: off)
            .accessibilityLabel("再看一次活动")
        }
    }

    private func hide(today isToday: Bool) {
        withAnimation(.timingCurve(0.6, 0, 0.3, 1, duration: 0.55)) { off = true }
        if isToday { hiddenDay = today }
        Task {
            try? await Task.sleep(for: .milliseconds(520))
            bump += 1
            guard isToday else { return }
            bye = true
            try? await Task.sleep(for: .milliseconds(2200))
            bye = false
        }
    }
}

private let EPInk = Color(red: 0.086, green: 0.082, blue: 0.106)
private let EPInk2 = Color(red: 0.341, green: 0.325, blue: 0.373)

// 一张活动横幅的内容
struct EventBanner { let tag: String; let title: String; let sub: String; let colors: [Color] }

private struct EPBannerView: View {
    let b: EventBanner
    var body: some View {
        let x = b
        ZStack(alignment: .topLeading) {
            LinearGradient(colors: x.colors, startPoint: UnitPoint(x: 0.2, y: 0), endPoint: UnitPoint(x: 0.8, y: 1))
            RoundedRectangle(cornerRadius: 40).fill(.white.opacity(0.18)).frame(width: 150, height: 150).rotationEffect(.degrees(18))
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottomTrailing).offset(x: 30, y: -40)
            VStack(alignment: .leading, spacing: 0) {
                Text(x.tag).font(.system(size: 11, weight: .heavy)).tracking(0.4).opacity(0.85)
                Text(x.title).font(.system(size: 27, weight: .black)).padding(.top, 6)
                Spacer()
                Text(x.sub).font(.system(size: 11, weight: .bold)).opacity(0.9)
            }
            .foregroundStyle(.white).padding(.horizontal, 22).padding(.vertical, 26)
        }
    }
}

private struct EPFootStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label.frame(maxWidth: .infinity, maxHeight: .infinity).contentShape(Rectangle())
            .background(configuration.isPressed ? Color.black.opacity(0.04) : .clear)
    }
}
