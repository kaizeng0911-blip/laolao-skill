# 震动：捡一串金币（coinCollectMulti）

- 感觉：8 段，带持续震动，一共 800 毫秒
- 适合：连着拿到好几个金币
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.coinCollectMulti()`。
- 不想装库：用 `kit/haptics/coinCollectMulti.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .coinCollectMulti())

// 需要的时候：
haptics.playHaptic(option: .coinCollectMulti())

// 页面消失时释放
haptics.tearDownHaptic(option: .coinCollectMulti())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 捡一串金币：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val coinCollectMultiTimings = longArrayOf(100, 25, 75, 25, 75, 25, 75, 25, 75, 25, 75, 25, 55, 20, 25, 80)
private val coinCollectMultiAmps = intArrayOf(0, 136, 0, 170, 0, 204, 0, 136, 0, 170, 0, 204, 0, 102, 136, 102)

fun playCoinCollectMulti(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(coinCollectMultiTimings, coinCollectMultiAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(coinCollectMultiTimings, coinCollectMultiAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(coinCollectMultiTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 捡一串金币：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const coinCollectMultiSeq = [
  [100, 'medium'], [200, 'medium'], [300, 'heavy'], [400, 'medium'], [500, 'medium'], [600, 'heavy'],
  [680, 'medium'], [760, 'light']
]

function playCoinCollectMulti() {
  coinCollectMultiSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
