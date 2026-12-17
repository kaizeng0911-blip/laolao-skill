// Lucian UX/UI Prompt #461 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#461
// 登机牌：手指在卡上按住移动，卡片跟着倾斜；把右边的座位存根往外拖就能撕下来，拖回去又能装上。
// 小程序里弹回用 CSS 过渡代替弹簧；正式用时把航班信息换成你的数据
function bars() {   // 条形码：固定种子画一排粗细不同的竖条
  const out = []; let x = 0, s = 7
  while (x < 57) { s = (s * 37 + 11) % 101; const w = s % 3 === 0 ? 2.2 : s % 5 === 0 ? 1.6 : 1; if (x + w > 58) break; out.push([x, w]); x += w + (s % 2 ? 1.4 : 2) }
  return out
}
Component({
  data: { flight: 'LL 2618', tx: 0, ty: 0, sx: 0, sy: 0, sr: 0, torn: false, dragging: false, bars: bars() },
  lifetimes: { attached() { wx.createSelectorQuery().in(this).select('.bp-card').boundingClientRect(r => { this.rect = r }).exec() } },
  methods: {
    onTilt(e) {
      const r = this.rect; if (!r) return
      const t = e.touches[0]
      this.setData({ tx: Math.max(-1, Math.min(1, (t.clientX - r.left - r.width / 2) / (r.width / 2))), ty: Math.max(-1, Math.min(1, (t.clientY - r.top - r.height / 2) / (r.height / 2))) })
    },
    onTiltEnd() { this.setData({ tx: 0, ty: 0 }) },
    setTorn(on) {
      if (on && !this.data.torn) wx.vibrateShort({ type: 'medium' })   // 原版没有震动，这里撕开时震一下
      this.setData({ torn: on, dragging: false, sx: on ? 14 : 0, sy: on ? 16 : 0, sr: on ? -4 : 0 })
    },
    onStub(e) { const t = e.touches[0]; this.d = { x: t.clientX, y: t.clientY, was: this.data.torn, free: this.data.torn, moved: false }; this.setData({ dragging: true }) },
    onStubMove(e) {
      const d = this.d; if (!d) return
      const t = e.touches[0], dx = t.clientX - d.x, dy = t.clientY - d.y
      if (Math.abs(dx) + Math.abs(dy) > 4) d.moved = true
      if (!d.free) {
        const pull = Math.max(0, dx * 0.8 + dy * 0.6)
        if (pull > 50) { d.free = true; if (!this.data.torn) { wx.vibrateShort({ type: 'medium' }); this.setData({ torn: true }) } }
        else this.setData({ sx: Math.max(-3, dx * 0.1), sy: dy * 0.06, sr: Math.min(14, pull * 0.24) })
      }
      if (d.free) this.setData({ sx: (d.was ? 14 : 0) + dx, sy: (d.was ? 16 : 0) + dy, sr: (d.was ? -4 : 4) + dx * 0.03 })
    },
    onStubEnd() {
      const d = this.d; this.d = null; if (!d) return
      if (!d.free) this.setTorn(false)
      else if (d.was && Math.hypot(this.data.sx, this.data.sy) < 34) this.setTorn(false)
      else this.setTorn(true)
      this.skipTap = d.moved
    },
    onStubTap() { if (this.skipTap) { this.skipTap = false; return } this.setTorn(!this.data.torn) }
  }
})
