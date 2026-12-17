# 账本卡包（wallet）

分类：卡片、滑动
效果：往下拉卡片会弹开；点一张卡打开账单，点左上角 × 或往下拖收回

## 设计参数

- **尺寸**：卡宽 = 屏宽 − 32，高 = 宽×0.62；叠着时每张露出 58；选中的卡停在顶栏下 54，账单面板在它下方 22
- **圆角**：卡片 20，账单面板 28，账单图标 11
- **颜色**：五张账户卡各自一组渐变（绿、紫、墨、珊瑚、蓝），右上角一个白色小图形，卡上两个半透明装饰圆；背景浅灰，底部一层淡彩光
- **动画**：每张卡一根弹簧，240Hz 细分积分：没选中时刚度 230 − 16×序号、阻尼 23 − 0.8×序号（越下面越「懒」，往下拉会张开）；选中的卡 210/21，其他卡 150 − 8×序号 / 21 沉到屏幕下；选中时缩放弹一下；卡片按移动速度绕横轴倾斜（最多 16°）并有一道反光；账单面板弹簧 190/23，账单逐行浮上来
- **手势**：上下拖有橡皮筋（最多 260）；点卡片选中，点左上角或再点这张收回；选中后往下拖超过 70 收回；停手 3.2 秒自动收回，4.1 秒后接着演示（演示 5.5 秒一轮）

震动：iOS（SwiftUI） `.impact(weight: .light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.VIRTUAL_KEY`；微信小程序 `用户点开卡片时 wx.vibrateShort({ type: 'light' })`

## 说明

这是一整屏的页面组件，建议铺满整个屏幕使用。卡片和账单内容只是记账 app 的例子，接入时换成自己的数据；正式用时把自动演示关掉（autoplay 传 false）。只有用户自己点开卡片时才轻震一下。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/LedgerWallet.swift`：账本卡包组件本身

复制到项目里，在页面里写 `LedgerWallet()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/LedgerWallet.kt`：账本卡包组件本身

复制到项目里，在页面里写 `LedgerWallet()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/ledger-wallet/index.wxml`：结构
- `mini/components/ledger-wallet/index.wxss`：样式
- `mini/components/ledger-wallet/index.js`：交互和震动
- `mini/components/ledger-wallet/index.json`：声明这是一个自定义组件

把 `mini/components/ledger-wallet/` 整个文件夹复制到小程序项目的 `components/ledger-wallet/`。在要用的页面 .json 里注册 `"usingComponents": { "ledger-wallet": "/components/ledger-wallet/index" }`，再在 .wxml 里写 `<ledger-wallet />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
