# 语言选择（langpick）

分类：选择器、弹窗
效果：点地球仪按钮选一种语言：列表弹出来，选中后地球仪转一下、按钮上的字换掉

来源：Lucian UX/UI Prompt #448（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#448。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：按钮高 44、全圆角，左内边距 10、右 12，地球仪 22；列表宽 212、圆角 16、内边距 6，离按钮 10；每行高 38、圆角 10
- **颜色**：按钮和列表白底、描边 rgba(22,21,27,0.17)；地球仪和对勾紫色 #6A57F2；语言代码灰色 #8E8A97；悬停或键盘选中的行 #F5F3EF
- **动画**：列表 0.55 秒 cubic-bezier(0.34, 1.45, 0.64, 1) 从 0.3 倍弹出（收起 0.25 秒），每行晚 30 毫秒依次落下；选中后地球经线 0.9 秒滑过 16、整只斜 -24° 放大 1.12 再弹回；按钮上旧字往上淡出、新字从下面弹上来，宽度 0.45 秒跟着变；箭头翻转 180°
- **键盘**：按钮上按上下键打开；列表里上下键移动、Home / End 跳到头尾、回车或空格选中、Esc 关掉回到按钮；点外面也会关

震动：iOS（SwiftUI） `.selection`；安卓（Jetpack Compose） `HapticFeedbackConstants.CLOCK_TICK`；微信小程序 `选中新语言时 wx.vibrateShort({ type: 'light' })`

## 说明

移植自 Lucian UX/UI Prompt #448「语言选择」（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。动画时间和曲线照搬原版，默认语言改成简体中文，五种语言用各自的文字写。原版没有震动，这里选中新语言时轻震一下（自动演示时不震）。正式用时在选中时切换你自己的界面语言。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/LanguagePicker.swift`：语言选择组件本身

复制到项目里，在页面里写 `LanguagePicker()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/LanguagePicker.kt`：语言选择组件本身

复制到项目里，在页面里写 `LanguagePicker()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/language-picker/index.wxml`：结构
- `mini/components/language-picker/index.wxss`：样式
- `mini/components/language-picker/index.js`：交互和震动
- `mini/components/language-picker/index.json`：声明这是一个自定义组件

把 `mini/components/language-picker/` 整个文件夹复制到小程序项目的 `components/language-picker/`。在要用的页面 .json 里注册 `"usingComponents": { "language-picker": "/components/language-picker/index" }`，再在 .wxml 里写 `<language-picker />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
