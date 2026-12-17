# 凿石小猫（chisel）

分类：进度、卡片
效果：看石头被凿三下炸成小猫；点一下冒星星、再多弹一下，按住拖动草坪会倾斜

## 设计参数

- **尺寸**：整个画面按短边 / 330 缩放；草坪卡片 244 × 248、圆角 22，草地 220 × 190、圆角 13；进度条 172 × 15
- **颜色**：背景 #1B2530 → #0E1319 径向；卡片 #E4FAF1 / #C9EFE2 / #8CC9B8；草 #4DBE38 / #63D148 / #379F2F；石头 #EEFDFA / #CDEFEC / #B4E2DF / #86C8C6 / #64A9AC，刻痕 #79BDBD；金色星星 #FFE27A
- **动画**：一轮 4.5 秒：0.50 / 0.86 / 1.22 秒各凿一下（裂纹长出 + 火花 + 碎石，石头被敲得一缩一晃）；1.50 秒开始发白发抖，1.72 秒炸开（光芒、冲击环、30 颗泡泡和星星），小猫 Q 弹落地；3.86 秒一团灰尘把它收回石头
- **手势**：点一下：冒一圈星星，雕像和卡片再多弹一下；按住拖动：整块画面倾斜（位移 × 0.09°，最多 ±160），松手弹簧 0.5 / 0.45 弹回

震动：iOS（SwiftUI） `.impact(weight: .light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.VIRTUAL_KEY`；微信小程序 `点一下时 wx.vibrateShort({ type: 'light' })`

## 说明

颜色、形状和时序都照搬参考实现，全部用代码画，不需要图片素材。原版没有震动，这里点一下轻震。适合放在完成任务、解锁成就之后的奖励页；想换成别的雕像，把小猫轮廓那段路径换掉就行。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/ChiselCat.swift`：凿石小猫组件本身

复制到项目里，在页面里写 `ChiselCat()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/ChiselCat.kt`：凿石小猫组件本身

复制到项目里，在页面里写 `ChiselCat()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/chisel-cat/index.wxml`：结构
- `mini/components/chisel-cat/index.wxss`：样式
- `mini/components/chisel-cat/index.js`：交互和震动
- `mini/components/chisel-cat/index.json`：声明这是一个自定义组件

把 `mini/components/chisel-cat/` 整个文件夹复制到小程序项目的 `components/chisel-cat/`。在要用的页面 .json 里注册 `"usingComponents": { "chisel-cat": "/components/chisel-cat/index" }`，再在 .wxml 里写 `<chisel-cat />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
