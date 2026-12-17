# 黏液导航栏（gooeynav）

分类：导航、按钮
效果：点另一个标签：原来那颗药丸碎成十几滴黏液飞过去，在新标签那里汇合成新药丸；左右方向键也能切

来源：React Bits「GooeyNav」（MIT）· https://reactbits.dev。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：标签高 38、左右内边距 15、字 14、图标 17；外框内边距 6、全圆角；画布比导航栏四周各大 72，让水滴能飞出去
- **颜色**：药丸 #7C63E6、选中字白色；水滴三色 #A897FF / #7FB2FF / #5FD3BA；悬停底 rgba(124, 99, 230, 0.10)；外框白 78% + 毛玻璃
- **水滴**：15 滴，0–96ms 内陆续出发；每滴走一条三次贝塞尔：先往随机方向炸开（56 × 0.7–1.3 × 1.6），再从随机方向绕进新标签；时长 600ms × 0.62–0.94 ± 浮动，easeInOutCubic；冒出 90ms、被吸收 120ms
- **融合**：WebGL 距离场：药丸和水滴的距离用平滑最小值合并（平滑度 = 标签高 × (0.18 + 0.5 × 黏度 0.5)），所以挨近时会拉丝连成一片；药丸大小用弹簧追质量（ω = 26、阻尼 0.64）
- **选中字**：第二层白字按同一个形状用 clip-path 裁出来（CPU 每行扫一遍距离场算出 path），所以白字跟着黏液走

震动：iOS（SwiftUI） `.impact(weight: .light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.KEYBOARD_TAP`；微信小程序 `切换标签时 wx.vibrateShort({ type: 'light' })`

## 说明

照 React Bits 的「GooeyNav」移植（MIT 协议），代码开头写明了出处。网页版的物理模拟、WebGL 着色器和白字裁切几乎原样搬过来；原组件只给了 JSX，没给 GooeyNav.css，外框和标签的样式是按类名自己写的（用浅色主题）。原生这边没有 WebGL 距离场，改用“模糊 + 透明度阈值”的老办法做黏液融合：iOS 用 Canvas 滤镜，安卓 12 以上用 RenderEffect（12 以下水滴不融合），小程序画布没有滤镜，水滴只飞过去、不融合。原版没有震动，这里切换标签时轻震一下（自动演示时不震）。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/GooeyNavBar.swift`：黏液导航栏组件本身

复制到项目里，在页面里写 `GooeyNavBar()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/GooeyNavBar.kt`：黏液导航栏组件本身

复制到项目里，在页面里写 `GooeyNavBar()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/gooey-nav-bar/index.wxml`：结构
- `mini/components/gooey-nav-bar/index.wxss`：样式
- `mini/components/gooey-nav-bar/index.js`：交互和震动
- `mini/components/gooey-nav-bar/index.json`：声明这是一个自定义组件

把 `mini/components/gooey-nav-bar/` 整个文件夹复制到小程序项目的 `components/gooey-nav-bar/`。在要用的页面 .json 里注册 `"usingComponents": { "gooey-nav-bar": "/components/gooey-nav-bar/index" }`，再在 .wxml 里写 `<gooey-nav-bar />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
