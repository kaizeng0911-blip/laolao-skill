# 滚动叠卡（stickystack）

分类：卡片、滑动
效果：在卡片里往下滚：每张卡停在顶上，下一张盖上来时下面那张缩小变暗，最后叠成台阶

来源：Lucian UX/UI Prompt #223（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#223。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：外框 300 × 500、圆角 30；卡片高 330、圆角 24、间距 24；第 n 张粘在离顶 14 + 12n 的位置
- **颜色**：四张卡渐变：#9A82F5 → #6C8BFA（比原版浅一点）、#F76707 → #F59F00、#0CA678 → #15AABF、#E64980 → #BE4BDB；底 #F5F3EF
- **动画**：没有定时动画，全跟着滚动：后面每张卡离它粘住的位置还有 330 以内时开始算“盖住了多少”（0 到 1，几张叠加），下面那张按这个值缩小 6%（从顶边往下缩）、蒙上 18% 的黑
- **做法**：网页用 position: sticky + 滚动时用 requestAnimationFrame 算缩放；原生里用滚动偏移量自己算每张卡的位置

震动：iOS（SwiftUI） `.impact(weight: .light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.CLOCK_TICK`；微信小程序 `每盖上一张卡 wx.vibrateShort({ type: 'light' })`

## 说明

移植自 Lucian UX/UI Prompt #223「滚动叠卡」（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。粘住的位置、缩放和变暗的比例照搬原版；卡片内容换成姥姥都能学的学习方法，第一张的紫色调浅了一点，底部按钮换成渐变。原版没有震动，这里每盖上一张卡轻震一下（只在手动滚动时）。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/StickyCardStack.swift`：滚动叠卡组件本身

复制到项目里，在页面里写 `StickyCardStack()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/StickyCardStack.kt`：滚动叠卡组件本身

复制到项目里，在页面里写 `StickyCardStack()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/sticky-card-stack/index.wxml`：结构
- `mini/components/sticky-card-stack/index.wxss`：样式
- `mini/components/sticky-card-stack/index.js`：交互和震动
- `mini/components/sticky-card-stack/index.json`：声明这是一个自定义组件

把 `mini/components/sticky-card-stack/` 整个文件夹复制到小程序项目的 `components/sticky-card-stack/`。在要用的页面 .json 里注册 `"usingComponents": { "sticky-card-stack": "/components/sticky-card-stack/index" }`，再在 .wxml 里写 `<sticky-card-stack />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
