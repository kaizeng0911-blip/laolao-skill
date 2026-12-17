// Lucian UX/UI Prompt #013 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#013
// 弹力开关：点一下或拖动滑块。小程序里 ✕ / ✓ 用缩放淡入代替描线
Component({
  properties: {
    title: { type: String, value: '每日学习提醒' },
    offText: { type: String, value: '不会提醒你背单词' },
    onText: { type: String, value: '每天晚上 8 点提醒你' }
  },
  data: { on: false, stretch: false, dragging: false, dragLeft: 8, dragW: 60 },
  methods: {
    set(v) {
      this.setData({ on: v, stretch: true })
      wx.vibrateShort({ type: 'light' })   // 原版没有震动，这里切换时轻震一下
      clearTimeout(this._t)
      this._t = setTimeout(() => this.setData({ stretch: false }), 170)
      this.triggerEvent('change', { value: v })
    },
    onTap() {
      if (this._skip) { this._skip = false; return }
      this.set(!this.data.on)
    },
    onStart(e) { this._x = e.touches[0].clientX; this._start = this.data.on ? 72 : 8; this._moved = false },
    onMove(e) {
      const dx = e.touches[0].clientX - this._x
      if (Math.abs(dx) > 4) this._moved = true
      if (!this._moved) return
      this.setData({ dragging: true, dragLeft: Math.max(8, Math.min(72, this._start + dx)), dragW: 60 + Math.min(18, Math.abs(dx) * 0.25) })
    },
    onEnd() {
      if (!this._moved) return
      const x = this.data.dragLeft
      this.setData({ dragging: false })
      this._skip = true
      this.set(x > 40)
    }
  }
})
