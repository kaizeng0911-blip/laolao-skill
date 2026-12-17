# 登机牌（boarding）

分类：卡片、滑动
效果：鼠标移到登机牌上看它倾斜反光，再把右边的座位存根往外拖，撕下来

来源：Lucian UX/UI Prompt #461（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#461。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：整张 288 × 148、圆角 16；主体 202、存根 86，齿孔两端各挖一个半径 9 的半圆；机场代码 28 号字，座位 25 号字；条形码 58 × 30
- **颜色**：主体白色、存根 #F3F1FF；座位号和小飞机紫色 #6A57F2；角标是一圈彩虹渐变（#B7A4FF → #7DD3FC → #86EFAC → #FDE68A → #F9A8D4）；全息光带粉、蓝、青三色半透明
- **动画**：每个数值都是弹簧：倾斜（刚度 110、阻尼 15，上下最多 9°、左右 12°），卡身左挪（170 / 13），存根（240 / 14，按住时 1400 / 62 紧紧跟手）。三层内容按 1.5 / 3.5 / 2 的深度错开漂移，小飞机跟着挪 7、转 9°；光泽 0.45 秒淡入
- **手势**：存根往右下拉（横向 × 0.8 + 竖向 × 0.6）超过 50 就撕开，停到卡片旁 (14, 16) 转 -4°，卡身同时往左让 9；没拉够松手会弹回；撕下后拖回 34 以内就装回去。直接点存根也能撕下 / 装回

震动：iOS（SwiftUI） `.impact(weight: .medium)`；安卓（Jetpack Compose） `HapticFeedbackConstants.LONG_PRESS`；微信小程序 `撕开时 wx.vibrateShort({ type: 'medium' })`

## 说明

移植自 Lucian UX/UI Prompt #461「登机牌」（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。弹簧参数、图层深度、撕开的阈值照搬原版，航线换成上海浦东飞三亚。手机上没有悬停，iOS、安卓和小程序改成手指按住移动时倾斜。原版没有震动，这里撕开时震一下（自动演示时不震）。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/BoardingPassCard.swift`：登机牌组件本身

复制到项目里，在页面里写 `BoardingPassCard()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/BoardingPassCard.kt`：登机牌组件本身

复制到项目里，在页面里写 `BoardingPassCard()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/boarding-pass-card/index.wxml`：结构
- `mini/components/boarding-pass-card/index.wxss`：样式
- `mini/components/boarding-pass-card/index.js`：交互和震动
- `mini/components/boarding-pass-card/index.json`：声明这是一个自定义组件

把 `mini/components/boarding-pass-card/` 整个文件夹复制到小程序项目的 `components/boarding-pass-card/`。在要用的页面 .json 里注册 `"usingComponents": { "boarding-pass-card": "/components/boarding-pass-card/index" }`，再在 .wxml 里写 `<boarding-pass-card />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
