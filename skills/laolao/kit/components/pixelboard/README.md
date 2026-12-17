# 像素画板（pixelboard）

分类：按钮、滑动
效果：点格子涂色、再点擦掉；按住拖过去可以连着涂（或连着擦）；Esc 或“还原”回到原图

来源：Lucian UX/UI Prompt #113（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#113。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：整体宽 272；8 × 8 格、格缝 2、白边框 5、圆角 6
- **颜色**：涂上的格子 #A897FF → #7C63E6 渐变；空格白色；格缝 #E4E0F0
- **笔画**：按下的第一格决定这一笔是涂还是擦，拖过的格子都照这个动作改；涂上时格子从 0.6 倍弹到原大（0.26 秒 cubic-bezier(0.34, 1.56, 0.64, 1)）
- **键盘**：每格都是按钮，Tab 过去按 Enter / 空格切换；Esc 还原

震动：iOS（SwiftUI） `.selection`；安卓（Jetpack Compose） `HapticFeedbackConstants.CLOCK_TICK`；微信小程序 `每改一格 wx.vibrateShort({ type: 'light' })，还原时 type: 'medium'`

## 说明

移植自 Lucian UX/UI Prompt #113「像素图标工作台」（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。8 × 8 格、初始图案和“第一下决定涂还是擦”照搬原版。原版只能按 Esc 还原，手机上没有 Esc，这里加了“还原”按钮和格数统计；涂上时加了一个小回弹。原版拖的时候第一格会抓住指针，手机上拖不到别的格子，这里改成在整个格子区域上跟踪手指。原版没有震动，这里每改一格轻震一下，涂比擦重一点（自动演示时不震）。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/PixelBoard.swift`：像素画板组件本身

复制到项目里，在页面里写 `PixelBoard()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/PixelBoard.kt`：像素画板组件本身

复制到项目里，在页面里写 `PixelBoard()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/pixel-board/index.wxml`：结构
- `mini/components/pixel-board/index.wxss`：样式
- `mini/components/pixel-board/index.js`：交互和震动
- `mini/components/pixel-board/index.json`：声明这是一个自定义组件

把 `mini/components/pixel-board/` 整个文件夹复制到小程序项目的 `components/pixel-board/`。在要用的页面 .json 里注册 `"usingComponents": { "pixel-board": "/components/pixel-board/index" }`，再在 .wxml 里写 `<pixel-board />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
