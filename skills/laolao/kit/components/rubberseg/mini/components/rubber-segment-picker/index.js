// 照 React Bits「RubberSegment」移植（MIT 协议）· https://reactbits.dev
// 橡皮筋分段选择。小程序没法让两条边各跑各的弹簧，用两段 CSS 过渡近似：先 0.19 秒拉开罩住起点和终点，0.15 秒后再 0.3 秒收到新的一段（带一点回弹）
Component({
  properties: { items: { type: Array, value: ['全部', '新词', '复习', '生词本'] } },
  data: { sel: 0, l: 0, r: 0, tr: 'none' },
  lifetimes: {
    ready() {
      this.createSelectorQuery().in(this).select('.rs').boundingClientRect(rect => {
        this.slotW = (rect.width - 6) / this.data.items.length
        this.setData({ l: 3, r: 3 + this.slotW })
      }).exec()
    },
    detached() { clearTimeout(this.t) }
  },
  methods: {
    onTap(e) {
      const i = +e.currentTarget.dataset.i, from = this.data.sel
      if (i === from || !this.slotW) return
      wx.vibrateShort({ type: 'light' })   // 原版没有震动，这里选中新的一段时轻震一下
      const w = this.slotW, al = 3 + from * w, ar = al + w, bl = 3 + i * w, br = bl + w
      this.setData({ sel: i, l: Math.min(al, bl), r: Math.max(ar, br), tr: 'left .19s cubic-bezier(.23,1,.32,1), width .19s cubic-bezier(.23,1,.32,1)' })
      clearTimeout(this.t)
      this.t = setTimeout(() => this.setData({ l: bl, r: br, tr: 'left .3s cubic-bezier(.34,1.25,.64,1), width .3s cubic-bezier(.34,1.25,.64,1)' }), 150)
      this.triggerEvent('change', { index: i })
    }
  }
})
