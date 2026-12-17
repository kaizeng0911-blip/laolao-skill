// 照 React Bits「GooeyNav」移植（MIT 协议）· https://reactbits.dev
// 黏液导航栏。小程序画布没有模糊/阈值滤镜，水滴不会和药丸融成一片，只是飞过去被吸收；药丸大小的弹簧和水滴的路径照网页版
const ease = t => t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2
const bz = (a, b, c, d, t) => { const u = 1 - t; return u * u * u * a + 3 * u * u * t * b + 3 * u * t * t * c + t * t * t * d }
const TINTS = ['#A897FF', '#7FB2FF', '#5FD3BA']
Component({
  data: { current: 0, items: [{ label: '单词', icon: '📖' }, { label: '听力', icon: '🎧' }, { label: '口语', icon: '🎤' }, { label: '我的', icon: '👤' }] },
  lifetimes: {
    ready() {
      this.pills = { 0: { mass: 1, scale: 1, velocity: 0, outgoing: 0 } }; this.drops = []
      const q = this.createSelectorQuery().in(this)
      q.select('#gnCanvas').fields({ node: true, size: true }).exec(([c]) => {
        this.createSelectorQuery().in(this).selectAll('.gn-item').boundingClientRect().select('.gn-list').boundingClientRect().exec(([items, box]) => {
          this.rects = items.map(r => ({ x: r.left - box.left, y: r.top - box.top, w: r.width, h: r.height }))
          const dpr = wx.getWindowInfo().pixelRatio, cv = c.node
          cv.width = c.width * dpr; cv.height = c.height * dpr
          this.cv = cv; this.g = cv.getContext('2d'); this.g.scale(dpr, dpr); this.W = c.width; this.H = c.height
          this.last = Date.now(); this.loop()
        })
      })
    },
    detached() { this.dead = true }
  },
  methods: {
    shape(i, a) {
      const r = this.rects[i]; if (!r || a <= 0.002) return null
      const h = r.h * Math.min(1.08, 0.42 + 0.58 * Math.sqrt(a)), w = Math.max(h, r.w * Math.pow(a, 0.75))
      return { x: r.x + r.w / 2 - w / 2, y: r.y + r.h / 2 - h / 2, w, h }
    },
    plan(d, now, fresh) {
      const r = this.rects[d.index], ex = r.x + r.w / 2 + (Math.random() - 0.5) * r.w * 0.45, ey = r.y + r.h / 2 + (Math.random() - 0.5) * r.h * 0.2
      const dur = Math.max(0.15, 0.6 * (0.62 + Math.random() * 0.32) + (Math.random() - 0.5) * 0.18)
      const o = Math.random() * 6.283, n = Math.random() * 6.283, burst = 56 * (0.7 + Math.random() * 0.6), swing = 56 * (0.55 + Math.random() * 0.55), carry = Math.min(dur / 3, 0.12)
      d.start = now; d.duration = dur
      d.path = [d.x, d.y, fresh ? d.x + Math.cos(o) * burst * 1.6 : d.x + d.vx * carry, fresh ? d.y + Math.sin(o) * burst * 1.6 : d.y + d.vy * carry, ex + Math.cos(n) * swing * 1.5, ey + Math.sin(n) * swing * 1.5, ex, ey]
    },
    onTap(e) {
      const i = +e.currentTarget.dataset.i
      if (i === this.data.current || !this.rects) return
      wx.vibrateShort({ type: 'light' })   // 原版没有震动，这里切换标签时轻震一下
      const now = Date.now()
      this.pills[i] = this.pills[i] || { mass: 0, scale: 0, velocity: 0, outgoing: 0 }
      this.drops.forEach(d => { d.index = i; if (d.state) { d.state = 1; this.plan(d, now, false) } })
      Object.keys(this.pills).map(Number).filter(k => k !== i).forEach(from => {
        const s = this.pills[from], r = this.rects[from], avail = s.mass - s.outgoing
        if (avail <= 0.002) return
        const count = Math.min(32 - this.drops.length, Math.max(1, Math.round(15 * avail)))
        for (let k = 0; k < count; k++) {
          const m = avail / count; s.outgoing += m
          this.drops.push({ x: r.x + r.w / 2 + (Math.random() - 0.5) * r.w * 0.6, y: r.y + r.h / 2 + (Math.random() - 0.5) * r.h * 0.3, vx: 0, vy: 0, mass: m, size: 0.8 + Math.random() * 0.4, given: 0, source: from, index: i, leave: now + Math.random() * 96, emerged: 0, absorbed: 0, state: 0, tint: TINTS[k % 3] })
        }
      })
      this.setData({ current: i })
      this.triggerEvent('change', { index: i })
    },
    loop() {
      if (this.dead) return
      const now = Date.now(), dt = Math.min(0.05, (now - this.last) / 1000); this.last = now
      for (let k = this.drops.length - 1; k >= 0; k--) {
        const d = this.drops[k]
        if (d.state === 0) { if (now < d.leave) continue; d.state = 1; this.plan(d, now, true) }
        if (d.state === 1) {
          d.emerged = Math.min(1, d.emerged + dt / 0.09)
          const s = this.pills[d.source]
          if (s && d.given < d.mass) { const st = Math.min(d.mass * dt / 0.09, d.mass - d.given); s.mass = Math.max(0, s.mass - st); s.outgoing = Math.max(0, s.outgoing - st); d.given += st }
          const t = Math.min(1, (now - d.start) / 1000 / d.duration), e = ease(t), p = d.path
          const x = bz(p[0], p[2], p[4], p[6], e), y = bz(p[1], p[3], p[5], p[7], e)
          if (dt > 0) { d.vx = (x - d.x) / dt; d.vy = (y - d.y) / dt }
          d.x = x; d.y = y
          if (t >= 1) d.state = 2
        }
        if (d.state === 2) {
          const st = Math.min(1 - d.absorbed, dt / 0.12); d.absorbed += st
          const host = this.pills[d.index] = this.pills[d.index] || { mass: 0, scale: 0, velocity: 0, outgoing: 0 }
          host.mass = Math.min(1, host.mass + d.mass * st)
          if (d.absorbed >= 1) this.drops.splice(k, 1)
        }
      }
      const zeta = 1 - 0.72 * 0.5, w = 26, steps = Math.max(1, Math.ceil(dt * 240)), h = dt / steps
      Object.keys(this.pills).forEach(key => {
        const s = this.pills[key]
        for (let n = 0; n < steps; n++) { s.velocity += (w * w * (s.mass - s.scale) - 2 * zeta * w * s.velocity) * h; s.scale += s.velocity * h }
        if (+key !== this.data.current && s.mass <= 0.002 && s.outgoing <= 0.002 && Math.abs(s.scale) < 0.004) delete this.pills[key]
      })
      const g = this.g
      g.clearRect(0, 0, this.W, this.H)
      g.fillStyle = '#7C63E6'
      Object.keys(this.pills).forEach(key => {
        const b = this.shape(+key, this.pills[key].scale); if (!b) return
        const r = b.h / 2
        g.beginPath(); g.moveTo(b.x + r, b.y); g.arcTo(b.x + b.w, b.y, b.x + b.w, b.y + b.h, r); g.arcTo(b.x + b.w, b.y + b.h, b.x, b.y + b.h, r); g.arcTo(b.x, b.y + b.h, b.x, b.y, r); g.arcTo(b.x, b.y, b.x + b.w, b.y, r); g.fill()
      })
      this.drops.forEach(d => {
        if (!d.state) return
        const rad = 0.26 * 38 * d.size * Math.min(d.emerged, 1 - d.absorbed)
        if (rad <= 0.05) return
        g.fillStyle = d.state === 1 ? d.tint : '#7C63E6'; g.beginPath(); g.arc(d.x, d.y, rad, 0, 6.2832); g.fill()
      })
      this.cv.requestAnimationFrame(() => this.loop())
    }
  }
})
