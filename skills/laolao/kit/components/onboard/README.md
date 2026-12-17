# 液态波浪引导页（onboard）

分类：卡片、按钮
效果：点“下一步”：下一页的颜色像浪一样从底下涨上来盖满屏幕，最后一页是“开始学习”

来源：Lucian UX/UI Prompt #383（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#383。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：页面 300 × 500、圆角 36；插图区 170 × 170；按钮高 46 全圆角；小圆点 8，当前页拉长到 24
- **颜色**：三页底色 #7C63E6（比原版 #5F3DC4 浅一点）、#0C8599、#E8590C；字和插图白色，按钮白底、字用当前页的颜色
- **动画**：浪 1.1 秒，进度先慢后快再慢，浪尖从底下 520 涨到 -80，振幅 26 × sin(进度 × π)，两道正弦叠着左右摆；旧内容 0.45 秒往上 20 淡出；浪过去后插图、标题、正文依次（间隔 0.06 秒）从下面 30 浮上来，0.7 秒 cubic-bezier(0.34, 1.45, 0.64, 1)
- **按钮**：右上角“跳过”直接涨到最后一页；按下“下一步”缩到 0.94

震动：iOS（SwiftUI） `.impact(weight: .light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.KEYBOARD_TAP`；微信小程序 `翻页时 wx.vibrateShort({ type: 'light' })`

## 说明

移植自 Lucian UX/UI Prompt #383「液态波浪引导页」（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。浪的形状、时间和内容进出的曲线照搬原版；文案换成姥姥都能学的引导页，第一页的紫色调浅了一点。原版没有震动，这里翻页时轻震一下（自动演示时不震）。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/LiquidOnboarding.swift`：液态波浪引导页组件本身

复制到项目里，在页面里写 `LiquidOnboarding()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/LiquidOnboarding.kt`：液态波浪引导页组件本身

复制到项目里，在页面里写 `LiquidOnboarding()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/liquid-onboarding/index.wxml`：结构
- `mini/components/liquid-onboarding/index.wxss`：样式
- `mini/components/liquid-onboarding/index.js`：交互和震动
- `mini/components/liquid-onboarding/index.json`：声明这是一个自定义组件

把 `mini/components/liquid-onboarding/` 整个文件夹复制到小程序项目的 `components/liquid-onboarding/`。在要用的页面 .json 里注册 `"usingComponents": { "liquid-onboarding": "/components/liquid-onboarding/index" }`，再在 .wxml 里写 `<liquid-onboarding />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
