# 支付方式选择（paypick）

分类：选择器、卡片
效果：点不同的支付方式，看紫色选中框弹着滑过去、圆圈里的小白点啵地弹出来

来源：Lucian UX/UI Prompt #443（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#443。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：卡片 276 × 54、圆角 15、间隔 8；左边标志 46 × 30、圆角 8；右边单选圆圈 22，里面白点 9
- **颜色**：页面 #F4F2EE、卡片白底、边线 17% 黑；选中框紫色 #6A57F2 描边 1.75 加 6 像素 12% 淡紫光圈；标志：银行卡浅灰、微信支付 #07C160、支付宝 #1677FF、Apple Pay 近黑（只用文字色块，不放品牌 logo）
- **动画**：选中框 0.55 秒 cubic-bezier(0.3, 1.45, 0.5, 1) 滑到新卡片；白点晚 0.08 秒用 0.55 秒 cubic-bezier(0.3, 1.9, 0.5, 1) 弹出，取消时 0.2 秒缩回；按下卡片缩到 0.97，松手 0.45 秒弹回
- **操作**：点卡片选中；键盘 ↑ ↓ 在选项间切换（原生单选框行为）

震动：iOS（SwiftUI） `.selection`；安卓（Jetpack Compose） `HapticFeedbackConstants.CLOCK_TICK`；微信小程序 `换选项时 wx.vibrateShort({ type: 'light' })`

## 说明

移植自 Lucian UX/UI Prompt #443「付款方式选择」（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。选中框滑动和白点弹出的曲线照搬原版。原版是韩国的支付方式，这里换成银行卡、微信支付、支付宝、Apple Pay，标志只用品牌色加文字，不放官方 logo，正式上线时请换成各平台提供的官方图标。原版没有震动，这里换选项时轻震一下。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/PaymentMethodPicker.swift`：支付方式选择组件本身

复制到项目里，在页面里写 `PaymentMethodPicker()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/PaymentMethodPicker.kt`：支付方式选择组件本身

复制到项目里，在页面里写 `PaymentMethodPicker()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/payment-method-picker/index.wxml`：结构
- `mini/components/payment-method-picker/index.wxss`：样式
- `mini/components/payment-method-picker/index.js`：交互和震动
- `mini/components/payment-method-picker/index.json`：声明这是一个自定义组件

把 `mini/components/payment-method-picker/` 整个文件夹复制到小程序项目的 `components/payment-method-picker/`。在要用的页面 .json 里注册 `"usingComponents": { "payment-method-picker": "/components/payment-method-picker/index" }`，再在 .wxml 里写 `<payment-method-picker />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
