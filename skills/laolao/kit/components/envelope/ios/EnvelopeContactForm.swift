import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #428 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#428
// 信封留言表单：发送后整张表单折成信封，封盖合上、盖一枚爱心火漆，信封飞走，原地出现「已发送」。
// 空着就发，表单左右晃一下。正式用时把 send 换成你的接口
struct EnvelopeContactForm: View {
    enum Stage: Int { case form, busy, fold, fly, sent }
    @State private var name = ""
    @State private var email = ""
    @State private var message = ""
    @State private var stage: Stage = .form
    @State private var bad: Set<Int> = []
    @State private var shake = 0
    var send: (String, String, String) async -> Void = { _, _, _ in }

    var body: some View {
        ZStack {
            card
                .modifier(EnvShake(trigger: shake))
                .opacity(stage == .fly || stage == .sent ? 0 : 1)
                .scaleEffect(stage == .fly || stage == .sent ? 0.55 : 1)
                .rotationEffect(.degrees(stage == .fly || stage == .sent ? -18 : 0))
                .offset(x: stage == .fly || stage == .sent ? 150 : 0, y: stage == .fly || stage == .sent ? -190 : 0)
                .animation(.timingCurve(0.45, -0.15, 0.7, 0.5, duration: 0.8), value: stage == .fly)
            if stage == .sent { EnvSent { reset() }.transition(.opacity.combined(with: .offset(y: 8))) }
        }
        .sensoryFeedback(.error, trigger: shake)                                // 原版没有震动，这里出错时震一下
        .sensoryFeedback(.impact(weight: .light), trigger: stage == .fold)      // 火漆盖上时轻震一下
    }

    private var folded: Bool { stage.rawValue >= Stage.fold.rawValue }

    private var card: some View {
        ZStack {
            VStack(spacing: 10) {
                HStack(spacing: 8) {
                    EnvField(label: "名字", text: $name, prompt: "怎么称呼你", bad: bad.contains(0))
                    EnvField(label: "邮箱", text: $email, prompt: "you@example.com", bad: bad.contains(1)).keyboardType(.emailAddress).textInputAutocapitalization(.never)
                }
                EnvField(label: "留言", text: $message, prompt: "想问什么都可以", bad: bad.contains(2), tall: true)
                Button { submit() } label: {
                    ZStack {
                        Text("发送").opacity(stage == .busy ? 0 : 1)
                        if stage == .busy { ProgressView().tint(.white) }
                    }
                    .font(.system(size: 13, weight: .bold)).foregroundStyle(.white)
                    .frame(maxWidth: .infinity).frame(height: 40)
                    .background(LinearGradient(colors: [Color(red: 0.659, green: 0.592, blue: 1), Color(red: 0.498, green: 0.698, blue: 1), Color(red: 0.373, green: 0.827, blue: 0.729)], startPoint: .leading, endPoint: .trailing), in: RoundedRectangle(cornerRadius: 11))
                }
                .buttonStyle(.plain)
                if !bad.isEmpty {
                    Text("有空着的格子，或者邮箱格式不对").font(.system(size: 11, weight: .semibold)).foregroundStyle(EnvDanger)
                }
            }
            .padding(16)
            .opacity(folded ? 0 : 1)
            .animation(.easeOut(duration: 0.2), value: folded)
            EnvEnvelope(closed: folded).opacity(folded ? 1 : 0).animation(.easeOut(duration: 0.25).delay(0.25), value: folded)
        }
        .frame(width: folded ? 132 : 284, height: folded ? 90 : nil)
        .background(folded ? Color(red: 1, green: 0.957, blue: 0.886) : .white, in: RoundedRectangle(cornerRadius: folded ? 8 : 20, style: .continuous))
        .clipShape(RoundedRectangle(cornerRadius: folded ? 8 : 20, style: .continuous))
        .shadow(color: .black.opacity(0.12), radius: 16, y: 12)
        .animation(.timingCurve(0.3, 1.25, 0.45, 1, duration: 0.55), value: folded)
    }

