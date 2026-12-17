# 液态底栏（liquid）

分类：按钮、选择器
效果：点底栏的标签看选中块拉丝，点左边的放大镜，液体漫过去变成搜索框，再点 × 收回

## 设计参数

- **尺寸**：底栏宽 min(屏宽 − 44, 356)（不小于 280）、高 52，离底 34；搜索珠 52 × 52，和标签之间留 12；选中块内缩 5，拉伸时再缩 3.6
- **颜色**：液体 #2A2A32 → #1B1B20 竖向渐变，上缘 16% 白色亮边，下面压 55% 黑色软阴影；选中块白 17% → 10%；三个标签的强调色 (0.45,0.52,1) / (1,0.46,0.58) / (0.32,0.9,0.74)，背后的光晕跟着变
- **动画**：选中块：前沿弹簧 0.34 / 0.80 冲过去，后沿 0.58 / 0.66 被拖着走；展开：搜索珠右沿 0.46 / 0.70 漫过去，标签左沿 0.68 / 0.74 再松开，中间冒一颗液珠（最大半径 11）；收起：0.44 / 0.72 和 0.66 / 0.72；液体靠近就融合（相当于 6.5 模糊 + 50% 阈值）
- **手势**：点标签切换；点放大镜展开并能直接输入；点 × 收回、清空；用户碰过 3.2 秒内自动演示不动

震动：iOS（SwiftUI） `.selection / .impact(weight: .light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.CLOCK_TICK`；微信小程序 `切换标签、展开 / 收起搜索时 wx.vibrateShort({ type: 'light' })`

## 说明

参考实现是一个搜索栏，这里按你的要求做成贴底的导航栏：说明文字挪到上面，上方加了一页跟着标签变的内容（只是示意）。颜色、弹簧和几何照搬原版，文字换成中文。原版没有震动，这里切换、展开时轻震一下。小程序版只演示动效（不能真的输入），要输入可以在输入区上盖一个 <input>。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/LiquidTabBar.swift`：液态底栏组件本身

复制到项目里，在页面里写 `LiquidTabBar()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/LiquidTabBar.kt`：液态底栏组件本身

复制到项目里，在页面里写 `LiquidTabBar()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/liquid-tab-bar/index.wxml`：结构
- `mini/components/liquid-tab-bar/index.wxss`：样式
- `mini/components/liquid-tab-bar/index.js`：交互和震动
- `mini/components/liquid-tab-bar/index.json`：声明这是一个自定义组件

把 `mini/components/liquid-tab-bar/` 整个文件夹复制到小程序项目的 `components/liquid-tab-bar/`。在要用的页面 .json 里注册 `"usingComponents": { "liquid-tab-bar": "/components/liquid-tab-bar/index" }`，再在 .wxml 里写 `<liquid-tab-bar />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
