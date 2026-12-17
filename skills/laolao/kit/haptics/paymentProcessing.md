# 震动：支付处理中（paymentProcessing）

- 感觉：一段持续震动，一共 2 秒
- 适合：正在付款，请稍候
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.paymentProcessing()`。
- 不想装库：用 `kit/haptics/paymentProcessing.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .paymentProcessing())

// 需要的时候：
haptics.playHaptic(option: .paymentProcessing())

// 页面消失时释放
haptics.tearDownHaptic(option: .paymentProcessing())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 支付处理中：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val paymentProcessingTimings = longArrayOf(170, 665, 335, 665)
private val paymentProcessingAmps = intArrayOf(0, 17, 0, 17)

fun playPaymentProcessing(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(paymentProcessingTimings, paymentProcessingAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(paymentProcessingTimings, paymentProcessingAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(paymentProcessingTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 支付处理中：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const paymentProcessingSeq = [

]

function playPaymentProcessing() {
  paymentProcessingSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
