# 滚动词块（wordcube）

分类：卡片、按钮
效果：关键词写在 3D 方块上，每 2.6 秒往下滚一面；点上下箭头手动滚，点小圆点跳到那个词，鼠标放在方块上暂停

来源：Lucian UX/UI Prompt #338（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#338。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：卡片 340 × 282、圆角 28；方块高 72、圆角 16、字 42；箭头按钮 36 × 33；小圆点 8，当前放大 1.3 倍
- **颜色**：正反两面渐变 #A897FF → #7FB2FF → #5FD3BA，上下两面 #FFB37B → #FF8FA3（原版是黑和紫）；不在正面的面亮度 55%；进度条 #8B7BF5
- **动画**：方块往下滚一面 0.9 秒 cubic-bezier(0.5, -0.25, 0.3, 1.3)：先往回收一点，再冲过头弹回；说明文字旧的往上滑出、新的从下面弹上来，0.7 秒 cubic-bezier(0.34, 1.45, 0.64, 1)；进度条 2.6 秒线性填满
- **做法**：四个面都先 translateZ(36)，再分别 rotateX 0 / -90 / -180 / -270，整个方块 translateZ(-36) 后转 turns × 90°；背面 backface-visibility: hidden

震动：iOS（SwiftUI） `.impact(weight: .light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.KEYBOARD_TAP`；微信小程序 `手动切换时 wx.vibrateShort({ type: 'light' })`

## 说明

移植自 Lucian UX/UI Prompt #338「滚动词块」（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。3D 方块的搭法、滚动曲线和进度条照搬原版，方块上换成 4 个英语单词（Brave / Bloom / Wander / Gentle），下面的说明是释义和例句，方块的颜色换成网站的渐变。原版没有震动，这里手动切换时轻震一下（自己轮播时不震）。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/RollingWordCube.swift`：滚动词块组件本身

复制到项目里，在页面里写 `RollingWordCube()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/RollingWordCube.kt`：滚动词块组件本身

复制到项目里，在页面里写 `RollingWordCube()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/rolling-word-cube/index.wxml`：结构
- `mini/components/rolling-word-cube/index.wxss`：样式
- `mini/components/rolling-word-cube/index.js`：交互和震动
- `mini/components/rolling-word-cube/index.json`：声明这是一个自定义组件

把 `mini/components/rolling-word-cube/` 整个文件夹复制到小程序项目的 `components/rolling-word-cube/`。在要用的页面 .json 里注册 `"usingComponents": { "rolling-word-cube": "/components/rolling-word-cube/index" }`，再在 .wxml 里写 `<rolling-word-cube />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
