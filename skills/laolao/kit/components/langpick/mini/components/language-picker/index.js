// Lucian UX/UI Prompt #448 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#448
// 语言选择：点地球仪按钮弹出五种语言（每种用它自己的文字写），选一个地球仪转一下、按钮上的字换成新语言。
// 正式用时在 onPick 里把语言存起来（wx.setStorageSync），再切换界面文字
Component({
  data: {
    open: false, cur: 0, spin: false, swap: false,
    langs: [{ code: 'ZH', name: '简体中文' }, { code: 'EN', name: 'English' }, { code: 'JA', name: '日本語' }, { code: 'KO', name: '한국어' }, { code: 'ES', name: 'Español' }]
  },
  methods: {
    onToggle() { this.setData({ open: !this.data.open }) },
    onPick(e) {
      const i = e.currentTarget.dataset.i
      this.setData({ open: false })
      if (i === this.data.cur) return
      wx.vibrateShort({ type: 'light' })   // 原版没有震动，这里选中新语言时轻震一下
      // 先摘掉动画类再加回去，让地球仪和字每次都重播
      this.setData({ cur: i, spin: false, swap: false })
      wx.nextTick(() => this.setData({ spin: true, swap: true }))
      this.triggerEvent('change', { code: this.data.langs[i].code })
    }
  }
})
