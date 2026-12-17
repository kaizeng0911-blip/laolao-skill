# 照片涂鸦翻转卡（flip）

分类：卡片、滑动
效果：左右拖卡片可以手动翻（松手会吸到最近的一面），点卡片或底部按钮翻一次；翻到背面时涂鸦会一笔一笔画出来

## 设计参数

- **尺寸**：卡片宽 = min(屏宽 × 0.52, 215)，3 : 4，圆角 = 宽 × 0.105，中心在屏高 46.8% 处；卡面按 300 × 400 画；透视距离 = 卡片长边 / 0.6；翻动时放大到 1.085 倍
- **颜色**：照片：黄昏天空 #080D26 → #5C4C70 → #ED8552 → #FCBD6B，草地 #334021 → #050F0D；涂鸦：米白纸 #FFFEFB，墨线 #211F29，蜡笔红 #ED4038 / 黄 #FCBF1F / 蓝 #2E5CE0 / 绿 #389E5C / 橙 #FA852E；背景 #EFEFF1，翻到涂鸦时微微变暖
- **动画**：自动：5.3 秒一轮，0.70 秒和 3.35 秒各翻 180°（欠阻尼弹簧，阻尼比 0.62、频率 7.5），同向转满 360°；手动：弹簧 刚度 130、阻尼 13.5；涂鸦 1.25 秒内按顺序落笔，线条每 1/7 秒换一套抖动；卡外 8 个小涂鸦带回弹弹出
- **手势**：左右拖：每移动 1 点转 0.75°，上下拖让卡片前后倾（最多 14°）；松手按速度 × 0.16 秒预估，吸到最近的一面；点卡片 / 按钮翻一次；停手 2.4 秒后从当前这一面接着自动播

震动：iOS（SwiftUI） `UIImpactFeedbackGenerator(.soft)`；安卓（Jetpack Compose） `HapticFeedbackConstants.CONTEXT_CLICK`；微信小程序 `手动翻到另一面时 wx.vibrateShort({ type: 'light' })`

## 说明

例子是照片转涂鸦 App 的引导页：照片和涂鸦都是用代码画的（黄昏草地上牵着气球的小孩），换成自己的图片也行。iOS 照搬参考实现（SwiftUI Canvas + rotation3DEffect）；网页和小程序在一块画布上自己做 3D 投影，安卓用 Camera 做透视。文字换成中文；原版没有震动，这里手动翻到另一面时轻震。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/PhotoDoodleFlip.swift`：照片涂鸦翻转卡组件本身

复制到项目里，在页面里写 `PhotoDoodleFlip()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/PhotoDoodleFlip.kt`：照片涂鸦翻转卡组件本身

复制到项目里，在页面里写 `PhotoDoodleFlip()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/photo-doodle-flip/index.wxml`：结构
- `mini/components/photo-doodle-flip/index.wxss`：样式
- `mini/components/photo-doodle-flip/index.js`：交互和震动
- `mini/components/photo-doodle-flip/index.json`：声明这是一个自定义组件

把 `mini/components/photo-doodle-flip/` 整个文件夹复制到小程序项目的 `components/photo-doodle-flip/`。在要用的页面 .json 里注册 `"usingComponents": { "photo-doodle-flip": "/components/photo-doodle-flip/index" }`，再在 .wxml 里写 `<photo-doodle-flip />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
