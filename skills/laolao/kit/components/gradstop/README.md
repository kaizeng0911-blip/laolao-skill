# 渐变色标（gradstop）

分类：滑动、卡片
效果：左右拖中间的圆点：三色渐变交汇的位置跟着移动，下面显示百分比；键盘 ←/→ 也能调

来源：Lucian UX/UI Prompt #115（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#115。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：整体宽 300；预览卡高 150、圆角 18；轨道高 30、全圆角；中间色标直径 26、白边 3；两头小色块 14、圆角 4
- **颜色**：#7FB2FF → #A897FF（中间可拖）→ #5FD3BA（原版 #536F9D → #AD899E → #D5AD82）
- **范围**：中间色标 5%–95%；键盘 ←/→ 每次 5%，Home / End 到两头，Esc 回到 50%
- **动效**：拖的时候色标放大到 1.15 倍（0.2 秒回弹）；键盘调和自动演示时渐变和色标一起 0.3 秒过渡

震动：iOS（SwiftUI） `.selection`；安卓（Jetpack Compose） `HapticFeedbackConstants.CLOCK_TICK`；微信小程序 `经过 50% 和两头时 wx.vibrateShort({ type: 'light' })`

## 说明

移植自 Lucian UX/UI Prompt #115「渐变色标」（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。色标范围、键盘步长和 Esc 复位照搬原版，颜色换成网站的紫蓝绿，预览做成一张单词卡背景。原版拖动时没有反馈，这里色标会放大；键盘调时加了 0.3 秒过渡。原版没有震动，这里经过正中间和拖到两头时轻震一下（自动演示时不震）。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/GradientStopEditor.swift`：渐变色标组件本身

复制到项目里，在页面里写 `GradientStopEditor()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/GradientStopEditor.kt`：渐变色标组件本身

复制到项目里，在页面里写 `GradientStopEditor()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/gradient-stop-editor/index.wxml`：结构
- `mini/components/gradient-stop-editor/index.wxss`：样式
- `mini/components/gradient-stop-editor/index.js`：交互和震动
- `mini/components/gradient-stop-editor/index.json`：声明这是一个自定义组件

把 `mini/components/gradient-stop-editor/` 整个文件夹复制到小程序项目的 `components/gradient-stop-editor/`。在要用的页面 .json 里注册 `"usingComponents": { "gradient-stop-editor": "/components/gradient-stop-editor/index" }`，再在 .wxml 里写 `<gradient-stop-editor />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
