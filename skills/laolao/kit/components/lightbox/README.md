# 缩略图放大查看（lightbox）

分类：卡片、弹窗、滑动
效果：点一张照片放大；在大图里双击放大、横着拖换照片、往下拖关掉（键盘：Enter 打开、方向键换、Esc 关）

来源：Lucian UX/UI Prompt #061（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#061。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：卡片 340 × 480、圆角 30；两列网格、一行 92、间距 8，第 1、4、5 张占两行；缩略图圆角 18；关闭按钮 42 圆形
- **动画**：查看器从缩略图的位置和大小长到整张卡片，0.52 秒 cubic-bezier(0.2, 0.8, 0.2, 1)，圆角 18 → 30；背后的黑色遮罩 0.45 秒淡入；标题和关闭按钮等长完再 0.3 秒淡入
- **手势**：双击放大 2 倍（滚轮 1–3 倍），放大后拖动是平移；横着拖超过 70 换照片，新照片从 40 像素外滑进来 0.42 秒；往下拖时图片跟着下移、缩小、遮罩变淡，超过 110 关掉，不够就 0.4 秒 cubic-bezier(0.34, 1.4, 0.64, 1) 弹回
- **颜色**：遮罩 #07070C；按钮和页码底 rgba(0, 0, 0, 0.4)、白字

震动：iOS（SwiftUI） `.impact(weight: .light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.KEYBOARD_TAP`；微信小程序 `放大、换照片时 wx.vibrateShort({ type: 'light' })`

## 说明

移植自 Lucian UX/UI Prompt #061「缩略图放大查看」（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。网格、放大和收回的时间曲线、所有手势的阈值都照搬原版，照片说明换成中文。原版没有震动，这里放大时、换照片时轻震一下（自动演示时不震）。iOS 用 matchedGeometryEffect、安卓用 SharedTransitionLayout 做从缩略图长大的效果，原生版只放了 4 张例子图。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/ThumbnailLightbox.swift`：缩略图放大查看组件本身

复制到项目里，在页面里写 `ThumbnailLightbox()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/ThumbnailLightbox.kt`：缩略图放大查看组件本身

复制到项目里，在页面里写 `ThumbnailLightbox()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/thumbnail-lightbox/index.wxml`：结构
- `mini/components/thumbnail-lightbox/index.wxss`：样式
- `mini/components/thumbnail-lightbox/index.js`：交互和震动
- `mini/components/thumbnail-lightbox/index.json`：声明这是一个自定义组件

把 `mini/components/thumbnail-lightbox/` 整个文件夹复制到小程序项目的 `components/thumbnail-lightbox/`。在要用的页面 .json 里注册 `"usingComponents": { "thumbnail-lightbox": "/components/thumbnail-lightbox/index" }`，再在 .wxml 里写 `<thumbnail-lightbox />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
