# 长按确认（holdfill）

分类：按钮、进度
效果：按住按钮，颜色会像液体一样灌满；中途松手就退回去

## 设计参数

- **尺寸**：按钮高 64，宽 = 卡片宽 − 40；成功时缩到 76% 宽；卡片高 352，宽 = min(屏宽×0.9, 430)
- **圆角**：按钮全圆，卡片 30，信息区 16
- **颜色**：按钮墨色底；灌进去的是紫 → 品红 → 粉渐变，上方飘一层同色光；成功变绿 #34D399 → #10B981，深绿字
- **动画**：按满 1.9 秒（62% 匀速 + 38% smoothstep），松手 0.45 秒退空；液面两层波浪，快满时轻微抖动；按住缩到 0.968；成功压扁再弹回（横 1.07、纵 0.88，弹簧 0.30/0.42、0.32/0.38），对勾 0.4 秒画出，停 1.45 秒后复原
- **手势**：按住开始；手指移出按钮四周 30 以外就算放弃；松手 3 秒后接着自动演示

震动：iOS（SwiftUI） `.success`；安卓（Jetpack Compose） `HapticFeedbackConstants.CONFIRM（安卓 11 及以上）`；微信小程序 `按下 wx.vibrateShort({ type: 'light' })，成功 wx.vibrateShort({ type: 'heavy' })`

## 说明

按下时还有一下轻震（iOS .impact(weight: .light)，安卓 VIRTUAL_KEY，小程序 vibrateShort light）。卡片上的「提交审核」内容只是演示，接入时换成自己的操作；正式用时把自动演示关掉（autoplay 传 false）。安卓的光晕模糊需要安卓 12 及以上。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/HoldConfirmCard.swift`：长按确认组件本身

复制到项目里，在页面里写 `HoldConfirmCard()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/HoldConfirmCard.kt`：长按确认组件本身

复制到项目里，在页面里写 `HoldConfirmCard()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/hold-confirm-card/index.wxml`：结构
- `mini/components/hold-confirm-card/index.wxss`：样式
- `mini/components/hold-confirm-card/index.js`：交互和震动
- `mini/components/hold-confirm-card/index.json`：声明这是一个自定义组件

把 `mini/components/hold-confirm-card/` 整个文件夹复制到小程序项目的 `components/hold-confirm-card/`。在要用的页面 .json 里注册 `"usingComponents": { "hold-confirm-card": "/components/hold-confirm-card/index" }`，再在 .wxml 里写 `<hold-confirm-card />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
