import SwiftUI

// 需要 iOS 17 及以上
import MetalKit

/// 炫彩卡面：会员卡换卡面。四套卡面颜色由 Metal 着色器实时画出来（五团色斑缓慢流动），
/// 换卡面时从左往右「洗」过去，卡号尾号和余额先滚完、颜色后到；拖动卡片会倾斜，轻点卡片换下一套
struct GlassCardPalette: View {
    @State private var model: GlassModel
    @State private var picks = 0

    init(autoplay: Bool = true) {
        _model = State(initialValue: GlassModel(autoplay: autoplay))
    }

    var body: some View {
        GeometryReader { geo in
            TimelineView(.animation) { _ in
                let now = CACurrentMediaTime()
                let _ = model.step(now)
                scene(size: geo.size, now: now)
            }
        }
        .background(Color.white)
        .sensoryFeedback(.selection, trigger: picks)
    }

    private func scene(size: CGSize, now: Double) -> some View {
        let ph = model.phase(now)
        let p = glassSmoother(ph.raw)
        let tl = model.totalTilt(now)
        let a = glassSkins[ph.from], b = glassSkins[ph.to]

        // 参考实现是 min(屏宽 − 44, 420)、高 = 宽 × 0.62；这里再按容器高度收一收，卡片 + 色块整体居中
        let cardW = max(120, min(size.width - 44, 420, (size.height - 96) / 0.62))
        let cardH = cardW * 0.62
        let cy = max(8, (size.height - (cardH + 74)) / 2) + cardH / 2

        // 数字先滚完，颜色后到
        let np = 1 - pow(1 - min(1, ph.raw * 1.7), 3)
        let bal = a.balance + (b.balance - a.balance) * np
        let l4 = Int((a.last4 + (b.last4 - a.last4) * np).rounded())
        let tierSwap = abs(p - 0.5) * 2          // 1 → 0 → 1
        let tier = p < 0.5 ? a.tier : b.tier

        let spacing: CGFloat = 62
        let sx: (Int) -> CGFloat = { CGFloat($0) * spacing - spacing * 1.5 }
        // 选中圈在前三分之一就落到位
        let rp = 1 - pow(1 - min(1, ph.raw * 2.6), 3)
        let press = sin(min(1, ph.raw * 3.2) * .pi)

        return ZStack {
            card(w: cardW, h: cardH, bal: bal, l4: l4, tier: tier, tierSwap: tierSwap)
                .rotation3DEffect(.degrees(tl.x * 14), axis: (0, 1, 0), perspective: 0.5)
                .rotation3DEffect(.degrees(-tl.y * 14), axis: (1, 0, 0), perspective: 0.5)
                .position(x: size.width / 2, y: cy)
                .gesture(
                    DragGesture(minimumDistance: 0)
                        .onChanged { v in
                            model.target = SIMD2(max(-0.9, min(0.9, Double(v.translation.width) / 150)),
                                                 max(-0.9, min(0.9, Double(v.translation.height) / 150)))
                        }
                        .onEnded { v in
                            model.target = .zero
                            if abs(v.translation.width) + abs(v.translation.height) < 8, model.next(now: CACurrentMediaTime()) { picks += 1 }
                        }
                )

            // 色块一排
            ZStack {
                ForEach(0..<4, id: \.self) { i in
                    GlassSwatch(idx: i)
                        .scaleEffect(i == ph.to ? 1 - 0.07 * press : 1)
                        .contentShape(Rectangle())
                        .onTapGesture { if model.select(i, now: CACurrentMediaTime()) { picks += 1 } }
                        .offset(x: sx(i))
                }
                Circle()
                    .strokeBorder(Color(red: 0.13, green: 0.15, blue: 0.18), lineWidth: 1.5)
                    .frame(width: glassSwD + 8, height: glassSwD + 8)
                    .offset(x: sx(ph.from) + (sx(ph.to) - sx(ph.from)) * CGFloat(rp))
                    .allowsHitTesting(false)
            }
            .frame(width: spacing * 4, height: glassSwD + 12)
            .scaleEffect(min(1, (size.width - 16) / (spacing * 4)))
            .position(x: size.width / 2, y: cy + cardH / 2 + 46)
        }
    }

