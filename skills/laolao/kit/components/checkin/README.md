# 打卡日历（checkin）

分类：卡片、选择器
效果：点「月」展开整月，点某一天看那天的打卡；在卡片上往下划展开、往上划收起

## 设计参数

- **尺寸**：卡片 352 × 352，圆角 36，左右留 22；每格 44 × 32；收起时一行 40 高，展开 160；黑圆点 30、细圈 36；周 / 月切换 124 × 30；每条打卡 54 高
- **颜色**：卡片白底、外面 #F5F6F8；字 #141518（次要 46%、更淡 28%）；今天 #FF5A2D；打卡颜色条 #9DB193 / #9AA9C4 / #D4A78C，没打卡的淡到 35%；记录区 #F4F5F7
- **动画**：展开 / 收起：弹簧 0.42 / 0.84，离选中那行越远晚 0.016 秒；黑圆点弹簧 0.34 / 0.80，细圈 0.44 / 0.80 晚半拍；白色数字只透过黑圆点露出来；换天时旧记录 0.11 秒淡出变糊，新的晚 0.07 秒、0.22 秒淡入
- **手势**：点日期选中；点「周 / 月」切换；竖着划超过 24 切换（往下展开）；演示 5.5 秒一轮，用户碰过停 6 秒

震动：iOS（SwiftUI） `.selection`；安卓（Jetpack Compose） `HapticFeedbackConstants.CLOCK_TICK`；微信小程序 `用户切换周 / 月、选日期时 wx.vibrateShort({ type: 'light' })`

## 说明

颜色、尺寸、弹簧和演示脚本照搬参考实现，内容换成习惯打卡：今天是 19 日，之前是打卡记录（打卡时间），之后是待打卡（提醒时间）。原版没有震动，这里用户切换和选日期时轻震一下。打卡数据只是例子，接入时换成自己的记录；正式用时把自动演示关掉（autoplay 传 false）。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/CheckInCalendar.swift`：打卡日历组件本身

复制到项目里，在页面里写 `CheckInCalendar()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/CheckInCalendar.kt`：打卡日历组件本身

复制到项目里，在页面里写 `CheckInCalendar()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/check-in-calendar/index.wxml`：结构
- `mini/components/check-in-calendar/index.wxss`：样式
- `mini/components/check-in-calendar/index.js`：交互和震动
- `mini/components/check-in-calendar/index.json`：声明这是一个自定义组件

把 `mini/components/check-in-calendar/` 整个文件夹复制到小程序项目的 `components/check-in-calendar/`。在要用的页面 .json 里注册 `"usingComponents": { "check-in-calendar": "/components/check-in-calendar/index" }`，再在 .wxml 里写 `<check-in-calendar />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
