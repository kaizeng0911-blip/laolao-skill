# 睡眠定时滚轮（sleep）

分类：选择器、弹窗、滑动
效果：点右下角的月亮按钮呼出面板，上下拖滚轮选时长，点「开始」后左上角开始倒计时；点面板上方空白处收起

## 设计参数

- **尺寸**：按 390 × 844 的屏幕设计（u = min(宽 / 390, 高 / 844 × 1.05)）；面板高 = 屏高 × 0.64，滚轮行高 37、高亮条宽 = 屏宽 × 0.54；月亮按钮 56 × 56、圆角 17，离右边 50、离底 92；「开始」按钮高 48、左右各留 42
- **颜色**：天空 #03040F → #0A0A2C → #2A1466 → #6A2494 → #8E3AA6；云海 5 层从紫 #4A2390 到蓝 #4C60FF，每层带一圈浅色顶缘；月亮 #F1EEFF；面板 #050509，顶边一条 22% 的 #8E7CFF
- **动画**：手动时两根弹簧：面板 刚度 190、阻尼 23；滚轮 刚度 150、阻尼 21；自动演示用欠阻尼弹簧曲线（阻尼 6.2–6.6、频率 5–6.4）；滚轮是圆柱投影：每格 0.33 弧度，离中间越远越扁、越暗；拉过头有橡皮筋
- **手势**：点月亮按钮开面板；在滚轮附近上下拖（每 37 选一格），松手按速度预估停在哪一格；点上下的行直接跳过去；点「开始」开始倒计时并收起面板；停手 4 秒回到自动演示（5.5 秒一轮）

震动：iOS（SwiftUI） `UISelectionFeedbackGenerator / UIImpactFeedbackGenerator(.light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.CLOCK_TICK / VIRTUAL_KEY`；微信小程序 `滚轮每过一格 wx.vibrateShort({ type: 'light' })，点月亮按钮和「开始」时 wx.vibrateShort({ type: 'medium' })`

## 说明

例子换成白噪音 App 的「睡眠定时」：选好多久后停止播放，倒计时显示在左上角。iOS 照搬参考实现（SwiftUI Canvas + TimelineView 逐帧画），网页、安卓、小程序按同样的时间线和弹簧逐帧画。文字换成中文；原版没有震动，这里滚轮每过一格轻点一下，点月亮按钮和「开始」时轻震。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/SleepTimerWheel.swift`：睡眠定时滚轮组件本身

复制到项目里，在页面里写 `SleepTimerWheel()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/SleepTimerWheel.kt`：睡眠定时滚轮组件本身

复制到项目里，在页面里写 `SleepTimerWheel()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/sleep-timer-wheel/index.wxml`：结构
- `mini/components/sleep-timer-wheel/index.wxss`：样式
- `mini/components/sleep-timer-wheel/index.js`：交互和震动
- `mini/components/sleep-timer-wheel/index.json`：声明这是一个自定义组件

把 `mini/components/sleep-timer-wheel/` 整个文件夹复制到小程序项目的 `components/sleep-timer-wheel/`。在要用的页面 .json 里注册 `"usingComponents": { "sleep-timer-wheel": "/components/sleep-timer-wheel/index" }`，再在 .wxml 里写 `<sleep-timer-wheel />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
