// 照 React Bits「HoldButton」移植（MIT 协议）· https://reactbits.dev
// 长按确认按钮。按住时把进度设成 100%、用 2 秒线性过渡；松手设回 0、0.2 秒退回；按满 2 秒才算确认
Component({
  properties: { label: { type: String, value: '按住 2 秒，清空错题本' }, doneLabel: { type: String, value: '已清空 ✓' } },
  data: { p: 0, ms: 0, holding: false, done: false, lbw: 300 },
  lifetimes: {
    ready() { this.createSelectorQuery().in(this).select('.hb-btn').boundingClientRect(r => { this.rect = r; this.setData({ lbw: r.width }) }).exec() },
    detached() { clearTimeout(this.t); clearTimeout(this.rt) }
  },
  methods: {
    onStart() {
      if (this.data.holding || this.data.done) return
      this.t0 = Date.now()
      wx.vibrateShort({ type: 'light' })   // 原版没有震动，这里按下时轻震
      this.setData({ holding: true, p: 100, ms: 2000 })
      this.t = setTimeout(() => this.finish(), 2000)
    },
    onMove(e) {
      const r = this.rect, t = e.touches[0]
      if (!r || !t || !this.data.holding) return
      if (t.clientX < r.left - 10 || t.clientX > r.right + 10 || t.clientY < r.top - 10 || t.clientY > r.bottom + 10) this.release(true)   // 滑出 10px 外算取消
    },
    onEnd() { this.release(false) },
    onCancel() { this.release(true) },
    release(drifted) {
      if (!this.data.holding) return
      clearTimeout(this.t)
      this.setData({ holding: false, p: 0, ms: 200 })
      if (!drifted && Date.now() - this.t0 < 250) this.triggerEvent('tap')
    },
    finish() {
      wx.vibrateShort({ type: 'heavy' })   // 灌满确认时重震一下
      this.setData({ holding: false, done: true })
      this.triggerEvent('hold')
      this.rt = setTimeout(() => this.setData({ done: false, p: 0, ms: 200 }), 1200)
    }
  }
})
