# 银行卡滑切 + 数字键盘（peel）

分类：卡片、滑动、弹窗
效果：左右滑切换银行卡，点卡片弹出数字键盘输卡号，往下拉或点上下空白处收起

## 设计参数

- **尺寸**：卡片宽 = 屏宽 × 0.70、高 = 宽 × 1.15，圆角 = 宽 × 0.088，卡片间距 = 卡宽 + 屏宽 × 0.055，停在屏宽 52.5%、屏高 47% 处；背后的抽屉小标签 = 卡片的 55% × 70%，停稳时从左边探出 屏宽 × 0.092
- **颜色**：卡片：橙 #EE8238、青绿 #60DCC8、灰蓝 #5D7F84、灰紫 #A78599，旁边的卡片褪成 26% 的浅色；抽屉 / 键盘深海军蓝 #070333，输入进度线用橙色；背景白
- **动画**：翻页弹簧 ω 13.5、ζ 0.66；抽屉探出 ω 17、ζ 0.42（缩回 ω 26、ζ 0.9）；键盘展开 ω 11.5、ζ 0.74（收起 ω 13.5、ζ 0.64）；滑得快时卡片绕 y 轴倾斜（最多 12°，透视距离 = 卡片长边 / 0.55）并被挤扁 3.5%；按数字时有一圈扩散的光
- **手势**：左右拖：每移动一个卡片间距翻一页，两头拉过头有橡皮筋，松手按速度预估、一次最多翻一页；点卡片左右的空白也能翻页；键盘打开后往下拉 12 点以上开始收起，拉过 28% 或快速下拉就收起；停手 3.2 秒回到自动演示（5.5 秒一轮）

震动：iOS（SwiftUI） `UISelectionFeedbackGenerator / UIImpactFeedbackGenerator(.light / .medium)`；安卓（Jetpack Compose） `HapticFeedbackConstants.KEYBOARD_TAP / CLOCK_TICK / VIRTUAL_KEY`；微信小程序 `点数字、切卡时 wx.vibrateShort({ type: 'light' })，打开 / 收起键盘时 wx.vibrateShort({ type: 'medium' })`

## 说明

例子换成钱包 App 的「我的银行卡」：余额换成人民币，键盘用来输卡号。iOS 照搬参考实现（SwiftUI + TimelineView 逐帧算弹簧），网页、安卓、小程序按同样的弹簧逐帧画。原版没有震动，这里点数字轻点一下，切到另一张卡轻震，打开 / 收起键盘中等力度。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/CardPeelSwitch.swift`：银行卡滑切 + 数字键盘组件本身

复制到项目里，在页面里写 `CardPeelSwitch()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/CardPeelSwitch.kt`：银行卡滑切 + 数字键盘组件本身

复制到项目里，在页面里写 `CardPeelSwitch()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/card-peel-switch/index.wxml`：结构
- `mini/components/card-peel-switch/index.wxss`：样式
- `mini/components/card-peel-switch/index.js`：交互和震动
- `mini/components/card-peel-switch/index.json`：声明这是一个自定义组件

把 `mini/components/card-peel-switch/` 整个文件夹复制到小程序项目的 `components/card-peel-switch/`。在要用的页面 .json 里注册 `"usingComponents": { "card-peel-switch": "/components/card-peel-switch/index" }`，再在 .wxml 里写 `<card-peel-switch />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
