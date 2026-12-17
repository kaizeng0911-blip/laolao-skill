# 弹力开关（stretchsw）

分类：开关、滑动
效果：点一下开关，或者按住滑块左右拖：滑块会像橡皮一样拉长再弹回去

来源：Lucian UX/UI Prompt #013（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#013。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：轨道 140 × 76 全圆角，滑块 60 × 60、离边 8；移动时拉长到 84
- **颜色**：关：轨道 #EAE7E1、✕ #A3A0AA；开：轨道渐变 #2FD8A8 → #14B8A6 → #0EA5E9、✓ #14B8A6、说明字 #119C72
- **动画**：滑块位置 0.5 秒 cubic-bezier(0.34, 1.45, 0.64, 1) 回弹；宽度 0.18 秒拉长到 84，0.17 秒后用 0.32 秒缩回 60；✕ 0.3 秒擦掉，✓ 晚 0.18 秒用 0.35 秒画出来；说明文字上下翻 0.5 秒
- **拖动**：按住滑块拖，跟着手指走，拖得越远拉得越长（每拖 1 像素长 0.25，最多多 18）；松手时过了中线就算打开

震动：iOS（SwiftUI） `.impact(weight: .light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.KEYBOARD_TAP`；微信小程序 `切换时 wx.vibrateShort({ type: 'light' })`

## 说明

移植自 Lucian UX/UI Prompt #013「弹力开关」（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。尺寸、颜色、回弹曲线和拉长的时机照搬原版，文案换成“每日学习提醒”。原版没有震动，这里打开时“咔哒”两下、关上时轻震一下（自动演示时不震）。小程序里 ✕ / ✓ 用缩放淡入代替描线。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/StretchySwitch.swift`：弹力开关组件本身

复制到项目里，在页面里写 `StretchySwitch()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/StretchySwitch.kt`：弹力开关组件本身

复制到项目里，在页面里写 `StretchySwitch()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/stretchy-switch/index.wxml`：结构
- `mini/components/stretchy-switch/index.wxss`：样式
- `mini/components/stretchy-switch/index.js`：交互和震动
- `mini/components/stretchy-switch/index.json`：声明这是一个自定义组件

把 `mini/components/stretchy-switch/` 整个文件夹复制到小程序项目的 `components/stretchy-switch/`。在要用的页面 .json 里注册 `"usingComponents": { "stretchy-switch": "/components/stretchy-switch/index" }`，再在 .wxml 里写 `<stretchy-switch />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
