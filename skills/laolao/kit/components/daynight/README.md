# 昼夜开关（daynight）

分类：按钮、选择器
效果：点一下开关，太阳滚过去变成月亮，蓝天变夜空、云沉下去、星星落下来

来源：Lucian UX/UI Prompt #447（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#447。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：开关 176 × 74、全圆角；圆钮 62，左右各留 6，滚动距离 102；外面三圈光晕 96 / 132 / 170
- **颜色**：白天天空 #3E97EC → #86C8FF，夜空 #151840 → #2C3170；太阳 #FFE27A → #FFC21F → #F2A900，月亮 #F4F3FA → #B9B5CF、陨石坑 #A9A4C4；云 #CFE7FF 和白色两层。开关的颜色只在开关里用，跟页面主题无关
- **动画**：圆钮 0.75 秒 cubic-bezier(0.34, 1.45, 0.64, 1) 滚过去并转 200°，月亮面 0.45 秒淡入，陨石坑晚 0.25 秒起每隔 0.06 秒弹出；天空 0.6 秒换色；云 0.6 秒沉下 56；星星晚 0.15 秒从上方 36 像素落下，每 2.4 秒闪一下；云一直 7 秒左右慢飘
- **用法**：这个开关只负责动画和开关状态，正式用时在切换时改页面主题（网页 data-theme、iOS preferredColorScheme、安卓 MaterialTheme）

震动：iOS（SwiftUI） `.impact(weight: .light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.KEYBOARD_TAP`；微信小程序 `切换时 wx.vibrateShort({ type: 'light' })`

## 说明

移植自 Lucian UX/UI Prompt #447「昼夜深色模式开关」（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。天空、太阳、月亮、云和星星的颜色、动画全部照搬原版，演示区背景会跟着变深。原版没有震动，这里切换时轻震一下。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/DayNightToggle.swift`：昼夜开关组件本身

复制到项目里，在页面里写 `DayNightToggle()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/DayNightToggle.kt`：昼夜开关组件本身

复制到项目里，在页面里写 `DayNightToggle()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/day-night-toggle/index.wxml`：结构
- `mini/components/day-night-toggle/index.wxss`：样式
- `mini/components/day-night-toggle/index.js`：交互和震动
- `mini/components/day-night-toggle/index.json`：声明这是一个自定义组件

把 `mini/components/day-night-toggle/` 整个文件夹复制到小程序项目的 `components/day-night-toggle/`。在要用的页面 .json 里注册 `"usingComponents": { "day-night-toggle": "/components/day-night-toggle/index" }`，再在 .wxml 里写 `<day-night-toggle />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
