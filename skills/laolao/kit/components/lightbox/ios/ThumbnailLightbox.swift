import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #061 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#061
// 缩略图放大查看。正式用时把 LBPhoto 换成你的图片（Image 或 AsyncImage），title / subtitle 换成真实说明
struct LBPhoto: Identifiable {
    let id: Int
    let title: String
    let subtitle: String
    let colors: [Color]
    let sunLeft: Bool
}

struct ThumbnailLightbox: View {
    var photos: [LBPhoto] = LBPhoto.samples
    @Namespace private var ns
    @State private var cur: Int? = nil
    @State private var ready = false
    @State private var zoom: CGFloat = 1
    @State private var pan: CGSize = .zero
    @State private var drag: CGSize = .zero
    @State private var mode = ""
    @State private var tick = 0

    private let morph = Animation.timingCurve(0.2, 0.8, 0.2, 1, duration: 0.52)

    var body: some View {
        ZStack {
            VStack(alignment: .leading, spacing: 0) {
                HStack(alignment: .firstTextBaseline) {
                    Text("济州岛 4 日游").font(.system(size: 19, weight: .heavy))
                    Spacer()
                    Text("\(photos.count) 张照片").font(.system(size: 12.5, weight: .bold)).foregroundStyle(Color(red: 0.557, green: 0.541, blue: 0.592))
                }
                .padding(.horizontal, 20).padding(.top, 20).padding(.bottom, 12)
                // 两列：第 1 张占两行，第 4、5 张各占两行（92 一行，间距 8）
                HStack(alignment: .top, spacing: 8) {
                    VStack(spacing: 8) { thumb(0, h: 192); thumb(2, h: 92); }
                    VStack(spacing: 8) { thumb(1, h: 92); thumb(3, h: 192) }
                }
                .padding(.horizontal, 14)
                Spacer(minLength: 0)
            }

            if let i = cur {
                Color(red: 0.027, green: 0.027, blue: 0.047)
                    .opacity(max(0.2, 1 - max(0, drag.height) / 300))
                    .transition(.opacity)
                    .onTapGesture { close() }
                viewer(i)
            }
        }
        .frame(width: 340, height: 480)
        .background(.white)
        .clipShape(RoundedRectangle(cornerRadius: 30))
        .sensoryFeedback(.impact(weight: .light), trigger: tick)   // 原版没有震动，这里放大和换照片时轻震一下
    }

    private func thumb(_ i: Int, h: CGFloat) -> some View {
        Button { open(i) } label: {
            ZStack {
                if cur != i {
                    LBArt(photo: photos[i])
                        .matchedGeometryEffect(id: i, in: ns)
                        .clipShape(RoundedRectangle(cornerRadius: 18))
                }
            }
            .frame(maxWidth: .infinity).frame(height: h)
            .background(Color(red: 0.961, green: 0.953, blue: 0.937), in: RoundedRectangle(cornerRadius: 18))
        }
        .buttonStyle(LBPressStyle())
        .accessibilityLabel("打开" + photos[i].title)
    }

    private func viewer(_ i: Int) -> some View {
        let p = photos[i]
        return ZStack {
            LBArt(photo: p)
                .scaleEffect(zoom, anchor: .center)
                .offset(x: mode == "side" ? drag.width * 0.5 : pan.width, y: pan.height)
                .matchedGeometryEffect(id: i, in: ns)
                .clipShape(RoundedRectangle(cornerRadius: 30))
            ZStack {
                if zoom > 1 { Text("放大 2 倍").font(.system(size: 12, weight: .heavy)).foregroundStyle(.white).padding(.horizontal, 10).frame(height: 28).background(.black.opacity(0.4), in: Capsule()).frame(maxHeight: .infinity, alignment: .top).padding(.top, 16) }
                Button { close() } label: {
                    Image(systemName: "xmark").font(.system(size: 16, weight: .bold)).foregroundStyle(.white).frame(width: 42, height: 42).background(.black.opacity(0.4), in: Circle())
                }
                .accessibilityLabel("关闭")
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topTrailing).padding(14)
                HStack(alignment: .bottom) {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(p.subtitle).font(.system(size: 12.5, weight: .semibold)).opacity(0.85)
                        Text(p.title).font(.system(size: 19, weight: .heavy))
                    }
                    Spacer()
                    Text("\(i + 1) / \(photos.count)").font(.system(size: 12.5, weight: .heavy).monospacedDigit()).padding(.horizontal, 9).padding(.vertical, 5).background(.black.opacity(0.35), in: Capsule())
                }
                .foregroundStyle(.white).shadow(color: .black.opacity(0.4), radius: 6)
                .frame(maxHeight: .infinity, alignment: .bottom).padding(18)
            }
            .opacity(ready ? 1 : 0)
            .animation(.easeOut(duration: 0.3), value: ready)
        }
        .offset(y: mode == "down" ? max(0, drag.height) : 0)
        .scaleEffect(mode == "down" ? 1 - max(0, drag.height) / 1600 : 1)
        .onTapGesture(count: 2) { withAnimation(.timingCurve(0.2, 0.8, 0.2, 1, duration: 0.45)) { zoom = zoom > 1 ? 1 : 2; pan = .zero } }
        .gesture(DragGesture(minimumDistance: 6)
            .onChanged { g in
                if mode.isEmpty { mode = zoom > 1 ? "pan" : abs(g.translation.height) > abs(g.translation.width) ? "down" : "side" }
                if mode == "pan" { pan = g.translation } else { drag = g.translation }
            }
            .onEnded { g in
                let m = mode
                if m == "down" && g.translation.height > 110 { mode = ""; drag = .zero; close(); return }
                if m == "side" && abs(g.translation.width) > 70 { go(g.translation.width < 0 ? 1 : -1) }
                withAnimation(.timingCurve(0.34, 1.4, 0.64, 1, duration: 0.4)) { drag = .zero; if m != "pan" { mode = "" } }
                if m == "pan" { mode = "" }
            })
        .accessibilityAction(named: "下一张") { go(1) }
        .accessibilityAction(named: "上一张") { go(-1) }
        .accessibilityAction(.escape) { close() }
    }

    private func open(_ i: Int) {
        tick += 1
        zoom = 1; pan = .zero
        withAnimation(morph) { cur = i }
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.52) { ready = true }
    }
    private func close() {
        ready = false
        withAnimation(morph) { zoom = 1; pan = .zero; cur = nil }
    }
    private func go(_ d: Int) {
        guard let c = cur else { return }
        tick += 1
        zoom = 1; pan = .zero
        var t = Transaction(); t.disablesAnimations = true
        withTransaction(t) { cur = (c + d + photos.count) % photos.count }
    }
}