    private func submit() {
        guard stage == .form else { return }
        var b: Set<Int> = []
        if name.trimmingCharacters(in: .whitespaces).isEmpty { b.insert(0) }
        if email.range(of: #"^[^\s@]+@[^\s@]+\.[^\s@]{2,}$"#, options: .regularExpression) == nil { b.insert(1) }
        if message.trimmingCharacters(in: .whitespaces).count < 2 { b.insert(2) }
        bad = b
        guard b.isEmpty else { shake += 1; return }
        stage = .busy
        Task {
            await send(name, email, message)
            try? await Task.sleep(for: .milliseconds(450)); stage = .fold
            try? await Task.sleep(for: .milliseconds(1450)); stage = .fly
            try? await Task.sleep(for: .milliseconds(650)); withAnimation(.timingCurve(0.3, 1.4, 0.5, 1, duration: 0.6)) { stage = .sent }
        }
    }
    private func reset() {
        name = ""; email = ""; message = ""; bad = []
        var t = Transaction(); t.disablesAnimations = true
        withTransaction(t) { stage = .form }
    }
}

private let EnvInk = Color(red: 0.086, green: 0.082, blue: 0.106)
private let EnvDanger = Color(red: 0.85, green: 0.227, blue: 0.333)
private let EnvMint = Color(red: 0.067, green: 0.612, blue: 0.447)

private struct EnvField: View {
    let label: String
    @Binding var text: String
    let prompt: String
    let bad: Bool
    var tall = false
    @FocusState private var focused: Bool
    var body: some View {
        VStack(alignment: .leading, spacing: 5) {
            Text(label).font(.system(size: 11, weight: .bold)).foregroundStyle(Color(red: 0.34, green: 0.325, blue: 0.373))
            Group {
                if tall { TextField(prompt, text: $text, axis: .vertical).lineLimit(3, reservesSpace: true) }
                else { TextField(prompt, text: $text) }
            }
            .font(.system(size: 12.5)).focused($focused)
            .padding(.horizontal, 11).padding(.vertical, tall ? 9 : 0)
            .frame(height: tall ? 66 : 36, alignment: tall ? .topLeading : .leading)
            .background(focused ? .white : Color(red: 0.96, green: 0.953, blue: 0.937), in: RoundedRectangle(cornerRadius: 10))
            .overlay(RoundedRectangle(cornerRadius: 10).strokeBorder(bad ? EnvDanger : focused ? Color(red: 0.416, green: 0.341, blue: 0.949) : EnvInk.opacity(0.17), lineWidth: 1))
            .animation(.easeOut(duration: 0.2), value: focused)
        }
    }
}

// 信封：两侧和下面三块纸，封盖从翻开 178° 合上，火漆带弹性盖上去
private struct EnvEnvelope: View {
    let closed: Bool
    var body: some View {
        GeometryReader { g in
            let w = g.size.width, h = g.size.height
            ZStack(alignment: .top) {
                Path { p in p.move(to: .zero); p.addLine(to: CGPoint(x: w * 0.455, y: h * 0.533)); p.addLine(to: CGPoint(x: 0, y: h)) }.fill(Color(red: 0.969, green: 0.902, blue: 0.784))
                Path { p in p.move(to: CGPoint(x: w, y: 0)); p.addLine(to: CGPoint(x: w * 0.545, y: h * 0.533)); p.addLine(to: CGPoint(x: w, y: h)) }.fill(Color(red: 0.969, green: 0.902, blue: 0.784))
                Path { p in p.move(to: CGPoint(x: 0, y: h)); p.addLine(to: CGPoint(x: w / 2, y: h * 0.467)); p.addLine(to: CGPoint(x: w, y: h)) }.fill(Color(red: 0.984, green: 0.929, blue: 0.835))
                Path { p in p.move(to: .zero); p.addLine(to: CGPoint(x: w / 2, y: h * 0.6)); p.addLine(to: CGPoint(x: w, y: 0)) }
                    .fill(Color(red: 0.945, green: 0.851, blue: 0.682))
                    .rotation3DEffect(.degrees(closed ? 0 : 178), axis: (1, 0, 0), anchor: .top, perspective: 0.6)
                    .animation(.timingCurve(0.3, 1.3, 0.5, 1, duration: 0.55).delay(0.55), value: closed)
                Image(systemName: "heart.circle.fill").font(.system(size: 20)).foregroundStyle(.white, Color(red: 0.9, green: 0.282, blue: 0.302))
                    .scaleEffect(closed ? 1 : 0.01).rotationEffect(.degrees(closed ? 0 : -30))
                    .position(x: w / 2, y: h / 2 + 4)
                    .animation(.timingCurve(0.3, 2, 0.5, 1, duration: 0.45).delay(1), value: closed)
            }
        }
        .allowsHitTesting(false)
    }
}

private struct EnvSent: View {
    let again: () -> Void
    @State private var drawn = false
    var body: some View {
        VStack(spacing: 6) {
            ZStack {
                Circle().fill(EnvMint.opacity(0.14))
                Circle().trim(from: 0, to: drawn ? 1 : 0).stroke(EnvMint, lineWidth: 2.2).rotationEffect(.degrees(-90))
                    .animation(.timingCurve(0.2, 0.8, 0.2, 1, duration: 0.6).delay(0.1), value: drawn)
                Image(systemName: "checkmark").font(.system(size: 20, weight: .bold)).foregroundStyle(EnvMint)
                    .opacity(drawn ? 1 : 0).scaleEffect(drawn ? 1 : 0.6)
                    .animation(.timingCurve(0.2, 0.8, 0.2, 1, duration: 0.35).delay(0.55), value: drawn)
            }
            .frame(width: 52, height: 52).padding(.bottom, 6)
            Text("已发送").font(.system(size: 18, weight: .heavy))
            Text("一般 1 个工作日内回复你").font(.system(size: 12)).foregroundStyle(Color(red: 0.557, green: 0.541, blue: 0.592))
            Button("再写一封", action: again)
                .font(.system(size: 12, weight: .bold)).foregroundStyle(EnvInk)
                .padding(.horizontal, 14).frame(height: 32)
                .background(.white, in: RoundedRectangle(cornerRadius: 9))
                .overlay(RoundedRectangle(cornerRadius: 9).strokeBorder(EnvInk.opacity(0.17)))
                .padding(.top, 12)
        }
        .onAppear { drawn = true }
    }
}

// 出错时左右晃：-5 → 5 → -5 → 5 → 0，共 0.42 秒
private struct EnvShake: ViewModifier {
    let trigger: Int
    func body(content: Content) -> some View {
        content.keyframeAnimator(initialValue: CGFloat(0), trigger: trigger) { v, x in v.offset(x: x) } keyframes: { _ in
            KeyframeTrack {
                LinearKeyframe(-5, duration: 0.063); LinearKeyframe(5, duration: 0.084)
                LinearKeyframe(-5, duration: 0.084); LinearKeyframe(5, duration: 0.084); LinearKeyframe(0, duration: 0.105)
            }
        }
    }
}
