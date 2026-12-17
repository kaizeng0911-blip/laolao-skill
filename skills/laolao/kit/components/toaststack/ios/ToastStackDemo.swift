import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #435 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#435
// 堆叠提示条：点「保存」从下面弹出提示条，对勾一笔画出、细进度条慢慢缩短；多点几次叠成一摞（最多 3 张）。
// 手指按住这摞提示条就展开成一列、倒计时暂停；往旁边一甩或点 × 关掉；点「撤销」原地变成「已撤销」
struct ToastStackDemo: View {
    @State private var toasts: [StackToast] = []
    @State private var open = false
    @State private var saves = 0
    private let page = Color(red: 0.957, green: 0.949, blue: 0.933)    // #F4F2EE

    var body: some View {
        ZStack(alignment: .bottom) {
            page.ignoresSafeArea()
            VStack {
                Button("保存") { add() }
                    .font(.system(size: 14, weight: .semibold)).foregroundStyle(StackToast.ink)
                    .padding(.horizontal, 22).frame(height: 40)
                    .background(.white, in: Capsule())
                    .overlay(Capsule().stroke(StackToast.ink.opacity(0.17), lineWidth: 1))
                    .buttonStyle(.plain)
                    .padding(.top, 46)
                Spacer()
            }
            ToastStack(toasts: $toasts, open: $open)
                .frame(width: 296)
                .padding(.bottom, 20)
        }
        .sensoryFeedback(.impact(weight: .light), trigger: saves)
    }

    private func add() {
        saves += 1
        withAnimation(.timingCurve(0.3, 1.42, 0.52, 1, duration: 0.62)) {
            toasts.append(StackToast())
            if toasts.count > 3 { toasts.removeFirst() }
        }
    }
}

struct StackToast: Identifiable, Equatable {
    let id = UUID()
    var undone = false
    var life: Double = 4.5          // 剩下的秒数
    static let ink = Color(red: 0.086, green: 0.082, blue: 0.106)    // #16151B
    static let mint = Color(red: 0.067, green: 0.612, blue: 0.447)   // #119C72
}

struct ToastStack: View {
    @Binding var toasts: [StackToast]
    @Binding var open: Bool
    private let h: CGFloat = 56, gap: CGFloat = 8

    var body: some View {
        ZStack(alignment: .bottom) {
            ForEach(Array(toasts.enumerated()), id: \.element.id) { k, t in
                let i = toasts.count - 1 - k           // 0 = 最新的那张
                ToastRow(toast: t, paused: open, isBack: !open && i > 0,
                         onUndo: { undo(t.id) }, onClose: { remove(t.id) })
                    .scaleEffect(open ? 1 : 1 - CGFloat(i) * 0.055, anchor: .bottom)
                    .offset(y: open ? -CGFloat(i) * (h + gap) : -CGFloat(i) * 11)
                    .zIndex(Double(20 - i))
                    .transition(.asymmetric(insertion: .offset(y: 84).combined(with: .scale(scale: 0.9)).combined(with: .opacity),
                                            removal: .offset(y: 14).combined(with: .opacity)))
            }
        }
        .frame(height: open && toasts.count > 1 ? CGFloat(toasts.count) * h + CGFloat(toasts.count - 1) * gap : h + 20, alignment: .bottom)
        .animation(.timingCurve(0.3, 1.42, 0.52, 1, duration: 0.62), value: open)
        .animation(.timingCurve(0.3, 1.42, 0.52, 1, duration: 0.62), value: toasts.map(\.id))
        // 手机上没有悬停：按住展开、松手收起；iPad 上鼠标悬停也会展开
        .onLongPressGesture(minimumDuration: 0.25, maximumDistance: 20) {} onPressingChanged: { open = $0 }
        .onHover { open = $0 }
    }

    private func undo(_ id: UUID) {
        guard let i = toasts.firstIndex(where: { $0.id == id }), !toasts[i].undone else { return }
        toasts[i].undone = true; toasts[i].life = 2
    }
    private func remove(_ id: UUID) {
        withAnimation(.timingCurve(0.4, 0, 0.6, 1, duration: 0.26)) { toasts.removeAll { $0.id == id } }
    }
}

private struct ToastRow: View {
    let toast: StackToast
    let paused: Bool
    let isBack: Bool
    let onUndo: () -> Void
    let onClose: () -> Void

    @State private var left: Double = 4.5
    @State private var drawn = false
    @State private var dx: CGFloat = 0
    @State private var flyOut: CGFloat = 0

