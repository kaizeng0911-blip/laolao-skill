# 卡片悬停倾斜（tilt）

分类：卡片
效果：鼠标移到卡片上（手机上按住拖），卡片朝指针那一侧倾斜，指针处有一团柔光

来源：Transitions.dev「Card hover tilt」· https://transitions.dev。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：卡片 200 × 272，圆角 12；透视距离 1000
- **颜色**：例子卡面：渐变 #1F3FD1 → #6A4FE8 → #E77FC0，太阳 #FFD7A8，山 #5236C9（75%）/ #24177E；柔光是三层白色径向渐变（半径 95 / 200 / 360），screen 叠加，整体透明度 0.32
- **动画**：跟手 0.4 秒、离开后放平 1 秒，缓动都是 cubic-bezier(0.22, 1, 0.36, 1)；柔光淡入淡出 0.3 秒；系统打开「减弱动态效果」时不倾斜
- **手势**：指针 / 手指在卡片上的位置决定倾斜：上下最多 ±12°、左右最多 ±12°（指哪边哪边压下去）；外层不动当触摸区域，手机上按住拖不会滚动页面

震动：iOS（SwiftUI） `.impact(weight: .light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.KEYBOARD_TAP`；微信小程序 `手指按下卡片时 wx.vibrateShort({ type: 'light' })`

## 说明

参考 Transitions.dev 的 Card hover tilt：网页版照搬它的 CSS 变量和缓动，卡面换成中文的课程封面例子，换成自己的内容就行。原版没有震动，这里手机上按下卡片时轻震一下。网页演示没人碰时会自己轻轻晃，正式用时删掉代码末尾那一段。安卓的 rotationY 方向和网页、iOS 相反，代码里已经取了负号。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/TiltCard.swift`：卡片悬停倾斜组件本身

复制到项目里，在页面里写 `TiltCard()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/TiltCard.kt`：卡片悬停倾斜组件本身

复制到项目里，在页面里写 `TiltCard()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/tilt-card/index.wxml`：结构
- `mini/components/tilt-card/index.wxss`：样式
- `mini/components/tilt-card/index.js`：交互和震动
- `mini/components/tilt-card/index.json`：声明这是一个自定义组件

把 `mini/components/tilt-card/` 整个文件夹复制到小程序项目的 `components/tilt-card/`。在要用的页面 .json 里注册 `"usingComponents": { "tilt-card": "/components/tilt-card/index" }`，再在 .wxml 里写 `<tilt-card />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
