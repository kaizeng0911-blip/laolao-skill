# 橡皮筋分段选择（rubberseg）

分类：开关、滑动
效果：点另一段：白色滑块像橡皮筋一样先拉长罩住两段，再前沿先到、后沿跟上；也可以直接拖滑块，拖过头有阻力，甩一下会滑得更远

来源：React Bits「RubberSegment」（MIT）· https://reactbits.dev。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：每段高 36、最小宽 44、左右内边距 14、字 13；底槽圆角 12、内缩 3；滑块圆角 9
- **颜色**：底槽 #EEEBF8、字 #7A748A；滑块白、字 #4B3FA8，两层轻阴影；拖住时阴影加深
- **点选**：先 0.19 秒 cubic-bezier(0.23, 1, 0.32, 1) 把两条边拉开、同时罩住起点和终点；0.15 秒后前沿用弹簧（0.3 秒、不回弹）先到，后沿多压进 3px，再 0.16 秒弹回
- **拖动**：过 4px 才算拖；拖过两头有橡皮筋阻力：多出 × 宽 × 0.55 ÷ (宽 + 0.55 × 多出)；松手按最近 100ms 的速度推算落点，快于 110px/s 算甩，至少挪一段，落地弹簧 0.4 秒、回弹 0.2

震动：iOS（SwiftUI） `.selection`；安卓（Jetpack Compose） `HapticFeedbackConstants.CLOCK_TICK`；微信小程序 `选中新的一段时 wx.vibrateShort({ type: 'light' })`

## 说明

照 React Bits 的「RubberSegment」移植（MIT 协议），代码开头写明了出处。原组件用 motion 动画库驱动滑块的两条边，这里自己写了一个小弹簧和缓动来代替，时长、回弹、拉开和压扁的参数照搬；原组件只给了 JSX，没给 RubberSegment.css，样式自己写的。例子做成单词本的筛选，选完下面的词表跟着换。原版没有震动，这里选中新的一段时轻震一下（自动演示时不震）。小程序没法让两条边各跑各的弹簧，用两段 CSS 过渡近似。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/RubberSegmentPicker.swift`：橡皮筋分段选择组件本身

复制到项目里，在页面里写 `RubberSegmentPicker()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/RubberSegmentPicker.kt`：橡皮筋分段选择组件本身

复制到项目里，在页面里写 `RubberSegmentPicker()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/rubber-segment-picker/index.wxml`：结构
- `mini/components/rubber-segment-picker/index.wxss`：样式
- `mini/components/rubber-segment-picker/index.js`：交互和震动
- `mini/components/rubber-segment-picker/index.json`：声明这是一个自定义组件

把 `mini/components/rubber-segment-picker/` 整个文件夹复制到小程序项目的 `components/rubber-segment-picker/`。在要用的页面 .json 里注册 `"usingComponents": { "rubber-segment-picker": "/components/rubber-segment-picker/index" }`，再在 .wxml 里写 `<rubber-segment-picker />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
