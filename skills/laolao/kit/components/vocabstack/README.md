# 单词卡片堆（vocabstack）

分类：卡片、滑动
效果：最上面那张单词卡拖着往旁边一划就翻到下一张，新卡的熟练度星星一颗颗亮起

来源：Lucian UX/UI Prompt #422（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#422。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：卡片 268 × 176、圆角 20、内边距 18；后面两张往下 12 / 24、缩到 0.94 / 0.88
- **颜色**：页面 #F4F2EE，卡片白底；单词 #16151B、音标 #8E8A97、例句 #57535F；星星 #F5B83D / 灰 #EAE7E1；词性标签用每张卡自己的颜色（底色 12% 透明）
- **动画**：每 3.2 秒自动翻一张：最上面那张往外 130%、上移 14、转 14° 飞走（0.5 秒 cubic-bezier(0.4, 0.1, 0.6, 1)），其余带弹性往前补位（0.6 秒 cubic-bezier(0.3, 1.35, 0.5, 1)）；星星 0.18 秒起每隔 0.08 秒弹出一颗
- **手势**：拖着走：卡片跟手、每 18 像素转 1°、竖向只跟 1/4，后面那张跟着往前凑；拖过 80 或甩得快于 0.6 像素/毫秒就翻；鼠标停在上面、手指按着、键盘焦点时暂停自动翻；← → 前后翻

震动：iOS（SwiftUI） `.impact(weight: .light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.KEYBOARD_TAP`；微信小程序 `手动划走一张时 wx.vibrateShort({ type: 'light' })`

## 说明

移植自 Lucian UX/UI Prompt #422「后记卡片堆」（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。翻卡的动作、时长、曲线照搬原版，卡面内容从用户评价换成背单词：单词、音标、释义、例句、词性，星星改成这个词的熟练度（亮几颗看掌握程度）。原版没有震动，这里手动划走一张时轻震一下，自动翻不震。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/VocabCardStack.swift`：单词卡片堆组件本身

复制到项目里，在页面里写 `VocabCardStack()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/VocabCardStack.kt`：单词卡片堆组件本身

复制到项目里，在页面里写 `VocabCardStack()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/vocab-card-stack/index.wxml`：结构
- `mini/components/vocab-card-stack/index.wxss`：样式
- `mini/components/vocab-card-stack/index.js`：交互和震动
- `mini/components/vocab-card-stack/index.json`：声明这是一个自定义组件

把 `mini/components/vocab-card-stack/` 整个文件夹复制到小程序项目的 `components/vocab-card-stack/`。在要用的页面 .json 里注册 `"usingComponents": { "vocab-card-stack": "/components/vocab-card-stack/index" }`，再在 .wxml 里写 `<vocab-card-stack />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
