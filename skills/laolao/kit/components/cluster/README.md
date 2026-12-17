# 圆点团变形（cluster）

分类：加载、卡片
效果：不用碰它也会自己变；手指按住，附近的圆点会被推开，点一下有一圈涟漪

## 设计参数

- **尺寸**：280 个正圆挤在一个大圆里，大圆半径 = 屏幕短边 × 0.455（轻轻呼吸 ±1.2%），圆心在屏高 47% 处；圆点从 0.215 到 0.010 个半径五档大小，互相留 0.006 的缝
- **颜色**：三套配色轮换：余烬（米色底 #FFF0DC，藏青 / 珊瑚 / 白 / 橙黄）、暮色（灰紫底 #C7C4D4，深紫 / 亮紫 / 浅紫）、花瓣（浅蓝底 #E3EDF6，粉蓝 / 奶黄 / 粉 / 薄荷）
- **动画**：每 1.8 秒换一次：停 0.95 秒，再用欠阻尼弹簧（1 − e^(−6.2p)·cos 8.4p，0.5 秒）走弧线到新位置，路上被挤扁 30%；从中心往外错峰出发；背景色 0.42 秒渐变；底部三个小圆点和配色名跟着切换
- **手势**：按住：附近的圆点被推开、缩小（0.18 秒用力，松手后慢慢恢复）；点一下：从手指处扩散一圈涟漪，1.4 秒消失

震动：iOS（SwiftUI） `UIImpactFeedbackGenerator(.soft)`；安卓（Jetpack Compose） `HapticFeedbackConstants.VIRTUAL_KEY`；微信小程序 `手指按下时 wx.vibrateShort({ type: 'light' })`

## 说明

可以当启动页、加载页或主题切换的背景，配色名换成自己的主题名即可。圆点的三套布局由固定种子的随机数生成，iOS 和安卓现场算，网页和小程序直接用算好的结果，三端一样。原版没有震动，这里手指按下时轻震。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/CirclePackingMorph.swift`：圆点团变形组件本身

复制到项目里，在页面里写 `CirclePackingMorph()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/CirclePackingMorph.kt`：圆点团变形组件本身

复制到项目里，在页面里写 `CirclePackingMorph()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/circle-packing-morph/index.wxml`：结构
- `mini/components/circle-packing-morph/index.wxss`：样式
- `mini/components/circle-packing-morph/index.js`：交互和震动
- `mini/components/circle-packing-morph/index.json`：声明这是一个自定义组件

把 `mini/components/circle-packing-morph/` 整个文件夹复制到小程序项目的 `components/circle-packing-morph/`。在要用的页面 .json 里注册 `"usingComponents": { "circle-packing-morph": "/components/circle-packing-morph/index" }`，再在 .wxml 里写 `<circle-packing-morph />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
