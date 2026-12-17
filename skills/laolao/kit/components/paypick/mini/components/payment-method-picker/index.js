// Lucian UX/UI Prompt #443 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#443
// 支付方式选择：银行卡、微信支付、支付宝、Apple Pay 四张单选卡片。
// 选中时只有一个选中框，像弹簧一样滑到那张卡上，圆圈里的小白点「啵」地弹出来
const METHODS = [
  { id: 'card', name: '银行卡', badge: '▭', cls: 'is-card' },
  { id: 'wechat', name: '微信支付', badge: '微信', cls: 'is-wx' },
  { id: 'alipay', name: '支付宝', badge: '支付宝', cls: 'is-ali' },
  { id: 'applepay', name: 'Apple Pay', badge: 'Pay', cls: 'is-ap' }
]
Component({
  properties: { selected: { type: String, value: 'card' } },
  data: { methods: METHODS, selIndex: 0 },
  observers: { selected(v) { this.setData({ selIndex: Math.max(0, METHODS.findIndex(m => m.id === v)) }) } },
  methods: {
    onPick(e) {
      const id = e.currentTarget.dataset.id
      if (id === this.data.selected) return
      wx.vibrateShort({ type: 'light' })   // 原版没有震动，这里换选项时轻震一下
      this.setData({ selected: id })
      this.triggerEvent('change', { value: id })
    }
  }
})
