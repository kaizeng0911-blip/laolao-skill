# 侧边灵动条（edge）

分类：滑动、选择器
效果：点「邀请协作者」，或从屏幕右边缘按住往外拉；上下滑选人，松手展开名单

## 设计参数

- **尺寸**：灵动条贴右边缘，条身深 66、上下各一段凹圆角（≤26）接凸圆角（≤40）；5 个头像直径 38、间距 52；名单每行 58 高、间距 10，左右留 26
- **颜色**：项目页蓝色渐变 (0.27,0.53,0.97) → (0.2,0.44,0.93)；灵动条纯黑 + 白到淡蓝的边缘高光；选中行描边 (0.35,0.62,1)；确认按钮 (0.25,0.52,0.98)；按钮变形成红色 (0.93,0.2,0.27)
- **动画**：全部是弹簧（刚度 / 阻尼）：按钮 260/21、灵动条 290/17、磁吸 320/26、展开名单 170/22、弹窗 380/26；手指附近条体鼓出（高斯 σ 50），头像离手指越近放得越大（最多 1.42 倍）；展开时头像沿弧线飞到名单里
- **手势**：点按钮开 / 关；从右边缘 60 以内按住直接拉出，上下滑换人（每换一个轻震），在右边 150 以内松手展开名单，0.6 秒后弹确认窗；深色页任意点收回；停手 5 秒回到自动演示

震动：iOS（SwiftUI） `UISelectionFeedbackGenerator / .medium`；安卓（Jetpack Compose） `HapticFeedbackConstants.CLOCK_TICK / CONTEXT_CLICK`；微信小程序 `换人时 wx.vibrateShort({ type: 'light' })，拉出 / 展开名单时 wx.vibrateShort({ type: 'medium' })`

## 说明

弹簧、形状和时序照搬参考实现（原版就带震动：换人时选择震动，拉出 / 展开时中等震动），文字和人名换成中文。这是一整屏的页面组件，正式用时把名单换成自己的联系人；也可以把项目页换成自己的页面，只保留右边的灵动条。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/EdgeIslandInvite.swift`：侧边灵动条组件本身

复制到项目里，在页面里写 `EdgeIslandInvite()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/EdgeIslandInvite.kt`：侧边灵动条组件本身

复制到项目里，在页面里写 `EdgeIslandInvite()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/edge-island-invite/index.wxml`：结构
- `mini/components/edge-island-invite/index.wxss`：样式
- `mini/components/edge-island-invite/index.js`：交互和震动
- `mini/components/edge-island-invite/index.json`：声明这是一个自定义组件

把 `mini/components/edge-island-invite/` 整个文件夹复制到小程序项目的 `components/edge-island-invite/`。在要用的页面 .json 里注册 `"usingComponents": { "edge-island-invite": "/components/edge-island-invite/index" }`，再在 .wxml 里写 `<edge-island-invite />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
