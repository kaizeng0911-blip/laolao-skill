# 可拖分栏（splitpane）

分类：滑动、卡片
效果：左右拖中间的分隔条：课文和配图一起变宽变窄；键盘 ←/→ 也能调，Esc 回到原来的宽度

来源：Lucian UX/UI Prompt #101（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#101。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：整体 360 × 240、圆角 18；三列：课文（25%–65%，默认 42%）、分隔条 24、配图（剩下的）
- **分隔条**：中间一根 4 × 34 的小把手 #B8B0D6；悬停 / 拖动时变紫 #7C63E6、拉长到 50（0.25 秒回弹）
- **键盘**：←/→ 每次 3%，Home / End 到两头，Esc 回到 42%；键盘和自动演示时宽度 0.3 秒过渡，拖的时候不过渡、跟手
- **配图**：拱门形（上圆角 90、下圆角 6）日落渐变 #FFC98A → #F08A6B → #9A82F5

震动：iOS（SwiftUI） `.impact(weight: .light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.CLOCK_TICK`；微信小程序 `拖到两头时 wx.vibrateShort({ type: 'light' })`

## 说明

移植自 Lucian UX/UI Prompt #101「分栏工作区」（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。宽度范围、键盘步长和 Esc 复位照搬原版，内容换成英语课文 + 配图。原版的分隔条只有一个 ⋮ 字符，这里换成会变色、拉长的小把手；键盘调宽时加了 0.3 秒过渡。原版没有震动，这里按住分隔条和拖到最窄 / 最宽时轻震一下（自动演示时不震）。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/SplitPaneLesson.swift`：可拖分栏组件本身

复制到项目里，在页面里写 `SplitPaneLesson()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/SplitPaneLesson.kt`：可拖分栏组件本身

复制到项目里，在页面里写 `SplitPaneLesson()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/split-pane-lesson/index.wxml`：结构
- `mini/components/split-pane-lesson/index.wxss`：样式
- `mini/components/split-pane-lesson/index.js`：交互和震动
- `mini/components/split-pane-lesson/index.json`：声明这是一个自定义组件

把 `mini/components/split-pane-lesson/` 整个文件夹复制到小程序项目的 `components/split-pane-lesson/`。在要用的页面 .json 里注册 `"usingComponents": { "split-pane-lesson": "/components/split-pane-lesson/index" }`，再在 .wxml 里写 `<split-pane-lesson />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
