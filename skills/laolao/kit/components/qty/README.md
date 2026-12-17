# 数量步进器（qty）

分类：按钮
效果：点 − / + 改张数，胶囊会往按的那一侧歪一下，小计像里程表一样滚

## 设计参数

- **尺寸**：票卡 346 × 346，圆角 36；步进器胶囊 152 × 58，两个圆钮 44，中间数字格 50
- **圆角**：胶囊、圆钮全圆；日期块 17
- **颜色**：胶囊 #7C3AED → #A855F7 → #D946EF 斜向渐变，上半一层 12% 白高光；卡片白底，左上角淡紫 #EDE5FF 径向光；字 #141518
- **动画**：按下 0.11 秒 easeOut：歪 3.2°、绕竖轴 13°、往那侧拉长 2.2% 压扁 1.2%，按钮缩到 0.9；松手弹簧 0.40 / 0.80 回正。数字往变化方向滚 19（缩放 0.74、模糊 2.4），弹簧 0.38 / 0.82；小计每往左一位晚 0.035 秒，宽度变化弹簧 0.36 / 0.86
- **手势**：数量 1–8，到头时那一侧的符号变淡到 32%；演示 5.5 秒一轮（+3 再 −3），用户碰过停 3 秒

震动：iOS（SwiftUI） `.impact(weight: .light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.VIRTUAL_KEY`；微信小程序 `用户每点一次成功 wx.vibrateShort({ type: 'light' })`

## 说明

颜色从参考实现换成了网站的紫色系，例子改成演出购票（单价 ¥68）。原版没有震动，这里每次用户点按成功轻震一下，自动演示不震。正式用时把自动演示关掉（autoplay 传 false），单价、上下限按自己的商品改。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/TicketStepper.swift`：数量步进器组件本身

复制到项目里，在页面里写 `TicketStepper()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/TicketStepper.kt`：数量步进器组件本身

复制到项目里，在页面里写 `TicketStepper()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/ticket-stepper/index.wxml`：结构
- `mini/components/ticket-stepper/index.wxss`：样式
- `mini/components/ticket-stepper/index.js`：交互和震动
- `mini/components/ticket-stepper/index.json`：声明这是一个自定义组件

把 `mini/components/ticket-stepper/` 整个文件夹复制到小程序项目的 `components/ticket-stepper/`。在要用的页面 .json 里注册 `"usingComponents": { "ticket-stepper": "/components/ticket-stepper/index" }`，再在 .wxml 里写 `<ticket-stepper />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
