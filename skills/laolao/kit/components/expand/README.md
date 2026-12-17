# 卡片原地展开（expand）

分类：卡片、弹窗
效果：点卡片展开详情，再点一下收起；不点它会自己循环

## 设计参数

- **尺寸**：卡片 340 → 362 见方，封面高 152 → 182（按 402 屏宽等比缩放）
- **圆角**：卡片 34 → 38，封面 20 → 32
- **颜色**：白卡片，封面紫粉渐变，卡片下有一层淡淡的柔光
- **动画**：展开弹簧 response 0.42 / 阻尼 0.84，收起 0.38 / 0.86；先按压缩到 0.972 停 120 毫秒；标题 21 → 28；顶部信息在进度 0–24% 淡出，底部详情在 62–96% 淡入

震动：iOS（SwiftUI） `.impact(weight: .light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.VIRTUAL_KEY`；微信小程序 `wx.vibrateShort({ type: 'light' })`

## 说明

iOS、安卓、小程序版的自动循环只是演示，默认关闭，需要时传 autoplay 打开。安卓的柔光模糊需要安卓 12 及以上。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/ExpandCard.swift`：卡片原地展开组件本身

复制到项目里，在页面里写 `ExpandCard()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/ExpandCard.kt`：卡片原地展开组件本身

复制到项目里，在页面里写 `ExpandCard()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/expand-card/index.wxml`：结构
- `mini/components/expand-card/index.wxss`：样式
- `mini/components/expand-card/index.js`：交互和震动
- `mini/components/expand-card/index.json`：声明这是一个自定义组件

把 `mini/components/expand-card/` 整个文件夹复制到小程序项目的 `components/expand-card/`。在要用的页面 .json 里注册 `"usingComponents": { "expand-card": "/components/expand-card/index" }`，再在 .wxml 里写 `<expand-card />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
