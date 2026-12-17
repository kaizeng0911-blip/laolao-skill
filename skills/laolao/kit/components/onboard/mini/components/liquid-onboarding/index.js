// Lucian UX/UI Prompt #383 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#383
// 液态波浪引导页。浪用 2d canvas 画：1.1 秒，进度先慢后快再慢，振幅 26 × sin(进度 × π)
Component({
  data: {
    cur: 0, out: false, inn: false,
    pages: [
      { title: '每天十分钟', body: '每天背 10 个单词，慢慢来就好。', color: '#7C63E6', square: false, shapes: [[60, 60, 50, 50], [20, 30, 24, 24], [118, 110, 30, 30]] },
      { title: '看得见进步', body: '学过多少单词、对了几道题，一眼就能看到。', color: '#0C8599', square: true, shapes: [[20, 100, 26, 50], [56, 70, 26, 80], [92, 40, 26, 110], [128, 86, 26, 64]] },
      { title: '和家人一起学', body: '和孙子孙女比一比，互相加油打气。', color: '#E8590C', square: false, shapes: [[30, 50, 60, 60], [80, 50, 60, 60], [62, 112, 46, 46]] }
    ]
  },
  lifetimes: {
    ready() {
      this.createSelectorQuery().select('#obWave').fields({ node: true, size: true }).exec(([r]) => {
        const c = r.node, dpr = wx.getWindowInfo().pixelRatio
        c.width = 300 * dpr; c.height = 500 * dpr
        this.ctx = c.getContext('2d'); this.ctx.scale(dpr, dpr); this.canvas = c
      })
    }
  },
  methods: {
    draw(k, color) {
      const g = this.ctx; if (!g) return
      g.clearRect(0, 0, 300, 500)
      if (k <= 0) return
      const e = k < 0.5 ? 2 * k * k : 1 - Math.pow(-2 * k + 2, 2) / 2, y = 520 - e * 600, amp = 26 * Math.sin(k * Math.PI)
      g.beginPath(); g.moveTo(0, 520)
      for (let x = 0; x <= 300; x += 10) g.lineTo(x, y + Math.sin(x / 38 + k * 9) * amp + Math.sin(x / 17 - k * 6) * amp * 0.35)
      g.lineTo(300, 520); g.closePath(); g.fillStyle = color; g.fill()
    },
    go(n) {
      if (this.busy || n === this.data.cur) return
      this.busy = true
      wx.vibrateShort({ type: 'light' })   // 原版没有震动，这里翻页时轻震一下
      this.setData({ out: true })
      const color = this.data.pages[n].color, t0 = Date.now()
      const f = () => {
        const k = Math.min(1, (Date.now() - t0) / 1100)
        this.draw(k, color)
        if (k < 1) { this.canvas.requestAnimationFrame(f); return }
        this.setData({ cur: n, out: false, inn: true }, () => {
          this.draw(0)
          setTimeout(() => { this.setData({ inn: false }); this.busy = false }, 30)
        })
      }
      f()
    },
    onNext() {
      if (this.data.cur === this.data.pages.length - 1) { this.triggerEvent('finish'); return }
      this.go(this.data.cur + 1)
    },
    onSkip() { this.go(this.data.pages.length - 1) }
  }
})
