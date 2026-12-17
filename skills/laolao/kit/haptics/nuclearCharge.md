# 震动：核能蓄力（nuclearCharge）

- 感觉：13 段，带持续震动，一共 2.5 秒
- 适合：最大蓄力
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.nuclearCharge()`。
- 不想装库：用 `kit/haptics/nuclearCharge.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .nuclearCharge())

// 需要的时候：
haptics.playHaptic(option: .nuclearCharge())

// 页面消失时释放
haptics.tearDownHaptic(option: .nuclearCharge())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 核能蓄力：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val nuclearChargeTimings = longArrayOf(425, 245, 25, 185, 25, 125, 25, 65, 50, 330, 500, 25, 375, 5, 100)
private val nuclearChargeAmps = intArrayOf(85, 0, 119, 0, 136, 0, 238, 0, 221, 0, 204, 255, 221, 85, 34)

fun playNuclearCharge(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(nuclearChargeTimings, nuclearChargeAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(nuclearChargeTimings, nuclearChargeAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(nuclearChargeTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 核能蓄力：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const nuclearChargeSeq = [
  [0, 'light'], [80, 'light'], [160, 'light'], [240, 'light'], [320, 'light'], [400, 'light'],
  [670, 'medium'], [880, 'medium'], [1030, 'heavy'], [1120, 'heavy'], [1500, 'heavy'], [1580, 'heavy'],
  [1660, 'heavy'], [1740, 'heavy'], [1820, 'heavy'], [1900, 'heavy'], [1980, 'heavy'], [2080, 'heavy'],
  [2160, 'heavy'], [2240, 'heavy'], [2320, 'heavy'], [2400, 'light'], [2480, 'light']
]

function playNuclearCharge() {
  nuclearChargeSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
