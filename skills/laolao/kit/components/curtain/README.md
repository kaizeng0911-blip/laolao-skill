# 幕布转场（curtain）

分类：导航、弹窗
效果：点顶部菜单的另一页：彩色幕布从下面升起盖住屏幕、浮出页名，再往上掀走露出新页

来源：Lucian UX/UI Prompt #321（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#321。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：画面 340 × 340、圆角 30；菜单按钮字 11、左右内边距 11；页面大标题 26、图片高 118、圆角 16
- **颜色**：幕布 #9A82F5 → #6C8BFA（原版 #E2725B 陶土红）；小标题 #7C63E6；菜单标记 #22201C；底 #FBF7F2
- **时间线**：幕布 0.5 秒从下往上盖住（cubic-bezier(0.7, 0, 0.2, 1)），晚 0.25 秒浮出页名；0.52 秒时换内容；再过 0.38 秒幕布 0.55 秒往上掀走；新页小标题 / 大标题 / 图片分别晚 0.05 / 0.12 / 0.22 秒升起 18（0.7 秒 cubic-bezier(0.2, 0.8, 0.2, 1)）
- **菜单**：当前位置的黑色标记 0.45 秒 cubic-bezier(0.3, 1.3, 0.5, 1) 滑过去，宽度跟着变

震动：iOS（SwiftUI） `.impact(weight: .light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.KEYBOARD_TAP`；微信小程序 `换页时 wx.vibrateShort({ type: 'light' })`

## 说明

移植自 Lucian UX/UI Prompt #321「幕布转场」（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。幕布、页名和内容依次升起的时间线照搬原版，页面换成网站的栏目，幕布颜色换成网站的紫蓝渐变。原版没有震动，这里点菜单换页时轻震一下（自动演示时不震）。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/CurtainTransitionDemo.swift`：幕布转场组件本身

复制到项目里，在页面里写 `CurtainTransitionDemo()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/CurtainTransitionDemo.kt`：幕布转场组件本身

复制到项目里，在页面里写 `CurtainTransitionDemo()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/curtain-transition-demo/index.wxml`：结构
- `mini/components/curtain-transition-demo/index.wxss`：样式
- `mini/components/curtain-transition-demo/index.js`：交互和震动
- `mini/components/curtain-transition-demo/index.json`：声明这是一个自定义组件

把 `mini/components/curtain-transition-demo/` 整个文件夹复制到小程序项目的 `components/curtain-transition-demo/`。在要用的页面 .json 里注册 `"usingComponents": { "curtain-transition-demo": "/components/curtain-transition-demo/index" }`，再在 .wxml 里写 `<curtain-transition-demo />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
