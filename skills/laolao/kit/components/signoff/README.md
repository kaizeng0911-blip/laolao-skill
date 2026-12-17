# 盖章打卡（signoff）

分类：按钮、卡片
效果：按下面的按钮：下一个章位“啪”地盖上；三个都盖满后按钮变成“重来”

来源：Lucian UX/UI Prompt #180（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#180。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：纸宽 320、圆角 4、右下错开 5 的硬阴影 #E2DCF7；章位直径 54、边框 2；按钮最小宽 150、高 38、圆角 10
- **颜色**：盖上的章 #6A57D6、底色 9% 紫；没盖的章位虚线 #D9D4E8；按钮 #9A82F5 → #7C63E6（原版章是 #B44335 印泥红）
- **盖章**：从 1.35 倍、斜 25°、透明度 0.2，0.45 秒 cubic-bezier(0.2, 0.8, 0.2, 1) 落到斜 12°、原大
- **顺序**：三个章位按顺序盖；盖满后再按回到只盖第一个

震动：iOS（SwiftUI） `.impact(weight: .medium)，盖满 .success`；安卓（Jetpack Compose） `HapticFeedbackConstants.VIRTUAL_KEY，盖满 CONFIRM`；微信小程序 `盖章时 wx.vibrateShort({ type: 'medium' })，盖满时 type: 'heavy'`

## 说明

移植自 Lucian UX/UI Prompt #180「审批签章」（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。盖章的帧、时长和斜 12° 落点照搬原版，内容从“起草 / 审核 / 批准”换成每日学习打卡的三项，章的颜色从印泥红换成网站的紫色。原版没有震动，这里盖章时“咚”一下，三个盖满时连震两下（自动演示时不震）。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/StampCheckIn.swift`：盖章打卡组件本身

复制到项目里，在页面里写 `StampCheckIn()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/StampCheckIn.kt`：盖章打卡组件本身

复制到项目里，在页面里写 `StampCheckIn()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/stamp-check-in/index.wxml`：结构
- `mini/components/stamp-check-in/index.wxss`：样式
- `mini/components/stamp-check-in/index.js`：交互和震动
- `mini/components/stamp-check-in/index.json`：声明这是一个自定义组件

把 `mini/components/stamp-check-in/` 整个文件夹复制到小程序项目的 `components/stamp-check-in/`。在要用的页面 .json 里注册 `"usingComponents": { "stamp-check-in": "/components/stamp-check-in/index" }`，再在 .wxml 里写 `<stamp-check-in />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
