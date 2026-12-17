# 连胜火焰（streakflame）

分类：按钮、卡片
效果：点“今天学完了”打卡：火苗蹿一下再稳定大一号，连续天数加 1；七天打满会亮出徽章

来源：Lucian UX/UI Prompt #379（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#379。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：外框 340 × 340、圆角 30；火苗画布 120 × 144，三层：外 40 × 126、中 28 × 88、芯 15 × 48；打卡格 30 圆形，七格平分
- **颜色**：底 #3B1F0E → #170B05；外层火 #FF7A1A → #F5462A → #D9262B、中层 #FFC24A → #FF8A1F、芯 #FFFBEA → #FFE27A；打勾格 #FF922B → #F03E3E；数字 #FFA94D；徽章 #FFD43B
- **动画**：每层火苗按 6 个高度比例点取轮廓，两道正弦让尖端左右摇、边缘抖，三层相位不同；打卡时火苗宽 8%、高 20% 蹿起再慢慢落回；整体按本周打卡天数放大（0.8 + 天数 × 0.05，0.6 秒回弹）；火星 2–7 颗往上飘
- **打卡**：勾从 0.3 倍弹进格子（0.45 秒 cubic-bezier(0.3, 1.8, 0.5, 1)）；数字一列往上滚一格（0.5 秒）；七格满时徽章转正弹出

震动：iOS（SwiftUI） `.impact(weight: .medium) / .success`；安卓（Jetpack Compose） `HapticFeedbackConstants.KEYBOARD_TAP / CONFIRM`；微信小程序 `打卡 wx.vibrateShort({ type: 'medium' })，整周打满 wx.vibrateLong()`

## 说明

移植自 Lucian UX/UI Prompt #379「连胜火焰」（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。三层火苗的轮廓公式、蹿起和放大的比例照搬原版，文案换成“天连续学习”“今天学完了”，星期换成中文。原版没有震动，这里打卡时震两下，整周打满连震三下（自动演示时不震）。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/StreakFlame.swift`：连胜火焰组件本身

复制到项目里，在页面里写 `StreakFlame()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/StreakFlame.kt`：连胜火焰组件本身

复制到项目里，在页面里写 `StreakFlame()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/streak-flame/index.wxml`：结构
- `mini/components/streak-flame/index.wxss`：样式
- `mini/components/streak-flame/index.js`：交互和震动
- `mini/components/streak-flame/index.json`：声明这是一个自定义组件

把 `mini/components/streak-flame/` 整个文件夹复制到小程序项目的 `components/streak-flame/`。在要用的页面 .json 里注册 `"usingComponents": { "streak-flame": "/components/streak-flame/index" }`，再在 .wxml 里写 `<streak-flame />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