    private func card(w: CGFloat, h: CGFloat, bal: Double, l4: Int, tier: String, tierSwap: Double) -> some View {
        let shape = RoundedRectangle(cornerRadius: w * 0.062, style: .continuous)
        return ZStack(alignment: .topLeading) {
            GlassFieldView(model: model)

            VStack(alignment: .leading, spacing: 0) {
                HStack(spacing: w * 0.022) {
                    Text("✱✱✱✱  ✱✱✱✱  ✱✱✱✱")
                        .font(.system(size: w * 0.028, weight: .heavy))
                        .baselineOffset(1)
                    Text(String(format: "%04d", l4))
                        .font(.system(size: w * 0.043, weight: .semibold))
                        .monospacedDigit()
                        .tracking(1.2)
                }
                .padding(.top, h * 0.115)

                Text("余额")
                    .font(.system(size: w * 0.033, weight: .medium))
                    .opacity(0.92)
                    .padding(.top, h * 0.135)

                Text(glassMoney(bal))
                    .font(.system(size: w * 0.074, weight: .bold))
                    .monospacedDigit()
                    .tracking(0.6)
                    .padding(.top, h * 0.005)

                Spacer(minLength: 0)

                Text(tier)
                    .font(.system(size: w * 0.030, weight: .heavy))
                    .tracking(1.0)
                    .opacity(0.2 + 0.8 * tierSwap)
                    .padding(.bottom, h * 0.095)
            }
            .foregroundStyle(Color.white)
            .shadow(color: .black.opacity(0.14), radius: 2, y: 1)
            .padding(.leading, w * 0.062)
            .allowsHitTesting(false)
        }
        .frame(width: w, height: h)
        .clipShape(shape)
        .overlay(shape.strokeBorder(Color.white.opacity(0.28), lineWidth: 0.8))
        .contentShape(shape)
        .shadow(color: .black.opacity(0.07), radius: 9, y: 5)
    }
}

// MARK: - 四套卡面（颜色照搬参考实现）

struct GlassSkin {
    let c: [SIMD3<Float>]      // 四个色斑：左上、中间、右上、左下
    let seed: Float
    let last4: Double
    let balance: Double
    let tier: String
}

private func glassHex(_ v: UInt32) -> SIMD3<Float> {
    SIMD3(Float((v >> 16) & 255) / 255, Float((v >> 8) & 255) / 255, Float(v & 255) / 255)
}

let glassSkins: [GlassSkin] = [
    GlassSkin(c: [glassHex(0x1E8C88), glassHex(0xC6D062), glassHex(0xE2A47C), glassHex(0x2A7F6E)], seed: 0.0, last4: 4808, balance: 1046.20, tier: "金卡"),
    GlassSkin(c: [glassHex(0x8DF2D3), glassHex(0xE6F3EC), glassHex(0xB7A6CC), glassHex(0xD24C9C)], seed: 1.9, last4: 8308, balance: 2196.29, tier: "珍珠卡"),
    GlassSkin(c: [glassHex(0x8FB8FA), glassHex(0x8A66F2), glassHex(0x58F6E8), glassHex(0xF54FB2)], seed: 3.7, last4: 4289, balance: 9454.00, tier: "银卡"),
    GlassSkin(c: [glassHex(0xF6CDD6), glassHex(0xDD4A72), glassHex(0xF9B894), glassHex(0xD9C2F0)], seed: 5.3, last4: 6120, balance: 5730.85, tier: "玫瑰卡"),
]

private extension Color {
    init(_ v: SIMD3<Float>, _ a: Double = 1) {
        self.init(.sRGB, red: Double(v.x), green: Double(v.y), blue: Double(v.z), opacity: a)
    }
}

func glassSmoother(_ x: Double) -> Double {
    let t = min(1, max(0, x))
    return t * t * t * (t * (t * 6 - 15) + 10)
}

/// ¥1,046.20 这种写法
private func glassMoney(_ v: Double) -> String {
    let s = String(format: "%.2f", v)
    let parts = s.split(separator: ".")
    var int = String(parts[0]), out = ""
    while int.count > 3 { out = "," + int.suffix(3) + out; int = String(int.dropLast(3)) }
    return "¥" + int + out + "." + parts[1]
}

// MARK: - 时钟 + 倾斜弹簧

