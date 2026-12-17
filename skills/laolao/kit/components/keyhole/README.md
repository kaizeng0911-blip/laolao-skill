# 钥匙孔转场（keyhole）

分类：卡片、滑动
效果：在卡片里往下滑：钥匙孔越变越大，一直钻进门后的夜景，标题升起；往回滑就退出来

来源：Lucian UX/UI Prompt #340（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#340。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：画面 340 × 330、圆角 28；可滚动高度 1000，画面用 sticky 固定；钥匙孔圆心 (170, 140)、圆半径 22、下面梯形宽 18 → 40、高 52
- **颜色**：门 #8C5A3C；夜空 #3B2C7A → #0B0B24；月亮 #FFF3C4 带 #FFE58A 光晕；山 #151135；提示字 #FFE8CC
- **滚动**：进度 p = 滚动距离 ÷ 可滚距离：钥匙孔放大 1 + p² × 24 倍；门模糊 p × 6px；p 过 0.7 门淡出；p 过 0.65 标题升起 20；p 到 0.2 时提示淡完
- **星星**：26 颗随机散在上面 60%，各自 2 秒明暗交替

震动：iOS（SwiftUI） `.impact(weight: .medium)`；安卓（Jetpack Compose） `HapticFeedbackConstants.CONFIRM`；微信小程序 `滑进门里时 wx.vibrateShort({ type: 'medium' })`

## 说明

移植自 Lucian UX/UI Prompt #340「钥匙孔转场」（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。钥匙孔的形状、放大公式、模糊和淡出时机照搬原版，标题换成“门后的夜晚 / 第 3 单元”，可以当新单元的开场。原版用奇偶填充挖钥匙孔，圆和下面梯形重叠的那一小块会被挖两次、露出一条木头，这里改成用遮罩挖，四个版本都改了。原版没有震动，这里自己滑进门里时震两下（自动演示时不震）。小程序画布没有模糊，门只淡出不变糊。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/KeyholeIntro.swift`：钥匙孔转场组件本身

复制到项目里，在页面里写 `KeyholeIntro()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/KeyholeIntro.kt`：钥匙孔转场组件本身

复制到项目里，在页面里写 `KeyholeIntro()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/keyhole-intro/index.wxml`：结构
- `mini/components/keyhole-intro/index.wxss`：样式
- `mini/components/keyhole-intro/index.js`：交互和震动
- `mini/components/keyhole-intro/index.json`：声明这是一个自定义组件

把 `mini/components/keyhole-intro/` 整个文件夹复制到小程序项目的 `components/keyhole-intro/`。在要用的页面 .json 里注册 `"usingComponents": { "keyhole-intro": "/components/keyhole-intro/index" }`，再在 .wxml 里写 `<keyhole-intro />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
