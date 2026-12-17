# 震动：升级（levelUp）

- 感觉：5 段，带持续震动，一共 1.16 秒
- 适合：等级提升
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.levelUp()`。
- 不想装库：用 `kit/haptics/levelUp.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .levelUp())

// 需要的时候：
haptics.playHaptic(option: .levelUp())

// 页面消失时释放
haptics.tearDownHaptic(option: .levelUp())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 升级：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val levelUpTimings = longArrayOf(525, 370, 25, 55, 25, 55, 25, 55, 25)
private val levelUpAmps = intArrayOf(17, 51, 255, 0, 136, 0, 102, 0, 85)

fun playLevelUp(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(levelUpTimings, levelUpAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(levelUpTimings, levelUpAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(levelUpTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 升级：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const levelUpSeq = [
  [0, 'light'], [80, 'light'], [160, 'light'], [240, 'light'], [320, 'light'], [400, 'light'],
  [480, 'light'], [560, 'light'], [640, 'light'], [720, 'light'], [799, 'light'], [879, 'heavy'],
  [975, 'medium'], [1055, 'light'], [1135, 'light']
]

function playLevelUp() {
  levelUpSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
