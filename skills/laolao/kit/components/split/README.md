# 分屏弹性双页（split）

分类：滑动、卡片
效果：按住屏幕往下拖，一周的日期条会拉成整月（在首页往下拖会直接切到日历）；点一下展开 / 收起，点底栏的首页回去

## 设计参数

- **尺寸**：按 393 × 852 的屏幕设计；两张纸离屏幕边 5、圆角 42；首页时缝宽 7，日历时缝宽 58，缝里的「新建预约」按钮高 42；日期行高 44，整月 5 行
- **颜色**：墨色底 #090A0E，纸 #FBF9F6；强调色珊瑚橙 #FF5D3C，配色青 #12B08F / 琥珀 #F6A724 / 紫 #7D5DFB / 蓝 #2F95FB；按钮深灰 #1D1F25
- **动画**：两根弹簧：换页 刚度 210、阻尼比 0.68；展开 刚度 190、阻尼比 0.5（拖动时 900 / 1，脚本演示时 800 / 1）；拉过头有橡皮筋（0.3 × (1 − e^(−2.2d))）；缝变宽时按钮被压扁再撑开
- **手势**：上下拖：位移 / 176 就是展开量，松手按「位移 + 0.2 秒惯性」判断停在一周还是整月；在首页往下拖会先切到日历再展开；点底栏第 1 / 2 格切页；停手 3 秒回到自动演示（5.5 秒一轮）

震动：iOS（SwiftUI） `UIImpactFeedbackGenerator(.light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.VIRTUAL_KEY`；微信小程序 `切页、展开 / 收起时 wx.vibrateShort({ type: 'light' })`

## 说明

例子换成预约 App「日程本」：首页和日历两张纸共用一条会弹的缝，切到日历时缝变宽、长出「新建预约」，往下拖缝就把一周拉成整月。iOS 照搬参考实现（SwiftUI + CADisplayLink），网页、安卓、小程序按同样的弹簧逐帧画。文字和人名换成中文；原版没有震动，这里切页和展开 / 收起时轻震。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/SplitDualSheet.swift`：分屏弹性双页组件本身

复制到项目里，在页面里写 `SplitDualSheet()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/SplitDualSheet.kt`：分屏弹性双页组件本身

复制到项目里，在页面里写 `SplitDualSheet()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/split-dual-sheet/index.wxml`：结构
- `mini/components/split-dual-sheet/index.wxss`：样式
- `mini/components/split-dual-sheet/index.js`：交互和震动
- `mini/components/split-dual-sheet/index.json`：声明这是一个自定义组件

把 `mini/components/split-dual-sheet/` 整个文件夹复制到小程序项目的 `components/split-dual-sheet/`。在要用的页面 .json 里注册 `"usingComponents": { "split-dual-sheet": "/components/split-dual-sheet/index" }`，再在 .wxml 里写 `<split-dual-sheet />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
