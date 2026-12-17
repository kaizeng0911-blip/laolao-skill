# 五种下划线（underline）

分类：导航、按钮
效果：鼠标放到每个链接上（手机上点一下）：五种下划线动法各不相同

来源：Lucian UX/UI Prompt #373（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#373。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：卡片 340、圆角 30；链接字 30、粗 850；下划线粗 3、离字底 2
- **颜色**：下划线 #7C63E6（原版 #5B4CF0），交叉那条 #F06595；卡片 #FFFDF7
- **五种**：①从左划进来、收回时往右划走 0.35 秒 cubic-bezier(0.6, 0, 0.2, 1)；②从中间展开 0.4 秒回弹；③直线淡出、波浪淡入并往左流动（1 秒一周期）；④两条 2px 线一上一下反方向交叉划过 0.45 秒；⑤6px 圆点弹开拉成整条线 0.5 秒 cubic-bezier(0.3, 1.6, 0.5, 1)
- **触发**：悬停和键盘焦点（:focus-visible）都会触发；加了 .is-on 让手机上点一下也能亮

震动：iOS（SwiftUI） `.selection`；安卓（Jetpack Compose） `HapticFeedbackConstants.CLOCK_TICK`；微信小程序 `点链接时 wx.vibrateShort({ type: 'light' })`

## 说明

移植自 Lucian UX/UI Prompt #373「五种下划线」（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。五种动法的时长和曲线照搬原版，菜单换成网站的栏目名。原版只靠悬停，手机上没法看，这里加了点一下亮起（.is-on）；原版没有震动，这里点链接时轻震一下（自动演示时不震）。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/UnderlineMenu.swift`：五种下划线组件本身

复制到项目里，在页面里写 `UnderlineMenu()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/UnderlineMenu.kt`：五种下划线组件本身

复制到项目里，在页面里写 `UnderlineMenu()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/underline-menu/index.wxml`：结构
- `mini/components/underline-menu/index.wxss`：样式
- `mini/components/underline-menu/index.js`：交互和震动
- `mini/components/underline-menu/index.json`：声明这是一个自定义组件

把 `mini/components/underline-menu/` 整个文件夹复制到小程序项目的 `components/underline-menu/`。在要用的页面 .json 里注册 `"usingComponents": { "underline-menu": "/components/underline-menu/index" }`，再在 .wxml 里写 `<underline-menu />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
