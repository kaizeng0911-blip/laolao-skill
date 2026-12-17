# 震动：太空爆炸（spaceExplosion）

- 感觉：14 段，带持续震动，一共 2.5 秒
- 适合：飞船爆炸
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.spaceExplosion()`。
- 不想装库：用 `kit/haptics/spaceExplosion.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .spaceExplosion())

// 需要的时候：
haptics.playHaptic(option: .spaceExplosion())

// 页面消失时释放
haptics.tearDownHaptic(option: .spaceExplosion())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 太空爆炸：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val spaceExplosionTimings = longArrayOf(25, 175, 25, 175, 25, 375, 25, 65, 60, 95, 5, 25, 120, 5, 25, 120, 5, 25, 30, 95, 25, 125, 25, 120, 25, 130, 25, 25, 505)
private val spaceExplosionAmps = intArrayOf(153, 0, 153, 0, 153, 0, 255, 221, 187, 153, 119, 153, 119, 85, 153, 85, 51, 170, 51, 0, 153, 0, 153, 0, 170, 0, 102, 0, 34)

fun playSpaceExplosion(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(spaceExplosionTimings, spaceExplosionAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(spaceExplosionTimings, spaceExplosionAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(spaceExplosionTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 太空爆炸：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const spaceExplosionSeq = [
  [0, 'medium'], [200, 'medium'], [400, 'medium'], [800, 'heavy'], [880, 'heavy'], [960, 'medium'],
  [1040, 'medium'], [1120, 'light'], [1200, 'medium'], [1280, 'light'], [1350, 'medium'], [1500, 'medium'],
  [1650, 'medium'], [1799, 'medium'], [1950, 'light'], [2000, 'light'], [2080, 'light'], [2160, 'light'],
  [2240, 'light'], [2320, 'light'], [2400, 'light'], [2480, 'light']
]

function playSpaceExplosion() {
  spaceExplosionSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
