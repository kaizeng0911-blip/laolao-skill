# 左滑单词条（swipeword）

分类：滑动、卡片
效果：单词往左滑露出「收藏」「斩」；一口气滑到底直接斩掉

## 设计参数

- **尺寸**：行高 64、圆角 16、行间距 8；两个按钮各宽 80，打开时露出 160
- **颜色**：底 #18181B，行 #27272A，文字 #F5F5F5；「斩」#E5484D，「收藏」#3F3F46
- **动画**：松手停到打开位置带一点回弹（bounce 0.2）；斩掉时 0.2 秒滑出，再 0.2 秒收起这一行
- **手势**：左滑跟手；拉过 160 之后阻力 0.55；手指走过整行 60% 时「斩」撑满整行并轻震，松手就斩；没滑到 80 就弹回；竖着滑不拦截，列表照常滚动

震动：iOS（SwiftUI） `.impact(weight: .medium)`；安卓（Jetpack Compose） `HapticFeedbackConstants.CONFIRM`；微信小程序 `滑过 60% 时 wx.vibrateShort({ type: 'light' })，斩掉时 wx.vibrateShort({ type: 'medium' })`

## 说明

参考 SwipeRow 的参数（双按钮抽屉、actionWidth 80、resistance 0.55、commitAt 0.6、fullSwipe、collapse 200ms、snapBounce 0.2），换成背单词的场景：「斩」= 已掌握移出列表，「收藏」= 加进生词本。iOS 直接用系统的 swipeActions（自带滑到底执行），手感和系统邮件一样。原版没有震动，这里滑过 60% 时轻震、斩掉时再震一下。网页演示没人碰时会自己滑开、斩掉一行，正式用时删掉代码末尾那一段。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/SwipeWordList.swift`：左滑单词条组件本身

复制到项目里，在页面里写 `SwipeWordList()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/SwipeWordList.kt`：左滑单词条组件本身

复制到项目里，在页面里写 `SwipeWordList()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/swipe-word-list/index.wxml`：结构
- `mini/components/swipe-word-list/index.wxss`：样式
- `mini/components/swipe-word-list/index.js`：交互和震动
- `mini/components/swipe-word-list/index.json`：声明这是一个自定义组件

把 `mini/components/swipe-word-list/` 整个文件夹复制到小程序项目的 `components/swipe-word-list/`。在要用的页面 .json 里注册 `"usingComponents": { "swipe-word-list": "/components/swipe-word-list/index" }`，再在 .wxml 里写 `<swipe-word-list />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
