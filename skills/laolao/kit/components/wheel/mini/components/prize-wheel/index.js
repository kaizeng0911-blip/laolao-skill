// Lucian UX/UI Prompt #331 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#331
// 转盘抽奖。转盘画在 2d canvas 上，用 canvas.requestAnimationFrame 跑摩擦物理；指针是普通 view，用 rotate 打摆
const SEG = ['主题', '没中', '贴纸', '书签', '没中', '徽章', '词书', '再来']
const COL = ['#FF6B6B', '#495057', '#FCC419', '#51CF66', '#868E96', '#4DABF7', '#F783AC', '#9775FA']
const N = SEG.length, R = 112
Component({
  data: { flap: 0, result: '' },
  lifetimes: {
    ready() {
      this.ang = 0; this.vel = 0; this.flapV = 0; this.spinning = false; this.lastSeg = 0; this.hit = -1
      this.createSelectorQuery().in(this).select('#wheelCv').fields({ node: true, size: true }).exec(([r]) => {
        const c = r.node, dpr = wx.getWindowInfo().pixelRatio
        c.width = 240 * dpr; c.height = 240 * dpr
        this.cv = c; this.g = c.getContext('2d'); this.g.scale(dpr, dpr)
        this.draw()
      })
    }
  },
  methods: {
    draw() {
      const g = this.g; g.clearRect(0, 0, 240, 240)
      g.save(); g.translate(120, 120); g.rotate(this.ang * Math.PI / 180)
      for (let i = 0; i < N; i++) {
        const a0 = i / N * 2 * Math.PI - Math.PI / 2, a1 = (i + 1) / N * 2 * Math.PI - Math.PI / 2
        g.beginPath(); g.moveTo(0, 0); g.arc(0, 0, R, a0, a1); g.closePath()
        g.fillStyle = COL[i]; g.globalAlpha = this.hit < 0 || this.hit === i ? 1 : 0.6; g.fill(); g.globalAlpha = 1
        g.strokeStyle = '#fff'; g.lineWidth = 2; g.stroke()
        g.save(); g.rotate((a0 + a1) / 2 + Math.PI / 2); g.fillStyle = '#fff'; g.font = '900 13px sans-serif'; g.textAlign = 'center'; g.fillText(SEG[i], 0, -70); g.restore()
        g.beginPath(); g.arc(Math.cos(a0) * (R - 6), Math.sin(a0) * (R - 6), 3, 0, 6.2832); g.fillStyle = '#FFF3BF'; g.fill()
      }
      g.beginPath(); g.arc(0, 0, R + 4, 0, 6.2832); g.strokeStyle = '#FFD43B'; g.lineWidth = 8; g.stroke()
      g.beginPath(); g.arc(0, 0, 22, 0, 6.2832); g.fillStyle = '#fff'; g.fill()
      g.beginPath(); g.arc(0, 0, 12, 0, 6.2832); g.fillStyle = '#FCC419'; g.fill()
      g.restore()
    },
    under() { const a = ((-this.ang % 360) + 360) % 360; return Math.floor(a / (360 / N)) % N },
    checkSeg() {
      const seg = Math.floor(this.ang / (360 / N))
      if (seg !== this.lastSeg) {
        this.flapV = Math.max(-28, Math.min(28, -Math.sign(this.vel || 1) * Math.min(28, 8 + Math.abs(this.vel) / 40)))
        this.lastSeg = seg
        wx.vibrateShort({ type: 'light' })   // 原版没有震动，这里指针每拨过一格轻震一下
      }
    },
    loop() {
      if (this.running) return
      this.running = true; let last = Date.now()
      const f = () => {
        const now = Date.now(), dt = Math.min(0.033, (now - last) / 1000); last = now
        if (this.spinning && !this.dragging) {
          this.vel *= Math.pow(0.42, dt); if (Math.abs(this.vel) < 260) this.vel -= Math.sign(this.vel) * 60 * dt
          this.ang += this.vel * dt
        }
        this.checkSeg()
        this.flapV *= Math.pow(0.0005, dt)
        this.draw(); this.setData({ flap: this.flapV.toFixed(1) })
        if (this.spinning && !this.dragging && Math.abs(this.vel) < 6) {
          this.spinning = false; this.vel = 0; this.hit = this.under(); this.draw()
          this.setData({ result: SEG[this.hit] })
          if (SEG[this.hit] !== '没中') wx.vibrateLong()
        }
        if (this.spinning || this.dragging || Math.abs(this.flapV) > 0.3) this.cv.requestAnimationFrame(f); else this.running = false
      }
      this.cv.requestAnimationFrame(f)
    },
    start(v) { this.hit = -1; this.setData({ result: '' }); this.vel = v; this.spinning = true; this.loop() },
    onSpin() { if (!this.spinning) this.start(900 + Math.random() * 500) },
    angAt(t) { return Math.atan2(t.y - 120, t.x - 120) * 180 / Math.PI },
    onStart(e) { this.dragging = true; this.spinning = false; this.vel = 0; this.hit = -1; this.setData({ result: '' }); this.la = this.angAt(e.touches[0]); this.hist = [[Date.now(), this.ang]]; this.loop() },
    onMove(e) {
      const a = this.angAt(e.touches[0]); let d = a - this.la; if (d > 180) d -= 360; if (d < -180) d += 360
      this.la = a; this.ang += d; this.hist.push([Date.now(), this.ang]); if (this.hist.length > 40) this.hist.shift()
    },
    onEnd() {
      this.dragging = false
      const h = this.hist, now = Date.now(); let j = h.length - 1
      while (j > 0 && now - h[j][0] < 120) j--
      const v = (this.ang - h[j][1]) / Math.max(0.05, (now - h[j][0]) / 1000)
      if (Math.abs(v) > 120) this.start(Math.max(-1800, Math.min(1800, v * 1.3)))
    }
  }
})
