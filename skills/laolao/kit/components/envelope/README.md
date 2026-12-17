# 信封留言表单（envelope）

分类：卡片、按钮
效果：三格都填上再点发送，表单会折成信封、盖上火漆飞走；空着发它会晃一下

来源：Lucian UX/UI Prompt #428（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#428。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：表单宽 284、圆角 20、内边距 16；名字和邮箱并排，留言框高 66；输入格高 36、圆角 10；发送按钮高 40、圆角 11；信封 132 × 90、圆角 8
- **颜色**：页面 #F4F2EE、表单白底、输入格 #F5F3EF；聚焦紫色 #6A57F2、出错红色 #D93A55；信封纸色 #FFF4E2，两侧 #F7E6C8、封盖 #F1D9AE，火漆红 #E5484D；已发送的圆圈和对勾 #119C72
- **动画**：发送后 0.45 秒开始折：0.55 秒 cubic-bezier(0.3, 1.25, 0.45, 1) 缩成信封；封盖从翻开 178° 在 0.55 秒后合上（0.55 秒弹性）；火漆 1 秒时弹出（0.45 秒，转 -30° → 0）；1.9 秒信封往右上飞走（0.8 秒，转 -18°、缩到 0.55）；2.55 秒出现「已发送」，圆圈 0.6 秒画完、对勾晚 0.55 秒画出
- **校验**：名字不能空、邮箱要像样、留言至少 2 个字；不通过时表单 0.42 秒左右晃（±5），出错的格子描红

震动：iOS（SwiftUI） `.impact(weight: .light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.KEYBOARD_TAP`；微信小程序 `火漆盖上时 wx.vibrateShort({ type: 'light' })，出错 wx.vibrateLong()`

## 说明

移植自 Lucian UX/UI Prompt #428「咨询表单」（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。折信封、合封盖、盖火漆、飞走的时间点和曲线照搬原版，文字换成中文。原版没有震动，这里火漆盖上时轻震一下，出错时连震两下（自动演示时不震）。正式用时把发送换成你自己的接口。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/EnvelopeContactForm.swift`：信封留言表单组件本身

复制到项目里，在页面里写 `EnvelopeContactForm()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/EnvelopeContactForm.kt`：信封留言表单组件本身

复制到项目里，在页面里写 `EnvelopeContactForm()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/envelope-contact-form/index.wxml`：结构
- `mini/components/envelope-contact-form/index.wxss`：样式
- `mini/components/envelope-contact-form/index.js`：交互和震动
- `mini/components/envelope-contact-form/index.json`：声明这是一个自定义组件

把 `mini/components/envelope-contact-form/` 整个文件夹复制到小程序项目的 `components/envelope-contact-form/`。在要用的页面 .json 里注册 `"usingComponents": { "envelope-contact-form": "/components/envelope-contact-form/index" }`，再在 .wxml 里写 `<envelope-contact-form />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
