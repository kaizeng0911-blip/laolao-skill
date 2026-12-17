// Lucian UX/UI Prompt #200 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#200
// 折叠小票。点“明细”展开 / 折回
Component({
  properties: { total: { type: Number, value: 86 }, accuracy: { type: String, value: '92%' } },
  data: { open: false, lines: [{ l: 'NEW WORDS × 40', r: '40' }, { l: 'REVIEW × 46', r: '46' }, { l: 'LISTENING × 3', r: '24 min' }] },
  methods: {
    toggle() {
      wx.vibrateShort({ type: 'light' })   // 原版没有震动，这里展开 / 折回时轻震一下
      this.setData({ open: !this.data.open })
    }
  }
})
