# 圆形扩散深色模式（reveal）

分类：按钮、卡片
效果：点页面右上角的太阳：深色页面从按钮那里画圆扩散开，再点就收回去

来源：Lucian UX/UI Prompt #219（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#219。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：页面 340 × 340、圆角 30；主题按钮 32、圆角 10；三张数据卡圆角 12，图表卡圆角 14、图高 112
- **颜色**：浅色：底 #F7F7FA、字 #14151A、卡片白、次要字 #7A7D8C、线 #E7E8EE、强调 #4F46E5；深色：底 #0D0E14、字 #ECEDF5、卡片 #171925、次要字 #8C90A6、线 #262938、强调 #A5B4FC
- **动画**：深色页用圆形裁剪，0.7 秒 cubic-bezier(0.65, 0, 0.35, 1) 从按钮中心扩到半径 520 盖满整页，再点从同一点收回；按钮图标在深色页转 -90°，0.6 秒 cubic-bezier(0.3, 1.4, 0.5, 1)，扩散时看起来像太阳转成月亮
- **做法**：把同一个页面画两份叠起来（下面浅色、上面深色），只改上面那份的裁剪半径；网页正式用可以换成 View Transitions，整页一起扩散

震动：iOS（SwiftUI） `.impact(weight: .light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.KEYBOARD_TAP`；微信小程序 `切换时 wx.vibrateShort({ type: 'light' })`

## 说明

移植自 Lucian UX/UI Prompt #219「圆形扩散深色模式」（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。两套配色、扩散的时间和曲线照搬原版，页面内容换成姥姥都能学的学习小结。原版跟着系统深浅色反转两份页面，这里固定成下面浅色、上面深色。原版没有震动，这里切换时轻震一下（自动演示时不震）。小程序里的折线图换成了柱状图。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/RevealDemoPage.swift`：圆形扩散深色模式组件本身

复制到项目里，在页面里写 `RevealDemoPage()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/CircularThemeReveal.kt`：圆形扩散深色模式组件本身

复制到项目里，在页面里写 `CircularThemeReveal()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/reveal-demo-page/index.wxml`：结构
- `mini/components/reveal-demo-page/index.wxss`：样式
- `mini/components/reveal-demo-page/index.js`：交互和震动
- `mini/components/reveal-demo-page/index.json`：声明这是一个自定义组件

把 `mini/components/reveal-demo-page/` 整个文件夹复制到小程序项目的 `components/reveal-demo-page/`。在要用的页面 .json 里注册 `"usingComponents": { "reveal-demo-page": "/components/reveal-demo-page/index" }`，再在 .wxml 里写 `<reveal-demo-page />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
