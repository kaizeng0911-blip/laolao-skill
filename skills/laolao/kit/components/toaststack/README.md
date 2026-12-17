# 堆叠提示条（toaststack）

分类：弹窗、滑动
效果：多点几次「保存」叠成一摞，鼠标移上去展开；往旁边一甩就关掉

来源：Lucian UX/UI Prompt #435（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#435。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：提示条 296 × 56、圆角 16、展开时间距 8；收起时后面每张上移 11、缩小 5.5%，最多 3 张；底部进度条高 2
- **颜色**：页面 #F4F2EE，提示条白底；对勾圆 #119C72，「撤销」按钮 #F5F3EF，文字 #16151B，× 和撤销后的进度条 #8E8A97
- **动画**：弹出、排位 0.62 秒 cubic-bezier(0.3, 1.42, 0.52, 1)，从下方 84 处、0.9 倍升上来；对勾 0.22 秒后用 0.4 秒画出；4.5 秒自动消失（撤销后再 2 秒）；关掉时下沉 14 淡出 0.26 秒，甩掉时按速度飞出 0.16–0.32 秒并转 6°
- **手势**：鼠标移上去 / 键盘焦点进来展开并暂停倒计时（手机上改成长按）；横着拖超过 80 或快于 0.6 像素/毫秒就甩掉；Esc 关掉当前这张

震动：iOS（SwiftUI） `.impact(weight: .light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.KEYBOARD_TAP`；微信小程序 `保存和甩掉时 wx.vibrateShort({ type: 'light' })`

## 说明

移植自 Lucian UX/UI Prompt #435（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。网页版照搬原版的叠放、展开、甩掉和撤销逻辑，文字换成中文。手机上没有悬停，iOS、安卓、小程序改成长按展开。原版没有震动，这里保存和甩掉时轻震一下。网页演示没人碰时会自己隔一会儿「保存」一次，正式用时删掉代码末尾那一段。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/ToastStackDemo.swift`：堆叠提示条组件本身

复制到项目里，在页面里写 `ToastStackDemo()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/ToastStackDemo.kt`：堆叠提示条组件本身

复制到项目里，在页面里写 `ToastStackDemo()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/toast-stack-demo/index.wxml`：结构
- `mini/components/toast-stack-demo/index.wxss`：样式
- `mini/components/toast-stack-demo/index.js`：交互和震动
- `mini/components/toast-stack-demo/index.json`：声明这是一个自定义组件

把 `mini/components/toast-stack-demo/` 整个文件夹复制到小程序项目的 `components/toast-stack-demo/`。在要用的页面 .json 里注册 `"usingComponents": { "toast-stack-demo": "/components/toast-stack-demo/index" }`，再在 .wxml 里写 `<toast-stack-demo />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
