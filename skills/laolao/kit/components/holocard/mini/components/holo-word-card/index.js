// 照 React Bits「HoloCard」移植（MIT 协议）· https://reactbits.dev
// 全息单词闪卡。手指在卡上滑：卡片朝手指倾斜、光源跟着走；松手后回到慢慢晃的状态；点一下翻面
Component({
  properties: {
    word: { type: String, value: 'serendipity' }, phonetic: { type: String, value: '/ˌserənˈdɪpəti/  n.' },
    meaning: { type: String, value: '意外发现好东西的运气；机缘巧合' },
    example: { type: String, value: 'It was pure serendipity that we met.' }, exampleZh: { type: String, value: '我们能遇见，纯属机缘巧合。' }
  },
  data: { tx: 0, ty: 0, lx: 36, ly: 26, lift: 1, flipped: false, touching: false },
  lifetimes: {
    ready() {
      this.createSelectorQuery().in(this).select('.hc-card').boundingClientRect(r => { this.rect = r }).exec()
      const t0 = Date.now()
      // 没人碰时慢慢晃（照原组件的 idle 公式），每 0.9 秒更新一次，靠 CSS 过渡补间
      this.idle = setInterval(() => {
        if (this.data.touching) return
        const t = (Date.now() - t0) / 1000
        this.setData({ tx: (Math.sin(t * 0.7) * 14 * 0.28).toFixed(2), ty: (Math.sin(t * 0.53 + 1.2) * 14 * 0.4).toFixed(2), lx: (50 + Math.sin(t * 0.41) * 42).toFixed(1), ly: (38 + Math.sin(t * 0.33 + 0.6) * 30).toFixed(1) })
      }, 900)
    },
    detached() { clearInterval(this.idle) }
  },
  methods: {
    onMove(e) {
      const r = this.rect, t = e.touches[0]
      if (!r || !t) return
      const x = Math.min(1, Math.max(0, (t.clientX - r.left) / r.width)), y = Math.min(1, Math.max(0, (t.clientY - r.top) / r.height))
      this.setData({ touching: true, tx: ((0.5 - y) * 28).toFixed(2), ty: ((x - 0.5) * 28).toFixed(2), lx: (x * 100).toFixed(1), ly: (y * 100).toFixed(1), lift: 1.04 })
    },
    onEnd() { this.setData({ touching: false, lift: 1 }) },
    onTap() { wx.vibrateShort({ type: 'light' }); this.setData({ flipped: !this.data.flipped }) }   // 原版没有震动，这里翻面时轻震一下
  }
})
