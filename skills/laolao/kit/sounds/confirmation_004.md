# 音效：成功 3（confirmation_004）

- 听起来：圆润 · 往上扬 · 稍长，时长 0.49 秒，5.0 KB
- 适合：保存成功、打卡完成、支付完成
- 文件：`kit/sounds/confirmation_004.mp3`

放哪里：iOS 拖进 Xcode 项目（勾 Copy items if needed 和 app 的 target）；安卓放 `app/src/main/res/raw/`；小程序放 `audio/`。

## iOS（SwiftUI）

```swift
import AVFoundation

/// 界面音效：提前加载，连续触发时从头重播；不打断用户正在听的音乐，静音键打开时不响
final class SoundEffects {
    static let shared = SoundEffects()
    private var players: [String: AVAudioPlayer] = [:]

    private init() {
        try? AVAudioSession.sharedInstance().setCategory(.ambient)
    }

    func play(_ name: String, volume: Float = 0.6) {
        if players[name] == nil {
            guard let url = Bundle.main.url(forResource: name, withExtension: "mp3"),
                  let p = try? AVAudioPlayer(contentsOf: url) else { return }
            p.prepareToPlay()
            players[name] = p
        }
        guard let p = players[name] else { return }
        p.volume = volume
        p.currentTime = 0
        p.play()
    }
}

// 用法：SoundEffects.shared.play("confirmation_004")
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

/** 界面音效：SoundPool 提前加载，触发时几乎没有延迟；跟随系统的「触摸提示音」类音量 */
class SoundEffects(context: Context) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()
    private val sound = pool.load(context, R.raw.confirmation_004, 1)

    fun play(volume: Float = 0.6f) {
        pool.play(sound, volume, volume, 1, 0, 1f)
    }

    fun release() = pool.release()
}

// 用法：在 Activity / ViewModel 里建一次 val sfx = SoundEffects(context)，需要时 sfx.play()
```

## 微信小程序

```js
// 在页面的 .js 里
Page({
  onLoad() {
    // useWebAudioImplement：短音效延迟更低；obeyMuteSwitch 默认 true，iPhone 静音键打开时不响
    this.sfx = wx.createInnerAudioContext({ useWebAudioImplement: true })
    this.sfx.src = '/audio/confirmation_004.mp3'
    this.sfx.volume = 0.6
  },
  playSfx() {
    this.sfx.stop()
    this.sfx.play()
  },
  onUnload() {
    this.sfx.destroy()
  }
})

// 需要时调用 this.playSfx()，比如在按钮的 bindtap 里
```
