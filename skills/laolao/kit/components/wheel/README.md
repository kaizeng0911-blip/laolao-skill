# 转盘抽奖（wheel）

分类：滑动、按钮
效果：用手拨一下转盘，或者点“转一下”：甩得越用力转得越久，停下时中奖那格会亮起来

来源：Lucian UX/UI Prompt #331（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#331。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：外框 340 × 340、圆角 30；转盘直径 240，八格半径 112，外圈金边 8；指针 26 × 36，绕离顶 8 的点摆动
- **颜色**：底 #7C63E6 → #3F2C8F 径向渐变（比原版浅一点）；八格 #FF6B6B、#495057、#FCC419、#51CF66、#868E96、#4DABF7、#F783AC、#9775FA；按钮 #FCC419 带 #E67700 底边
- **物理**：每秒速度乘 0.42，低于每秒 260° 后再每秒减 60°，低于 6° 停下；点按钮起转每秒 900–1400°；拨动松手时按最后 120 毫秒的角速度 × 1.3 起转，最多每秒 1800°
- **指针**：每过一格分界被往回打 8 + 速度 / 40 度（最多 28°），然后快速衰减回 0；停下时中奖格变亮、其他格变暗，结果从下面 6 弹上来（0.4 秒）

震动：iOS（SwiftUI） `.selection / .success`；安卓（Jetpack Compose） `HapticFeedbackConstants.CLOCK_TICK / CONFIRM`；微信小程序 `每过一格 wx.vibrateShort({ type: 'light' })，中奖 wx.vibrateLong()`

## 说明

移植自 Lucian UX/UI Prompt #331「转盘抽奖」（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。摩擦物理、指针打摆、甩动起转的算法都照搬原版；奖品换成主题、贴纸、书签、词书、徽章（网站不收费，奖品里没有会员和折扣），背景紫色调浅了一点。原版没有震动，这里指针每拨过一格轻震一下（像棘轮），停下时中奖连震三下、没中轻震一下（自动演示时不震）。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/PrizeWheel.swift`：转盘抽奖组件本身

复制到项目里，在页面里写 `PrizeWheel()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/PrizeWheel.kt`：转盘抽奖组件本身

复制到项目里，在页面里写 `PrizeWheel()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/prize-wheel/index.wxml`：结构
- `mini/components/prize-wheel/index.wxss`：样式
- `mini/components/prize-wheel/index.js`：交互和震动
- `mini/components/prize-wheel/index.json`：声明这是一个自定义组件

把 `mini/components/prize-wheel/` 整个文件夹复制到小程序项目的 `components/prize-wheel/`。在要用的页面 .json 里注册 `"usingComponents": { "prize-wheel": "/components/prize-wheel/index" }`，再在 .wxml 里写 `<prize-wheel />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
