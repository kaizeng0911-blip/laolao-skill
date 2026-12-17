// 照 React Bits「BorderGlow」移植（MIT 协议）· https://reactbits.dev
// 边框流光单词卡。手指在卡片上滑时算离边多近、在哪个方向，写进 --on / --cursor-angle
Component({
  properties: {
    word: { type: String, value: 'serendipity' }, phonetic: { type: String, value: '/ˌserənˈdɪpəti/' }, pos: { type: String, value: 'n.' },
    meaning: { type: String, value: '意外发现好东西的运气；机缘巧合' },
    example: { type: String, value: 'It was pure serendipity that we met.' }, exampleZh: { type: String, value: '我们能遇见，纯属机缘巧合。' }
  },
  data: { on: 0, angle: 45, open: false },
  lifetimes: {
    ready() {
      this.createSelectorQuery().in(this).select('.bg-card').boundingClientRect(r => { this.rect = r }).exec()
      this.sweep()
    },
    detached() { clearInterval(this.sw) }
  },
  methods: {
    onTouch(e) {
      const r = this.rect, t = e.touches[0]
      if (!r || !t) return
      clearInterval(this.sw)
      const w = r.width, h = r.height, dx = t.clientX - r.left - w / 2, dy = t.clientY - r.top - h / 2
      const kx = dx ? (w / 2) / Math.abs(dx) : Infinity, ky = dy ? (h / 2) / Math.abs(dy) : Infinity
      const edge = Math.min(Math.max(1 / Math.min(kx, ky), 0), 1)
      let a = Math.atan2(dy, dx) * 180 / Math.PI + 90; if (a < 0) a += 360
      const lit = edge > 0.72
      if (lit && !this.lit) wx.vibrateShort({ type: 'light' })   // 原版没有震动：手指拖到边上、边框刚亮时轻震
      this.lit = lit
      this.setData({ on: Math.min(1, Math.max(0, (edge - 0.3) / 0.7)).toFixed(3), angle: a.toFixed(1) })
    },
    onEnd() { this.lit = false; this.setData({ on: 0 }) },
    onTap() { wx.vibrateShort({ type: 'light' }); this.setData({ open: !this.data.open }) },
    // 扫一圈：角度 110° → 465°，前 1.5 秒加速、后 2.25 秒减速；亮度 0.5 秒亮起，2.5 秒起 1.5 秒灭掉
    sweep() {
      const t0 = Date.now(), inn = x => x * x * x, out = x => 1 - Math.pow(1 - x, 3)
      this.sw = setInterval(() => {
        const t = Date.now() - t0
        const a = t < 1500 ? 110 + 177.5 * inn(t / 1500) : 287.5 + 177.5 * out(Math.min(1, (t - 1500) / 2250))
        const e = t < 500 ? out(t / 500) : t < 2500 ? 1 : 1 - inn(Math.min(1, (t - 2500) / 1500))
        this.setData({ on: Math.max(0, (e - 0.3) / 0.7).toFixed(3), angle: a.toFixed(1) })
        if (t > 4000) clearInterval(this.sw)
      }, 32)
    }
  }
})
