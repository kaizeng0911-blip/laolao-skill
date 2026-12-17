// Lucian UX/UI Prompt #462 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#462
// 滑动确认：拖动把手推到底就确认（比如支付）。中途松手会弹回去；推到底轨道缩成「支付成功」药丸。
// 小程序里弹回用 CSS 过渡代替弹簧；正式用时在 confirm 里发起 wx.requestPayment
const MAX = 280 - 52 - 8
Component({
  data: { px: 0, p: 0, sq: 0, done: false, dragging: false },
  lifetimes: { detached() { clearTimeout(this.t) } },
  methods: {
    set(x) {
      const px = Math.max(0, Math.min(MAX, x))
      this.setData({ px, p: px / MAX, sq: Math.min(0.16, Math.max(0, -x) / 36) })
    },
    onStart(e) {
      if (this.data.done) return
      this.x0 = e.touches[0].clientX; this.b = this.data.px; this.lx = this.x0; this.lt = Date.now(); this.vel = 0
      this.setData({ dragging: true })
    },
    onMove(e) {
      if (this.data.done || !this.data.dragging) return
      const cx = e.touches[0].clientX, now = Date.now()
      this.vel = this.vel * 0.6 + ((cx - this.lx) / Math.max(1, now - this.lt)) * 0.4
      this.lx = cx; this.lt = now
      const raw = this.b + cx - this.x0
      // 拉过头像橡皮筋：往左只跟 25%，往右只跟 15%
      this.set(raw < 0 ? raw * 0.25 : raw > MAX ? MAX + (raw - MAX) * 0.15 : raw)
      if (raw >= MAX) this.confirm()
    },
    onEnd() {
      if (this.data.done || !this.data.dragging) return
      this.setData({ dragging: false })
      if (this.data.px + this.vel * 160 >= MAX * 0.9) this.confirm()
      else { this.set(0); wx.vibrateShort({ type: 'light' }) }   // 没推到底弹回去时轻轻一下
    },
    confirm() {
      if (this.data.done) return
      wx.vibrateShort({ type: 'medium' })   // 原版没有震动，这里完成时震一下
      this.setData({ dragging: false, done: true, px: 172 - 60, p: 1, sq: 0 })
      this.triggerEvent('confirm')
      this.t = setTimeout(() => this.setData({ done: false, px: 0, p: 0 }), 2800)
    }
  }
})
