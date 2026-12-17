# 刮刮卡（scratch）

分类：卡片、滑动
效果：按住在银色区域来回擦，刮开一半多结果就会弹出来；点“换一张”再刮

来源：Lucian UX/UI Prompt #320（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#320。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：外框 340 × 340、圆角 30；票面 280 × 230、圆角 20；刮奖区 240 × 150、圆角 14；笔宽 26 圆头
- **颜色**：底 #FFF3BF → #FFD8A8 径向渐变；票头 #FF922B / #FD7E14 斜条纹；涂层 #CED4DA → #F1F3F5 → #ADB5BD → #DEE2E6 + 斜纹；奖品字 #E8590C
- **动画**：刮的地方飞出 3 片碎屑（0.7 秒往下落、转 200°）；刮开超过 55% 涂层 0.5 秒淡掉，奖品字从 0.4 倍弹回原大，0.6 秒 cubic-bezier(0.3, 1.8, 0.5, 1)；中奖时 26 片彩纸往四周飞，1.2 秒
- **键盘**：刮奖区聚焦时按 Enter 或空格直接刮开

震动：iOS（SwiftUI） `.selection / .success`；安卓（Jetpack Compose） `HapticFeedbackConstants.CLOCK_TICK / CONFIRM`；微信小程序 `刮的时候 wx.vibrateShort({ type: 'light' })，中奖 wx.vibrateLong()`

## 说明

移植自 Lucian UX/UI Prompt #320「刮刮卡」（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。涂层的样子、笔宽、55% 掀开的阈值和弹出、彩纸动画都照搬原版，奖品换成主题皮肤、贴纸、徽章（网站不收费，奖品里没有会员和折扣）。原版没有震动，这里刮的时候沙沙地轻震，中奖时连震三下、没中轻震一下（自动演示时不震）。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/ScratchTicket.swift`：刮刮卡组件本身

复制到项目里，在页面里写 `ScratchTicket()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/ScratchTicket.kt`：刮刮卡组件本身

复制到项目里，在页面里写 `ScratchTicket()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/scratch-ticket/index.wxml`：结构
- `mini/components/scratch-ticket/index.wxss`：样式
- `mini/components/scratch-ticket/index.js`：交互和震动
- `mini/components/scratch-ticket/index.json`：声明这是一个自定义组件

把 `mini/components/scratch-ticket/` 整个文件夹复制到小程序项目的 `components/scratch-ticket/`。在要用的页面 .json 里注册 `"usingComponents": { "scratch-ticket": "/components/scratch-ticket/index" }`，再在 .wxml 里写 `<scratch-ticket />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