final class GlassModel {
    static let seg = 1.375          // 4 套 × 1.375 秒 = 一轮 5.5 秒
    static let lead = 0.38          // 每套先停 0.38 秒
    static let trans = 0.92         // 再用 0.92 秒洗成下一套
    static let loop = seg * 4

    let autoplay: Bool
    let t0 = CACurrentMediaTime()
    private var base: Double
    private var cur = 0
    private var manual: (from: Int, to: Int, start: Double, until: Double)?

    // 倾斜，归一到 −1…1：刚度 150、阻尼 13
    var tilt = SIMD2<Double>(0, 0)
    var vel = SIMD2<Double>(0, 0)
    var target = SIMD2<Double>(0, 0)
    private var lastStep: Double

    init(autoplay: Bool) {
        self.autoplay = autoplay
        base = t0
        lastStep = t0
    }

    struct Phase { var from: Int; var to: Int; var raw: Double }

    func phase(_ now: Double) -> Phase {
        if let m = manual {
            if now < m.until {
                return Phase(from: m.from, to: m.to, raw: min(1, (now - m.start) / GlassModel.trans))
            }
            base = m.until - Double(m.to) * GlassModel.seg
            cur = m.to
            manual = nil
        }
        if !autoplay { return Phase(from: cur, to: cur, raw: 1) }
        let tau = max(0, now - base)
        let k = Int(floor(tau / GlassModel.seg))
        let local = tau - Double(k) * GlassModel.seg
        return Phase(from: k % 4, to: (k + 1) % 4, raw: min(1, max(0, (local - GlassModel.lead) / GlassModel.trans)))
    }

    /// 换到第 idx 套，3 秒内不自动换；卡片顺势晃一下
    @discardableResult
    func select(_ idx: Int, now: Double) -> Bool {
        let p = phase(now)
        let shown = p.raw > 0.5 ? p.to : p.from
        guard idx != shown else { return false }
        manual = (shown, idx, now, now + 3.0)
        vel.x += 2.4
        vel.y -= 1.0
        return true
    }

    func next(now: Double) -> Bool {
        let p = phase(now)
        return select(((p.raw > 0.5 ? p.to : p.from) + 1) % 4, now: now)
    }

    func step(_ now: Double) {
        var dt = now - lastStep
        lastStep = now
        if dt <= 0 { return }
        dt = min(dt, 1.0 / 20.0)
        let n = max(1, Int(ceil(dt / (1.0 / 240.0))))
        let h = dt / Double(n)
        for _ in 0..<n {
            let acc = (target - tilt) * 150.0 - vel * 13.0
            vel += acc * h
            tilt += vel * h
        }
    }

    /// 总倾斜 = 轻微循环摆动 + 换色时的倾身 + 弹簧
    func totalTilt(_ now: Double) -> SIMD2<Double> {
        let th = (now - t0) / GlassModel.loop * 2 * .pi
        let kick = sin(glassSmoother(phase(now).raw) * .pi)
        return SIMD2(0.05 * sin(th) + 0.10 * kick + tilt.x,
                     0.03 * cos(th) - 0.04 * kick + tilt.y)
    }
}

// MARK: - Metal 着色器