private struct LBPressStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label.scaleEffect(configuration.isPressed ? 0.97 : 1).animation(.timingCurve(0.34, 1.45, 0.64, 1, duration: 0.35), value: configuration.isPressed)
    }
}

// 例子图：三色渐变天空 + 太阳 + 两层山（正式用时换成真实照片）
struct LBArt: View {
    let photo: LBPhoto
    var body: some View {
        GeometryReader { g in
            let w = g.size.width, h = g.size.height
            ZStack {
                LinearGradient(stops: [.init(color: photo.colors[0], location: 0), .init(color: photo.colors[1], location: 0.6), .init(color: photo.colors[2], location: 1)], startPoint: .top, endPoint: .bottom)
                Circle().fill(.white.opacity(0.55)).frame(width: min(w, h) * 0.3).position(x: w * (photo.sunLeft ? 0.27 : 0.7), y: h * 0.375)
                LBHill(y0: 0.675, k: 0).fill(photo.colors[2].opacity(0.55))
                LBHill(y0: 0.775, k: 1).fill(photo.colors[2].opacity(0.85))
            }
        }
    }
}

private struct LBHill: Shape {
    let y0: CGFloat, k: Int
    func path(in r: CGRect) -> Path {
        var p = Path(); let w = r.width, h = r.height
        p.move(to: CGPoint(x: 0, y: h * y0))
        if k == 0 { p.addCurve(to: CGPoint(x: w * 0.63, y: h * 0.575), control1: CGPoint(x: w * 0.23, y: h * 0.55), control2: CGPoint(x: w * 0.43, y: h * 0.625)) }
        else { p.addCurve(to: CGPoint(x: w * 0.73, y: h * 0.75), control1: CGPoint(x: w * 0.27, y: h * 0.7), control2: CGPoint(x: w * 0.5, y: h * 0.8)) }
        p.addQuadCurve(to: CGPoint(x: w, y: h * (k == 0 ? 0.6 : 0.75)), control: CGPoint(x: w * 0.9, y: h * (k == 0 ? 0.525 : 0.725)))
        p.addLine(to: CGPoint(x: w, y: h)); p.addLine(to: CGPoint(x: 0, y: h)); p.closeSubpath()
        return p
    }
}

extension LBPhoto {
    static let samples: [LBPhoto] = [
        LBPhoto(id: 0, title: "城山日出峰", subtitle: "第 1 天 · 早上", colors: [Color(red: 1, green: 0.71, blue: 0.278), Color(red: 1, green: 0.42, blue: 0.545), Color(red: 0.231, green: 0.184, blue: 0.62)], sunLeft: false),
        LBPhoto(id: 1, title: "挟才海滩", subtitle: "第 2 天 · 下午", colors: [Color(red: 0.49, green: 0.89, blue: 0.941), Color(red: 0.133, green: 0.765, blue: 0.651), Color(red: 0.055, green: 0.369, blue: 0.388)], sunLeft: true),
        LBPhoto(id: 2, title: "山茶花小路", subtitle: "第 2 天 · 傍晚", colors: [Color(red: 1, green: 0.608, blue: 0.659), Color(red: 0.898, green: 0.282, blue: 0.302), Color(red: 0.357, green: 0.082, blue: 0.188)], sunLeft: false),
        LBPhoto(id: 3, title: "汉拿山山脊", subtitle: "第 3 天 · 清晨", colors: [Color(red: 0.718, green: 0.643, blue: 1), Color(red: 0.357, green: 0.549, blue: 1), Color(red: 0.102, green: 0.106, blue: 0.29)], sunLeft: false)
    ]
}

// 用法：ThumbnailLightbox()   或   ThumbnailLightbox(photos: 你的照片)
