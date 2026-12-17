# 滑动确认（slideconfirm）

分类：滑动、按钮
效果：把紫色把手拖到最右边：轨道缩成「支付成功」；中途松手会弹回去

来源：Lucian UX/UI Prompt #462（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#462。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：轨道 280 × 60、全圆角；把手 52，四周留 4，最远推 220；完成后轨道缩到 172 宽
- **颜色**：轨道 #EEECF3、走过的路 rgba(106,87,242,0.16)；把手紫色 #6A57F2；提示字灰色 #8E8A97，扫过的光 #16151B；完成后轨道薄荷绿 #119C72，把手变成 22% 白
- **动画**：把手是弹簧（刚度 260、阻尼 15），第一次碰到终点就算完成；完成后 0.62 秒 cubic-bezier(0.34, 1.32, 0.5, 1) 缩成药丸，「支付成功」晚 0.22 秒浮上来，对勾晚 0.18 秒画出，外面荡开一圈；字上的光 2.6 秒扫一次；2.8 秒后复原
- **手势**：拖动跟手；往右拉过头只跟 15%，往左撞墙只跟 25% 并把把手压扁（最多 16%）；松手时算上甩的速度，到 90% 就推到底，否则弹回起点。键盘：回车 / 空格 / End 直接推到底，左右键每次推四分之一，停下 1.6 秒后自己回去

震动：iOS（SwiftUI） `.success`；安卓（Jetpack Compose） `HapticFeedbackConstants.CONFIRM`；微信小程序 `完成时 wx.vibrateShort({ type: 'medium' })，弹回时 wx.vibrateShort({ type: 'light' })`

## 说明

移植自 Lucian UX/UI Prompt #462「滑动确认」（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。弹簧参数、橡皮筋比例、缩成药丸的时间和曲线照搬原版，文字换成中文支付。原版没有震动，这里完成时震两下、没推到底弹回时轻轻一下（自动演示时不震）。正式用时把完成后的动作换成你自己的支付。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/SlideToConfirm.swift`：滑动确认组件本身

复制到项目里，在页面里写 `SlideToConfirm()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/SlideToConfirm.kt`：滑动确认组件本身

复制到项目里，在页面里写 `SlideToConfirm()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/slide-to-confirm/index.wxml`：结构
- `mini/components/slide-to-confirm/index.wxss`：样式
- `mini/components/slide-to-confirm/index.js`：交互和震动
- `mini/components/slide-to-confirm/index.json`：声明这是一个自定义组件

把 `mini/components/slide-to-confirm/` 整个文件夹复制到小程序项目的 `components/slide-to-confirm/`。在要用的页面 .json 里注册 `"usingComponents": { "slide-to-confirm": "/components/slide-to-confirm/index" }`，再在 .wxml 里写 `<slide-to-confirm />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
