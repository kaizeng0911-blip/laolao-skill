# 点赞按钮（likeburst）

分类：按钮
效果：点一下：爱心填满变红、弹一下，周围炸开一圈小点；再点取消

来源：Transitions.dev「Like button」· https://transitions.dev。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：按钮高 48、全圆角，左 16 右 20；爱心 22；小点直径 2.5 ×（0.7–1.35）
- **颜色**：红 #F40051；按钮白底 + 1 描边 #E4E4E9，文字 #17171C，数字 #8A8A96
- **动画**：填色 0.15 秒（cubic-bezier(0.22, 1, 0.36, 1)）；弹一下 0.35 秒：1 → 0.82 → 1，带回弹 cubic-bezier(0.34, 1.96, 0.64, 1)；8 个小点沿 8 个方向（各自随机偏一点）飞出 20 ×（0.8–1.45），每个 0.48–0.68 秒、错开 0–60 毫秒，前 20% 淡入，之后边飞边变小淡出
- **手势**：点一下点赞（炸开），再点取消（不炸）；数字跟着加减

震动：iOS（SwiftUI） `.impact(weight: .light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.KEYBOARD_TAP`；微信小程序 `点赞时 wx.vibrateShort({ type: 'light' })`

## 说明

参考 Transitions.dev 的 Like button：网页版照搬它的 CSS 变量、关键帧和缓动，文字换成中文并加了点赞数。原版没有震动，这里点赞时轻震一下。每次点赞小点的方向、远近、大小都重新随机，看起来更自然。网页演示没人点时会自己点赞、取消，正式用时删掉代码末尾那一段。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/LikeButton.swift`：点赞按钮组件本身

复制到项目里，在页面里写 `LikeButton()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/LikeButton.kt`：点赞按钮组件本身

复制到项目里，在页面里写 `LikeButton()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/like-button/index.wxml`：结构
- `mini/components/like-button/index.wxss`：样式
- `mini/components/like-button/index.js`：交互和震动
- `mini/components/like-button/index.json`：声明这是一个自定义组件

把 `mini/components/like-button/` 整个文件夹复制到小程序项目的 `components/like-button/`。在要用的页面 .json 里注册 `"usingComponents": { "like-button": "/components/like-button/index" }`，再在 .wxml 里写 `<like-button />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