    var body: some View {
        HStack(spacing: 11) {
            ZStack {
                Circle().fill(StackToast.mint)
                    .overlay(ToastCheck().trim(from: 0, to: drawn ? 1 : 0).stroke(.white, style: StrokeStyle(lineWidth: 2.4, lineCap: .round, lineJoin: .round)).padding(5))
                    .opacity(toast.undone ? 0 : 1).scaleEffect(toast.undone ? 0.4 : 1).rotationEffect(.degrees(toast.undone ? 90 : 0))
                Circle().fill(Color(red: 0.918, green: 0.906, blue: 0.882))
                    .overlay(Image(systemName: "arrow.uturn.backward").font(.system(size: 10, weight: .bold)).foregroundStyle(Color(white: 0.34)))
                    .opacity(toast.undone ? 1 : 0).scaleEffect(toast.undone ? 1 : 0.4).rotationEffect(.degrees(toast.undone ? 0 : -90))
            }
            .frame(width: 22, height: 22)
            .animation(.timingCurve(0.34, 1.6, 0.5, 1, duration: 0.45), value: toast.undone)

            ZStack(alignment: .leading) {
                Text("修改已保存").opacity(toast.undone ? 0 : 1).offset(y: toast.undone ? -7 : 0).blur(radius: toast.undone ? 3 : 0)
                Text("已撤销").opacity(toast.undone ? 1 : 0).offset(y: toast.undone ? 0 : 7).blur(radius: toast.undone ? 0 : 3)
            }
            .font(.system(size: 13.5, weight: .semibold)).foregroundStyle(StackToast.ink)
            .frame(maxWidth: .infinity, alignment: .leading)
            .animation(.timingCurve(0.2, 0.8, 0.2, 1, duration: 0.35), value: toast.undone)

            Button("撤销", action: onUndo)
                .font(.system(size: 12.5, weight: .semibold)).foregroundStyle(StackToast.ink)
                .padding(.horizontal, 10).frame(height: 28)
                .background(Color(red: 0.961, green: 0.953, blue: 0.937), in: RoundedRectangle(cornerRadius: 8))
                .opacity(toast.undone ? 0 : 1).scaleEffect(toast.undone ? 0.9 : 1).allowsHitTesting(!toast.undone)
            Button(action: onClose) { Image(systemName: "xmark").font(.system(size: 11, weight: .bold)).frame(width: 26, height: 26) }
                .foregroundStyle(Color(red: 0.557, green: 0.541, blue: 0.592))
                .accessibilityLabel("关闭提示")
        }
        .buttonStyle(.plain)
        .opacity(isBack ? 0 : 1)
        .padding(.leading, 14).padding(.trailing, 8)
        .frame(height: 56)
        .background(.white, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(alignment: .bottom) {
            // 底下的细进度条：倒计时走完就自动关掉
            GeometryReader { g in
                Capsule().fill(toast.undone ? Color(red: 0.557, green: 0.541, blue: 0.592) : StackToast.mint).opacity(0.75)
                    .frame(width: g.size.width * max(0, left / (toast.undone ? 2 : 4.5)), height: 2)
            }
            .frame(height: 2).padding(.horizontal, 16)
            .opacity(isBack ? 0 : 1)
        }
        .shadow(color: Color(red: 0.16, green: 0.12, blue: 0.31).opacity(0.18), radius: 14, y: 10)
        .offset(x: dx + flyOut)
        .rotationEffect(.degrees(Double(flyOut) / 380 * 6))
        .opacity(1 - min(0.65, abs(dx) / 320))
        .gesture(
            DragGesture(minimumDistance: 8)
                .onChanged { dx = $0.translation.width }
                .onEnded { v in
                    let speed = v.velocity.width / 1000            // 像素/毫秒
                    if abs(dx) > 80 || abs(speed) > 0.6 {
                        let dir: CGFloat = (abs(speed) > 0.6 ? speed : dx) > 0 ? 1 : -1
                        withAnimation(.timingCurve(0.2, 0.7, 0.3, 1, duration: 0.24)) { flyOut = dir * 380 }
                        DispatchQueue.main.asyncAfter(deadline: .now() + 0.24, execute: onClose)
                    } else {
                        withAnimation(.timingCurve(0.3, 1.42, 0.52, 1, duration: 0.62)) { dx = 0 }
                    }
                }
        )
        .onAppear {
            withAnimation(.timingCurve(0.2, 0.8, 0.2, 1, duration: 0.4).delay(0.22)) { drawn = true }
        }
        .onChange(of: toast.undone) { _, u in if u { left = 2 } }
        .task(id: paused) {
            // 每 0.05 秒扣一点时间；展开时暂停
            guard !paused else { return }
            while left > 0 && !Task.isCancelled {
                try? await Task.sleep(for: .milliseconds(50))
                left -= 0.05
            }
            if left <= 0 && !Task.isCancelled { onClose() }
        }
    }
}

private struct ToastCheck: Shape {
    func path(in r: CGRect) -> Path {
        var p = Path()
        p.move(to: CGPoint(x: r.minX + r.width * 0.25, y: r.minY + r.height * 0.52))
        p.addLine(to: CGPoint(x: r.minX + r.width * 0.42, y: r.minY + r.height * 0.69))
        p.addLine(to: CGPoint(x: r.minX + r.width * 0.75, y: r.minY + r.height * 0.31))
        return p
    }
}
