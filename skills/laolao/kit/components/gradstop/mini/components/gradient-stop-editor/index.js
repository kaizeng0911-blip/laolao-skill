// Lucian UX/UI Prompt #115 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#115
// 渐变色标。按住轨道上任意位置拖，中间色标跟着走（5%–95%）
Component({
  data: { pos: 50, drag: false },
  lifetimes: { ready() { this.createSelectorQuery().in(this).select('.gs-track').boundingClientRect(r => { this.box = r }).exec() } },
  methods: {
    onMove(e) {
      const b = this.box, t = e.touches[0]; if (!b || !t) return
      const v = Math.max(5, Math.min(95, Math.round((t.clientX - b.left) / b.width * 100)))
      if (v !== this.data.pos && (v === 50 || v === 5 || v === 95)) wx.vibrateShort({ type: 'light' })   // 原版没有震动，这里经过正中间和拖到两头时轻震
      this.setData({ pos: v, drag: true })
      this.triggerEvent('change', { pos: v })
    },
    onEnd() { this.setData({ drag: false }) }
  }
})
