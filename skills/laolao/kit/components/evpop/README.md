# 今日不再弹出（evpop）

分类：弹窗、滑动
效果：横着拖活动横幅，再点「今天不再显示」：弹窗缩进右下角的礼物按钮

来源：Lucian UX/UI Prompt #311（MIT，作者 Seokwoooo）· https://lucianlabs.dev/uxui-prompt/#311。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：页面 300 × 480、圆角 32；弹窗左右各留 26、离顶 66、圆角 22；横幅高 300；底部两个按钮高 46；礼物按钮 52，离右下各 16
- **颜色**：遮罩 rgba(10,10,20,0.45)；三张横幅渐变 #F97316 → #E11D48、#6366F1 → #A855F7、#0EA5E9 → #14B8A6；礼物按钮 #F43F5E → #F97316；「明天见～」气泡 #16151B
- **动画**：进店 0.3 秒后弹窗从下 40、0.9 倍弹上来（0.55 秒 cubic-bezier(0.3, 1.4, 0.5, 1)）；横幅每 2.8 秒换一张（0.5 秒），圆点当前那个变宽到 18；收起时 0.55 秒 cubic-bezier(0.6, 0, 0.3, 1) 缩到 8% 飞进礼物按钮，礼物晚 0.45 秒弹出，0.52 秒时跳一下，「明天见～」停 2.2 秒
- **手势**：横幅可以左右拖，拖过 40 换一张；键盘左右键换横幅，Esc 关掉

震动：iOS（SwiftUI） `.impact(weight: .light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.KEYBOARD_TAP`；微信小程序 `收起和再打开时 wx.vibrateShort({ type: 'light' })`

## 说明

移植自 Lucian UX/UI Prompt #311「今日不再弹出活动弹窗」（MIT 协议，作者 Seokwoooo），代码开头保留了原作者的协议注释。动画时间、曲线和横幅配色照搬原版，文字换成中文商城活动。原版没有震动，这里收起和再打开时轻震一下（自动演示时不震）。iOS 用 @AppStorage、小程序用本地存储记下今天关过，安卓留了 hiddenToday 参数给你接自己的存储。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/EPBannerView.swift`：今日不再弹出组件本身

复制到项目里，在页面里写 `EPBannerView()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/EventPopup.kt`：今日不再弹出组件本身

复制到项目里，在页面里写 `EventPopup()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/e-p-banner-view/index.wxml`：结构
- `mini/components/e-p-banner-view/index.wxss`：样式
- `mini/components/e-p-banner-view/index.js`：交互和震动
- `mini/components/e-p-banner-view/index.json`：声明这是一个自定义组件

把 `mini/components/e-p-banner-view/` 整个文件夹复制到小程序项目的 `components/e-p-banner-view/`。在要用的页面 .json 里注册 `"usingComponents": { "e-p-banner-view": "/components/e-p-banner-view/index" }`，再在 .wxml 里写 `<e-p-banner-view />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
