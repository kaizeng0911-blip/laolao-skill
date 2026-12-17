# 长按确认按钮（holdbtn）

分类：按钮
效果：按住按钮 2 秒：颜色从左往右灌满才算确认；中途松手就退回去，轻点不会触发

来源：React Bits「HoldButton」（MIT）· https://reactbits.dev。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：按钮高 50、圆角 14、字 15；按住时缩到 0.97；前沿波浪幅度 6
- **颜色**：底 #EFEBFF、字 #4B3FA8；灌进来的颜色 #A897FF → #7C63E6 → #6C8BFA、白字；光晕 rgba(124, 99, 230, 0.55) 往外扩 14
- **时间**：按住 2 秒线性灌满；松手 0.2 秒 easeOut 退回；确认后 1.2 秒复原；不到 250ms 松手算轻点；手指滑出按钮 10px 外算取消
- **做法**：灌进来的那层铺满整个按钮，用 clip-path: inset(0 (1 − p) × 100% 0 0) 只露左边，所以白字和底下的字严丝合缝；前沿是一串上下流动的半圆

震动：iOS（SwiftUI） `.impact(weight: .light) / .success`；安卓（Jetpack Compose） `HapticFeedbackConstants.VIRTUAL_KEY / CONFIRM`；微信小程序 `按下 wx.vibrateShort({ type: 'light' })，确认 wx.vibrateShort({ type: 'heavy' })`

## 说明

照 React Bits 的「HoldButton」移植（MIT 协议），代码开头写明了出处。按住、松手、轻点、滑出取消、键盘按住空格这几种情况的判断和时长照搬原版；原组件只给了 JSX，没给 HoldButton.css，灌色、波浪和光晕是按类名和变量自己写的。例子做成“清空错题本”。原版没有震动，这里按下时轻震、灌满确认时震两下（自动演示时不震）。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/HoldToConfirmButton.swift`：长按确认按钮组件本身

复制到项目里，在页面里写 `HoldToConfirmButton()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/HoldToConfirmButton.kt`：长按确认按钮组件本身

复制到项目里，在页面里写 `HoldToConfirmButton()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/hold-to-confirm-button/index.wxml`：结构
- `mini/components/hold-to-confirm-button/index.wxss`：样式
- `mini/components/hold-to-confirm-button/index.js`：交互和震动
- `mini/components/hold-to-confirm-button/index.json`：声明这是一个自定义组件

把 `mini/components/hold-to-confirm-button/` 整个文件夹复制到小程序项目的 `components/hold-to-confirm-button/`。在要用的页面 .json 里注册 `"usingComponents": { "hold-to-confirm-button": "/components/hold-to-confirm-button/index" }`，再在 .wxml 里写 `<hold-to-confirm-button />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
