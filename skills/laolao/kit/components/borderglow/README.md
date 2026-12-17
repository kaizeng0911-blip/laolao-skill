# 边框流光单词卡（borderglow）

分类：卡片
效果：手指或鼠标往卡片边上移：靠近的那段边框亮起三色流光，外面一圈柔光；点一下翻出释义和例句

来源：React Bits「BorderGlow」（MIT）· https://reactbits.dev。代码开头的出处注释要保留。

## 设计参数

- **尺寸**：卡片宽 300、圆角 28、内边距 22 / 24；亮边 2px；外圈柔光范围 40
- **颜色**：流光三色 #A897FF / #7FB2FF / #5FD3BA（原组件默认是 #c084fc / #f472b6 / #38bdf8）；外圈柔光 hsl(250, 90%, 72%) 几层由浓到淡
- **算法**：靠边程度 = 1 / min(半宽 ÷ |dx|, 半高 ÷ |dy|)，过了 30% 才开始亮，到边上最亮；亮的那段以指针方向为中心左右各 25°（锥形遮罩）；卡片里面同一段透出 17% 的颜色
- **扫光**：挂上来时扫一圈：0.5 秒亮起；角度 110° → 465°，前 1.5 秒加速转到一半、后 2.25 秒减速；2.5 秒起 1.5 秒灭掉
- **释义**：点一下展开释义和例句，0.45 秒 cubic-bezier(0.22, 1, 0.36, 1)

震动：iOS（SwiftUI） `.impact(weight: .light)`；安卓（Jetpack Compose） `HapticFeedbackConstants.CLOCK_TICK / KEYBOARD_TAP`；微信小程序 `边框亮起、翻开释义时 wx.vibrateShort({ type: 'light' })`

## 说明

照 React Bits 的「BorderGlow」移植（MIT 协议），代码开头写明了出处。原组件只给了 JSX，没给 BorderGlow.css，所以亮边、柔光和锥形遮罩是按它的变量（--edge-proximity、--cursor-angle、--cone-spread、--glow-padding）自己写的；靠边程度、角度的算法和扫一圈的时间线照搬原版。按你说的做成了背单词的词条，点一下看释义。原版没有震动，这里手指拖到边上、边框刚亮起时轻震一下，翻开释义时也震一下（自动演示时不震）。

## iOS（SwiftUI）

- `ios/Theme.swift`：颜色定义，整个项目只要一份，已经有了就跳过
- `ios/BorderGlowWordCard.swift`：边框流光单词卡组件本身

复制到项目里，在页面里写 `BorderGlowWordCard()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。需要 iOS 17 及以上。

## 安卓（Jetpack Compose）

- `android/Theme.kt`：颜色定义，整个项目只要一份，已经有了就跳过
- `android/BorderGlowWordCard.kt`：边框流光单词卡组件本身

复制到项目里，在页面里写 `BorderGlowWordCard()` 就能显示。Theme 文件整个项目只要一份，已经有了就跳过。文件开头的 package 换成项目自己的包名。

## 微信小程序

- `mini/components/border-glow-word-card/index.wxml`：结构
- `mini/components/border-glow-word-card/index.wxss`：样式
- `mini/components/border-glow-word-card/index.js`：交互和震动
- `mini/components/border-glow-word-card/index.json`：声明这是一个自定义组件

把 `mini/components/border-glow-word-card/` 整个文件夹复制到小程序项目的 `components/border-glow-word-card/`。在要用的页面 .json 里注册 `"usingComponents": { "border-glow-word-card": "/components/border-glow-word-card/index" }`，再在 .wxml 里写 `<border-glow-word-card />`。抖音小程序：wx. 换成 tt.，.wxml / .wxss 换成 .ttml / .ttss。
