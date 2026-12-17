# 震动：外星传送（alienTeleport）

- 感觉：12 段，带持续震动，一共 1.92 秒
- 适合：被传送走
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.alienTeleport()`。
- 不想装库：用 `kit/haptics/alienTeleport.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .alienTeleport())

// 需要的时候：
haptics.playHaptic(option: .alienTeleport())

// 页面消失时释放
haptics.tearDownHaptic(option: .alienTeleport())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 外星传送：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val alienTeleportTimings = longArrayOf(25, 125, 20, 130, 25, 120, 25, 130, 25, 175, 160, 40, 25, 80, 85, 50, 55, 10, 200, 95, 25, 75, 25, 75, 25, 75, 25)
private val alienTeleportAmps = intArrayOf(102, 0, 136, 0, 153, 0, 187, 0, 204, 0, 136, 102, 255, 119, 153, 187, 153, 119, 34, 0, 221, 0, 102, 0, 102, 0, 102)

fun playAlienTeleport(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(alienTeleportTimings, alienTeleportAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(alienTeleportTimings, alienTeleportAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(alienTeleportTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 外星传送：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const alienTeleportSeq = [
  [0, 'light'], [150, 'medium'], [300, 'medium'], [449, 'medium'], [600, 'heavy'], [800, 'medium'],
  [880, 'medium'], [960, 'light'], [1000, 'heavy'], [1040, 'medium'], [1100, 'medium'], [1180, 'medium'],
  [1260, 'medium'], [1340, 'light'], [1600, 'heavy'], [1700, 'light'], [1800, 'light'], [1900, 'light']
]

function playAlienTeleport() {
  alienTeleportSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
