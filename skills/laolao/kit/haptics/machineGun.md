# 震动：机枪连射（machineGun）

- 感觉：33 下，一共 1.94 秒
- 适合：连续射击
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.machineGun()`。
- 不想装库：用 `kit/haptics/machineGun.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .machineGun())

// 需要的时候：
haptics.playHaptic(option: .machineGun())

// 页面消失时释放
haptics.tearDownHaptic(option: .machineGun())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 机枪连射：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val machineGunTimings = longArrayOf(25, 35, 25, 55, 40, 20, 40, 25, 35, 25, 35, 25, 35, 25, 35, 25, 35, 25, 35, 55, 25, 40, 25, 35, 25, 35, 55, 25, 40, 25, 35, 25, 35, 55, 25, 40, 25, 35, 55, 25, 40, 25, 35, 25, 35, 25, 35, 25, 30, 30, 35, 25, 35, 25, 30, 25, 35, 25, 40, 25)
private val machineGunAmps = intArrayOf(153, 0, 153, 153, 0, 153, 0, 170, 0, 153, 0, 153, 0, 153, 0, 153, 0, 170, 0, 153, 136, 0, 170, 0, 136, 0, 136, 136, 0, 136, 0, 136, 0, 136, 170, 0, 170, 0, 170, 136, 0, 136, 0, 153, 0, 136, 0, 153, 0, 136, 0, 136, 0, 136, 0, 136, 0, 153, 0, 136)

fun playMachineGun(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(machineGunTimings, machineGunAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(machineGunTimings, machineGunAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(machineGunTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 机枪连射：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const machineGunSeq = [
  [0, 'medium'], [60, 'medium'], [120, 'medium'], [180, 'medium'], [240, 'medium'], [300, 'medium'],
  [360, 'medium'], [420, 'medium'], [480, 'medium'], [540, 'medium'], [600, 'medium'], [659, 'medium'],
  [720, 'medium'], [780, 'medium'], [840, 'medium'], [899, 'medium'], [960, 'medium'], [1020, 'medium'],
  [1080, 'medium'], [1140, 'medium'], [1200, 'medium'], [1260, 'medium'], [1319, 'medium'], [1380, 'medium'],
  [1440, 'medium'], [1500, 'medium'], [1560, 'medium'], [1619, 'medium'], [1680, 'medium'], [1740, 'medium'],
  [1799, 'medium'], [1859, 'medium'], [1920, 'medium']
]

function playMachineGun() {
  machineGunSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
