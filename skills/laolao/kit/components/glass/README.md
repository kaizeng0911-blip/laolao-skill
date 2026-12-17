# 炫彩卡面（glass）

分类：卡片、选择器
效果：点下面的色块换卡面，轻点卡片换下一套，按住拖动卡片会倾斜

## 设计参数

- **尺寸**：卡宽 min(屏宽 − 44, 420)，高 = 宽 × 0.62，圆角 = 宽 × 6.2%；色块直径 44、间距 62，选中圈 52（描边 1.5）；色块中心在卡片下沿往下 46
- **颜色**：四套卡面各 4 个色斑：#1E8C88 #C6D062 #E2A47C #2A7F6E ／ #8DF2D3 #E6F3EC #B7A6CC #D24C9C ／ #8FB8FA #8A66F2 #58F6E8 #F54FB2 ／ #F6CDD6 #DD4A72 #F9B894 #D9C2F0；白字带 14% 黑投影
- **动画**：一轮 5.5 秒：每套停 0.38 秒，再用 0.92 秒从左往右洗成下一套（smootherstep），波峰上一层磨砂白；卡号尾号和余额在 1/1.7 的时间里滚完，选中圈在 1/2.6 的时间里落到位；卡片一直有很轻的摆动，换色时再倾一下
- **手势**：拖动卡片倾斜（位移 / 150，最多 ±0.9 → 14°），松手弹簧（刚度 150、阻尼 13）弹回；拖动不到 8 算轻点，换下一套；点色块换到那一套，之后 3 秒不自动换

震动：iOS（SwiftUI） `.selection`；安卓（Jetpack Compose） `HapticFeedbackConstants.CLOCK_TICK`；微信小程序 `用户换卡面时 wx.vibrateShort({ type: 'light' })`

## 说明

颜色、着色器、时序都照搬参考实现，文字换成中文（余额、卡种）。原版没有震动，这里用户换卡面时轻震一下。卡面是着色器实时画的：iOS 用 Metal，安卓用 AGSL（安卓 13 起，更早的系统会退成三段渐变），小程序用 WebGL。正式用时把自动演示关掉（autoplay 传 false）。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/GlassCardPalette.swift`：炫彩卡面组件本身

复制到项目里，在页面里写 `GlassCardPalette()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/GlassCardPalette.kt`：炫彩卡面组件本身

复制到项目里，在页面里写 `GlassCardPalette()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/glass-card-palette/index.wxml`：结构
- `mini/components/glass-card-palette/index.wxss`：样式
- `mini/components/glass-card-palette/index.js`：交互和震动
- `mini/components/glass-card-palette/index.json`：声明这是一个自定义组件

把 `mini/components/glass-card-palette/` 整个文件夹复制到小程序项目的 `components/glass-card-palette/`。在要用的页面 .json 里注册 `"usingComponents": { "glass-card-palette": "/components/glass-card-palette/index" }`，再在 .wxml 里写 `<glass-card-palette />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
