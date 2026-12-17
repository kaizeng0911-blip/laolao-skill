// Lucian UX/UI Prompt #101 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#101
// 可拖分栏。按住中间的分隔条左右拖，课文宽度在 25%–65% 之间变
Component({
  data: { split: 42, left: 141, drag: false },
  lifetimes: { ready() { this.createSelectorQuery().in(this).select('.sp').boundingClientRect(r => { this.box = r; this.set(42) }).exec() } },
  methods: {
    set(x) {
      const v = Math.max(25, Math.min(65, Math.round(x)))
      if ((v === 25 || v === 65) && v !== this.data.split) wx.vibrateShort({ type: 'light' })   // 原版没有震动，这里拖到两头轻震
      const total = this.box ? this.box.width - 24 : 336
      this.setData({ split: v, left: Math.round(total * v / 100) })
    },
    onStart() { this.setData({ drag: true }) },
    onMove(e) { const b = this.box, t = e.touches[0]; if (b && t) this.set((t.clientX - b.left) / (b.width - 24) * 100) },
    onEnd() { this.setData({ drag: false }) }
  }
})
