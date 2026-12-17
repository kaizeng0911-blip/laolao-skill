# 喝水计数（water）

分类：按钮、进度
效果：点一下喝一杯，水位涨一格；满 8 杯再点会放水，拖动能拨水面

## 设计参数

- **尺寸**：数字字号 = 屏宽×0.5，中心在屏高 41.5%；按钮宽 min(屏宽×0.42, 190)、高 = 宽×0.215，中心在屏高 86.8%
- **圆角**：按钮全圆
- **颜色**：白底；水 #10A6CF → 底部 #0D99C7，后面一层浅浪 #5CCCE6 42%；数字在水面上是同色蓝，泡进水里变白；按钮白底深色字
- **动画**：水位 1 杯占 10%、每杯涨 11.1%，用弹簧 ω 9.5 / 阻尼 0.42（会晃）；数字滚轮 ω 21 / 0.62；水面两层正弦波，点完更晃，点的位置荡开涟漪、冒 5 个气泡；放水 0.8 秒（smootherstep）；按钮按下缩 5%
- **手势**：点一下加一杯；满 8 杯再点放水；停手 3.2 秒自动放水；拖动超过 10 能拨水面（最多 90），松手会回弹；演示 5.33 秒一轮（1 → 8 再放水）

震动：iOS（SwiftUI） `.impact(weight: .light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.VIRTUAL_KEY`；微信小程序 `每点一下 wx.vibrateShort({ type: 'light' })`

## 说明

颜色照搬参考实现，按钮文字改成「喝一杯水」。原版没有震动，这里每点一下轻震一下。这是一整屏的页面组件；正式用时把自动演示关掉（autoplay 传 false），停手后放水的逻辑也可以改成保留当天的杯数。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/WaterCounter.swift`：喝水计数组件本身

复制到项目里，在页面里写 `WaterCounter()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/WaterCounter.kt`：喝水计数组件本身

复制到项目里，在页面里写 `WaterCounter()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/water-counter/index.wxml`：结构
- `mini/components/water-counter/index.wxss`：样式
- `mini/components/water-counter/index.js`：交互和震动
- `mini/components/water-counter/index.json`：声明这是一个自定义组件

把 `mini/components/water-counter/` 整个文件夹复制到小程序项目的 `components/water-counter/`。在要用的页面 .json 里注册 `"usingComponents": { "water-counter": "/components/water-counter/index" }`，再在 .wxml 里写 `<water-counter />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
