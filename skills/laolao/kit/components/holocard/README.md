# 全息单词闪卡（holocard）

分类：卡片
效果：指针在卡上移动：卡片朝指针倾斜，全息箔片的彩光跟着光源走；点一下翻到背面看释义

来源：React Bits「HoloCard」（MIT）· https://reactbits.dev。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：卡片 250 × 349（63 : 88 扑克牌比例）、圆角 16；箔片边框 4%
- **倾斜**：最大 14°；倾斜用弹簧追指针（刚度 150、阻尼 16，按 1/240 秒细分积分）；光源 220 / 30；悬停放大 1.04 倍（320 / 30）；翻面 170 / 20
- **待机**：没人碰时自己晃：倾斜 sin(0.7t) × 14 × 0.28、sin(0.53t + 1.2) × 14 × 0.4；光源 0.5 + sin(0.41t) × 0.42、0.38 + sin(0.33t + 0.6) × 0.3
- **箔片**：WebGL 着色器：星星花纹（stars），强度 0.85、边缘闪光 0.8、高光 0.5，颜色随倾斜角和光源位置变；卡片外形按圆角距离场抗锯齿
- **卡面**：紫蓝青渐变 #8E7BF7 → #6C8BFA → #3FB8A0；背面白 → #F1EEFF，写释义和例句

震动：iOS（SwiftUI） `.impact(weight: .light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.KEYBOARD_TAP`；微信小程序 `翻面时 wx.vibrateShort({ type: 'light' })`

## 说明

照 React Bits 的「HoloCard」移植（MIT 协议），代码开头写明了出处。网页版的 WebGL 着色器、弹簧和待机晃动原样搬过来，花纹选了星星；原组件只给了 JSX，没给 HoloCard.css，样式自己写；原组件要传一张卡图，这里改成挂载后在画布上画一张单词卡交给着色器。原生这边没有这个着色器，箔片用彩虹渐变 + 星星闪点 + 高光叠出近似效果，倾斜和弹簧参数照搬。原版没有震动，这里翻面时轻震一下（自动演示时不震）。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/HoloWordCard.swift`：全息单词闪卡组件本身

复制到项目里，在页面里写 `HoloWordCard()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/HoloWordCard.kt`：全息单词闪卡组件本身

复制到项目里，在页面里写 `HoloWordCard()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/holo-word-card/index.wxml`：结构
- `mini/components/holo-word-card/index.wxss`：样式
- `mini/components/holo-word-card/index.js`：交互和震动
- `mini/components/holo-word-card/index.json`：声明这是一个自定义组件

把 `mini/components/holo-word-card/` 整个文件夹复制到小程序项目的 `components/holo-word-card/`。在要用的页面 .json 里注册 `"usingComponents": { "holo-word-card": "/components/holo-word-card/index" }`，再在 .wxml 里写 `<holo-word-card />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
