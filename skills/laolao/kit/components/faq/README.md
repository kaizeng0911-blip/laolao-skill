# FAQ 折叠问答（faq）

分类：卡片
效果：点一个问题，答案顺滑展开，右边的加号转一下变成减号；一次只开一个

来源：Lucian UX/UI Prompt #424（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#424。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：列表宽 300、圆角 20、内边距 6；问题行高 50、字号 13.5；右侧圆钮 26，里面两条 10 × 1.75 的短线
- **颜色**：页面 #F4F2EE、列表白底、分隔线 9% 黑；问题 #16151B、答案 #57535F；圆钮平时 #F5F3EF，打开后变成近黑底、白线
- **动画**：答案 0.45 秒 cubic-bezier(0.25, 1, 0.35, 1) 展开，文字晚 0.1 秒淡入、从上方 6 像素落下（带一点弹性）；竖线 0.55 秒弹性从 90° 转到 180° 变成减号，圆钮底色 0.3 秒变深
- **操作**：点问题开 / 合，打开新的会自动收起旧的；键盘 ↑ ↓ 在问题间移动，Home / End 跳到头尾

震动：iOS（SwiftUI） `.selection`；安卓（Jetpack Compose） `HapticFeedbackConstants.CLOCK_TICK`；微信小程序 `开合时 wx.vibrateShort({ type: 'light' })`

## 说明

移植自 Lucian UX/UI Prompt #424「FAQ 手风琴」（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。展开的曲线、时长和加减号的转法照搬原版，问答内容换成了中文 app 常见的试用、退订、家庭共享、数据安全。原版没有震动，这里每次开合轻轻点一下。小程序不支持 grid 行高 0fr→1fr 的过渡，改用 max-height。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/FAQAccordion.swift`：FAQ 折叠问答组件本身

复制到项目里，在页面里写 `FAQAccordion()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/FAQAccordion.kt`：FAQ 折叠问答组件本身

复制到项目里，在页面里写 `FAQAccordion()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/f-a-q-accordion/index.wxml`：结构
- `mini/components/f-a-q-accordion/index.wxss`：样式
- `mini/components/f-a-q-accordion/index.js`：交互和震动
- `mini/components/f-a-q-accordion/index.json`：声明这是一个自定义组件

把 `mini/components/f-a-q-accordion/` 整个文件夹复制到小程序项目的 `components/f-a-q-accordion/`。在要用的页面 .json 里注册 `"usingComponents": { "f-a-q-accordion": "/components/f-a-q-accordion/index" }`，再在 .wxml 里写 `<f-a-q-accordion />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
