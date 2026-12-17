// Lucian UX/UI Prompt #342 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#342
// 拆礼物盒。动画全部用 CSS 过渡（每段有自己的时长和延迟），JS 只切换 open 和撒星星
Component({
  properties: {
    giftTitle: { type: String, value: '送你一份礼物' },
    giftValue: { type: String, value: '一套新主题' }
  },
  data: { open: false, sparks: [] },
  methods: {
    onOpen() {
      if (this.data.open) return
      wx.vibrateShort({ type: 'light' })   // 原版没有震动，这里解开时轻震，礼券弹出来时再震一下
      setTimeout(() => wx.vibrateShort({ type: 'heavy' }), 700)
      const C = ['#FCC419', '#fff', '#F783AC', '#74C0FC']
      const sparks = Array.from({ length: 18 }, (_, i) => {
        const a = -Math.PI / 2 + (Math.random() - 0.5) * 2.6, d = 70 + Math.random() * 90
        return { id: Date.now() + i, dx: Math.round(Math.cos(a) * d), dy: Math.round(Math.sin(a) * d), c: C[i % 4], d: (0.7 + Math.random() * 0.2).toFixed(2) }
      })
      this.setData({ open: true, sparks })
      setTimeout(() => this.setData({ sparks: [] }), 2200)
      this.triggerEvent('open')
    },
    onWrap() { wx.vibrateShort({ type: 'light' }); this.setData({ open: false }) }
  }
})
