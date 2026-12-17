# 玻璃底栏（lens）

分类：按钮、选择器
效果：按住底栏左右拖，放大镜会抬起来划过标签；点右边的「+」打开工具抽屉

## 设计参数

- **尺寸**：按 393 × 852 的屏幕设计（s = min(宽 / 393, 高 / 852)）；底栏高 54、离边 15，右边「+」直径 54；选中胶囊比格子窄 4、矮 11，抬起时宽 × 1.34、高 × 1.52；抽屉 3 行 × 56，11 个工具
- **颜色**：玻璃几乎透明：底下内容模糊 1.5–4.1 后混 10–30% 白；上缘亮、下缘暗，边缘一圈高光；放大镜放大 1.3 倍，红绿蓝三通道折射量 0.76 / 1 / 1.24（色散）；字和图标 #111114
- **动画**：全部是弹簧（刚度 / 阻尼）：选中 230/22（拖动时 420/30）、抬起 340/27、抽屉 150/15（关时阻尼 19）、加号按下 520/30、标题切换 130/23；胶囊速度越快拉得越长、越扁；抽屉里的工具从右下往左上依次弹出
- **手势**：按住底栏拖动：放大镜跟手，松手吸到最近的标签；点「+」开 / 关抽屉，点工具或抽屉外面关上；停手 3.5 秒回到自动演示（5.5 秒一轮）

震动：iOS（SwiftUI） `.selection / .impact(weight: .light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.CLOCK_TICK / VIRTUAL_KEY`；微信小程序 `切换标签时 wx.vibrateShort({ type: 'light' })，开 / 关抽屉时 wx.vibrateShort({ type: 'medium' })`

## 说明

整块画面是一个着色器，玻璃是真折射：iOS 用 Metal（照搬参考实现，去掉了外面的手机外壳），网页和小程序用 WebGL，安卓用 AGSL（安卓 13 起；更早的系统退成普通半透明底栏）。文字换成中文；原版没有震动，这里切换和开抽屉时轻震。内容页只是示意，换成自己的页面截图或界面即可。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/LiquidGlassTabBar.swift`：玻璃底栏组件本身

复制到项目里，在页面里写 `LiquidGlassTabBar()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/LiquidGlassTabBar.kt`：玻璃底栏组件本身

复制到项目里，在页面里写 `LiquidGlassTabBar()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/liquid-glass-tab-bar/index.wxml`：结构
- `mini/components/liquid-glass-tab-bar/index.wxss`：样式
- `mini/components/liquid-glass-tab-bar/index.js`：交互和震动
- `mini/components/liquid-glass-tab-bar/index.json`：声明这是一个自定义组件

把 `mini/components/liquid-glass-tab-bar/` 整个文件夹复制到小程序项目的 `components/liquid-glass-tab-bar/`。在要用的页面 .json 里注册 `"usingComponents": { "liquid-glass-tab-bar": "/components/liquid-glass-tab-bar/index" }`，再在 .wxml 里写 `<liquid-glass-tab-bar />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
