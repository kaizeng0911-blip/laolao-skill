# 拆礼物盒（giftbox）

分类：按钮、卡片
效果：点礼物盒：蝴蝶结解开、盖子翻走，礼券在星星里弹出来；点“重新包好”倒着包回去

来源：Lucian UX/UI Prompt #342（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#342。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：外框 340 × 340、圆角 30；盒子 170 × 150，盒身离顶 46、左右缩 8；盖子高 36；丝带宽 24；蝴蝶结 96 × 44；礼券宽 150、圆角 14
- **颜色**：底 #FFF0F6 → #FCC2D7；盒身 #F06595 → #E64980、盖子 #F783AC → #F06595；丝带 #FCC419 / #FFD43B；光芒 rgba(255, 243, 191, 0.9)
- **时间线**：蝴蝶结 0.5 秒缩成 0.2、转 30° 飞走；丝带晚 0.15 秒用 0.45 秒收回；盖子晚 0.55 秒往左上翻 -70° 飞走（0.75 秒回弹），晚 0.95 秒淡出；光芒 0.8 秒放大后 12 秒转一圈；礼券晚 0.7 秒从下面弹上来（0.7 秒 cubic-bezier(0.3, 1.5, 0.5, 1)），18 颗星星同时往上飞散 1.3 秒
- **按钮**：“重新包好”晚 1.2 秒出现，点了所有过渡反着走一遍

震动：iOS（SwiftUI） `.impact(weight: .light) / .success`；安卓（Jetpack Compose） `HapticFeedbackConstants.KEYBOARD_TAP / CONFIRM`；微信小程序 `解开 wx.vibrateShort({ type: 'light' })，礼券弹出 wx.vibrateShort({ type: 'heavy' })`

## 说明

移植自 Lucian UX/UI Prompt #342「拆礼物盒」（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。每一段的时长、延迟和曲线照搬原版，礼券换成“一套新主题”。原版没有震动，这里解开时轻震一下，0.7 秒后礼券弹出时再震两下（自动演示时不震）。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/GiftBoxReveal.swift`：拆礼物盒组件本身

复制到项目里，在页面里写 `GiftBoxReveal()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/GiftBoxReveal.kt`：拆礼物盒组件本身

复制到项目里，在页面里写 `GiftBoxReveal()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/gift-box-reveal/index.wxml`：结构
- `mini/components/gift-box-reveal/index.wxss`：样式
- `mini/components/gift-box-reveal/index.js`：交互和震动
- `mini/components/gift-box-reveal/index.json`：声明这是一个自定义组件

把 `mini/components/gift-box-reveal/` 整个文件夹复制到小程序项目的 `components/gift-box-reveal/`。在要用的页面 .json 里注册 `"usingComponents": { "gift-box-reveal": "/components/gift-box-reveal/index" }`，再在 .wxml 里写 `<gift-box-reveal />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
