// Lucian UX/UI Prompt #338 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#338
// 滚动词块。方块用 CSS 3D（preserve-3d + 四个面各转 90°），每 2.6 秒 turns + 1；按住方块暂停
Component({
  data: {
    words: ['Brave', 'Bloom', 'Wander', 'Gentle'],
    descs: ['adj. 勇敢的 · Be brave and try again.', 'v. 开花；绽放 · Flowers bloom in spring.', 'v. 闲逛；漫步 · We wander around the old town.', 'adj. 温柔的 · She has a gentle voice.'],
    turns: 0, idx: 0, progress: 0, barMs: 0, descAnim: null, vis: [true, false, false, false]
  },
  lifetimes: {
    attached() { this.restart() },
    detached() { clearTimeout(this.t); clearTimeout(this.vt) }
  },
  methods: {
    go(step, byUser) {
      if (!step) return
      if (byUser) wx.vibrateShort({ type: 'light' })   // 原版没有震动，这里手动切换时轻震一下
      const turns = this.data.turns + step, prev = this.data.idx, idx = ((turns % 4) + 4) % 4
      // 滚动中只留要走的和要来的两面可见，0.9 秒后只留当前面（有的机型 backface-visibility 不可靠）
      const vis = [0, 1, 2, 3].map(k => k === prev || k === idx)
      clearTimeout(this.vt); this.vt = setTimeout(() => this.setData({ vis: [0, 1, 2, 3].map(k => k === idx) }), 900)
      // 说明文字：从下面弹上来
      const a = wx.createAnimation({ duration: 0 }); a.translateY(30).opacity(0).step()
      const b = wx.createAnimation({ duration: 700, timingFunction: 'cubic-bezier(.34,1.45,.64,1)' }); b.translateY(0).opacity(1).step()
      this.setData({ turns, idx, vis, descAnim: a.export() }, () => setTimeout(() => this.setData({ descAnim: b.export() }), 30))
      this.restart()
    },
    restart() {
      clearTimeout(this.t)
      this.setData({ progress: 0, barMs: 0 }, () => setTimeout(() => this.setData({ progress: 100, barMs: 2600 }), 30))
      this.t = setTimeout(() => { if (!this.hold) this.go(1, false) }, 2630)
    },
    onUp() { this.go(-1, true) },
    onDown() { this.go(1, true) },
    onDot(e) { this.go(+e.currentTarget.dataset.i - this.data.idx, true) },
    onHold() { this.hold = true; clearTimeout(this.t) },
    onRelease() { this.hold = false; this.restart() }
  }
})
