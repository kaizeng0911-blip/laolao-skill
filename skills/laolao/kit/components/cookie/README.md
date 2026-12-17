# 饼干 Cookie 弹窗（cookie）

分类：弹窗、按钮
效果：点「允许」饼干被咬一口、碎屑滚落；点「仅必要」饼干缩成碎屑悄悄收起

来源：Lucian UX/UI Prompt #409（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#409。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：卡片宽 300、圆角 22，上留 54 给饼干；饼干 88 × 88 坐在卡片上沿；按钮高 38、圆角 11；缩成药丸 40 高
- **颜色**：卡片白底，字 #16151B / 说明 #8E8A97；「允许」黑底白字，「仅必要」#F5F3EF；饼干 #F5CF8E → #E2A95E → #BC7A3A，巧克力豆 #4A2817
- **动画**：平时每 3.6 秒轻晃一下。允许：0.34 秒咬出三个缺口，碎屑约 1 秒翻滚落下 → 1.25 秒卡片缩成「谢谢你」药丸、饼干变成图标 → 2.45 秒飘走 → 3.15 秒重新出现。仅必要：饼干缩到 0.2 倍 → 0.56 秒缩成小圆点 → 1.55 秒收起。弹性曲线 cubic-bezier(0.34, 1.45, 0.64, 1)
- **手势**：点两个按钮；动画进行时再点不响应

震动：iOS（SwiftUI） `.impact(weight: .light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.KEYBOARD_TAP`；微信小程序 `点「允许」或「仅必要」时 wx.vibrateShort({ type: 'light' })`

## 说明

移植自 Lucian UX/UI Prompt #409（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。网页版照搬原版的饼干画法、时间线和曲线，文字换成中文。原版没有震动，这里点按钮时轻震一下。iOS、安卓的饼干是用圆和椭圆重画的简化版，小程序直接用原版画法的图片。演示里卡片会重新出现，正式用时改成真的关掉并记住用户的选择。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/CookieConsent.swift`：饼干 Cookie 弹窗组件本身

复制到项目里，在页面里写 `CookieConsent()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/CookieConsent.kt`：饼干 Cookie 弹窗组件本身

复制到项目里，在页面里写 `CookieConsent()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/cookie-consent/index.wxml`：结构
- `mini/components/cookie-consent/index.wxss`：样式
- `mini/components/cookie-consent/index.js`：交互和震动
- `mini/components/cookie-consent/index.json`：声明这是一个自定义组件

把 `mini/components/cookie-consent/` 整个文件夹复制到小程序项目的 `components/cookie-consent/`。在要用的页面 .json 里注册 `"usingComponents": { "cookie-consent": "/components/cookie-consent/index" }`，再在 .wxml 里写 `<cookie-consent />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
