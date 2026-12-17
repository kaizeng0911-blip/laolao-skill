# 长按快捷操作（quick）

分类：弹窗、按钮
效果：长按一个单词，上方弹出操作；点空白处收起

## 设计参数

- **尺寸**：卡片 350×350（按容器短边的 87.5% 缩放）；单词行高 60、间距 4、离卡片边 12；胶囊高 52，在这一行上方 10，按钮 44
- **圆角**：卡片 40，单词行 19，胶囊全圆
- **颜色**：淡紫色卡片；浮起的行是白底加阴影；胶囊近黑 #121317、白色线条图标，收藏点亮成琥珀色 #FFB01F，已掌握是绿色对勾
- **动画**：按下缩到 0.975；按住 0.32 秒后这一行浮起放大到 1.035（弹簧 0.40/0.82），其他行和标题模糊 2.5、透明到 0.34；胶囊从 0.7 倍、下移 8 弹出（0.36/0.80），四个按钮依次晚 0.05 秒；收起 0.42/0.86；按钮按下缩到 0.92
- **手势**：长按 0.32 秒打开，手指移动超过 24 取消；点空白处收起；已掌握、收藏点完 0.5–0.6 秒自动收起；删除后这一行淡出

震动：iOS（SwiftUI） `.impact(weight: .medium)`；安卓（Jetpack Compose） `HapticFeedbackConstants.LONG_PRESS`；微信小程序 `打开时 wx.vibrateShort({ type: 'medium' })，点已掌握 / 收藏时 wx.vibrateShort({ type: 'light' })`

## 说明

打开时中等力度震一下，点「已掌握」「收藏」时再轻轻一下（原版没有震动，这是加上的）。单词内容只是例子，接入时换成自己的列表；演示里的删除 1.6 秒后会放回来，正式用时换成真正删除，并把自动演示关掉（autoplay 传 false）。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/WordQuickActions.swift`：长按快捷操作组件本身

复制到项目里，在页面里写 `WordQuickActions()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/WordQuickActions.kt`：长按快捷操作组件本身

复制到项目里，在页面里写 `WordQuickActions()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/word-quick-actions/index.wxml`：结构
- `mini/components/word-quick-actions/index.wxss`：样式
- `mini/components/word-quick-actions/index.js`：交互和震动
- `mini/components/word-quick-actions/index.json`：声明这是一个自定义组件

把 `mini/components/word-quick-actions/` 整个文件夹复制到小程序项目的 `components/word-quick-actions/`。在要用的页面 .json 里注册 `"usingComponents": { "word-quick-actions": "/components/word-quick-actions/index" }`，再在 .wxml 里写 `<word-quick-actions />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
