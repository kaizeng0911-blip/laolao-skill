import SwiftUI

// 需要 iOS 17 及以上
// Lucian UX/UI Prompt #443 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#443
// 支付方式选择：银行卡、微信支付、支付宝、Apple Pay 四张单选卡片。
// 选中时只有一个选中框，像弹簧一样滑到那张卡上，圆圈里的小白点「啵」地弹出来
struct PaymentMethodPicker: View {
    struct Method: Identifiable { let id: String; let name: String; let badge: String; let color: Color; let ink: Color }
    var methods: [Method] = [
        Method(id: "card", name: "银行卡", badge: "", color: Color(red: 0.96, green: 0.953, blue: 0.937), ink: Color(red: 0.34, green: 0.325, blue: 0.373)),
        Method(id: "wechat", name: "微信支付", badge: "微信", color: Color(red: 0.027, green: 0.757, blue: 0.376), ink: .white),
        Method(id: "alipay", name: "支付宝", badge: "支付宝", color: Color(red: 0.086, green: 0.467, blue: 1), ink: .white),
        Method(id: "applepay", name: "Apple Pay", badge: "Pay", color: Color(white: 0.067), ink: .white),
    ]
    @Binding var selection: String
    @Namespace private var ring

    var body: some View {
        VStack(spacing: 8) {
            ForEach(methods) { m in
                let on = selection == m.id
                Button {
                    withAnimation(.timingCurve(0.3, 1.45, 0.5, 1, duration: 0.55)) { selection = m.id }
                } label: {
                    HStack(spacing: 12) {
                        ZStack {
                            RoundedRectangle(cornerRadius: 8).fill(m.color)
                            if m.badge.isEmpty { Image(systemName: "creditcard").font(.system(size: 15, weight: .medium)) }
                            else { Text(m.badge).font(.system(size: m.badge.count > 2 ? 10.5 : 11.5, weight: .heavy)) }
                        }
                        .foregroundStyle(m.ink)
                        .frame(width: 46, height: 30)
                        Text(m.name).font(.system(size: 14.5, weight: .semibold)).foregroundStyle(PayInk)
                            .frame(maxWidth: .infinity, alignment: .leading)
                        PayRadio(on: on)
                    }
                    .padding(.leading, 12).padding(.trailing, 14)
                    .frame(height: 54)
                    .background(.white, in: RoundedRectangle(cornerRadius: 15, style: .continuous))
                    .overlay(RoundedRectangle(cornerRadius: 15, style: .continuous).strokeBorder(PayInk.opacity(0.17), lineWidth: 1))
                    .overlay {
                        // 选中框只有一个，用 matchedGeometryEffect 从上一张卡滑过来
                        if on {
                            RoundedRectangle(cornerRadius: 15, style: .continuous)
                                .strokeBorder(PayAccent, lineWidth: 1.75)
                                .background(RoundedRectangle(cornerRadius: 19, style: .continuous).stroke(PayAccent.opacity(0.12), lineWidth: 8).padding(-4))
                                .matchedGeometryEffect(id: "ring", in: ring)
                        }
                    }
                    .shadow(color: Color(red: 0.16, green: 0.12, blue: 0.31).opacity(0.12), radius: 8, y: 5)
                    .zIndex(on ? 1 : 0)
                }
                .buttonStyle(PayPress())
                .accessibilityAddTraits(on ? [.isSelected] : [])
            }
        }
        .frame(width: 276)
        .sensoryFeedback(.selection, trigger: selection)   // 原版没有震动，这里换选项时轻震一下
    }
}

private let PayInk = Color(red: 0.086, green: 0.082, blue: 0.106)
private let PayAccent = Color(red: 0.416, green: 0.341, blue: 0.949)

// 单选圆圈：选中时变紫，小白点带弹性弹出来
private struct PayRadio: View {
    let on: Bool
    var body: some View {
        ZStack {
            Circle().fill(on ? PayAccent : .clear)
            Circle().strokeBorder(on ? PayAccent : PayInk.opacity(0.17), lineWidth: 1.75)
            Circle().fill(.white).frame(width: 9, height: 9)
                .scaleEffect(on ? 1 : 0)
                .animation(on ? .timingCurve(0.3, 1.9, 0.5, 1, duration: 0.55).delay(0.08) : .timingCurve(0.2, 0.8, 0.2, 1, duration: 0.2), value: on)
        }
        .frame(width: 22, height: 22)
        .animation(.easeOut(duration: 0.2), value: on)
    }
}

// 按下时卡片缩到 0.97，松手弹回
private struct PayPress: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(configuration.isPressed ? 0.97 : 1)
            .animation(configuration.isPressed ? .timingCurve(0.2, 0.8, 0.2, 1, duration: 0.1) : .timingCurve(0.34, 1.7, 0.5, 1, duration: 0.45), value: configuration.isPressed)
    }
}