private let glassShaderSource = """
#include <metal_stdlib>
using namespace metal;

struct U {
    float4 a[4];
    float4 b[4];
    float4 p;   // theta, progress, aspect, time
    float4 q;   // tilt.x, tilt.y, seedA, seedB
};

struct VOut {
    float4 pos [[position]];
    float2 uv;
};

vertex VOut vmain(uint vid [[vertex_id]]) {
    VOut o;
    float2 p = float2(float((vid << 1) & 2), float(vid & 2));
    o.pos = float4(p * 2.0 - 1.0, 0.0, 1.0);
    o.uv = float2(p.x, 1.0 - p.y);
    return o;
}

static float hash21(float2 p) {
    p = fract(p * float2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

static float blob(float2 d, float k) {
    float2 n = normalize(float2(1.0, -0.42));
    float al = dot(d, n);
    float pr = dot(d, float2(-n.y, n.x));
    return exp(-k * (al * al * 0.42 + pr * pr * 1.75));
}

// 五团斜着拉长的色斑，位置随 theta 缓慢绕圈，再把坐标扭一扭
static float3 field(float2 uv, float th, float sd, float2 tilt,
                    float3 c0, float3 c1, float3 c2, float3 c3) {
    float2 w = uv + 0.075 * float2(sin(uv.y * 3.1 + th + sd), cos(uv.x * 2.7 - th + sd * 1.7));
    w += 0.035 * float2(sin(uv.x * 5.3 - 2.0 * th + sd * 0.6), cos(uv.y * 4.7 + 2.0 * th));
    w += tilt * float2(-0.16, 0.12);
    float2 p0 = float2(0.10, 0.16) + 0.17 * float2(cos(th + sd), sin(th + sd));
    float2 p1 = float2(0.60, 0.56) + 0.21 * float2(cos(-th + 1.7 + sd), sin(2.0 * th + 0.6));
    float2 p2 = float2(0.96, 0.12) + 0.16 * float2(sin(th + 3.1), cos(th + 0.9 + sd));
    float2 p3 = float2(0.20, 0.98) + 0.19 * float2(cos(2.0 * th + 2.2), sin(-th + 4.0 + sd));
    float2 p4 = float2(1.02, 0.95) + 0.14 * float2(cos(th + 5.0 + sd), sin(th + 1.1));
    float w0 = blob(w - p0, 5.0);
    float w1 = blob(w - p1, 5.5) * 1.15;
    float w2 = blob(w - p2, 6.0);
    float w3 = blob(w - p3, 5.0);
    float w4 = blob(w - p4, 6.0) * 0.8;
    float3 c = c0 * w0 + c1 * w1 + c2 * w2 + c3 * w3 + mix(c0, c3, 0.35) * w4;
    return c / (w0 + w1 + w2 + w3 + w4 + 1e-4);
}

fragment float4 fmain(VOut in [[stage_in]], constant U &u [[buffer(0)]]) {
    float2 uv = in.uv;
    float th = u.p.x;
    float pr = u.p.y;
    float2 tilt = u.q.xy;

    float3 ca = field(uv, th, u.q.z, tilt, u.a[0].rgb, u.a[1].rgb, u.a[2].rgb, u.a[3].rgb);
    float3 cb = field(uv, th, u.q.w, tilt, u.b[0].rgb, u.b[1].rgb, u.b[2].rgb, u.b[3].rgb);

    // 斜着推过去的一道「洗色」波
    float s = uv.x * 0.74 + (1.0 - uv.y) * 0.26;
    s += 0.07 * sin(uv.y * 4.2 + th * 2.0 + 1.3) + 0.04 * sin(uv.x * 7.0 - th);
    s = clamp(s, -0.1, 1.1) / 1.2 + 0.083;
    float e = pr * 1.62;
    float m = 1.0 - smoothstep(e - 0.62, e, s);
    float3 col = mix(ca, cb, m);

    // 波峰上一层磨砂白
    float f = 4.0 * m * (1.0 - m);
    float3 frost = mix(float3(1.0), 0.5 * (ca + cb), 0.18);
    col = mix(col, frost, f * 0.42);

    // 一道跟着倾斜走的玻璃反光，上沿再亮一点
    float band = uv.x * 0.80 + uv.y * 0.36 - 0.52 - tilt.x * 1.6 + tilt.y * 0.5;
    col += exp(-band * band * 7.0) * 0.045;
    col += 0.035 * (1.0 - smoothstep(0.0, 0.6, uv.y));

    // 磨砂颗粒
    float2 px = in.pos.xy;
    float g = hash21(px) + hash21(px * 0.5 + 17.0) - 1.0;
    col += g * 0.014;

    return float4(clamp(col, 0.0, 1.0), 1.0);
}
"""

final class GlassRenderer: NSObject, MTKViewDelegate {
    let model: GlassModel
    var pipeline: MTLRenderPipelineState?
    var queue: MTLCommandQueue?

    init(model: GlassModel, device: MTLDevice, format: MTLPixelFormat) {
        self.model = model
        super.init()
        do {
            let lib = try device.makeLibrary(source: glassShaderSource, options: nil)
            let d = MTLRenderPipelineDescriptor()
            d.vertexFunction = lib.makeFunction(name: "vmain")
            d.fragmentFunction = lib.makeFunction(name: "fmain")
            d.colorAttachments[0].pixelFormat = format
            pipeline = try device.makeRenderPipelineState(descriptor: d)
            queue = device.makeCommandQueue()
        } catch {
            print("炫彩卡面着色器编译失败: \(error)")
        }
    }

