# 震动：越来越兴奋（excitementBuild）

- 感觉：8 下，一共 2.02 秒
- 适合：开奖前、揭晓前
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.excitementBuild()`。
- 不想装库：用 `kit/haptics/excitementBuild.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .excitementBuild())

// 需要的时候：
haptics.playHaptic(option: .excitementBuild())

// 页面消失时释放
haptics.tearDownHaptic(option: .excitementBuild())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 越来越兴奋：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val excitementBuildTimings = longArrayOf(25, 15, 25, 95, 25, 180, 25, 260, 25, 345, 25, 420, 25, 510, 25)
private val excitementBuildAmps = intArrayOf(85, 0, 102, 0, 119, 0, 136, 0, 153, 0, 170, 0, 187, 0, 204)

fun playExcitementBuild(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(excitementBuildTimings, excitementBuildAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(excitementBuildTimings, excitementBuildAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(excitementBuildTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 越来越兴奋：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const excitementBuildSeq = [
  [0, 'light'], [40, 'light'], [163, 'light'], [367, 'medium'], [653, 'medium'], [1020, 'medium'],
  [1469, 'medium'], [2000, 'heavy']
]

function playExcitementBuild() {
  excitementBuildSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
