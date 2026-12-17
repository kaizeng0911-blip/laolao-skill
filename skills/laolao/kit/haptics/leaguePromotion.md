# 震动：联赛晋级（leaguePromotion）

- 感觉：9 段，带持续震动，一共 1.5 秒
- 适合：排行榜升到上一级联赛
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.leaguePromotion()`。
- 不想装库：用 `kit/haptics/leaguePromotion.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .leaguePromotion())

// 需要的时候：
haptics.playHaptic(option: .leaguePromotion())

// 页面消失时释放
haptics.tearDownHaptic(option: .leaguePromotion())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 联赛晋级：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val leaguePromotionTimings = longArrayOf(310, 190, 25, 175, 25, 125, 25, 125, 25, 120, 25, 125, 25, 130, 25)
private val leaguePromotionAmps = intArrayOf(17, 51, 255, 0, 170, 0, 170, 0, 170, 0, 170, 0, 170, 0, 170)

fun playLeaguePromotion(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(leaguePromotionTimings, leaguePromotionAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(leaguePromotionTimings, leaguePromotionAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(leaguePromotionTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 联赛晋级：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const leaguePromotionSeq = [
  [0, 'light'], [80, 'light'], [160, 'light'], [240, 'light'], [320, 'light'], [400, 'light'],
  [480, 'heavy'], [700, 'medium'], [850, 'medium'], [1000, 'medium'], [1150, 'medium'], [1299, 'medium'],
  [1450, 'medium']
]

function playLeaguePromotion() {
  leaguePromotionSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
