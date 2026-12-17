// Lucian UX/UI Prompt #379 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#379
// 连胜火焰。火苗画在 2d canvas 上，每帧按三层的轮廓公式重画；数字用一列 0–59 往上滚
const PRO = [[0.05, 0.6], [0.19, 0.96], [0.37, 1], [0.55, 0.8], [0.71, 0.52], [0.85, 0.26]]
const LY = [
  { w: 40, h: 126, ph: 0, sw: 1, c: ['#FF7A1A', '#F5462A', '#D9262B'] },
  { w: 28, h: 88, ph: 1.7, sw: 0.8, c: ['#FFC24A', '#FF8A1F'] },
  { w: 15, h: 48, ph: 3.1, sw: 0.55, c: ['#FFFBEA', '#FFE27A'] }
]
Component({
  data: { streak: 11, done: 3, days: ['一', '二', '三', '四', '五', '六', '日'], nums: Array.from({ length: 60 }, (_, i) => i) },
  lifetimes: {
    ready() {
      this.flare = 0
      this.createSelectorQuery().in(this).select('#sfFlame').fields({ node: true }).exec(([r]) => {
        const c = r.node, dpr = wx.getWindowInfo().pixelRatio
        c.width = 120 * dpr; c.height = 144 * dpr
        this.cv = c; this.g = c.getContext('2d'); this.g.scale(dpr, dpr)
        const t0 = Date.now()
        const f = () => { if (this.dead) return; this.flare = Math.max(0, this.flare - 0.02); this.draw((Date.now() - t0) / 1000); c.requestAnimationFrame(f) }
        c.requestAnimationFrame(f)
      })
    },
    detached() { this.dead = true }
  },
  methods: {
    draw(t) {
      const g = this.g, CX = 60, BASE = 138, flare = this.flare
      g.clearRect(0, 0, 120, 144)
      LY.forEach(L => {
        const w = L.w * (1 + flare * 0.08), h = L.h * (1 + flare * 0.2)
        const sw = f => (Math.sin(t * 1.7 + L.ph) * 0.6 + Math.sin(t * 2.9 + L.ph * 2) * 0.4) * h * 0.13 * L.sw * Math.pow(f, 1.5)
        const R = [], Lf = []
        PRO.forEach(([f, k]) => {
          const y = BASE - f * h, x = k * w, s0 = sw(f)
          R.push([CX + x + s0 + Math.sin(t * 6.1 + f * 7 + L.ph) * w * 0.07 * f, y])
          Lf.unshift([CX - x + s0 - Math.sin(t * 5.3 + f * 6 + L.ph + 2) * w * 0.07 * f, y])
        })
        const tip = [CX + sw(1) + Math.sin(t * 4.3 + L.ph) * w * 0.12, BASE - h * (1 + Math.sin(t * 5.2 + L.ph) * 0.035)]
        const P = [[CX, BASE]].concat(R, [tip, tip], Lf), n = P.length
        g.beginPath(); g.moveTo(P[0][0], P[0][1])
        for (let i = 0; i < n; i++) {
          const a = P[(i - 1 + n) % n], b = P[i], c = P[(i + 1) % n], e = P[(i + 2) % n]
          g.bezierCurveTo(b[0] + (c[0] - a[0]) / 6, b[1] + (c[1] - a[1]) / 6, c[0] - (e[0] - b[0]) / 6, c[1] - (e[1] - b[1]) / 6, c[0], c[1])
        }
        const gr = g.createLinearGradient(0, BASE, 0, BASE - h)
        L.c.forEach((col, i) => gr.addColorStop(i / (L.c.length - 1), col))
        g.fillStyle = gr; g.fill()
      })
    },
    onCheckIn() {
      if (this.data.done >= 7) { this.setData({ done: 0 }); return }
      const done = this.data.done + 1
      this.flare = 1
      this.setData({ done, streak: this.data.streak + 1 })
      if (done >= 7) wx.vibrateLong(); else wx.vibrateShort({ type: 'medium' })   // 原版没有震动，这里打卡时震一下，整周打满长震
      this.triggerEvent('checkin', { done })
    }
  }
})
