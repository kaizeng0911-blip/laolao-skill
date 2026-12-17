// Lucian UX/UI Prompt #320 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#320
// 刮刮卡。涂层画在 2d canvas 上，手指走过的地方用 destination-out 擦掉；按 8 × 8 的格子抽样算刮开了多少
const W = 240, H = 150
const PRIZES = [['一等奖', '限定主题皮肤', true], ['没中奖', '下次再来', false], ['二等奖', '单词贴纸一套', true], ['幸运奖', '闪光徽章一枚', true]]
Component({
  data: { prize: PRIZES[0], pct: 0, done: false },
  lifetimes: {
    ready() {
      this.pi = 0
      this.createSelectorQuery().in(this).select('#scFoil').fields({ node: true, size: true }).exec(([r]) => {
        const c = r.node, dpr = wx.getWindowInfo().pixelRatio
        c.width = W * dpr; c.height = H * dpr
        this.cx = c.getContext('2d'); this.cx.scale(dpr, dpr); this.dpr = dpr
        this.cover()
      })
    }
  },
  methods: {
    cover() {
      const g = this.cx
      g.globalCompositeOperation = 'source-over'
      const gr = g.createLinearGradient(0, 0, W, H)
      gr.addColorStop(0, '#CED4DA'); gr.addColorStop(0.45, '#F1F3F5'); gr.addColorStop(0.55, '#ADB5BD'); gr.addColorStop(1, '#DEE2E6')
      g.fillStyle = gr; g.fillRect(0, 0, W, H)
      g.fillStyle = 'rgba(255,255,255,.35)'; for (let i = 0; i < 260; i++) g.fillRect(Math.random() * W, Math.random() * H, 1.2, 1.2)
      g.strokeStyle = 'rgba(134,142,150,.35)'; g.lineWidth = 1
      for (let k = -H; k < W; k += 9) { g.beginPath(); g.moveTo(k, 0); g.lineTo(k + H, H); g.stroke() }
      g.fillStyle = '#868E96'; g.font = '800 15px sans-serif'; g.textAlign = 'center'; g.textBaseline = 'middle'; g.fillText('刮这里', W / 2, H / 2)
      this.setData({ prize: PRIZES[this.pi % PRIZES.length], pct: 0, done: false })
    },
    scratch(x0, y0, x1, y1) {
      const g = this.cx
      g.globalCompositeOperation = 'destination-out'; g.lineCap = 'round'; g.lineJoin = 'round'; g.lineWidth = 26
      g.beginPath(); g.moveTo(x0, y0); g.lineTo(x1, y1); g.stroke()
    },
    ratio() {
      const d = this.cx.getImageData(0, 0, W * this.dpr, H * this.dpr).data, step = Math.round(8 * this.dpr), w = W * this.dpr
      let n = 0, clear = 0
      for (let y = 0; y < H * this.dpr; y += step) for (let x = 0; x < w; x += step) { n++; if (d[(y * w + x) * 4 + 3] < 40) clear++ }
      return clear / n
    },
    onStart(e) { if (this.data.done) return; const t = e.touches[0]; this.last = { x: t.x, y: t.y }; this.scratch(t.x, t.y, t.x + 0.1, t.y); this.n = 0 },
    onMove(e) {
      if (this.data.done || !this.last) return
      const t = e.touches[0]
      this.scratch(this.last.x, this.last.y, t.x, t.y); this.last = { x: t.x, y: t.y }
      if (++this.n % 6 === 0) wx.vibrateShort({ type: 'light' })   // 原版没有震动，这里刮的时候沙沙地轻震
      if (this.n % 4 === 0) this.check()
    },
    onEnd() { this.last = null; if (!this.data.done) this.check() },
    check() {
      const r = this.ratio()
      if (r > 0.55) {
        this.setData({ done: true, pct: 100 })
        if (this.data.prize[2]) wx.vibrateLong(); else wx.vibrateShort({ type: 'medium' })   // 中奖长震一下
        return
      }
      this.setData({ pct: Math.round(r * 100) })
    },
    onNew() { this.pi++; this.cover() }
  }
})
