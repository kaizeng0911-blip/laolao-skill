# 折叠小票（receipt）

分类：卡片、按钮
效果：按“明细”：小票往下展开，露出本周的新词、复习、听力和正确率；再按一下折回去

来源：Lucian UX/UI Prompt #200（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#200。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：小票宽 250、内边距 25 / 25 / 32；下沿锯齿：底边在 97% 和 100% 之间来回，每 5% 一个齿
- **颜色**：纸 #F4EDDA、字 #3D3C31、虚线 #999580；投影跟着锯齿走（drop-shadow）
- **字体**：标题 Georgia 斜体 29；总数 Georgia 34；明细等宽字 10
- **展开**：grid 行高 0fr ↔ 1fr，0.45 秒 cubic-bezier(0.22, 1, 0.36, 1)；收起时明细区 inert，Tab 不会跳进去

震动：iOS（SwiftUI） `.impact(weight: .light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.CLOCK_TICK`；微信小程序 `展开 / 折回时 wx.vibrateShort({ type: 'light' })`

## 说明

移植自 Lucian UX/UI Prompt #200「折叠小票」（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。锯齿下沿、展开曲线和时长照搬原版，内容从咖啡店小票换成本周学习统计。原版的明细区 id 写死了，同一页面放两张会撞，这里改成随机 id。原版没有震动，这里展开时像撕纸一样连震几下，折回时轻震一下（自动演示时不震）。小程序里 grid 行高过渡不可靠，改用 max-height 过渡。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/WeeklyReceipt.swift`：折叠小票组件本身

复制到项目里，在页面里写 `WeeklyReceipt()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/WeeklyReceipt.kt`：折叠小票组件本身

复制到项目里，在页面里写 `WeeklyReceipt()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/weekly-receipt/index.wxml`：结构
- `mini/components/weekly-receipt/index.wxss`：样式
- `mini/components/weekly-receipt/index.js`：交互和震动
- `mini/components/weekly-receipt/index.json`：声明这是一个自定义组件

把 `mini/components/weekly-receipt/` 整个文件夹复制到小程序项目的 `components/weekly-receipt/`。在要用的页面 .json 里注册 `"usingComponents": { "weekly-receipt": "/components/weekly-receipt/index" }`，再在 .wxml 里写 `<weekly-receipt />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
