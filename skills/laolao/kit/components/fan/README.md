# 扇面抽牌（fan）

分类：卡片、滑动、选择器
效果：左右拖动换牌，点哪张就翻到哪张；点正中那张它会跳一下

## 设计参数

- **尺寸**：24 张牌，牌宽 = min(宽, 高×0.62)×0.32，高 = 宽×1.25；弧半径 = 牌宽 ÷ 0.32 × 1.25，圆心在 高×0.64 再往下一个半径
- **圆角**：牌外圈 牌宽×0.09，白边 牌宽×0.034，里圈圆角再小一点
- **颜色**：舞台 紫色竖向渐变 + 中间一团柔光；卡背 白边 + 奶油底，撒满小图标、爱心、开关、四角星、加载点、单选、小按钮，每张随机排布
- **动画**：每张间隔 0.100 弧度，正中两侧再张开 1 格（tanh）；扇面弹簧 自动 210/22.5、手动 150/19；抬牌弹簧 320/19，抬起 牌高×0.47、放大 3%，滑得快时压低 28%；5.5 秒一轮 6→13→8→7→6，停手 2.4 秒后接着自动
- **文字**：「已选：第 N 张」只有数字滚动，往大翻从下往上、往小翻从上往下，9pt、0.26 秒三次缓出

震动：iOS（SwiftUI） `.selection`；安卓（Jetpack Compose） `HapticFeedbackConstants.CLOCK_TICK`；微信小程序 `用手拖动、每换一张牌时 wx.vibrateShort({ type: 'light' })`

## 说明

只有用手拖动时，每换一张牌才轻震一下，自动播放时不震。松手时的落点：iOS 用系统预测，安卓和小程序按速度估算。卡背图案四端用同一套随机数，画出来一样。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/FanDeckPicker.swift`：扇面抽牌组件本身

复制到项目里，在页面里写 `FanDeckPicker()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/FanDeckPicker.kt`：扇面抽牌组件本身

复制到项目里，在页面里写 `FanDeckPicker()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/fan-deck-picker/index.wxml`：结构
- `mini/components/fan-deck-picker/index.wxss`：样式
- `mini/components/fan-deck-picker/index.js`：交互和震动
- `mini/components/fan-deck-picker/index.json`：声明这是一个自定义组件

把 `mini/components/fan-deck-picker/` 整个文件夹复制到小程序项目的 `components/fan-deck-picker/`。在要用的页面 .json 里注册 `"usingComponents": { "fan-deck-picker": "/components/fan-deck-picker/index" }`，再在 .wxml 里写 `<fan-deck-picker />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