    func mtkView(_ view: MTKView, drawableSizeWillChange size: CGSize) {}

    func draw(in view: MTKView) {
        guard let pipeline, let queue,
              let pass = view.currentRenderPassDescriptor,
              let drawable = view.currentDrawable,
              let cmd = queue.makeCommandBuffer(),
              let enc = cmd.makeRenderCommandEncoder(descriptor: pass) else { return }
        let now = CACurrentMediaTime()
        let ph = model.phase(now)
        let tl = model.totalTilt(now)
        let a = glassSkins[ph.from], b = glassSkins[ph.to]
        let t = now - model.t0
        let theta = Float((t / GlassModel.loop).truncatingRemainder(dividingBy: 1) * 2 * .pi)
        let sz = view.drawableSize
        var u = [SIMD4<Float>](repeating: .zero, count: 10)
        for i in 0..<4 {
            u[i] = SIMD4(a.c[i], 1)
            u[4 + i] = SIMD4(b.c[i], 1)
        }
        u[8] = SIMD4(theta, Float(glassSmoother(ph.raw)), Float(sz.width / max(1, sz.height)), Float(t))
        u[9] = SIMD4(Float(tl.x), Float(tl.y), a.seed, b.seed)
        enc.setRenderPipelineState(pipeline)
        u.withUnsafeBytes { raw in
            enc.setFragmentBytes(raw.baseAddress!, length: raw.count, index: 0)
        }
        enc.drawPrimitives(type: .triangle, vertexStart: 0, vertexCount: 3)
        enc.endEncoding()
        cmd.present(drawable)
        cmd.commit()
    }
}

struct GlassFieldView: UIViewRepresentable {
    let model: GlassModel

    func makeCoordinator() -> GlassRenderer? {
        guard let dev = MTLCreateSystemDefaultDevice() else { return nil }
        return GlassRenderer(model: model, device: dev, format: .bgra8Unorm)
    }

    func makeUIView(context: Context) -> MTKView {
        let v = MTKView(frame: .zero, device: MTLCreateSystemDefaultDevice())
        v.colorPixelFormat = .bgra8Unorm
        v.preferredFramesPerSecond = 60
        v.isPaused = false
        v.enableSetNeedsDisplay = false
        v.framebufferOnly = true
        v.isUserInteractionEnabled = false
        v.clearColor = MTLClearColor(red: 0.55, green: 0.8, blue: 0.75, alpha: 1)
        v.delegate = context.coordinator
        return v
    }

    func updateUIView(_ uiView: MTKView, context: Context) {}
}

// MARK: - 色块（严格 1:1 的圆）

private let glassSwD: CGFloat = 44

private struct GlassSwatch: View {
    let idx: Int

    var body: some View {
        let c = glassSkins[idx].c
        ZStack {
            switch idx {
            case 0:
                LinearGradient(colors: [Color(glassHex(0x3F8F7E)), Color(glassHex(0x7FAE6E)), Color(glassHex(0x4F9A78))],
                               startPoint: .topLeading, endPoint: .bottomTrailing)
            case 1:
                LinearGradient(colors: [Color(c[0]), Color(c[1]), Color(c[3])],
                               startPoint: .init(x: 0.0, y: 0.3), endPoint: .init(x: 1.0, y: 0.7))
            case 2:
                LinearGradient(colors: [Color(c[2]), Color(c[0]), Color(c[1]), Color(c[3])],
                               startPoint: .init(x: 0.0, y: 0.2), endPoint: .init(x: 1.0, y: 0.8))
            default:
                Color(c[0])
                RadialGradient(colors: [Color(c[1]), Color(c[1], 0.6), Color(c[0], 0.0)],
                               center: .center, startRadius: 0, endRadius: 22)
            }
            LinearGradient(colors: [.white.opacity(0.28), .clear], startPoint: .top, endPoint: .center)
        }
        .frame(width: glassSwD, height: glassSwD)
        .clipShape(Circle())
    }
}
